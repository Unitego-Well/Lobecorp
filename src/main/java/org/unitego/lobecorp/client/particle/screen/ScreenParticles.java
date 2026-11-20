package org.unitego.lobecorp.client.particle.screen;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.config.client.DamageParticleConfig;
import org.unitego.lobecorp.network.tc.damage.DamageParticlePayload;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.*;

/// 客户端线程拥有的短寿命屏幕粒子；实例壳留在私有池中，内容与渲染资源不参与池化。
public class ScreenParticles {

	/// 伤害数字最多保留两位小数，不使用分组符或客户端地区格式。
	private static final String DAMAGE_NUMBER_PATTERN = "0.##";
	private static final DecimalFormat DAMAGE_FORMAT = new DecimalFormat(DAMAGE_NUMBER_PATTERN,
			DecimalFormatSymbols.getInstance(Locale.ROOT));
	private static final ArrayDeque<Entry> ACTIVE = new ArrayDeque<>();
	private static final ArrayDeque<Entry> DRAW_ORDER = new ArrayDeque<>();
	private static final ArrayDeque<Entry> POOL = new ArrayDeque<>();
	private static final Map<MergeKey, List<Entry>> MERGED = new HashMap<>();
	private static final Map<LayoutKey, Layout> LAYOUTS = new HashMap<>();
	private static ClientLevel level;
	private static long clientTick;

	/// 本人近战仅首次从屏幕中心定位；所有近战通知独立显示，不进入合并索引。
	public static void receive(DamageParticlePayload payload) {
		if (payload == null || levelUnavailable() || !DamageParticleConfig.ENABLED.get()
				|| !level.dimension().equals(payload.dimension())
				|| !Float.isFinite(payload.amount()) || payload.amount() < 0
				|| !payload.position().isFinite()) {
			return;
		}

		var player = Minecraft.getInstance().player;
		boolean centered = payload.melee() && player != null
				&& payload.attacker().filter(player.getUUID()::equals).isPresent();
		var key = new MergeKey(payload.attacker(), payload.target(), payload.damageType(), payload.feedbackKind(),
				payload.damageChannel());
		int lifetime = DamageParticleConfig.LIFETIME_TICKS.get();
		boolean mergeEnabled = DamageParticleConfig.MERGE_ENABLED.get();
		boolean canMerge = mergeEnabled && !payload.melee() && !recovery(payload.feedbackKind()) && payload.amount() > 0;
		if (!mergeEnabled) {
			clearMergeIndex();
		} else if (canMerge && tryMerge(key, payload, lifetime)) {
			return;
		}

		var entry = acquire(payload.position(), centered, lifetime);
		entry.feedbackKind = payload.feedbackKind();
		entry.damageChannel = payload.damageChannel();
		entry.damageIcon = ScreenDamageContent.appearanceFor(entry.feedbackKind, entry.damageChannel).icon();
		entry.amount = payload.amount();
		updateLayout(entry, payload);
		entry.lastHitTick = clientTick;
		updateDamageRatio(entry, payload.maxHealth());
		updateDamageContent(entry);
		if (canMerge) {
			entry.mergeKey = key;
			MERGED.computeIfAbsent(key, _ -> new ArrayList<>()).add(entry);
		}
	}

	/// 自定义内容以自身中心为原点；居中模式仅首次定位，仍要求提供有限世界锚点。
	public static void spawn(IScreenParticleContent content, Vec3 worldAnchor, boolean centered) {
		if (content == null || worldAnchor == null || !worldAnchor.isFinite()) {
			return;
		}

		if (levelUnavailable() || !DamageParticleConfig.ENABLED.get()) {
			return;
		}

		var entry = acquire(worldAnchor, centered, DamageParticleConfig.LIFETIME_TICKS.get());
		entry.content = content;
	}

	public static void tick() {
		if (levelUnavailable()) {
			return;
		}

		if (Minecraft.getInstance().isPaused()) {
			return;
		}

		int poolCapacity = DamageParticleConfig.POOL_CAPACITY.get();
		if (!DamageParticleConfig.ENABLED.get()) {
			while (!ACTIVE.isEmpty()) {
				release(ACTIVE.removeFirst(), poolCapacity);
			}

			trimPool(poolCapacity);
			return;
		}

		clientTick++;
		if (!DamageParticleConfig.MERGE_ENABLED.get()) {
			clearMergeIndex();
		}

		int outlineColor = DamageParticleConfig.OUTLINE_COLOR.get();
		var iterator = ACTIVE.iterator();
		while (iterator.hasNext()) {
			var entry = iterator.next();
			if (entry.expiresTick <= clientTick) {
				iterator.remove();
				release(entry, poolCapacity);
				continue;
			}

			if (entry.formattedAmount != null && (entry.outlineColor != outlineColor
					|| entry.showTypeIcon != DamageParticleConfig.SHOW_TYPE_ICON.get())) {
				updateDamageContent(entry);
			}
		}

		trimActive(DamageParticleConfig.MAX_ACTIVE.get(), poolCapacity);
		trimPool(poolCapacity);
	}

	/// 提取阶段只把原始值与稳定内容交给渲染器，延迟渲染不得捕获可回收的实例壳。
	public static void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		if (levelUnavailable() || !DamageParticleConfig.ENABLED.get() || ACTIVE.isEmpty()
				|| Minecraft.getInstance().options.hideGui) {
			return;
		}

		ScreenParticleRenderer.beginFrame(graphics);
		// 使用本地客户端时钟的部分刻；该接口仍会在暂停时返回固定的暂停残余值。
		float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
		for (var layout : LAYOUTS.values()) {
			layout.totalWidth = 0;
			layout.cursor = 0;
		}

		for (var entry : DRAW_ORDER) {
			var layout = LAYOUTS.get(entry.layoutKey);
			if (layout != null && entry.expiresTick - clientTick - partialTick > 0) {
				layout.totalWidth += ScreenParticleRenderer.layoutWidth(entry.content, entry.damageRatio, distanceScale(entry));
			}
		}

		for (var entry : DRAW_ORDER) {
			float age = clientTick - entry.bornTick + partialTick;
			float remaining = entry.expiresTick - clientTick - partialTick;
			if (remaining <= 0) {
				continue;
			}

			if (entry.renderAnchor == null) {
				entry.renderAnchor = renderAnchor(entry);
				if (entry.renderAnchor == null) {
					continue;
				}
			}

			boolean number = entry.formattedAmount != null;
			float proximityScale = number ? distanceScale(entry) : 1;
			float offset = 0;
			var layout = LAYOUTS.get(entry.layoutKey);
			if (layout != null) {
				float width = ScreenParticleRenderer.layoutWidth(entry.content, entry.damageRatio, proximityScale);
				offset = layout.cursor + (width - layout.totalWidth) / 2;
				layout.cursor += width;
			}

			float impactAge = clientTick - entry.lastHitTick + partialTick;
			ScreenParticleRenderer.render(graphics, entry.content, entry.renderAnchor, age, remaining,
					entry.damageRatio, impactAge, offset, number, proximityScale);
		}
	}

	private static @Nullable Vec3 renderAnchor(Entry entry) {
		var base = entry.centered ? ScreenParticleRenderer.centerAnchor(entry.latestPosition) : entry.latestPosition;
		if (base == null || entry.formattedAmount == null) {
			return base;
		}

		if (entry.randomOffset == null) {
			entry.randomOffset = ScreenParticleRenderer.randomDamageOffset();
		}

		return entry.randomOffset == null ? null : base.add(entry.randomOffset);
	}

	private static float distanceScale(Entry entry) {
		return ScreenParticleRenderer.distanceScale(entry.latestPosition);
	}

	private static void updateLayout(Entry entry, DamageParticlePayload payload) {
		var key = payload.gameTick() < 0 ? null : new LayoutKey(payload.gameTick(), entry.centered ? null : payload.target());
		if (Objects.equals(key, entry.layoutKey)) {
			return;
		}

		releaseLayout(entry);
		if (key != null) {
			entry.layoutKey = key;
			LAYOUTS.computeIfAbsent(key, _ -> new Layout()).entries++;
		}
	}

	private static void releaseLayout(Entry entry) {
		if (entry.layoutKey == null) {
			return;
		}

		var layout = LAYOUTS.get(entry.layoutKey);
		if (--layout.entries == 0) {
			LAYOUTS.remove(entry.layoutKey);
		}
		entry.layoutKey = null;
	}

	/// 登录、退出及切换世界时丢弃活跃与空闲内容引用，不关闭字体或纹理管理器拥有的资源。
	public static void clear() {
		MERGED.clear();
		LAYOUTS.clear();
		for (var entry : ACTIVE) {
			entry.reset();
		}

		ACTIVE.clear();
		DRAW_ORDER.clear();
		POOL.clear();
		level = null;
		clientTick = 0;
	}

	private static boolean levelUnavailable() {
		var currentLevel = Minecraft.getInstance().level;
		if (level != currentLevel) {
			clear();
			level = currentLevel;
		}

		return level == null;
	}

	private static boolean tryMerge(MergeKey key, DamageParticlePayload payload, int lifetime) {
		var candidates = MERGED.get(key);
		if (candidates == null) {
			return false;
		}

		double radius = DamageParticleConfig.MERGE_RADIUS.get();
		double nearestDistance = radius * radius;
		Entry entry = null;
		for (var candidate : candidates) {
			if (candidate.expiresTick <= clientTick) {
				continue;
			}

			double distance = candidate.position.distanceToSqr(payload.position());
			if (distance <= nearestDistance && (entry == null || distance < nearestDistance)) {
				entry = candidate;
				nearestDistance = distance;
			}
		}

		if (entry == null) {
			return false;
		}

		entry.amount += payload.amount();
		entry.latestPosition = payload.position();
		entry.renderAnchor = null;
		updateLayout(entry, payload);
		entry.lastHitTick = clientTick;
		entry.expiresTick = clientTick + lifetime;
		updateDamageRatio(entry, payload.maxHealth());
		updateDamageContent(entry);
		DRAW_ORDER.remove(entry);
		DRAW_ORDER.addLast(entry);
		return true;
	}

	/// 使用最近命中的生命上限快照；无效分母只停用冲击强度，不丢弃已结算数字。
	private static void updateDamageRatio(Entry entry, float maxHealth) {
		entry.damageRatio = entry.feedbackKind == DamageParticlePayload.SHIELD || recovery(entry.feedbackKind) ? Float.NaN
				: Float.isFinite(maxHealth) && maxHealth > 0 ? (float) (entry.amount / maxHealth) : 0;
	}

	private static void updateDamageContent(Entry entry) {
		String formatted = (recovery(entry.feedbackKind) ? "+" : "") + DAMAGE_FORMAT.format(entry.amount);
		int outlineColor = DamageParticleConfig.OUTLINE_COLOR.get();
		boolean showTypeIcon = DamageParticleConfig.SHOW_TYPE_ICON.get();
		if (formatted.equals(entry.formattedAmount) && entry.outlineColor == outlineColor
				&& entry.showTypeIcon == showTypeIcon) {
			return;
		}

		entry.formattedAmount = formatted;
		entry.outlineColor = outlineColor;
		entry.showTypeIcon = showTypeIcon;
		var appearance = ScreenDamageContent.appearanceFor(entry.feedbackKind, entry.damageChannel);
		var text = Component.literal(formatted).withStyle(style -> style.withColor(appearance.textColor()));
		var content = new ScreenTextContent(text, outlineColor == 0 ? 0 : appearance.outlineColor());
		entry.content = showTypeIcon && entry.damageIcon != null
				? new ScreenDamageContent(content, entry.damageIcon) : content;
	}

	private static boolean recovery(int kind) {
		return kind == DamageParticlePayload.RECOVERY || kind == DamageParticlePayload.RECOVERY_SPIRIT
				|| kind == DamageParticlePayload.RECOVERY_SOUL;
	}

	private static Entry acquire(Vec3 position, boolean centered, int lifetime) {
		int poolCapacity = DamageParticleConfig.POOL_CAPACITY.get();
		trimActive(DamageParticleConfig.MAX_ACTIVE.get() - 1, poolCapacity);
		trimPool(poolCapacity);
		var entry = POOL.pollFirst();
		if (entry == null) {
			entry = new Entry();
		}

		entry.position = position;
		entry.latestPosition = position;
		entry.centered = centered;
		entry.bornTick = clientTick;
		entry.expiresTick = clientTick + lifetime;
		ACTIVE.addLast(entry);
		DRAW_ORDER.addLast(entry);
		return entry;
	}

	private static void trimActive(int capacity, int poolCapacity) {
		while (ACTIVE.size() > capacity) {
			release(ACTIVE.removeFirst(), poolCapacity);
		}
	}

	private static void trimPool(int capacity) {
		while (POOL.size() > capacity) {
			POOL.removeLast();
		}
	}

	private static void clearMergeIndex() {
		if (MERGED.isEmpty()) {
			return;
		}

		MERGED.clear();
		for (var entry : ACTIVE) {
			entry.mergeKey = null;
		}
	}

	private static void release(Entry entry, int poolCapacity) {
		DRAW_ORDER.remove(entry);
		releaseLayout(entry);
		if (entry.mergeKey != null) {
			var candidates = MERGED.get(entry.mergeKey);
			if (candidates != null) {
				candidates.remove(entry);
				if (candidates.isEmpty()) {
					MERGED.remove(entry.mergeKey);
				}
			}
		}

		entry.reset();
		if (POOL.size() < poolCapacity) {
			POOL.addLast(entry);
		}
	}

	private record MergeKey(Optional<UUID> attacker, UUID target, Identifier damageType, int feedbackKind,
	                        int damageChannel) {
	}

	/// 本人近战共用屏幕中心组，世界定位数字按目标分组。
	private record LayoutKey(long gameTick, @Nullable UUID target) {
	}

	private static class Layout {
		private int entries;
		private float totalWidth;
		private float cursor;
	}

	private static class Entry {

		private IScreenParticleContent content;
		private Vec3 position;
		private Vec3 latestPosition;
		private Vec3 renderAnchor;
		private Vec3 randomOffset;
		private LayoutKey layoutKey;
		private boolean centered;
		private long bornTick;
		private long expiresTick;
		private long lastHitTick;
		private double amount;
		private int feedbackKind;
		private int damageChannel = -1;
		private Identifier damageIcon;
		private boolean showTypeIcon;
		/// NaN 表示非伤害内容，使用普通尺寸且不施加伤害震动。
		private float damageRatio = Float.NaN;
		private String formattedAmount;
		private int outlineColor;
		private MergeKey mergeKey;

		private void reset() {
			content = null;
			position = null;
			latestPosition = null;
			renderAnchor = null;
			randomOffset = null;
			layoutKey = null;
			centered = false;
			bornTick = 0;
			expiresTick = 0;
			lastHitTick = 0;
			amount = 0;
			feedbackKind = DamageParticlePayload.DAMAGE;
			damageChannel = -1;
			damageIcon = null;
			showTypeIcon = false;
			damageRatio = Float.NaN;
			formattedAmount = null;
			outlineColor = 0;
			mergeKey = null;
		}
	}
}

package org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.particle.text.TextGlyphAnimation;
import org.unitego.lobecorp.particle.text.TextGlyphKeyframe;
import org.unitego.lobecorp.particle.text.TextParticleInstance;
import org.unitego.lobecorp.particle.text.TextParticles;
import org.unitego.lobecorp.particle.text.TextRevealMode;
import org.unitego.lobecorp.text.TextEffects;
import org.unitego.lobecorp.text.TextLayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/// 憎恶皇后的脑叶核心抑制 + 废墟图书馆镇压风格世界文字弹幕管理器，复用服务端 TextParticles。
public final class TheQueenOfHatredCallouts {
	private static final int DEFAULT_COOLDOWN_TICKS = 22;
	private static final int DEFAULT_DURATION_TICKS = 80;
	private static final int PRIORITY_DURATION_TICKS = 110;
	private static final int MAX_CONCURRENT_CALLOUTS = 7;

	private static final float PHASE_ONE_TEXT_SIZE = 0.65F;
	private static final float PHASE_TWO_TEXT_SIZE = 0.78F;
	private static final float PHASE_THREE_TEXT_SIZE = 0.92F;
	private static final float PHASE_ONE_MAJOR_SIZE = 1.10F;
	private static final float PHASE_TWO_MAJOR_SIZE = 1.22F;
	private static final float PHASE_THREE_MAJOR_SIZE = 1.32F;

	private static final int PHASE_ONE_COLOR = 0xFFFFC4EC;
	private static final int PHASE_ONE_OUTLINE = 0xFF3A0D2E;
	private static final int PHASE_TWO_COLOR = 0xFFFF42A1;
	private static final int PHASE_TWO_OUTLINE = 0xFF280417;
	private static final int PHASE_THREE_COLOR = 0xFFE6192E;
	private static final int PHASE_THREE_OUTLINE = 0xFF140004;

	private static final TextGlyphAnimation PHASE_ONE_ANIMATION = new TextGlyphAnimation(List.of(
			new TextGlyphKeyframe(0, Vec3.ZERO, new Vec3(0.35, 0.35, 0.35)),
			new TextGlyphKeyframe(6, Vec3.ZERO, new Vec3(1.06, 1.06, 1.06)),
			new TextGlyphKeyframe(10, Vec3.ZERO, new Vec3(1.0, 1.0, 1.0))
	), false);

	private static final TextGlyphAnimation PHASE_TWO_ANIMATION = new TextGlyphAnimation(List.of(
			new TextGlyphKeyframe(0, new Vec3(0.0, 0.0, -4.0), new Vec3(1.0, 1.0, 1.0)),
			new TextGlyphKeyframe(3, new Vec3(0.0, 0.0, 4.0), new Vec3(1.07, 0.95, 1.0)),
			new TextGlyphKeyframe(6, new Vec3(0.0, 0.0, -4.0), new Vec3(1.0, 1.0, 1.0))
	), true);

	private static final TextGlyphAnimation PHASE_THREE_ANIMATION = new TextGlyphAnimation(List.of(
			new TextGlyphKeyframe(0, new Vec3(0.0, 0.0, -7.5), new Vec3(1.1, 0.9, 1.0)),
			new TextGlyphKeyframe(2, new Vec3(0.0, 0.0, 7.5), new Vec3(0.9, 1.14, 1.0)),
			new TextGlyphKeyframe(4, new Vec3(0.0, 0.0, -7.5), new Vec3(1.1, 0.9, 1.0))
	), true);

	private final List<ActiveCallout> activeCallouts = new ArrayList<>();
	private long nextAllowedGameTime;
	private int slotCursor;

	public void emit(TheQueenOfHatred queen, CalloutEvent event, @Nullable LivingEntity focusTarget, boolean force) {
		if (!(queen.level() instanceof ServerLevel level)) {
			return;
		}
		long gameTime = level.getGameTime();
		if (!force && gameTime < nextAllowedGameTime) {
			return;
		}

		List<String> pool = new ArrayList<>(event.lines());
		if (pool.isEmpty()) {
			return;
		}
		Collections.shuffle(pool, new Random(queen.getRandom().nextLong()));
		int count = Math.min(event.volleyCount(), pool.size());
		for (int i = 0; i < count; i++) {
			spawnSingle(level, queen, event, pool.get(i), force || event.major(), i, count, gameTime);
		}
		nextAllowedGameTime = gameTime + DEFAULT_COOLDOWN_TICKS;
	}

	private void spawnSingle(ServerLevel level, TheQueenOfHatred queen, CalloutEvent event, String text,
	                         boolean major, int volleyIndex, int volleyCount,
	                         long gameTime) {
		while (activeCallouts.size() >= MAX_CONCURRENT_CALLOUTS) {
			ActiveCallout oldest = activeCallouts.removeFirst();
			oldest.instance.remove();
		}

		int phase = event.stylePhase(queen.getPhase());
		float baseSize = switch (phase) {
			case TheQueenOfHatred.PHASE_TWO -> major ? PHASE_TWO_MAJOR_SIZE : PHASE_TWO_TEXT_SIZE;
			case TheQueenOfHatred.PHASE_THREE -> major ? PHASE_THREE_MAJOR_SIZE : PHASE_THREE_TEXT_SIZE;
			default -> major ? PHASE_ONE_MAJOR_SIZE : PHASE_ONE_TEXT_SIZE;
		};
		float size = volleyIndex == 0 ? baseSize : baseSize * 0.84F;

		int textColor = switch (phase) {
			case TheQueenOfHatred.PHASE_TWO -> PHASE_TWO_COLOR;
			case TheQueenOfHatred.PHASE_THREE -> PHASE_THREE_COLOR;
			default -> PHASE_ONE_COLOR;
		};
		int outlineColor = switch (phase) {
			case TheQueenOfHatred.PHASE_TWO -> PHASE_TWO_OUTLINE;
			case TheQueenOfHatred.PHASE_THREE -> PHASE_THREE_OUTLINE;
			default -> PHASE_ONE_OUTLINE;
		};

		int slot = (slotCursor++) % 6;
		double angle = Math.toRadians(slot * 60.0 + volleyIndex * (360.0 / Math.max(1, volleyCount))
				+ queen.getRandom().nextDouble() * 28.0);
		double radius = major ? 3.2 + volleyIndex * 0.9 : 2.4 + queen.getRandom().nextDouble() * 2.6;
		double heightOffset = queen.getBbHeight() + 1.4 + (slot % 3) * 1.15 + volleyIndex * 0.95;
		Vec3 spawnPos = queen.position().add(Math.cos(angle) * radius, heightOffset, Math.sin(angle) * radius);

		Component component = Component.literal(text).withStyle(style -> style.withColor(textColor).withBold(major));
		var styled = TextEffects.layers(component, new TextLayer.Outline(outlineColor & 0xffffff, true));
		TextParticleInstance instance = new TextParticleInstance(level, spawnPos, styled, size);
		instance.setRotation(new Vec3(0, 0, queen.getRandom().nextFloat() * 90.0F - 45.0F));
		instance.setGlyphPresentation(true, 5, true);

		switch (phase) {
			case TheQueenOfHatred.PHASE_TWO -> {
				instance.setReveal(TextRevealMode.CENTER_OUT, 1);
				instance.setAnimation(PHASE_TWO_ANIMATION);
			}
			case TheQueenOfHatred.PHASE_THREE -> {
				instance.setReveal(TextRevealMode.DIRECT, 1);
				instance.setAnimation(PHASE_THREE_ANIMATION);
			}
			default -> {
				instance.setReveal(TextRevealMode.LEFT_TO_RIGHT, 1);
				instance.setAnimation(PHASE_ONE_ANIMATION);
			}
		}

		TextParticles.add(instance);
		int duration = major ? PRIORITY_DURATION_TICKS : DEFAULT_DURATION_TICKS;
		activeCallouts.add(new ActiveCallout(instance, gameTime + duration));
	}

	public void tick(TheQueenOfHatred queen) {
		if (!(queen.level() instanceof ServerLevel level) || activeCallouts.isEmpty()) {
			return;
		}
		long gameTime = level.getGameTime();
		Iterator<ActiveCallout> iterator = activeCallouts.iterator();
		while (iterator.hasNext()) {
			ActiveCallout callout = iterator.next();
			if (callout.instance.isRemoved() || gameTime >= callout.expireGameTime) {
				callout.instance.remove();
				iterator.remove();
				continue;
			}
		}
	}

	public void clear() {
		for (ActiveCallout callout : activeCallouts) {
			callout.instance.remove();
		}
		activeCallouts.clear();
	}

	private static final class ActiveCallout {
		private final TextParticleInstance instance;
		private final long expireGameTime;

		private ActiveCallout(TextParticleInstance instance, long expireGameTime) {
			this.instance = instance;
			this.expireGameTime = expireGameTime;
		}
	}

	public enum CalloutEvent {
		ENGAGE(TheQueenOfHatred.PHASE_ONE, true, 2, List.of(
				"以爱与正义之名，我将守护这片世界！",
				"啊，终于有需要被惩戒的恶徒出现了吗？",
				"不必害怕，魔法少女已回应呼唤而来♪",
				"只要世上还有邪恶，我就会永远被需要着！",
				"让我来为这片混乱划上优雅的句号吧♪"
		)),
		PHASE_ONE_MONOLOGUE(TheQueenOfHatred.PHASE_ONE, false, 1, List.of(
				"和平固然美好……可若没有恶徒，谁还会呼唤我呢？",
				"只要我在战斗，大家就会看着我吧♪",
				"魔法少女的职责，就是将一切邪恶涤荡干净。",
				"正义从未缺席，星辰正注视着这里。",
				"请再多依靠我一点吧……我可是正义的化身呀。",
				"恶徒啊，请务必成为我证明正义的舞台！"
		)),
		MARK_VILLAIN(0, true, 1, List.of(
				"就是你呢——被选中的『恶徒』！",
				"罪恶无所遁形，接受正义的注视吧！",
				"找到了！你就是必须被惩戒的『恶徒』！",
				"一切祸端皆因你而起——恶徒，受审吧！"
		)),
		PHASE_ONE_SPELL(TheQueenOfHatred.PHASE_ONE, false, 1, List.of(
				"正义必将得胜！",
				"星辰啊，照亮并净化眼前的邪恶吧！",
				"请收下满怀爱意的一击♪",
				"以正义之名，裁决降临！",
				"邪恶退散——星辉永不蒙尘！",
				"在爱的光芒下忏悔吧♪"
		)),
		PHASE_ONE_LASER(TheQueenOfHatred.PHASE_ONE, true, 2, List.of(
				"以爱与正义之名——一切邪恶都将归于星光！",
				"见证爱与正义的终极辉光吧！",
				"所有罪孽，在此刻彻底净化！"
		)),
		PHASE_TWO_TRANSITION(TheQueenOfHatred.PHASE_TWO, true, 3, List.of(
				"为什么……为什么大家都不再需要我了……？",
				"如果没有恶徒的话，我存在的意义又是什么啊！！",
				"不对、不对不对！你们全都是恶徒——！！！",
				"我明明一直在保护世界……为什么要抛弃我？！",
				"爱……恨……分不清了、全都沸腾起来了！！"
		)),
		PHASE_TWO_SWEEP_BURST(TheQueenOfHatred.PHASE_TWO, true, 3, List.of(
				"以爱与恨之名——将这片肮脏的战场彻底抹去吧！！",
				"既然到处都是恶徒，那就由我把一切化为焦土！！",
				"别躲、别跑！在终末的星穹下一起毁灭吧！！",
				"没有人是无辜的——全都给我消失！！"
		)),
		PHASE_TWO_MONOLOGUE(TheQueenOfHatred.PHASE_TWO, false, 2, List.of(
				"为什么不称赞我？为什么不害怕我？！",
				"只要消灭所有坏人，大家就会重新爱我的，对吧？！",
				"好吵、好吵好吵！脑子里全是尖叫声！！",
				"我是魔法少女……我是正义……为什么手在发抖……",
				"没有人需要和平里的英雄……那我就亲手制造绝望！",
				"嘻嘻……这样你们就永远无法移开视线了吧？"
		)),
		PHASE_TWO_ATTACK(TheQueenOfHatred.PHASE_TWO, false, 1, List.of(
				"别逃啊！恶徒就该乖乖接受惩戒！！",
				"我明明是在拯救世界……为什么还要反抗我？！",
				"全都是坏人……一个不留，全都要净化掉！！",
				"只要把你们全部消灭，和平就会回来了吧……对吧？！",
				"去死去死去死！恶徒根本不配呼吸！！",
				"连同你的骨头一起，用星光碾碎！！"
		)),
		PHASE_TWO_BREATHER(TheQueenOfHatred.PHASE_TWO, false, 2, List.of(
				"哈啊……头好痛……爱和恨，已经分不清了……",
				"不对……我才是正义的一方……没错吧……？",
				"呼……呼……为什么眼泪停不下来……",
				"别用那种眼神看我……我不是怪物……"
		)),
		PHASE_TWO_LASER(TheQueenOfHatred.PHASE_TWO, true, 2, List.of(
				"爱也好、恨也罢——全都给我化作灰烬吧！！",
				"以爱与恨之名——把这虚假的世界烧穿！！",
				"连同我的理智一起，彻底轰碎吧！！"
		)),
		PHASE_THREE_TRANSITION(TheQueenOfHatred.PHASE_THREE, true, 4, List.of(
				"既然世界不需要英雄……那我就成为毁灭世界的怪物好了。",
				"连同这虚假的正义一起，全部吞噬殆尽！！",
				"不再有爱，不再有守护……只剩纯粹的憎恶！！",
				"看看你们亲手造就的灾厄吧——！！！",
				"一切终结于此，无人得以幸免！！"
		)),
		PHASE_THREE_WHISPER(TheQueenOfHatred.PHASE_THREE, false, 2, List.of(
				"……憎恶……全部……撕碎……",
				"没有爱……也没有正义……只剩毁灭……",
				"恶徒……全都是恶徒……！！",
				"吞噬……碾碎……化作虚无……",
				"世界不需要我……那就一起陪葬……",
				"……啊啊啊啊——全都要死……！！",
				"终末……降临……"
		));

		private final int forcedPhase;
		private final boolean major;
		private final int volleyCount;
		private final List<String> lines;

		CalloutEvent(int forcedPhase, boolean major, int volleyCount, List<String> lines) {
			this.forcedPhase = forcedPhase;
			this.major = major;
			this.volleyCount = volleyCount;
			this.lines = lines;
		}

		private int stylePhase(int currentPhase) {
			return forcedPhase > 0 ? forcedPhase : currentPhase;
		}

		private boolean major() {
			return major;
		}

		private int volleyCount() {
			return volleyCount;
		}

		private List<String> lines() {
			return lines;
		}
	}
}

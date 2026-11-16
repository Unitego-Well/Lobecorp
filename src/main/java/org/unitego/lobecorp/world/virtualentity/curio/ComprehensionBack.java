package org.unitego.lobecorp.world.virtualentity.curio;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.hitbox.AnimationHitboxBinding;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.hitbox.AnimationHitboxes;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.attachment.LcAttachmentAnchors;
import org.unitego.lobecorp.attachment.LcAttachmentBinding;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.attachment.adapter.EntityAnimationTarget;
import org.unitego.lobecorp.registry.animation.EgoCurioAnimationDefinitions;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;
import org.unitego.lobecorp.registry.world.tag.EgoEquipmentTags;
import org.unitego.lobecorp.registry.world.virtualentity.VirtualEntityTypes;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.geometry.BoxSize;
import org.unitego.lobecorp.world.virtualentity.IVirtualEntityHost;
import org.unitego.lobecorp.world.virtualentity.StaticVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;
import top.theillusivec4.curios.api.SlotContext;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ComprehensionBack extends StaticVirtualEntity {
	/// 沿用理解背饰现有的索敌距离，单位为格。
	private static final double RANGE = 2.6;
	/// 资源在 0.5 秒开始伸展、1 秒结束持势，窗口按同一服务端播放时钟计算。
	private static final double HIT_START = .5, HIT_END = 1;
	private int ownerId = -1;
	private String slot = "";
	private int slotIndex;
	private boolean left;
	private boolean cosmetic;
	private long modelId;
	private long lastEquipped;
	private final long[] cooldowns = new long[ComprehensionTentacle.values().length];
	private final List<AnimationHitboxBinding> hitboxes = new ArrayList<>();
	private @Nullable LivingEntity target;
	private @Nullable LcAnimationInstance animation;
	private @Nullable ComprehensionBackModel model;
	private @Nullable LcAttachmentBinding bodyAttachment;

	public ComprehensionBack(VirtualEntityType<?> type, Level level) {
		super(type, level);
	}

	public ComprehensionBack(SlotContext context) {
		this(VirtualEntityTypes.COMPREHENSION_BACK.get(), context.entity().level());
		var owner = context.entity();
		ownerId = owner.getId();
		slot = context.identifier();
		slotIndex = context.index();
		cosmetic = context.cosmetic();
		left = slot.equals(EgoCurioSlots.identifier(EgoCurioSlots.LEFT_BACK));
		setSource(owner);
		mount(IVirtualEntityHost.entity(owner));
		applyTransform(new EntityAnimationTarget(owner, Set.of()).transform());
		touch();
	}

	public static @Nullable ComprehensionBack find(SlotContext context) {
		for (var entity : VirtualEntities.attachedTo(context.entity())) {
			if (entity instanceof ComprehensionBack back && !back.isRemoved()
					&& back.slot.equals(context.identifier()) && back.slotIndex == context.index()
					&& back.cosmetic == context.cosmetic()) {
				return back;
			}
		}
		return null;
	}

	private static boolean valid(LivingEntity owner, @Nullable LivingEntity target) {
		return target != null && CombatUtil.canTarget(owner, target)
				&& owner.distanceToSqr(target) <= RANGE * RANGE && owner.hasLineOfSight(target);
	}

	public void touch() {
		lastEquipped = level().getGameTime();
	}

	public @Nullable VirtualEntity modelEntity() {
		return VirtualEntities.find(level(), modelId, isMirror());
	}

	private @Nullable LivingEntity owner() {
		return level().getEntity(ownerId) instanceof LivingEntity living ? living : null;
	}

	@Override
	protected void onAdded() {
		var owner = owner();
		if (!(level() instanceof ServerLevel) || owner == null) {
			return;
		}

		bodyAttachment = attachTo(LcAttachmentAnchors.entity(owner, LcTransform.identity()));
		animation = LcServerAnimations.play(owner, this, EgoCurioAnimationDefinitions.COMPREHENSION_BACK);
		if (animation == null) {
			remove();
			return;
		}

		animation.setParameter(ComprehensionBackAnimation.LEFT, left ? 1 : 0);
		for (var tentacle : ComprehensionTentacle.values()) {
			animation.setParameter(tentacle.started(), -1);
		}
		model = ComprehensionBackModel.of(animation.snapshot().content());
		var display = new StaticVirtualEntity(VirtualEntityTypes.STATIC.get(), level());
		display.mount(this, LcTransform.identity());
		display.setModel(animation.id(), Lobecorp.id("geckolib/textures/curio/comprehension_back.png"));
		display.setWorldRendered(false);
		modelId = VirtualEntities.add(display).id();
		markDirty();
	}

	@Override
	public boolean needsTick() {
		return true;
	}

	@Override
	public void tick() {
		var owner = owner();
		if (!(level() instanceof ServerLevel) || owner == null || !owner.isAlive()
				|| level().getGameTime() - lastEquipped > 1 || animation == null || animation.isStopped()) {
			remove();
			return;
		}

		hitboxes.removeIf(AnimationHitboxBinding::isClosed);
		if (bodyAttachment != null) {
			bodyAttachment.update();
		}
		if (cosmetic) {
			return;
		}
		target = selectTarget(owner);
		if (target == null) {
			return;
		}

		for (var tentacle : ComprehensionTentacle.values()) {
			if (tentacle.left() == left && level().getGameTime() >= cooldowns[tentacle.ordinal()]
					&& owner.getRandom().nextBoolean()) {
				cooldowns[tentacle.ordinal()] = level().getGameTime() + owner.getRandom().nextInt(40, 60);
				attack(owner, target, tentacle);
			}
		}
	}

	private @Nullable LivingEntity selectTarget(LivingEntity owner) {
		if (valid(owner, target)) {
			return target;
		}
		if (valid(owner, owner.getLastHurtByMob())) {
			return owner.getLastHurtByMob();
		}
		if (valid(owner, owner.getLastHurtMob())) {
			return owner.getLastHurtMob();
		}

		LivingEntity nearest = null;
		double distance = Double.POSITIVE_INFINITY;
		for (var candidate : level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(RANGE),
				living -> valid(owner, living) && (living instanceof Enemy || CombatUtil.isEnemy(owner, living)
						|| living instanceof Mob mob && mob.getTarget() == owner))) {
			double next = owner.distanceToSqr(candidate);
			if (next < distance) {
				nearest = candidate;
				distance = next;
			}
		}
		return nearest;
	}

	private void attack(LivingEntity owner, LivingEntity selected, ComprehensionTentacle tentacle) {
		if (animation == null || model == null || !(level() instanceof ServerLevel level)) {
			return;
		}

		double start = animation.timeSeconds();
		var aim = tentacle.aim();
		for (int index = 0; index < aim.size(); index++) {
			animation.setParameter(aim.get(index), index == 3 ? 1 : 0);
		}
		animation.setParameter(tentacle.started(), start);
		aim(selected, tentacle, start);
		Set<UUID> struck = new HashSet<>();
		for (var collider : model.colliders(tentacle)) {
			var size = collider.size();
			double scale = owner.getScale();
			var template = new HitboxTemplate(new BoxSize(size.width() * scale, size.height() * scale, size.depth() * scale),
					entity -> entity == selected && valid(owner, selected) && !struck.contains(selected.getUUID()),
					context -> {
						var attribute = owner.getAttribute(Attributes.ATTACK_DAMAGE);
						if (attribute == null || attribute.getValue() <= 0) {
							return false;
						}
						var source = owner instanceof Player player ? owner.damageSources().playerAttack(player)
								: owner.damageSources().mobAttack(owner);
						source.lobecorp$add(EgoEquipmentTags.MANAGED_ATTACK);
						source.addBypassesCooldow();
						boolean applied = selected.hurtServer(level, source, (float) attribute.getValue());
						if (applied) {
							struck.add(selected.getUUID());
						}
						return applied;
					});
			var hitbox = HitboxManager.create(template, level, position(),
					(int) Math.ceil(model.clip(tentacle).durationSeconds() * 20) + 2);
			hitbox.setSource(owner);
			var binding = AnimationHitboxes.bind(animation, hitbox, collider.bone(), null,
					collider.offset(), start + HIT_START, start + HIT_END);
			binding.setTrajectorySamples(4);
			hitboxes.add(binding);
		}
	}

	private void aim(LivingEntity selected, ComprehensionTentacle tentacle, double start) {
		if (animation == null) {
			return;
		}

		var root = animation.sampleAnchor(start + .625, tentacle.root(), null).position();
		var tip = animation.sampleAnchor(start + .625, tentacle.tip(), null).position();
		var forward = tip.subtract(root).normalize();
		var desired = selected.getBoundingBox().getCenter().subtract(root).normalize();
		if (forward.lengthSqr() < 1.0E-6 || desired.lengthSqr() < 1.0E-6) {
			return;
		}

		var inverse = new Quaternionf(transform().rotation()).conjugate();
		var from = inverse.transform(new Vector3f((float) forward.x, (float) forward.y, (float) forward.z));
		var to = inverse.transform(new Vector3f((float) desired.x, (float) desired.y, (float) desired.z));
		var correction = new Quaternionf().rotationTo(from, to);
		var parameters = tentacle.aim();
		animation.setParameter(parameters.get(0), correction.x);
		animation.setParameter(parameters.get(1), correction.y);
		animation.setParameter(parameters.get(2), correction.z);
		animation.setParameter(parameters.get(3), correction.w);
	}

	@Override
	protected void onRemoved() {
		hitboxes.forEach(AnimationHitboxBinding::close);
		hitboxes.clear();
		if (animation != null) {
			animation.stop();
			animation = null;
		}
		target = null;
	}

	@Override
	public boolean hasAdditionalState() {
		return true;
	}

	@Override
	public void writeAdditionalState(RegistryFriendlyByteBuf buffer) {
		buffer.writeVarInt(ownerId);
		buffer.writeUtf(slot);
		buffer.writeVarInt(slotIndex);
		buffer.writeBoolean(cosmetic);
		buffer.writeVarLong(modelId);
	}

	@Override
	public void readAdditionalState(RegistryFriendlyByteBuf buffer) {
		ownerId = buffer.readVarInt();
		slot = buffer.readUtf();
		slotIndex = buffer.readVarInt();
		cosmetic = buffer.readBoolean();
		modelId = buffer.readVarLong();
	}
}

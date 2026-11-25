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
import org.unitego.lobecorp.api.LcDamageType;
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
import org.unitego.lobecorp.world.hitbox.HitboxPurpose;
import org.unitego.lobecorp.world.hitbox.geometry.BoxSize;
import org.unitego.lobecorp.world.virtualentity.IVirtualEntityHost;
import org.unitego.lobecorp.world.virtualentity.StaticVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;
import top.theillusivec4.curios.api.SlotContext;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ComprehensionBack extends StaticVirtualEntity {
	private static final double RANGE = 2.6;
	private static final BoxSize TIP_HITBOX = new BoxSize(.15, .15, .15);
	private static final double DAMAGE_MULTIPLIER = .25;
	private static final int COOLDOWN_TICKS = 20;
	private int ownerId = -1;
	private String slot = "";
	private int slotIndex;
	private boolean left;
	private boolean cosmetic;
	private long modelId;
	private long lastEquipped;
	private long lastTargetScan = Long.MIN_VALUE;
	private final long[] cooldowns = new long[ComprehensionTentacle.values().length];
	private final double[] attackStarts = new double[ComprehensionTentacle.values().length];
	private final LivingEntity[] attackTargets = new LivingEntity[ComprehensionTentacle.values().length];
	private final List<AnimationHitboxBinding> hitboxes = new ArrayList<>();
	private @Nullable LivingEntity target;
	private @Nullable LcAnimationInstance animation;
	private @Nullable ComprehensionBackModel model;
	private @Nullable LcAttachmentBinding bodyAttachment;

	public ComprehensionBack(VirtualEntityType<?> type, Level level) {
		super(type, level);
		Arrays.fill(attackStarts, -1);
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
		display.setModel(animation.id(), Lobecorp.id("geckolib/textures/curio/comprehension_back_curios.png"));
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
	}

	public static void onAttackInput(Player player) {
		if (!(player.level() instanceof ServerLevel) || !player.isAlive() || player.isSpectator()) {
			return;
		}
		ComprehensionBack chosenBack = null;
		ComprehensionTentacle chosenTentacle = null;
		int available = 0;
		long tick = player.level().getGameTime();
		for (var entity : VirtualEntities.attachedTo(player)) {
			if (!(entity instanceof ComprehensionBack back) || back.isRemoved() || back.cosmetic
					|| back.animation == null || back.animation.isStopped() || back.model == null
					|| tick - back.lastEquipped > 1) {
				continue;
			}
			for (var tentacle : ComprehensionTentacle.values()) {
				if (tentacle.left() == back.left && tick >= back.cooldowns[tentacle.ordinal()]
						&& back.model.clip(tentacle) != null && player.getRandom().nextInt(++available) == 0) {
					chosenBack = back;
					chosenTentacle = tentacle;
				}
			}
		}
		if (chosenBack != null && chosenTentacle != null) {
			chosenBack.attack(player, chosenTentacle);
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

	private void attack(Player owner, ComprehensionTentacle tentacle) {
		if (animation == null || model == null || !(level() instanceof ServerLevel level)) {
			return;
		}

		var clip = model.clip(tentacle);
		if (clip == null) {
			return;
		}

		double start = animation.timeSeconds();
		animation.setParameter(tentacle.started(), start);
		int duration = (int) Math.ceil(clip.durationSeconds() * LcAnimationInstance.TICKS_PER_SECOND);
		cooldowns[tentacle.ordinal()] = level.getGameTime() + duration + COOLDOWN_TICKS;
			var template = new HitboxTemplate(TIP_HITBOX,
					entity -> entity instanceof LivingEntity living && CombatUtil.canTarget(owner, living),
					context -> {
						if (!(context.target() instanceof LivingEntity selected)) {
							return false;
						}
						var attribute = owner.getAttribute(Attributes.ATTACK_DAMAGE);
						if (attribute == null || attribute.getValue() <= 0) {
							return false;
						}
						var source = owner.damageSources().playerAttack(owner);
						source.lobecorp$add(EgoEquipmentTags.MANAGED_ATTACK);
						source.addBypassesCooldow();
						source.lobecorp$setLcDamageType(LcDamageType.EROSION);
						return selected.hurtServer(level, source,
								(float) (attribute.getValue() * DAMAGE_MULTIPLIER));
					}, HitboxPurpose.MELEE);
			var hitbox = HitboxManager.create(template, level, position(),
					duration + 2);
			hitbox.setSource(owner);
			var binding = AnimationHitboxes.bind(animation, hitbox, tentacle.tip(), null,
					LcTransform.identity(), start + ComprehensionBackAnimation.HIT_START,
					start + ComprehensionBackAnimation.HIT_END);
			binding.setTrajectorySamples(4, true);
			hitboxes.add(binding);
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
		animation.setParameters(Map.of(parameters.get(0), (double) correction.x,
				parameters.get(1), (double) correction.y,
				parameters.get(2), (double) correction.z,
				parameters.get(3), (double) correction.w));
	}

	private void updateAttacks(LivingEntity owner) {
		if (animation == null || model == null) {
			return;
		}

		double now = animation.timeSeconds();
		for (var tentacle : ComprehensionTentacle.values()) {
			int index = tentacle.ordinal();
			double start = attackStarts[index];
			if (start < 0) {
				continue;
			}

			var clip = model.clip(tentacle);
			var selected = attackTargets[index];
			double elapsed = now - start;
			if (clip == null || elapsed >= clip.durationSeconds() || selected == null
					|| elapsed < ComprehensionBackAnimation.HIT_START
					&& (!CombatUtil.canTarget(owner, selected) || !valid(owner, selected))) {
				if (elapsed < ComprehensionBackAnimation.HIT_START) {
					cooldowns[index] = level().getGameTime() + COOLDOWN_TICKS;
				}
				endAttack(tentacle);
				continue;
			}

			if (elapsed < ComprehensionBackAnimation.HIT_START) {
				aim(selected, tentacle, animation.timeSeconds());
			}
		}
	}

	private void endAttack(ComprehensionTentacle tentacle) {
		int index = tentacle.ordinal();
		attackStarts[index] = -1;
		attackTargets[index] = null;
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
		Arrays.fill(attackStarts, -1);
		Arrays.fill(attackTargets, null);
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

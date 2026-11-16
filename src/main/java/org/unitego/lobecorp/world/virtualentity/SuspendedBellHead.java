package org.unitego.lobecorp.world.virtualentity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.registry.world.virtualentity.VirtualEntityTypes;
import org.unitego.lobecorp.util.item.equipment.EgoEquipmentUtil;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.geometry.SphereSize;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.UUID;

public class SuspendedBellHead extends DynamicVirtualEntity {
	private int ownerId = -1;
	private @Nullable UUID sourceIdentity;
	private boolean anchored;
	private int attachedTarget = -1;
	private double amount;
	private ItemStack sourceStack = ItemStack.EMPTY;
	private @Nullable LcAnimationInstance animation;

	public SuspendedBellHead(VirtualEntityType<?> type, Level level) {
		super(type, level);
	}

	public SuspendedBellHead(Player owner, InteractionHand hand, double amount, boolean groundCast) {
		this(VirtualEntityTypes.SUSPENDED_BELL_HEAD.get(), owner.level());
		ownerId = owner.getId();
		sourceStack = owner.getItemInHand(hand).copy();
		sourceIdentity = sourceStack.get(LcDataComponents.WEAPON_SOURCE_ID);
		this.amount = amount;
		setSource(owner);
		setPosition(owner.getEyePosition());
		var direction = groundCast ? new Vec3(owner.getLookAngle().x, -.2, owner.getLookAngle().z).normalize()
				: owner.getLookAngle();
		setVelocity(direction.scale(1.4));
		setLifetime(160);
	}

	public static @Nullable SuspendedBellHead find(Player owner, InteractionHand hand) {
		var data = VirtualEntities.data(owner.level());
		var collection = owner.level().isClientSide() ? data.mirrors().values() : data.entities().values();
		var identity = owner.getItemInHand(hand).get(LcDataComponents.WEAPON_SOURCE_ID);
		for (var entity : collection) {
			if (entity instanceof SuspendedBellHead head && !head.isRemoved() && head.ownerId == owner.getId()
					&& identity != null && identity.equals(head.sourceIdentity)) {
				return head;
			}
		}
		return null;
	}

	public boolean anchored() {
		return anchored;
	}

	public @Nullable Entity attachedTarget() {
		return attachedTarget < 0 ? null : level().getEntity(attachedTarget);
	}

	@Override
	protected void onAdded() {
		if (level() instanceof ServerLevel level) {
			animation = LcServerAnimations.play(level, this, EgoWeaponAnimationDefinitions.SUSPENDED_BELL_HEAD);
			if (animation != null) {
				setModel(animation.id(), net.minecraft.resources.Identifier.withDefaultNamespace("textures/block/gold_block.png"));
			}
		}
	}

	@Override
	protected void onRemoved() {
		if (animation != null) {
			animation.stop();
			animation = null;
		}
	}

	@Override
	public void tick() {
		if (anchored) {
			var target = attachedTarget();
			if (attachedTarget >= 0 && (target == null || !target.isAlive())) {
				remove();
			} else if (target != null) {
				setPosition(target.position().add(0, target.getBbHeight() * .5, 0));
			}
			return;
		}
		if (!(level() instanceof ServerLevel level)) {
			super.tick();
			return;
		}
		var owner = source() == null ? level.getEntity(ownerId) : source();
		if (owner == null || !level.hasChunkAt(BlockPos.containing(position().add(velocity())))) {
			remove();
			return;
		}
		var end = position().add(velocity());
		var block = level.clip(new ClipContext(position(), end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
		var clipped = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
		var hit = ProjectileUtil.getEntityHitResult(owner, position(), clipped,
				new net.minecraft.world.phys.AABB(position(), clipped).inflate(.4),
				target -> target instanceof LivingEntity living && owner instanceof LivingEntity livingOwner
						&& sourceStack.getItem() instanceof IEgoWeapon weapon
						&& EgoEquipmentUtil.accepts(livingOwner, living, weapon),
				position().distanceToSqr(clipped));
		if (hit != null) {
			attachedTarget = hit.getEntity().getId();
			setPosition(hit.getLocation());
			anchor();
			if (owner instanceof LivingEntity living && sourceStack.getItem() instanceof IEgoWeapon weapon) {
				var types = sourceStack.get(LcDataComponents.WEAPON_DAMAGE_TYPES);
				var channels = types == null ? java.util.List.<org.unitego.lobecorp.api.LcDamageType>of()
						: types.select(living.getRandom());
				var template = new HitboxTemplate(new SphereSize(.6), target -> target == hit.getEntity(),
						context -> context.target() instanceof LivingEntity target
								&& EgoEquipmentUtil.damage(living, target, weapon, (float) amount, true, channels, sourceStack));
				var box = HitboxManager.create(template, level, hit.getEntity().getBoundingBox().getCenter(), 1);
				box.setSource(living);
				box.activate();
			}
		} else if (block.getType() != HitResult.Type.MISS) {
			setPosition(clipped);
			anchor();
		} else {
			super.tick();
		}
	}

	private void anchor() {
		anchored = true;
		setVelocity(Vec3.ZERO);
		markDirty();
	}

	@Override
	public boolean hasAdditionalState() {
		return true;
	}

	@Override
	public void writeAdditionalState(RegistryFriendlyByteBuf buffer) {
		buffer.writeVarInt(ownerId);
		buffer.writeUUID(sourceIdentity == null ? new UUID(0, 0) : sourceIdentity);
		buffer.writeBoolean(anchored);
		buffer.writeVarInt(attachedTarget);
	}

	@Override
	public void readAdditionalState(RegistryFriendlyByteBuf buffer) {
		ownerId = buffer.readVarInt();
		sourceIdentity = buffer.readUUID();
		anchored = buffer.readBoolean();
		attachedTarget = buffer.readVarInt();
	}
}

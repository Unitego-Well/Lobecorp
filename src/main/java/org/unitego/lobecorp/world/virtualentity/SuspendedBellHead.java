package org.unitego.lobecorp.world.virtualentity;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.registry.world.virtualentity.VirtualEntityTypes;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.geometry.SphereSize;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.List;
import java.util.UUID;

public class SuspendedBellHead extends DynamicVirtualEntity {
	private int ownerId = -1;
	private @Nullable UUID sourceIdentity;
	private boolean anchored;
	private boolean confirmedAnchor;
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
		return isMirror() ? confirmedAnchor : anchored;
	}

	public @Nullable Entity attachedTarget() {
		return attachedTarget < 0 ? null : level().getEntity(attachedTarget);
	}

	@Override
	protected void onAdded() {
		if (level() instanceof ServerLevel level) {
			animation = LcServerAnimations.play(level, this, EgoWeaponAnimationDefinitions.SUSPENDED_BELL_HEAD);
			if (animation != null) {
				setModel(animation.id(), Identifier.withDefaultNamespace("textures/block/gold_block.png"));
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
				if (!isMirror()) {
					remove();
				}
			} else if (target != null) {
				advancePosition(target.position().add(0, target.getBbHeight() * .5, 0));
			}
			return;
		}
		var level = level();
		var owner = source() == null ? level.getEntity(ownerId) : source();
		var end = position().add(velocity());
		if ((owner == null && !isMirror()) || !loaded(end)) {
			stopMotion();
			return;
		}
		var contact = firstContact(end, owner, .4,
				target -> target instanceof LivingEntity living && owner instanceof LivingEntity livingOwner
						&& sourceStack.getItem() instanceof IEgoWeapon weapon
						&& EgoWeaponUtil.accepts(livingOwner, living, weapon));
		if (contact instanceof EntityHitResult hit) {
			attachedTarget = hit.getEntity().getId();
			advancePosition(hit.getLocation());
			anchor();
			if (level instanceof ServerLevel server && owner instanceof LivingEntity living && sourceStack.getItem() instanceof IEgoWeapon weapon) {
				var types = sourceStack.get(LcDataComponents.WEAPON_DAMAGE_TYPES);
				var channels = types == null ? List.<LcDamageType>of()
						: types.select(living.getRandom());
				var template = new HitboxTemplate(new SphereSize(.6), target -> target == hit.getEntity(),
						context -> context.target() instanceof LivingEntity target
								&& EgoWeaponUtil.damageOnContact(living, target, weapon, (float) amount, true, channels, sourceStack, context));
				var box = HitboxManager.create(template, server, hit.getEntity().getBoundingBox().getCenter(), 1);
				box.setSource(living);
				box.activate();
			}
		} else if (contact.getType() != HitResult.Type.MISS) {
			advancePosition(contact.getLocation());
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
		buffer.writeVarInt(Item.getId(sourceStack.getItem()));
	}

	@Override
	public void readAdditionalState(RegistryFriendlyByteBuf buffer) {
		ownerId = buffer.readVarInt();
		sourceIdentity = buffer.readUUID();
		anchored = buffer.readBoolean();
		confirmedAnchor = anchored;
		attachedTarget = buffer.readVarInt();
		sourceStack = Item.byId(buffer.readVarInt()).getDefaultInstance();
	}
}

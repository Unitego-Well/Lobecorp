package org.unitego.lobecorp.world.entity.skill.effect.weapon;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.virtualentity.SkillVirtualEntities;
import org.unitego.lobecorp.network.tc.weapon.MagicBulletCutPayload;
import org.unitego.lobecorp.registry.world.virtualentity.VirtualEntityTypes;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.hitbox.geometry.HitboxGeometry;
import org.unitego.lobecorp.world.hitbox.geometry.HitboxSweep;
import org.unitego.lobecorp.world.hitbox.geometry.SphereSize;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponShot;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.virtualentity.DynamicVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class MagicBulletEffect extends DynamicVirtualEntity {
	public static final IWeaponShot.WithSource SHOT = (level, owner, weapon, _, sourceStack, plan) ->
			fire(level, owner, weapon, sourceStack, plan);
	public static final int LIFETIME = 20;
	public static final double RADIUS = 0.14;
	public static final double SPEED = 3.0;
	public static final double RANGE = LIFETIME * SPEED;
	public static final int CUT_LIFETIME = 60;
	public static final int TRAIL_LIFETIME = 60;
	private static final SphereSize BORE_SWEEP = new SphereSize(RADIUS);
	private final Set<UUID> struck = new HashSet<>();
	private final Set<BlockPos> perforated = new HashSet<>();
	private @Nullable IEgoWeapon weapon;
	private ItemStack sourceStack = ItemStack.EMPTY;
	private List<LcDamageType> channels = List.of();
	private float damage;
	private Vec3 direction = Vec3.ZERO;
	private Vec3 launch = Vec3.ZERO;
	private int flownTicks;
	private boolean ended;

	public MagicBulletEffect(VirtualEntityType<?> type, Level level) {
		super(type, level);
	}

	public static void fire(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, InteractionHand hand,
	                        WeaponAttackPlan plan) {
		fire(level, owner, weapon, owner.getItemInHand(hand), plan);
	}

	public static void fire(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, ItemStack sourceStack,
	                        WeaponAttackPlan plan) {
		var bullet = new MagicBulletEffect(VirtualEntityTypes.MAGIC_BULLET.get(), level);
		bullet.setSource(owner);
		bullet.setLifetime(LIFETIME + TRAIL_LIFETIME);
		bullet.launch = owner.getEyePosition();
		bullet.direction = owner.getLookAngle().normalize();
		bullet.setPosition(bullet.launch);
		bullet.setVelocity(bullet.direction.scale(SPEED));
		bullet.weapon = weapon;
		bullet.sourceStack = sourceStack.copy();
		bullet.channels = plan.channels();
		bullet.damage = plan.damage().getFirst();
		SkillVirtualEntities.add(bullet);
	}

	@Override
	public void tick() {
		if (ended) {
			return;
		}

		var level = level();
		if (!(source() instanceof LivingEntity owner) || owner.isRemoved() || owner.level() != level
				|| weapon == null) {
			if (!isMirror()) {
				finishFlight();
				return;
			}
		} else {
			var from = position();
			var to = from.add(velocity());
			var sweep = new AABB(from, to).inflate(RADIUS);
			cutBlocks(level, from, to, sweep);
			cutEntities(level, owner, weapon, from, to, sweep);
		}
		super.tick();
		if (++flownTicks == LIFETIME) {
			finishFlight();
		}
	}

	public Vec3 direction() {
		return direction;
	}

	public Vec3 launch() {
		return launch;
	}

	public int flightEnd() {
		return ended ? flownTicks : LIFETIME;
	}

	private void finishFlight() {
		ended = true;
		setVelocity(Vec3.ZERO);
		setLifetime(flownTicks + TRAIL_LIFETIME);
	}

	private void cutBlocks(Level level, Vec3 from, Vec3 to, AABB sweep) {
		var first = new HitboxGeometry.Pose(BORE_SWEEP, from, Vec3.ZERO);
		var last = new HitboxGeometry.Pose(BORE_SWEEP, to, Vec3.ZERO);
		var bore = HitboxSweep.prepare(first, last, List.of(last), true);
		for (var pos : BlockPos.betweenClosed(BlockPos.containing(sweep.minX, sweep.minY, sweep.minZ),
				BlockPos.containing(sweep.maxX, sweep.maxY, sweep.maxZ))) {
			if (perforated.contains(pos) || !level.hasChunkAt(pos)) {
				continue;
			}
			var state = level.getBlockState(pos);
			if (state.getRenderShape() != RenderShape.MODEL) {
				continue;
			}
			var offset = Vec3.atLowerCornerOf(pos).add(state.getOffset(pos));
			if (state.getShape(level, pos).toAabbs().stream().noneMatch(box -> bore.contact(box.move(offset)) != null)) {
				continue;
			}
			perforated.add(pos.immutable());
			if (!(level instanceof ServerLevel server)) {
				continue;
			}
			var center = Vec3.atCenterOf(pos);
			var onAxis = launch.add(direction.scale(center.subtract(launch).dot(direction)));
			var cut = MagicBulletCutPayload.block(server, pos, onAxis.subtract(Vec3.atLowerCornerOf(pos)), direction);
			PacketDistributor.sendToPlayersNear(server, null, center.x, center.y, center.z, 96, cut);
		}
	}

	private void cutEntities(Level level, LivingEntity owner, IEgoWeapon weapon, Vec3 from, Vec3 to, AABB sweep) {
		for (var target : level.getEntitiesOfClass(LivingEntity.class, sweep,
				entity -> !struck.contains(entity.getUUID()) && EgoWeaponUtil.accepts(owner, entity, weapon))) {
			var bounds = target.getBoundingBox();
			var contact = bounds.contains(from) ? from : bounds.clip(from, to).orElse(null);
			if (contact == null) {
				continue;
			}
			struck.add(target.getUUID());
			if (!(level instanceof ServerLevel server)) {
				continue;
			}
			var cut = MagicBulletCutPayload.entity(server, target, contact, direction);
			EgoWeaponUtil.damageAt(owner, target, weapon, damage, true, channels, sourceStack, contact);
			PacketDistributor.sendToPlayersTrackingEntityAndSelf(target, cut);
		}
	}

	@Override
	public boolean hasAdditionalState() {
		return true;
	}

	@Override
	public void writeAdditionalState(RegistryFriendlyByteBuf buffer) {
		buffer.writeVarInt(Item.getId(sourceStack.getItem()));
		Vec3.STREAM_CODEC.encode(buffer, launch);
		Vec3.STREAM_CODEC.encode(buffer, direction);
		buffer.writeVarInt(flownTicks);
		buffer.writeBoolean(ended);
	}

	@Override
	public void readAdditionalState(RegistryFriendlyByteBuf buffer) {
		weapon = Item.byId(buffer.readVarInt()) instanceof IEgoWeapon item ? item : null;
		launch = Vec3.STREAM_CODEC.decode(buffer);
		direction = Vec3.STREAM_CODEC.decode(buffer);
		flownTicks = buffer.readVarInt();
		ended = buffer.readBoolean();
	}
}

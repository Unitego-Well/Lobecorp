package org.unitego.lobecorp.world.entity.skill.effect.equipment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.world.virtualentity.VirtualEntityTypes;
import org.unitego.lobecorp.util.item.equipment.EgoEquipmentUtil;
import org.unitego.lobecorp.world.hitbox.HitboxLineOfSightMode;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.geometry.SphereSize;
import org.unitego.lobecorp.world.item.component.equipment.ProjectileShotComponent;
import org.unitego.lobecorp.world.item.equipment.WeaponAttackPlan;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.virtualentity.DynamicVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;

import java.util.*;

/// 伤害段和通道在发射时快照；组件负责发射配置，实例只保存本次飞行状态。
public class WeaponShotEffect extends DynamicVirtualEntity {
	private final LivingEntity owner;
	private final IEgoWeapon weapon;
	private final ProjectileShotComponent projectile;
	private final Vec3 direction;
	private final float[] damage;
	private final List<LcDamageType> channels;
	private final boolean[] finished;
	private final List<Set<UUID>> struck = new ArrayList<>();
	private double remaining;
	private final ItemStack sourceStack;

	public WeaponShotEffect(VirtualEntityType<?> type, Level level) {
		super(type, level);
		owner = null;
		weapon = null;
		projectile = null;
		direction = Vec3.ZERO;
		damage = new float[0];
		channels = List.of();
		finished = new boolean[0];
		sourceStack = ItemStack.EMPTY;
	}

	public WeaponShotEffect(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, InteractionHand hand,
	                        WeaponAttackPlan plan, ProjectileShotComponent projectile) {
		super(VirtualEntityTypes.WEAPON_SHOT.get(), level);
		setPosition(owner.getEyePosition());
		setLifetime(projectile.lifetime());
		setSource(owner, false);
		this.owner = owner;
		this.weapon = weapon;
		this.projectile = projectile;
		this.direction = owner.getLookAngle();
		setVelocity(direction.scale(projectile.speed()));
		this.remaining = weapon.attackDefinition().range();
		this.damage = plan.amounts();
		this.channels = List.copyOf(plan.channels());
		this.finished = new boolean[damage.length];
		this.sourceStack = owner.getItemInHand(hand).copy();
		for (int index = 0; index < damage.length; index++) {
			struck.add(new HashSet<>());
		}
	}

	@Override
	public void tick() {
		if (!(level() instanceof ServerLevel server)) {
			super.tick();
			return;
		}
		if (remaining <= 0 || hasUnavailableBoundSource()) {
			remove();
			return;
		}
		Vec3 from = position();
		double step = Math.min(projectile.speed(), remaining);
		Vec3 to = from.add(direction.scale(step));
		if (!projectile.throughBlocks()) {
			if (!server.hasChunkAt(BlockPos.containing(to))) {
				remove();
				return;
			}
			to = server.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
		}
		boolean any = false;
		for (int index = 0; index < damage.length; index++) {
			if (finished[index]) {
				continue;
			}
			int hits = segment(server, owner, weapon, from, to, damage[index], projectile.pierce(),
					projectile.falloff(), channels, struck.get(index), sourceStack);
			if (hits > 0) {
				damage[index] *= (float) Math.pow(projectile.falloff(), hits);
				finished[index] = !projectile.pierce();
			}
			any |= !finished[index];
		}
		server.sendParticles(ParticleTypes.END_ROD, to.x, to.y, to.z, 1, 0, 0, 0, 0);
		boolean blocked = from.distanceTo(to) < step - 0.0001;
		remaining -= step;
		setPosition(to);
		if (!any || blocked || remaining <= 0) {
			remove();
		}
	}

	public static int segment(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, Vec3 from, Vec3 to,
	                          float damage, boolean pierce, float falloff, List<LcDamageType> channels,
	                          @Nullable Set<UUID> seen) {
		return segment(level, owner, weapon, from, to, damage, pierce, falloff, channels, seen, weapon.heldStack(owner));
	}

	public static int segment(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, Vec3 from, Vec3 to,
	                          float damage, boolean pierce, float falloff, List<LcDamageType> channels,
	                          @Nullable Set<UUID> seen, ItemStack sourceStack) {
		var targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(.15), target ->
				EgoEquipmentUtil.accepts(owner, target, weapon) && (seen == null || !seen.contains(target.getUUID()))
						&& target.getBoundingBox().inflate(.1).clip(from, to).isPresent());
		targets.sort(Comparator.comparingDouble(target -> target.getBoundingBox().inflate(.1).clip(from, to)
				.map(point -> point.distanceToSqr(from)).orElse(Double.MAX_VALUE)));
		int count = 0;
		for (var target : targets) {
			Vec3 contact = target.getBoundingBox().inflate(.1).clip(from, to).orElse(target.getBoundingBox().getCenter());
			float amount = damage * (float) Math.pow(falloff, count);
			var template = new HitboxTemplate(new SphereSize(.2), entity -> entity == target,
					context -> EgoEquipmentUtil.damage(owner, target, weapon, amount, true, channels, sourceStack));
			var hitbox = HitboxManager.create(template, level, contact, 1);
			hitbox.setSource(owner);
			hitbox.setLineOfSightMode(HitboxLineOfSightMode.UNRESTRICTED);
			hitbox.activate();
			if (seen != null) {
				seen.add(target.getUUID());
			}
			count++;
			if (!pierce) {
				break;
			}
		}
		return count;
	}
}

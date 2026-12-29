package org.unitego.lobecorp.world.virtualentity;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.virtualentity.SkillVirtualEntities;
import org.unitego.lobecorp.particle.damage.DamageParticles;
import org.unitego.lobecorp.registry.world.damage.LcDamageTypes;
import org.unitego.lobecorp.registry.world.tag.EgoEquipmentTags;
import org.unitego.lobecorp.registry.world.virtualentity.VirtualEntityTypes;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;
import org.unitego.lobecorp.world.entity.projectile.MagicStarProjectile;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/// 女皇星弹与爱恨武器共用的虚拟实体星芒弹幕，服务端推进碰撞/追踪/分裂/治疗，客户端由 3D 着色器网格渲染。
public class MagicStarVirtualEntity extends DynamicVirtualEntity {
	private static final double QUEEN_SPEED = 1.0;
	private static final int QUEEN_DEFAULT_LIFETIME = 12;
	private static final double HOMING_RANGE = 12.0;
	private static final double HOMING_TURN_RADIANS = Math.toRadians(12.0);
	private static final double BASE_DAMAGE_RATIO = 0.5;
	private static final double BASE_BURST_RADIUS = 1.0;
	private static final float SPLIT_ANGLE = (float) Math.toRadians(15.0);
	private static final int SPLIT_COUNT = 2;
	private static final double WEAPON_SPEED = 0.6;
	private static final int WEAPON_LIFETIME = 5 * 20;
	private static final double WEAPON_RADIUS = 0.25;

	private Mode mode = Mode.QUEEN_NORMAL;
	private MagicStarProjectile.StarSize starSize = MagicStarProjectile.StarSize.TINY;
	private float visualScale = 0.5F;
	private @Nullable Double damageMultiplier;
	private @Nullable Double burstRadius;
	private int splitsRemaining;
	private @Nullable UUID excludedTarget;
	private float weaponDamage;
	private LcDamageType weaponChannel = LcDamageType.PHYSICS;
	private ItemStack weaponStack = ItemStack.EMPTY;
	private final Set<UUID> healedAllies = new HashSet<>();

	public MagicStarVirtualEntity(VirtualEntityType<?> type, Level level) {
		super(type, level);
	}

	private MagicStarVirtualEntity(ServerLevel level, LivingEntity owner, Vec3 origin, Vec3 velocity,
	                               int lifetimeTicks, float visualScale, Mode mode) {
		super(VirtualEntityTypes.MAGIC_STAR.get(), level);
		setPosition(origin);
		setVelocity(velocity);
		setLifetime(lifetimeTicks);
		setSource(owner);
		this.visualScale = visualScale;
		this.mode = mode;
	}

	public boolean isWeaponStar() {
		return mode == Mode.LOVE_AND_HATE;
	}

	@Override
	public boolean hasAdditionalState() {
		return isWeaponStar();
	}

	@Override
	public void writeAdditionalState(RegistryFriendlyByteBuf buffer) {
		buffer.writeEnum(mode);
		buffer.writeFloat(visualScale);
	}

	@Override
	public void readAdditionalState(RegistryFriendlyByteBuf buffer) {
		mode = buffer.readEnum(Mode.class);
		visualScale = buffer.readFloat();
	}

	public float visualScale() {
		return visualScale;
	}

	public static MagicStarVirtualEntity fireQueenStar(ServerLevel level, TheQueenOfHatred queen, Mode mode,
	                                                   MagicStarProjectile.StarSize size, Vec3 origin, Vec3 direction) {
		Vec3 vel = mode == Mode.QUEEN_STATIONARY ? Vec3.ZERO : direction.normalize().scale(QUEEN_SPEED);
		var star = new MagicStarVirtualEntity(level, queen, origin, vel, QUEEN_DEFAULT_LIFETIME, size.width(), mode);
		star.starSize = size;
		SkillVirtualEntities.add(star);
		return star;
	}

	public static MagicStarVirtualEntity fireQueenStationary(ServerLevel level, TheQueenOfHatred queen,
	                                                         MagicStarProjectile.StarSize size, Vec3 origin, int lifetimeTicks) {
		var star = new MagicStarVirtualEntity(level, queen, origin, Vec3.ZERO, lifetimeTicks, size.width(), Mode.QUEEN_STATIONARY);
		star.starSize = size;
		SkillVirtualEntities.add(star);
		return star;
	}

	public static MagicStarVirtualEntity fireLoveAndHate(ServerLevel level, Player player,
	                                                     Vec3 origin, Vec3 direction, float damage, LcDamageType channel,
	                                                     ItemStack weapon) {
		var star = new MagicStarVirtualEntity(level, player, origin, direction.normalize().scale(WEAPON_SPEED),
				WEAPON_LIFETIME, 0.5F, Mode.LOVE_AND_HATE);
		star.weaponDamage = damage;
		star.weaponChannel = channel;
		star.weaponStack = weapon.copy();
		SkillVirtualEntities.add(star);
		return star;
	}

	public void setRefraction(int remaining, @Nullable UUID excluded) {
		splitsRemaining = remaining;
		excludedTarget = excluded;
	}

	public void setFlightParameters(int lifetimeTicks, double damageMultiplier, double burstRadius) {
		setLifetime(lifetimeTicks);
		this.damageMultiplier = damageMultiplier;
		this.burstRadius = burstRadius;
	}

	@Override
	public boolean needsTick() {
		return true;
	}

	@Override
	public void tick() {
		if (!(level() instanceof ServerLevel level)) {
			super.tick();
			return;
		}
		if (!(source() instanceof LivingEntity owner) || !owner.isAlive() || owner.level() != level) {
			remove();
			return;
		}
		if (mode == Mode.LOVE_AND_HATE) {
			tickWeaponStar(level, owner);
		} else if (owner instanceof TheQueenOfHatred queen) {
			tickQueenStar(level, queen);
		} else {
			remove();
		}
	}

	private void tickWeaponStar(ServerLevel level, LivingEntity owner) {
		Vec3 start = position();
		Vec3 movement = velocity();
		Vec3 destination = start.add(movement);
		var blockHit = level.clip(new ClipContext(start, destination,
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
		boolean blocked = blockHit.getType() != HitResult.Type.MISS;
		Vec3 end = blocked ? blockHit.getLocation() : destination;
		AABB sweep = new AABB(start, end).inflate(WEAPON_RADIUS);
		var targets = level.getEntitiesOfClass(LivingEntity.class, sweep, entity -> entity != owner
				&& entity.isAlive() && !entity.isSpectator() && !healedAllies.contains(entity.getUUID()));
		targets.sort(Comparator.comparingDouble(e -> e.getBoundingBox().distanceToSqr(start)));
		for (var target : targets) {
			var expanded = target.getBoundingBox().inflate(WEAPON_RADIUS);
			Vec3 hitPoint = expanded.contains(start) ? start : expanded.clip(start, end).orElse(null);
			if (hitPoint == null) {
				continue;
			}
			boolean allied = CombatUtil.isAllied(owner, target);
			if (!allied && !CombatUtil.canTarget(owner, target, false)) {
				continue;
			}
			if (allied) {
				healedAllies.add(target.getUUID());
				recover(target);
				continue;
			}
			var damageSource = LcDamageTypes.source(level, LcDamageTypes.WEAPON_STAR.key(weaponChannel), owner, owner);
			damageSource.lobecorp$setWeaponAttribution(weaponStack);
			damageSource.lobecorp$add(EgoEquipmentTags.MANAGED_ATTACK);
			DamageParticles.hurtAt(level, target, damageSource.lobecorp$forHitbox(hitPoint, false),
					weaponDamage, hitPoint, false);
			remove();
			return;
		}
		if (blocked) {
			remove();
			return;
		}
		setPosition(end);
	}

	private void tickQueenStar(ServerLevel level, TheQueenOfHatred queen) {
		Vec3 start = position();
		double hitRadius = Math.max(0.25, starSize.width() * 0.55);
		if (mode == Mode.QUEEN_STATIONARY) {
			AABB box = AABB.ofSize(start, hitRadius * 2.0, hitRadius * 2.0, hitRadius * 2.0);
			LivingEntity contact = level.getEntitiesOfClass(LivingEntity.class, box,
					candidate -> canHitQueenTarget(queen, candidate))
					.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(start))).orElse(null);
			if (contact != null) {
				impactQueen(level, queen, contact, contact.getBoundingBox().getCenter());
			}
			return;
		}

		Vec3 direction = velocity().lengthSqr() > 1.0E-6 ? velocity().normalize() : new Vec3(0, 0, 1);
		if (mode == Mode.QUEEN_HOMING) {
			LivingEntity target = nearestQueenTarget(level, queen, start);
			if (target != null) {
				Vec3 desired = target.getBoundingBox().getCenter().subtract(start).normalize();
				direction = turnTowards(direction, desired);
			}
		}
		Vec3 movement = direction.scale(QUEEN_SPEED);
		setVelocity(movement);
		Vec3 destination = start.add(movement);
		var blockHit = level.clip(new ClipContext(start, destination,
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
		boolean blocked = blockHit.getType() != HitResult.Type.MISS;
		Vec3 end = blocked ? blockHit.getLocation() : destination;
		AABB sweep = new AABB(start, end).inflate(hitRadius);
		var candidates = level.getEntitiesOfClass(LivingEntity.class, sweep,
				candidate -> canHitQueenTarget(queen, candidate));
		candidates.sort(Comparator.comparingDouble(e -> e.getBoundingBox().distanceToSqr(start)));
		for (var target : candidates) {
			var expanded = target.getBoundingBox().inflate(hitRadius);
			Vec3 hitPoint = expanded.contains(start) ? start : expanded.clip(start, end).orElse(null);
			if (hitPoint != null) {
				impactQueen(level, queen, target, hitPoint);
				return;
			}
		}
		if (blocked) {
			if (mode == Mode.QUEEN_BURST) {
				impactQueen(level, queen, null, end);
			} else {
				remove();
			}
			return;
		}
		setPosition(end);
	}

	private void impactQueen(ServerLevel level, TheQueenOfHatred queen, @Nullable LivingEntity directTarget, Vec3 hitPos) {
		float damage = (float) (queen.getAttributeValue(Attributes.ATTACK_DAMAGE)
				* (damageMultiplier == null ? BASE_DAMAGE_RATIO * starSize.scale() : damageMultiplier));
		var damageSource = new DamageSource(level.registryAccess()
				.lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(LcDamageTypes.MAGIC_STAR), queen, queen);
		if (mode == Mode.QUEEN_BURST) {
			double radius = burstRadius == null ? BASE_BURST_RADIUS * starSize.scale() : burstRadius;
			AABB bounds = AABB.ofSize(hitPos, radius * 2.0, radius * 2.0, radius * 2.0);
			for (var target : level.getEntitiesOfClass(LivingEntity.class, bounds,
					candidate -> candidate.isAlive() && queen.isHatedTarget(candidate))) {
				if (target.getBoundingBox().distanceToSqr(hitPos) <= radius * radius) {
					target.hurtServer(level, damageSource, damage);
				}
			}
		} else if (directTarget != null) {
			DamageParticles.hurtAt(level, directTarget, damageSource, damage, hitPos, false);
			if (splitsRemaining > 0) {
				split(level, queen, directTarget, hitPos);
			}
		}
		remove();
	}

	private void split(ServerLevel level, TheQueenOfHatred queen, LivingEntity hitTarget, Vec3 hitPos) {
		Vec3 baseDir = velocity().lengthSqr() > 1.0E-6 ? velocity().normalize() : new Vec3(0, 0, 1);
		for (int index = 0; index < SPLIT_COUNT; index++) {
			LivingEntity nearest = nearestQueenTarget(level, queen, hitPos);
			Vec3 direction = nearest == null ? baseDir : nearest.getBoundingBox().getCenter().subtract(hitPos).normalize();
			direction = direction.yRot(index == 0 ? -SPLIT_ANGLE : SPLIT_ANGLE);
			var child = fireQueenStar(level, queen, Mode.QUEEN_HOMING, starSize,
					hitPos.add(direction.scale(starSize.width())), direction);
			child.setRefraction(splitsRemaining - 1, hitTarget.getUUID());
		}
	}

	private boolean canHitQueenTarget(TheQueenOfHatred queen, LivingEntity candidate) {
		return candidate.isAlive() && queen.isHatedTarget(candidate)
				&& !candidate.getUUID().equals(excludedTarget);
	}

	@Nullable
	private LivingEntity nearestQueenTarget(ServerLevel level, TheQueenOfHatred queen, Vec3 origin) {
		return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(origin, HOMING_RANGE * 2.0, HOMING_RANGE * 2.0, HOMING_RANGE * 2.0),
						candidate -> canHitQueenTarget(queen, candidate)
								&& candidate.distanceToSqr(origin) <= HOMING_RANGE * HOMING_RANGE)
				.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(origin))).orElse(null);
	}

	private void recover(LivingEntity target) {
		switch (weaponChannel) {
			case PHYSICS -> target.heal(weaponDamage * 0.25F);
			case EROSION -> target.heal(weaponDamage * 0.5F);
			case SPIRIT -> target.lobecorp$healRationality(weaponDamage * 0.5F);
			case THE_SOUL -> target.lobecorp$healTheSoul(weaponDamage * 0.5F);
		}
	}

	private static Vec3 turnTowards(Vec3 current, Vec3 desired) {
		double dot = Mth.clamp(current.dot(desired), -1.0, 1.0);
		double angle = Math.acos(dot);
		if (angle <= HOMING_TURN_RADIANS) {
			return desired;
		}
		if (dot <= -0.999) {
			return current.yRot((float) HOMING_TURN_RADIANS);
		}
		double ratio = HOMING_TURN_RADIANS / angle;
		double sine = Math.sin(angle);
		return current.scale(Math.sin((1.0 - ratio) * angle) / sine)
				.add(desired.scale(Math.sin(ratio * angle) / sine)).normalize();
	}

	public enum Mode {
		QUEEN_NORMAL,
		QUEEN_HOMING,
		QUEEN_BURST,
		QUEEN_STATIONARY,
		LOVE_AND_HATE
	}
}

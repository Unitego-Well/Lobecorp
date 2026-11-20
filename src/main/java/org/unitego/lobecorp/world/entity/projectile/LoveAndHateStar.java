package org.unitego.lobecorp.world.entity.projectile;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.particle.damage.DamageParticles;
import org.unitego.lobecorp.registry.world.entity.LcEntityTypes;
import org.unitego.lobecorp.registry.world.tag.EgoEquipmentTags;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class LoveAndHateStar extends Projectile implements ItemSupplier {
	public static final float SIZE = 0.5F;
	private static final int LIFETIME = 5 * 20;
	/// 固定飞行速度，单位为格每刻。
	private static final double SPEED = 0.6;
	private static final ItemStack APPEARANCE = new ItemStack(Items.NETHER_STAR);
	private static final LcDamageType[] CHANNELS = LcDamageType.values();
	private final Set<UUID> healed = new HashSet<>();
	private int remainingTicks = LIFETIME;
	private float damage;
	private LcDamageType channel = LcDamageType.PHYSICS;

	public LoveAndHateStar(EntityType<? extends LoveAndHateStar> type, Level level) {
		super(type, level);
	}

	public static void fire(ServerLevel level, Player player, Vec3 origin, Vec3 direction, float damage) {
		var star = new LoveAndHateStar(LcEntityTypes.LOVE_AND_HATE_STAR.get(), level);
		star.setOwner(player);
		star.setPos(origin.subtract(0, SIZE * 0.5, 0));
		star.setDeltaMovement(direction.scale(SPEED));
		star.damage = damage;
		star.channel = CHANNELS[player.getRandom().nextInt(CHANNELS.length)];
		level.addFreshEntity(star);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	@Override
	public ItemStack getItem() {
		return APPEARANCE;
	}

	@Override
	public void tick() {
		super.tick();
		var movement = getDeltaMovement();
		if (level() instanceof ServerLevel level) {
			if (remainingTicks-- <= 0 || !(getOwner() instanceof LivingEntity owner)) {
				discard();
				return;
			}

			collide(level, owner, movement);
		}

		if (!isRemoved()) {
			setPos(position().add(movement));
		}
	}

	private void collide(ServerLevel level, LivingEntity owner, Vec3 movement) {
		var start = getBoundingBox().getCenter();
		var destination = start.add(movement);
		var block = level.clip(new ClipContext(start, destination, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		boolean blocked = block.getType() != HitResult.Type.MISS && !EventHooks.onProjectileImpact(this, block);
		var end = blocked ? block.getLocation() : destination;
		var bounds = getBoundingBox().expandTowards(end.subtract(start));
		var hits = new ArrayList<EntityHitResult>();
		for (var target : level.getEntitiesOfClass(LivingEntity.class, bounds, entity -> entity != owner
				&& entity.isAlive() && !entity.isSpectator() && !healed.contains(entity.getUUID()))) {
			var expanded = target.getBoundingBox().inflate(SIZE * 0.5);
			if (expanded.contains(start)) {
				hits.add(new EntityHitResult(target, start));
			} else {
				expanded.clip(start, end).ifPresent(point -> hits.add(new EntityHitResult(target, point)));
			}
		}
		hits.sort(Comparator.comparingDouble(hit -> start.distanceToSqr(hit.getLocation())));
		for (var hit : hits) {
			if (!(hit.getEntity() instanceof LivingEntity target)) {
				continue;
			}

			boolean allied = CombatUtil.isAllied(owner, target);
			if ((!allied && !CombatUtil.canTarget(owner, target, false)) || EventHooks.onProjectileImpact(this, hit)) {
				continue;
			}

			if (allied) {
				healed.add(target.getUUID());
				recover(target);
				continue;
			}

			var source = damageSources().thrown(this, owner);
			source.lobecorp$setLcDamageType(channel);
			source.lobecorp$add(EgoEquipmentTags.MANAGED_ATTACK);
			source.addBypassesCooldow();
			DamageParticles.hurtAt(level, target, source.lobecorp$forHitbox(hit.getLocation(), false),
					damage, hit.getLocation(), false);
			discard();
			return;
		}

		if (blocked) {
			discard();
		}
	}

	private void recover(LivingEntity target) {
		switch (channel) {
			case PHYSICS -> target.heal(damage * 0.25F);
			case EROSION -> target.heal(damage * 0.5F);
			case SPIRIT -> target.lobecorp$healRationality(damage * 0.5F);
			case THE_SOUL -> target.lobecorp$healTheSoul(damage * 0.5F);
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("remaining", remainingTicks);
		output.putFloat("damage", damage);
		output.putInt("channel", channel.ordinal());
		output.store("healed", UUIDUtil.CODEC.listOf(), List.copyOf(healed));
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		remainingTicks = input.getIntOr("remaining", LIFETIME);
		damage = input.getFloatOr("damage", 0);
		channel = CHANNELS[Math.clamp(input.getIntOr("channel", 0), 0, CHANNELS.length - 1)];
		healed.clear();
		input.read("healed", UUIDUtil.CODEC.listOf()).ifPresent(healed::addAll);
	}
}

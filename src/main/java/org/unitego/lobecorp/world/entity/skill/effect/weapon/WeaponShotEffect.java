package org.unitego.lobecorp.world.entity.skill.effect.weapon;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload;
import org.unitego.lobecorp.registry.world.virtualentity.VirtualEntityTypes;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.hitbox.HitboxLineOfSightMode;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.item.component.weapon.ProjectileShotComponent;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.equipment.weapon.WeaponAttackPlan;
import org.unitego.lobecorp.world.virtualentity.DynamicVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;
import org.unitego.seedoflight.api.hitbox.SphereSize;

/// 伤害段和通道在发射时快照；组件负责发射配置，实例只保存本次飞行状态。
public class WeaponShotEffect extends DynamicVirtualEntity {
	private IEgoWeapon weapon;
	private boolean throughBlocks;
	private boolean pierce;
	private float falloff;
	private float[] damage;
	private final List<LcDamageType> channels;
	private boolean[] finished;
	private final List<Set<UUID>> struck = new ArrayList<>();
	private double remaining;
	private final ItemStack sourceStack;
	private @Nullable Vec3 finalSegmentStart;

	public WeaponShotEffect(VirtualEntityType<?> type, Level level) {
		super(type, level);
		weapon = null;
		damage = new float[0];
		channels = List.of();
		finished = new boolean[0];
		sourceStack = ItemStack.EMPTY;
	}

	public WeaponShotEffect(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, InteractionHand hand,
	                        WeaponAttackPlan plan, ProjectileShotComponent projectile) {
		this(level, owner, weapon, owner.getItemInHand(hand), plan, projectile);
	}

	public WeaponShotEffect(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, ItemStack sourceStack,
	                        WeaponAttackPlan plan, ProjectileShotComponent projectile) {
		super(VirtualEntityTypes.WEAPON_SHOT.get(), level);
		setPosition(owner.getEyePosition());
		setLifetime(projectile.lifetime());
		setSource(owner);
		this.weapon = weapon;
		throughBlocks = projectile.throughBlocks();
		pierce = projectile.pierce();
		falloff = projectile.falloff();
		setVelocity(owner.getLookAngle().scale(projectile.speed()));
		this.remaining = weapon.attackDefinition().range();
		this.damage = plan.amounts();
		this.channels = List.copyOf(plan.channels());
		this.finished = new boolean[damage.length];
		this.sourceStack = sourceStack.copy();
		for (int index = 0; index < damage.length; index++) {
			struck.add(new HashSet<>());
		}
	}

	@Override
	protected void onAdded() {
		if (level() instanceof ServerLevel level) {
			finalSegmentStart = position();
			CombatPresentationPayload.sendShotBoundary(level, id(), position(), position(), false);
		}
	}

	@Override
	protected void onRemoved() {
		var start = finalSegmentStart;
		if (start != null && level() instanceof ServerLevel level) {
			CombatPresentationPayload.sendShotBoundary(level, id(), start, position(), true);
		}
	}

	@Override
	public void tick() {
		var level = level();
		var owner = source() instanceof LivingEntity living ? living : null;
		if (remaining <= 0) {
			stopMotion();
			return;
		}
		Vec3 from = position();
		if (level instanceof ServerLevel) {
			finalSegmentStart = from;
		}
		double step = Math.min(velocity().length(), remaining);
		Vec3 to = from.add(velocity().normalize().scale(step));
		if (!throughBlocks) {
			if (!loaded(to)) {
				stopMotion();
				return;
			}
			var context = owner == null ? CollisionContext.empty() : CollisionContext.of(owner);
			to = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, context)).getLocation();
		}
		boolean any = false;
		Vec3 lastContact = to;
		for (int index = 0; index < damage.length; index++) {
			if (finished[index]) {
				continue;
			}
			if (owner != null && weapon != null) {
				var hits = contacts(level, owner, weapon, from, to, struck.get(index));
				int count = resolveHits(level, owner, weapon, hits, damage[index], pierce, falloff, channels, struck.get(index), sourceStack);
				if (count > 0) {
					damage[index] *= (float) Math.pow(falloff, count);
					finished[index] = !pierce;
					lastContact = hits.get(count - 1).getLocation();
				}
			}
			any |= !finished[index];
		}
		boolean blocked = from.distanceTo(to) < step - 0.0001;
		remaining -= step;
		advancePosition(any ? to : lastContact);
		if (!any || blocked || remaining <= 0) {
			stopMotion();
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
		return resolveHits(level, owner, weapon, contacts(level, owner, weapon, from, to, seen), damage, pierce,
				falloff, channels, seen, sourceStack);
	}

	private static List<EntityHitResult> contacts(Level level, LivingEntity owner, IEgoWeapon weapon,
	                                              Vec3 from, Vec3 to, @Nullable Set<UUID> seen) {
		var targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(.15), target ->
				EgoWeaponUtil.accepts(owner, target, weapon) && (seen == null || !seen.contains(target.getUUID())));
		var hits = new ArrayList<EntityHitResult>();
		for (var target : targets) {
			var contact = target.getBoundingBox().inflate(.1).clip(from, to).orElse(null);
			if (contact != null) {
				hits.add(new EntityHitResult(target, contact));
			}
		}

		hits.sort(Comparator.comparingDouble(hit -> hit.getLocation().distanceToSqr(from)));
		return hits;
	}

	private static int resolveHits(Level level, LivingEntity owner, IEgoWeapon weapon, List<EntityHitResult> hits,
	                               float damage, boolean pierce, float falloff, List<LcDamageType> channels,
	                               @Nullable Set<UUID> seen, ItemStack sourceStack) {
		int count = 0;
		for (var hit : hits) {
			var target = (LivingEntity) hit.getEntity();
			if (level instanceof ServerLevel server) {
				float amount = damage * (float) Math.pow(falloff, count);
				var template = new HitboxTemplate(new SphereSize(.2), entity -> entity == target,
						context -> EgoWeaponUtil.damageOnContact(owner, target, weapon, amount, true, channels, sourceStack, context));
				var hitbox = HitboxManager.create(template, server, hit.getLocation(), 1);
				hitbox.setSource(owner);
				hitbox.setLineOfSightMode(HitboxLineOfSightMode.UNRESTRICTED);
				hitbox.activate();
			}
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

	@Override
	public boolean hasAdditionalState() {
		return true;
	}

	@Override
	public void writeAdditionalState(RegistryFriendlyByteBuf buffer) {
		buffer.writeVarInt(Item.getId(sourceStack.getItem()));
		buffer.writeDouble(remaining);
		buffer.writeBoolean(throughBlocks);
		buffer.writeBoolean(pierce);
		buffer.writeVarInt(finished.length);
		for (int index = 0; index < finished.length; index++) {
			buffer.writeBoolean(finished[index]);
			buffer.writeCollection(struck.get(index), (output, target) -> output.writeUUID(target));
		}
	}

	@Override
	public void readAdditionalState(RegistryFriendlyByteBuf buffer) {
		weapon = IEgoWeapon.provider(Item.byId(buffer.readVarInt())) instanceof IEgoWeapon item ? item : null;
		remaining = buffer.readDouble();
		throughBlocks = buffer.readBoolean();
		pierce = buffer.readBoolean();
		int count = buffer.readVarInt();
		if (count < 0 || count > buffer.readableBytes()) {
			throw new IllegalArgumentException("Invalid shot segment count");
		}
		if (finished.length != count) {
			finished = new boolean[count];
			damage = new float[count];
			struck.clear();
			for (int index = 0; index < count; index++) {
				struck.add(new HashSet<>());
			}
		}
		for (int index = 0; index < count; index++) {
			finished[index] = buffer.readBoolean();
			var seen = struck.get(index);
			seen.clear();
			int contacts = buffer.readVarInt();
			if (contacts < 0 || contacts > buffer.readableBytes() / 16) {
				throw new IllegalArgumentException("Invalid shot contact count");
			}
			for (int contact = 0; contact < contacts; contact++) {
				seen.add(buffer.readUUID());
			}
		}
	}
}

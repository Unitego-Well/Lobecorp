package org.unitego.lobecorp.world.entity.ordeal.indigo.skill;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload.Kind;
import org.unitego.lobecorp.registry.world.entity.ai.LcMemoryModuleTypes;
import org.unitego.lobecorp.registry.world.entity.state.SweeperStates;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.entity.EntityCorpse;
import org.unitego.lobecorp.world.entity.ordeal.indigo.Sweeper;
import org.unitego.lobecorp.world.entity.ordeal.indigo.SweeperAnim;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.SkillFact;

// import org.unitego.lobecorp.registry.sound.SweeperSoundEvents;

/// 清道夫清扫技能：靠近尸体或物品后持续进行清理，并将清理量转化为自身生命。
public class SweepSkill extends EntitySkill<Sweeper> {
	/// 每次清扫物品恢复的生命值
	private static final float ITEM_HEALTH = 2.0F;
	/// 每 tick 清扫尸体造成的伤害
	private static final float CORPSE_PROCESS_HEALTH = 5.0F;
	/// 清扫物品时允许的最大距离平方
	private static final double ITEM_DISPOSE_DISTANCE_SQUARED = 4.0;

	public SweepSkill(Properties properties) {
		super(properties);
	}

	protected static void spawnBlood(ServerLevel level, Sweeper entity, LivingEntity corpse) {
		sendSweep(level, corpse, Kind.SWEEPER_SWEEP_BLOOD, 0);
	}

	public static boolean isWithinRange(Sweeper entity, Entity target) {
		return target instanceof LivingEntity livingEntity
				? entity.isWithinMeleeAttackRange(livingEntity)
				: entity.distanceToSqr(target) <= ITEM_DISPOSE_DISTANCE_SQUARED;
	}

	@Override
	public boolean canUse(Sweeper entity, EntitySkillRuntime<Sweeper> runtime) {
		if (entity.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).isPresent()) {
			return false;
		}

		Entity target = getCleanupTarget(entity);
		if (target == null) {
			return false;
		}

		runtime.setTarget(target);
		return true;
	}

	@Override
	public void onWindupStart(Sweeper entity, EntitySkillRuntime<Sweeper> runtime) {
		entity.addEntityState(SweeperStates.SWEEP);
		entity.playActionAnimation(SweeperAnim.CLEAR1);
		// if (entity.level() instanceof ServerLevel) {
		// entity.playSound(SweeperSoundEvents.SWEEPER_CLEAR_START.get(), 0.7F, 1);
		// }
	}

	@Override
	public void onActivate(Sweeper entity, EntitySkillRuntime<Sweeper> runtime) {
		entity.playActionAnimation(SweeperAnim.CLEAR2);
		// if (entity.level() instanceof ServerLevel) {
		// entity.playSound(SweeperSoundEvents.SWEEPER_CLEAR_LOOP.get(), 0.7F, 1);
		// }
	}

	@Override
	public void onTick(Sweeper entity, EntitySkillRuntime<Sweeper> runtime) {
		// if (entity.level() instanceof ServerLevel && SweeperSkills.cleanupSoundTick(runtime.activeTicks())) {
		// entity.playSound(SweeperSoundEvents.SWEEPER_CLEAR_LOOP.get(), 0.7F, 1);
		// }
		Entity target = runtime.target();
		if (!(entity.level() instanceof ServerLevel level)) {
			return;
		}

		if (target instanceof EntityCorpse<?> corpse) {
			sweepCorpse(level, entity, corpse);
			return;
		}

		if (target instanceof ItemEntity itemEntity) {
			sweepItem(level, entity, itemEntity);
			return;
		}

		EntitySkillUtil.endSkill(entity, this);
	}

	private void sweepCorpse(ServerLevel level, Sweeper entity, EntityCorpse<?> corpse) {
		if (!corpse.isAlive() || corpse.getOwnerEntity() instanceof Sweeper
				|| !entity.isWithinMeleeAttackRange(corpse)) {
			EntitySkillUtil.endSkill(entity, this);
			return;
		}

		spawnBlood(level, entity, corpse);
		float consumedHealth = Math.min(corpse.getHealth(), CORPSE_PROCESS_HEALTH);
		corpse.setHealth(corpse.getHealth() - consumedHealth);
		entity.heal(consumedHealth);

		if (!corpse.isAlive()) {
			corpse.discard();
			EntitySkillUtil.endSkill(entity, this);
		}
	}

	private void sweepItem(ServerLevel level, Sweeper entity, ItemEntity itemEntity) {
		if (!itemEntity.isAlive() || itemEntity.getItem().isEmpty()
				|| entity.distanceToSqr(itemEntity) > ITEM_DISPOSE_DISTANCE_SQUARED) {
			EntitySkillUtil.endSkill(entity, this);
			return;
		}

		sendSweep(level, itemEntity, Kind.SWEEPER_SWEEP_ITEM, Item.getId(itemEntity.getItem().getItem()));
		itemEntity.getItem().shrink(1);
		entity.heal(ITEM_HEALTH);
		if (itemEntity.getItem().isEmpty()) {
			itemEntity.discard();
			EntitySkillUtil.endSkill(entity, this);
		}
	}

	private static void sendSweep(ServerLevel level, Entity target, Kind kind, int itemId) {
		var bounds = target.getBoundingBox();
		CombatPresentationPayload.send(level, kind, new Vec3(bounds.minX, bounds.minY, bounds.minZ),
				new Vec3(bounds.getXsize(), bounds.getYsize(), bounds.getZsize()), itemId);
	}

	@Override
	public void onEnd(Sweeper entity, EntitySkillRuntime<Sweeper> runtime) {
		// if (entity.level() instanceof ServerLevel) {
		// entity.playSound(SweeperSoundEvents.SWEEPER_CLEAR_END.get(), 0.7F, 1);
		// }
		entity.playActionAnimation(SweeperAnim.CLEAR3);
	}

	@Override
	public void onRecoveryEnd(Sweeper entity, EntitySkillRuntime<Sweeper> runtime) {
		entity.removeEntityState(SweeperStates.SWEEP);
	}

	@Override
	public void onCancel(Sweeper entity, EntitySkillRuntime<Sweeper> runtime) {
		entity.removeEntityState(SweeperStates.SWEEP);
		runtime.emit(new SkillFact("cancelled", null, entity.position()));

		if (runtime.state() != EntitySkillRuntime.SkillState.RECOVERY) {
			entity.playActionAnimation(SweeperAnim.CLEAR3);
		}
	}

	private Entity getCleanupTarget(Sweeper entity) {
		return entity.getBrain().getMemory(LcMemoryModuleTypes.NEAREST_CLEANUP_TARGET.get())
				.filter(target -> target.isAlive() && (target instanceof EntityCorpse<?> corpse
						&& !(corpse.getOwnerEntity() instanceof Sweeper) && entity.isWithinMeleeAttackRange(corpse)
						|| target instanceof ItemEntity itemEntity && !itemEntity.getItem().isEmpty()
						&& entity.distanceToSqr(itemEntity) <= ITEM_DISPOSE_DISTANCE_SQUARED))
				.orElse(null);
	}
}

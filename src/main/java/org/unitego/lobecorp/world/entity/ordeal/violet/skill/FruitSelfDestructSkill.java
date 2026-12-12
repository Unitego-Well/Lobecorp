package org.unitego.lobecorp.world.entity.ordeal.violet.skill;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload;
import org.unitego.lobecorp.network.tc.weapon.CombatPresentationPayload.Kind;
import org.unitego.lobecorp.api.TypedDataKey;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.entity.skill.SkillContactUtil;
import org.unitego.lobecorp.world.entity.ordeal.violet.FruitOfUnderstanding;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.hitbox.HitboxLineOfSightMode;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.HitboxTemplate;
import org.unitego.lobecorp.world.hitbox.geometry.SphereSize;

@SuppressWarnings("resource")
public class FruitSelfDestructSkill extends EntitySkill<FruitOfUnderstanding> {
	public static final double RADIUS = 8;
	private static final int EXPLOSION_ANIMATION_DELAY = 74;
	private static final float INTERRUPT_HEALTH_RATIO = 0.2F;
	private static final TypedDataKey<Float> DAMAGE_TAKEN = TypedDataKey.create();
	private static final TypedDataKey<Boolean> EXPLOSION_PLAYED = TypedDataKey.create();

	public FruitSelfDestructSkill(Properties properties) {
		super(properties);
	}

	public static void recordDamage(FruitOfUnderstanding fruit, float damage) {
		for (var runtime : EntitySkillUtil.getActiveSkills(fruit)) {
			if (!(runtime.skill().logic() instanceof FruitSelfDestructSkill)
					|| runtime.state() != EntitySkillRuntime.SkillState.WINDUP) {
				continue;
			}

			var previous = runtime.getData(DAMAGE_TAKEN);
			float accumulated = (previous == null ? 0 : previous) + damage;
			runtime.setData(DAMAGE_TAKEN, accumulated);
			if (accumulated >= fruit.getMaxHealth() * INTERRUPT_HEALTH_RATIO) {
				EntitySkillUtil.cancelRuntime(fruit, runtime, true);
			}
		}
	}

	@Override
	public boolean canUse(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		return fruit.readyToSelfDestruct();
	}

	@Override
	public void onWindupStart(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		runtime.setData(DAMAGE_TAKEN, 0.0F);
		fruit.playAction("self_destruct_charge");
	}

	@Override
	public void onWindupTick(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		if (runtime.elapsedTicks() >= EXPLOSION_ANIMATION_DELAY && !Boolean.TRUE.equals(runtime.getData(EXPLOSION_PLAYED))) {
			runtime.setData(EXPLOSION_PLAYED, true);
			fruit.playAction("self_destruct_explode");
		}
	}

	@Override
	public void onActivate(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		if (!(fruit.level() instanceof ServerLevel level)) {
			return;
		}

		if (!fruit.isSilent()) {
			CombatPresentationPayload.send(level, Kind.FRUIT_BURST, fruit.position());
		}
		var template = new HitboxTemplate(new SphereSize(RADIUS),
				target -> target instanceof LivingEntity && fruit.isValidTarget(target), SkillContactUtil::apply);
		var hitbox = HitboxManager.create(template, level, fruit.getBoundingBox().getCenter(), 1, runtime);
		hitbox.setLineOfSightMode(HitboxLineOfSightMode.UNRESTRICTED);
		hitbox.activate();
	}

	@Override
	public void onEnd(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		if (!fruit.level().isClientSide()) {
			fruit.discard();
		}
	}

	@Override
	public void onCancel(FruitOfUnderstanding fruit, EntitySkillRuntime<FruitOfUnderstanding> runtime) {
		if (!fruit.level().isClientSide()) {
			fruit.resetSelfDestruct();
		}

		fruit.playAction("self_destruct_interrupted");
	}
}

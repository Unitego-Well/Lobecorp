package org.unitego.lobecorp.world.entity.skill.weapon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponAttackAnimation;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.util.TypedDataKey;
import org.unitego.lobecorp.util.entity.skill.WeaponTimeScaleUtil;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.SkillFact;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.NativeCrossbowAttackDefinition;

public class WeaponAttackSkill extends EntitySkill<Player> {
	private static final TypedDataKey<LcAnimationInstance> PLAYER_ANIMATION = TypedDataKey.create();

	public WeaponAttackSkill(Properties properties) {
		super(properties);
	}

	@Override
	public boolean canUse(Player player, EntitySkillRuntime<Player> runtime) {
		var source = runtime.weaponSource();
		return source != null && source.valid(player) && !SolemnLamentSkill.matches(source.stack())
				&& !(source.weapon().attackDefinition() instanceof NativeCrossbowAttackDefinition);
	}

	@Override
	public double timeScale(Player player, EntitySkillRuntime<Player> runtime) {
		return WeaponTimeScaleUtil.attackSpeed(player, runtime);
	}

	@Override
	public void onWindupStart(Player player, EntitySkillRuntime<Player> runtime) {
		runtime.emit(new SkillFact("started", null, player.position()));
	}

	@Override
	public void onActivate(Player player, EntitySkillRuntime<Player> runtime) {
		if (player.level() instanceof ServerLevel && runtime.weaponSource() != null) {
			var source = runtime.weaponSource();
			var animation = source.weapon().component(IWeaponAttackAnimation.class)
					.map(component -> component.select(player, source.hand())).orElse(null);
			if (animation != null) {
				var playback = LcServerAnimations.play(player, animation);
				if (playback != null && !playback.isStopped()) {
					playback.setSpeed(timeScale(player, runtime));
					runtime.setData(PLAYER_ANIMATION, playback);
				}
			}
		}
		runtime.emit(new SkillFact("activate", null, player.position()));
	}

	@Override
	public void onTick(Player player, EntitySkillRuntime<Player> runtime) {
	}

	@Override
	public void onEnd(Player player, EntitySkillRuntime<Player> runtime) {
		runtime.emit(new SkillFact("ended", null, player.position()));
		var animation = runtime.getData(PLAYER_ANIMATION);
		if (animation != null) {
			animation.retireVisual();
		}
	}

	@Override
	public void onCancel(Player player, EntitySkillRuntime<Player> runtime) {
		stopAnimation(runtime);
		runtime.emit(new SkillFact("cancelled", null, player.position()));
	}

	@Override
	public void onRecoveryEnd(Player player, EntitySkillRuntime<Player> runtime) {
		stopAnimation(runtime);
	}

	private static void stopAnimation(EntitySkillRuntime<Player> runtime) {
		var animation = runtime.removeData(PLAYER_ANIMATION);
		if (animation != null) {
			animation.stop();
		}
	}
}

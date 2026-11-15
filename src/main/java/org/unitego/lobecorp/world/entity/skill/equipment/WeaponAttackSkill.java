package org.unitego.lobecorp.world.entity.skill.equipment;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.animation.runtime.LcServerAnimations;
import org.unitego.lobecorp.util.TypedDataKey;
import org.unitego.lobecorp.util.entity.skill.WeaponTimeScaleUtil;
import org.unitego.lobecorp.world.entity.skill.EntitySkill;
import org.unitego.lobecorp.world.entity.skill.EntitySkillRuntime;
import org.unitego.lobecorp.world.entity.skill.SkillFact;
import org.unitego.lobecorp.world.item.equipment.attack.NativeCrossbowAttackDefinition;

public class WeaponAttackSkill extends EntitySkill<Player> {
	private static final TypedDataKey<LcAnimationInstance> PLAYER_ANIMATION = TypedDataKey.create();

	public WeaponAttackSkill(Properties properties) {
		super(properties);
	}

	@Override
	public boolean canUse(Player player, EntitySkillRuntime<Player> runtime) {
		var source = runtime.weaponSource();
		return source != null && source.valid(player)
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
			var otherHand = source.hand() == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
			var item = BuiltInRegistries.ITEM.getKey(source.weapon().asItem());
			if (item.getNamespace().equals(Lobecorp.NAMESPACE)) {
				String animation = switch (item.getPath()) {
					case "solemn_lament_black_weapon", "solemn_lament_white_weapon" ->
							"solemn_lament/" + (isSolemnLament(player.getItemInHand(otherHand).getItem())
									? "double_fire_1" : "single_fire_1");
					case "in_the_name_of_love_and_hate_weapon" -> "love_and_hate/staff_to_pistol";
					case "magic_bullet_weapon" -> "magic_bullet/fire";
					default -> null;
				};
				if (animation != null) {
					var playback = LcServerAnimations.play(player, Lobecorp.id("equipment/" + animation));
					if (playback != null && !playback.isStopped()) {
						playback.setSpeed(timeScale(player, runtime));
						runtime.setData(PLAYER_ANIMATION, playback);
					}
				}
			}
		}
		runtime.emit(new SkillFact("activate", null, player.position()));
	}

	private static boolean isSolemnLament(net.minecraft.world.item.Item item) {
		var id = BuiltInRegistries.ITEM.getKey(item);
		return id.getNamespace().equals(Lobecorp.NAMESPACE)
				&& (id.getPath().equals("solemn_lament_black_weapon") || id.getPath().equals("solemn_lament_white_weapon"));
	}

	@Override
	public void onTick(Player player, EntitySkillRuntime<Player> runtime) {
	}

	@Override
	public void onEnd(Player player, EntitySkillRuntime<Player> runtime) {
		runtime.emit(new SkillFact("ended", null, player.position()));
		stopAnimation(runtime);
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

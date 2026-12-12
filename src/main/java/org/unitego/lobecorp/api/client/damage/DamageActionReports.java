package org.unitego.lobecorp.api.client.damage;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.unitego.lobecorp.network.ts.damage.DamageActionPayload;
import org.unitego.lobecorp.registry.world.damage.DamageActions;
import org.unitego.lobecorp.util.entity.damage.ContinuousDamageUtil;
import org.unitego.lobecorp.util.entity.skill.MeleeControlUtil;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.effect.StunMobEffect;
import org.unitego.lobecorp.world.entity.damage.continuous.DamageActionType;

/// 其他GUI可显式接入；只发送行为、详情标识与字符数量，不发送文本正文。
public class DamageActionReports {
	public static void report(DeferredHolder<DamageActionType, DamageActionType> reference, String detail, int units) {
		var action = reference.getId();
		var player = Minecraft.getInstance().player;
		if (player == null || !player.isAlive() || units < 1 || detail.length() > 128) {
			return;
		}

		boolean selected = ContinuousDamageUtil.snapshot(player).values().stream().anyMatch(stack ->
				stack.schedule().rules().stream().anyMatch(rule -> rule.matches(action, detail)));
		if (selected) {
			ClientPacketDistributor.sendToServer(new DamageActionPayload(action, detail, units));
		}
	}

	public static void digging() {
		var minecraft = Minecraft.getInstance();
		if (minecraft.player != null && minecraft.screen == null && minecraft.options.keyAttack.isDown()
				&& minecraft.hitResult instanceof BlockHitResult
				&& !EgoWeaponUtil.attackReplacesMining(minecraft.player)
				&& !StunMobEffect.preventsActions(minecraft.player)) {
			report(DamageActions.DIG, "", 1);
		}
	}

	public static void attackMiss(boolean attack) {
		var minecraft = Minecraft.getInstance();
		if (attack && minecraft.player != null && minecraft.hitResult != null
				&& minecraft.hitResult.getType() == HitResult.Type.MISS
				&& !StunMobEffect.preventsActions(minecraft.player)) {
			if (MeleeControlUtil.usesNativeMelee(minecraft.player)) {
				ClientPacketDistributor.sendToServer(new DamageActionPayload(DamageActions.ATTACK.getId(), "", 1));
			} else {
				report(DamageActions.ATTACK, "", 1);
			}
		}
	}

	public static void textInput(int characters) {
		if (characters > 0) {
			report(DamageActions.TEXT_INPUT, "", 1);
			report(DamageActions.TEXT_CHARACTER, "", characters);
		}
	}

	public static void textSubmitted() {
		report(DamageActions.TEXT_SUBMIT, "", 1);
	}
}

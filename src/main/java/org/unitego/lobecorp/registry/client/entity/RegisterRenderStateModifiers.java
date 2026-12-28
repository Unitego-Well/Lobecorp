package org.unitego.lobecorp.registry.client.entity;

import com.google.common.reflect.TypeToken;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.client.item.CurioRenderers;
import org.unitego.lobecorp.util.item.equipment.EgoArmorSuitUtil;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

public interface RegisterRenderStateModifiers {
	ContextKey<Boolean> RENDER_EGO_ARMOR_SUIT = new ContextKey<>(Lobecorp.id("render_ego_armor_suit"));

	public static void onRegister(RegisterRenderStateModifiersEvent event) {
		event.registerEntityModifier(new TypeToken<EntityRenderer<Entity, EntityRenderState>>() {
		}, (entity, state) -> {
			if (entity instanceof LivingEntity wearer && state instanceof HumanoidRenderState) {
				var result = EgoArmorSuitUtil.equipped(wearer).orElse(null);
				boolean geo = result != null && CurioRenderers.canDrawArmorSuit(result.slotContext(), result.stack());
				state.setRenderData(RENDER_EGO_ARMOR_SUIT, geo);
			}

			if (entity instanceof LivingEntity living && !(living instanceof Player)
					&& state instanceof ArmedEntityRenderState armed && ItemHands.isOffhandBlocked(living)) {
				hideOffhand(armed);
			}
		});
	}
	public static void hideOffhand(ArmedEntityRenderState state) {
		if (state.mainArm == HumanoidArm.RIGHT) {
			state.leftHandItemStack = ItemStack.EMPTY;
			state.leftHandItemState.clear();
			if (state instanceof HumanoidRenderState humanoid) {
				humanoid.leftArmPose = HumanoidModel.ArmPose.EMPTY;
			}
		} else {
			state.rightHandItemStack = ItemStack.EMPTY;
			state.rightHandItemState.clear();
			if (state instanceof HumanoidRenderState humanoid) {
				humanoid.rightArmPose = HumanoidModel.ArmPose.EMPTY;
			}
		}
	}
}

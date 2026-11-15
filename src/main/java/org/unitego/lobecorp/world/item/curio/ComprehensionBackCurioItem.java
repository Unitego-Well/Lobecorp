package org.unitego.lobecorp.world.item.curio;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.SingletonGeoAnimatable;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.animation.LcAnimationControllerMask;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.world.item.component.curio.ICurioComponent;
import top.theillusivec4.curios.api.CurioAttributeModifiers;
import top.theillusivec4.curios.api.SlotContext;

import java.util.ArrayList;
import java.util.List;

public class ComprehensionBackCurioItem extends EgoCurioItem {
	/// 老项目触手动作触发距离，单位为格，修正原先对自身测距的错误。
	private static final double RANGE = 2.6;

	public ComprehensionBackCurioItem(Properties properties, String slot, CurioAttributeModifiers modifiers, boolean mask,
	                                  List<ICurioComponent> components) {
		super(properties, slot, modifiers, mask, components);
		SingletonGeoAnimatable.registerSyncedAnimatable(this);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		for (var side : new String[]{"left", "right"}) {
			for (var height : new String[]{"upper", "middle", "lower"}) {
				String name = side + "_" + height;
				var controller = new AnimationController<ComprehensionBackCurioItem>(name, 6,
						state -> state.setAndContinue(RawAnimation.begin().thenLoop("idle")))
						.triggerableAnim("attack", RawAnimation.begin().thenPlay(name + "_attack"));
				// 原模型左右命名相反，保持原动作与骨骼对应。
				String bone = (side.equals("left") ? "right" : "left") + "_" + height + "_tentacle";
				var bones = new ArrayList<String>();
				bones.add(bone + "_root");
				bones.add(bone);
				for (int i = 2; i <= 7; i++) {
					bones.add(bone + i);
				}
				LcAnimationControllerMask.of(controller).lobecorp$enabledBones(bones.toArray(String[]::new));
				controllers.add(controller);
			}
		}
	}

	@Override
	public void curioTick(SlotContext context, ItemStack stack) {
		super.curioTick(context, stack);
		var entity = context.entity();
		if (!(entity.level() instanceof ServerLevel level) || !entity.isAlive()) {
			return;
		}

		var target = entity.getLastHurtByMob();
		if (!valid(entity, target)) {
			target = entity.getLastHurtMob();
		}
		if (!valid(entity, target)) {
			return;
		}

		var clocks = entity.getData(LcAttachmentTypes.COMPREHENSION_CLOCKS)
				.computeIfAbsent(context.identifier(), _ -> new long[3]);
		String side = context.identifier().equals(EgoCurioSlots.identifier(EgoCurioSlots.LEFT_BACK)) ? "left" : "right";
		String[] heights = {"upper", "middle", "lower"};
		for (int i = 0; i < clocks.length; i++) {
			if (level.getGameTime() >= clocks[i] && entity.getRandom().nextBoolean()) {
				clocks[i] = level.getGameTime() + entity.getRandom().nextInt(40, 60);
				triggerArmorAnim(entity, GeoItem.getOrAssignId(stack, level), side + "_" + heights[i], "attack");
				// TODO 原项目未提供触手伤害数值、伤害类型和命中窗口；仅迁移已有动作，不虚构伤害规则。
			}
		}
	}

	private static boolean valid(LivingEntity owner, LivingEntity target) {
		return target != null && CombatUtil.canTarget(owner, target)
				&& owner.distanceToSqr(target) <= RANGE * RANGE && owner.hasLineOfSight(target);
	}

	@Override
	public void onUnequip(SlotContext context, ItemStack next, ItemStack stack) {
		super.onUnequip(context, next, stack);
		if (!context.entity().level().isClientSide()) {
			context.entity().getData(LcAttachmentTypes.COMPREHENSION_CLOCKS).remove(context.identifier());
		}
	}
}

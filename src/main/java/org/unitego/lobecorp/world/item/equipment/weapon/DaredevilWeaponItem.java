package org.unitego.lobecorp.world.item.equipment.weapon;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import org.unitego.lobecorp.animation.LcAnimationControllerBuilder;
import org.unitego.lobecorp.world.item.component.weapon.IWeaponComponent;

import java.util.List;

public class DaredevilWeaponItem extends EgoWeaponItem {
	public DaredevilWeaponItem(Properties properties, List<IWeaponComponent> components) {
		super(properties, components);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		var controller = new LcAnimationControllerBuilder<DaredevilWeaponItem>("weapon", 0,
				state -> state.setAndContinue(RawAnimation.begin().thenLoop("idle")));
		for (var clip : List.of("attack", "attack1", "attack2", "attack3", "attack4", "special_attack")) {
			controller.triggerableAnim(clip, RawAnimation.begin().thenPlay(clip));
		}
		controllers.add(controller.build());
	}
}

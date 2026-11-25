package org.unitego.lobecorp.registry.animation;

import org.unitego.lobecorp.world.item.component.weapon.WeaponHeldAnimations;

public interface EgoWeaponHeldAnimations {
	WeaponHeldAnimations MIMICRY = WeaponHeldAnimations.builder()
			.single(EgoWeaponAnimationDefinitions.MIMICRY_IDLE, EgoWeaponAnimationDefinitions.MIMICRY_IDLE)
			.mirrored(EgoWeaponAnimationDefinitions.MIMICRY_IDLE_LEFT, EgoWeaponAnimationDefinitions.MIMICRY_IDLE_LEFT)
			.referenceSpeed(0.28)
			.build();
	WeaponHeldAnimations SOLEMN_LAMENT = WeaponHeldAnimations.builder()
			.single(EgoWeaponAnimationDefinitions.SOLEMN_LAMENT_SINGLE_IDLE, EgoWeaponAnimationDefinitions.SOLEMN_LAMENT_SINGLE_RUN)
			.mirrored(EgoWeaponAnimationDefinitions.SOLEMN_LAMENT_SINGLE_IDLE_MIRRORED, EgoWeaponAnimationDefinitions.SOLEMN_LAMENT_SINGLE_RUN_MIRRORED)
			.paired(EgoWeaponAnimationDefinitions.SOLEMN_LAMENT_DOUBLE_IDLE, EgoWeaponAnimationDefinitions.SOLEMN_LAMENT_DOUBLE_RUN)
			.referenceSpeed(0.28)
			.build();
	WeaponHeldAnimations LOVE_AND_HATE = WeaponHeldAnimations.builder()
			.single(EgoWeaponAnimationDefinitions.LOVE_AND_HATE_IDLE, EgoWeaponAnimationDefinitions.LOVE_AND_HATE_WALK)
			.mirrored(EgoWeaponAnimationDefinitions.LOVE_AND_HATE_IDLE_MIRRORED, EgoWeaponAnimationDefinitions.LOVE_AND_HATE_WALK_MIRRORED)
			.referenceSpeed(0.215)
			.build();
	WeaponHeldAnimations MAGIC_BULLET = WeaponHeldAnimations.builder()
			.single(EgoWeaponAnimationDefinitions.MAGIC_BULLET_IDLE, EgoWeaponAnimationDefinitions.MAGIC_BULLET_RUN)
			.mirrored(EgoWeaponAnimationDefinitions.MAGIC_BULLET_IDLE_MIRRORED, EgoWeaponAnimationDefinitions.MAGIC_BULLET_RUN_MIRRORED)
			.referenceSpeed(0.28)
			.build();
}

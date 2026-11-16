package org.unitego.lobecorp.world.entity.skill.equipment;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.animation.EgoWeaponAnimationDefinitions;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;

import java.util.Arrays;
import java.util.function.Supplier;

public enum SuspendedBellMotion implements StringRepresentable {
	NONE("", () -> null),
	A1("a1", () -> EgoWeaponAnimationDefinitions.SUSPENDED_BELL_A1),
	A2("a2", () -> EgoWeaponAnimationDefinitions.SUSPENDED_BELL_A2),
	C1("c1", () -> EgoWeaponAnimationDefinitions.SUSPENDED_BELL_C1),
	FOLD("fold", () -> EgoWeaponAnimationDefinitions.SUSPENDED_BELL_FOLD),
	GROUND_CAST("ground_cast", () -> EgoWeaponAnimationDefinitions.SUSPENDED_BELL_GROUND_CAST),
	THROW("throw", () -> EgoWeaponAnimationDefinitions.SUSPENDED_BELL_THROW),
	RECALL("recall", () -> EgoWeaponAnimationDefinitions.SUSPENDED_BELL_RECALL),
	CHARGE("charge", () -> EgoWeaponAnimationDefinitions.SUSPENDED_BELL_CHARGE),
	BRACE("brace", () -> EgoWeaponAnimationDefinitions.SUSPENDED_BELL_BRACE),
	REEL("reel", () -> EgoWeaponAnimationDefinitions.SUSPENDED_BELL_REEL),
	DIVE("dive", () -> EgoWeaponAnimationDefinitions.SUSPENDED_BELL_DIVE),
	LAND("land", () -> EgoWeaponAnimationDefinitions.SUSPENDED_BELL_LAND),
	AIR_SWING("air_swing", () -> EgoWeaponAnimationDefinitions.SUSPENDED_BELL_AIR_SWING),
	KICK("kick", () -> EgoWeaponAnimationDefinitions.SUSPENDED_BELL_KICK),
	SPIN("spin", () -> EgoWeaponAnimationDefinitions.SUSPENDED_BELL_SPIN);

	public static final Codec<SuspendedBellMotion> CODEC = StringRepresentable.fromEnum(SuspendedBellMotion::values);
	private final String name;
	private final Supplier<@Nullable LcAnimationDefinitionRef> animation;

	private SuspendedBellMotion(String name, Supplier<@Nullable LcAnimationDefinitionRef> animation) {
		this.name = name;
		this.animation = animation;
	}

	public static SuspendedBellMotion fromName(String name) {
		return Arrays.stream(values()).filter(motion -> motion.name.equals(name)).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("Unknown suspended bell motion: " + name));
	}

	@Override
	public String getSerializedName() {
		return name;
	}

	public @Nullable LcAnimationDefinitionRef animation() {
		return animation.get();
	}
}

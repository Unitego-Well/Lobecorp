package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;

import java.util.Objects;

public class WeaponHeldAnimations implements IWeaponComponent {
	private final Clips single;
	private final @Nullable Clips mirrored;
	private final @Nullable Clips paired;
	private final double referenceSpeed;

	protected WeaponHeldAnimations(Builder builder) {
		single = Objects.requireNonNull(builder.single);
		mirrored = builder.mirrored;
		paired = builder.paired;
		if (!Double.isFinite(builder.referenceSpeed) || builder.referenceSpeed <= 0) {
			throw new IllegalArgumentException("持有动画参考速度必须为正数，单位为格/tick");
		}
		referenceSpeed = builder.referenceSpeed;
	}

	public static Builder builder() {
		return new Builder();
	}

	public @Nullable LcAnimationDefinitionRef select(boolean bothHands, HumanoidArm arm, boolean moving) {
		var selected = bothHands && paired != null ? paired
				: arm == HumanoidArm.LEFT && mirrored != null ? mirrored : single;
		return moving ? selected.moving() : selected.idle();
	}

	public double referenceSpeed() {
		return referenceSpeed;
	}

	public boolean usesPaired(boolean bothHands) {
		return bothHands && paired != null;
	}

	public boolean contains(Identifier definition) {
		return single.contains(definition) || mirrored != null && mirrored.contains(definition)
				|| paired != null && paired.contains(definition);
	}

	public boolean animates(Identifier definition, HumanoidArm arm) {
		return paired != null && paired.contains(definition)
				|| arm == HumanoidArm.RIGHT && single.contains(definition)
				|| arm == HumanoidArm.LEFT && (mirrored == null ? single : mirrored).contains(definition);
	}

	public record Clips(@Nullable LcAnimationDefinitionRef idle, LcAnimationDefinitionRef moving) {
		public Clips {
			Objects.requireNonNull(moving);
		}

		public boolean contains(Identifier definition) {
			return idle != null && idle.id().equals(definition) || moving.id().equals(definition);
		}
	}

	public static class Builder {
		private Clips single;
		private @Nullable Clips mirrored;
		private @Nullable Clips paired;
		private double referenceSpeed;

		public Builder single(@Nullable LcAnimationDefinitionRef idle, LcAnimationDefinitionRef moving) {
			single = new Clips(idle, moving);
			return this;
		}

		public Builder mirrored(@Nullable LcAnimationDefinitionRef idle, LcAnimationDefinitionRef moving) {
			mirrored = new Clips(idle, moving);
			return this;
		}

		public Builder paired(@Nullable LcAnimationDefinitionRef idle, LcAnimationDefinitionRef moving) {
			paired = new Clips(idle, moving);
			return this;
		}

		public Builder referenceSpeed(double value) {
			referenceSpeed = value;
			return this;
		}

		public WeaponHeldAnimations build() {
			return new WeaponHeldAnimations(this);
		}
	}
}

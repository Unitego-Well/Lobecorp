package org.unitego.lobecorp.world.item.equipment.armor;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.DangerDamagePolicy;

import java.util.Map;
import java.util.Objects;

public class EgoArmorSuitSpec {
	private final DangerLevel dangerLevel;
	private final Map<LcDamageType, Double> multipliers;
	private final DangerDamagePolicy damagePolicy;
	private final EquipmentEffect effect;
	private final @Nullable Appearance appearance;
	private final @Nullable IArmorSuit synergySuit;

	public EgoArmorSuitSpec(DangerLevel dangerLevel, Map<LcDamageType, Double> multipliers,
	                       DangerDamagePolicy damagePolicy, EquipmentEffect effect, @Nullable Appearance appearance,
	                       @Nullable IArmorSuit synergySuit) {
		this.dangerLevel = Objects.requireNonNull(dangerLevel);
		this.multipliers = Map.copyOf(multipliers);
		this.damagePolicy = Objects.requireNonNull(damagePolicy);
		this.effect = Objects.requireNonNull(effect);
		this.appearance = appearance;
		this.synergySuit = synergySuit;
		for (var type : LcDamageType.values()) {
			var multiplier = this.multipliers.get(type);
			if (multiplier == null || !Double.isFinite(multiplier)) {
				throw new IllegalArgumentException("套件必须声明有限的四色承伤倍率");
			}
		}
	}

	public DangerLevel dangerLevel() {
		return dangerLevel;
	}

	public double multiplier(LcDamageType type) {
		return multipliers.get(type);
	}

	public DangerDamagePolicy damagePolicy() {
		return damagePolicy;
	}

	public EquipmentEffect effect() {
		return effect;
	}

	public @Nullable Appearance appearance() {
		return appearance;
	}

	public @Nullable IArmorSuit synergySuit() {
		return synergySuit;
	}

	@FunctionalInterface
	public interface EquipmentEffect {
		EquipmentEffect NONE = (wearer, stack, active) -> {};

		void update(LivingEntity wearer, ItemStack stack, boolean active);
	}

	/** Geo 模型标识和可复用的物品图标，均不含扩展名。 */
	public record Appearance(Identifier geometry, Identifier icon) {
		public Identifier model() {
			return geometry.withPath(path -> "geckolib/models/" + path + ".geo.json");
		}

		public Identifier texture() {
			return geometry.withPath(path -> "geckolib/textures/" + path + ".png");
		}
	}
}

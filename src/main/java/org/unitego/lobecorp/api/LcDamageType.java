package org.unitego.lobecorp.api;

import net.minecraft.core.Holder;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.registry.world.tag.LcDamageTypeTags;

import java.util.Objects;

/// 四色伤害通道；每个通道绑定标签、承伤属性和固定协议编号。
public enum LcDamageType {
	PHYSICS(0, LcDamageTypeTags.PHYSICS, LcAttributes.PHYSICS_DEFENSE, LcAttributes.PHYSICS_VULNERABLE),
	SPIRIT(1, LcDamageTypeTags.SPIRIT, LcAttributes.SPIRIT_DEFENSE, LcAttributes.SPIRIT_VULNERABLE),
	EROSION(2, LcDamageTypeTags.EROSION, LcAttributes.EROSION_DEFENSE, LcAttributes.EROSION_VULNERABLE),
	THE_SOUL(3, LcDamageTypeTags.THE_SOUL, LcAttributes.THE_SOUL_DEFENSE, LcAttributes.THE_SOUL_VULNERABLE);

	public static final int NO_CHANNEL = -1;
	private final int wireId;
	private final TagKey<DamageType> tag;
	private final Holder<Attribute> defense;
	private final Holder<Attribute> vulnerable;

	LcDamageType(int wireId, TagKey<DamageType> tag, Holder<Attribute> defense, Holder<Attribute> vulnerable) {
		this.wireId = wireId;
		this.tag = tag;
		this.defense = defense;
		this.vulnerable = vulnerable;
	}

	public int wireId() {
		return wireId;
	}

	public int filterMask() {
		return 1 << wireId;
	}

	public static @Nullable LcDamageType byWireId(int id) {
		return switch (id) {
			case 0 -> PHYSICS;
			case 1 -> SPIRIT;
			case 2 -> EROSION;
			case 3 -> THE_SOUL;
			default -> null;
		};
	}

	public static LcDamageType byClampedLegacyId(int id) {
		return Objects.requireNonNull(byWireId(Math.clamp(id, PHYSICS.wireId, THE_SOUL.wireId)));
	}

	public static @Nullable LcDamageType resolveExplicit(DamageSource source) {
		if (source.is(THE_SOUL.tag)) {
			return THE_SOUL;
		}
		if (source.is(EROSION.tag)) {
			return EROSION;
		}
		if (source.is(SPIRIT.tag)) {
			return SPIRIT;
		}
		return source.is(PHYSICS.tag) ? PHYSICS : null;
	}

	public static @Nullable LcDamageType resolve(DamageSource source) {
		var explicit = resolveExplicit(source);
		return explicit != null ? explicit : defaultsToPhysics(source) ? PHYSICS : null;
	}

	public static boolean defaultsToPhysics(DamageSource source) {
		return !source.is(DamageTypeTags.BYPASSES_ARMOR) || source.is(Tags.DamageTypes.IS_PHYSICAL);
	}

	public TagKey<DamageType> getTag() {
		return tag;
	}

	public Holder<Attribute> getDefense() {
		return defense;
	}

	public Holder<Attribute> getVulnerable() {
		return vulnerable;
	}
}

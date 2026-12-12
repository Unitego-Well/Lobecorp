package org.unitego.lobecorp.api;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.util.entity.damage.MultiDamageUtil.Batch;

import java.util.Objects;
import java.util.Set;

/// 通过 Interface Injection 暴露伤害类型标签读写；默认实现由 `DamageSourceMixin` 覆盖。
public interface IDamageSourceExpand {
	default DamageSource lobecorp$forHitbox(Vec3 position, boolean melee) {
		throw new NoMixinException();
	}

	default DamageSource lobecorp$copyDamageSource() {
		throw new NoMixinException();
	}

	default void lobecorp$clearEquipmentAttack() {
		throw new NoMixinException();
	}

	default @Nullable ItemStack lobecorp$getWeaponAttribution() {
		return null;
	}

	default void lobecorp$setWeaponAttribution(ItemStack stack) {
		throw new NoMixinException();
	}

	default @Nullable Batch lobecorp$getDamageBatch() {
		return null;
	}

	default void lobecorp$setDamageBatch(@Nullable Batch batch, boolean additional) {
		throw new NoMixinException();
	}

	default boolean lobecorp$isAdditionalDamage() {
		return false;
	}

	default @Nullable Boolean lobecorp$getHitboxMelee() {
		return null;
	}

	/// 单色设置只清理四色标签，其他原版及动态标签保留。
	default void lobecorp$setLcDamageType(LcDamageType type) {
		Objects.requireNonNull(type);

		for (LcDamageType candidate : LcDamageType.values()) {
			lobecorp$remove(candidate.getTag());
		}

		lobecorp$add(type.getTag());
	}

	default void lobecorp$addLcDamageType(LcDamageType type) {
		lobecorp$add(type.getTag());
	}

	default void lobecorp$removeLcDamageType(LcDamageType type) {
		lobecorp$remove(type.getTag());
	}

	default Set<LcDamageType> lobecorp$getLcDamageTypes() {
		var color = LcDamageType.resolveExplicit((DamageSource) this);
		return color == null ? Set.of() : Set.of(color);
	}

	/// 获取可修改的标签的集合
	default Set<TagKey<DamageType>> lobecorp$getModifiableTags() {
		throw new NoMixinException();
	}

	/// 获取所有标签包括可修改的标签集合
	default Set<TagKey<DamageType>> lobecorp$getAllTags() {
		throw new NoMixinException();
	}

	/// 移除指定标签
	///
	/// @return 返回是否成功
	default boolean lobecorp$remove(TagKey<DamageType> tag) {
		throw new NoMixinException();
	}

	/// 添加指定标签
	///
	/// @return 添加是否成功
	default boolean lobecorp$add(TagKey<DamageType> tag) {
		throw new NoMixinException();
	}

	/// 快速添加无视无敌帧的标签
	default void addBypassesCooldow() {
		lobecorp$add(DamageTypeTags.BYPASSES_COOLDOWN);
	}

	/// 禁用此伤害源触发的原版受伤击退。
	default void lobecorp$disableHurtKnockback() {
		lobecorp$add(DamageTypeTags.NO_KNOCKBACK);
	}
}

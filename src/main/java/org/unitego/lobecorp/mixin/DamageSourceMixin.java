package org.unitego.lobecorp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.Holder;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.unitego.lobecorp.api.IDamageSourceExpand;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.api.damage.equipment.IEquipmentDamageSource;
import org.unitego.lobecorp.util.entity.damage.MultiDamageUtil.Batch;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponDamageContext;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@Mixin(DamageSource.class)
public abstract class DamageSourceMixin implements IDamageSourceExpand, IEquipmentDamageSource {
	@Unique
	private @Nullable EgoWeaponDamageContext lobecorp$equipmentAttack;
	@Unique
	private @Nullable ItemStack lobecorp$weaponAttribution;
	@Unique
	private @Nullable Boolean lobecorp$hitboxMelee;
	@Unique
	private @Nullable Batch lobecorp$damageBatch;
	@Unique
	private boolean lobecorp$additionalDamage;
	@Unique
	private @Nullable Set<TagKey<DamageType>> lobecorp$modifiableTags;
	/// 需要从原始及动态伤害标签中排除的标签。
	@Unique
	private @Nullable Set<TagKey<DamageType>> lobecorp$eliminateTags;
	@Shadow
	@Final
	private Holder<DamageType> type;

	@Override
	public DamageSource lobecorp$forHitbox(Vec3 position, boolean melee) {
		var source = lobecorp$copyAt(position, melee);
		source.lobecorp$setDamageBatch(lobecorp$damageBatch, lobecorp$additionalDamage);
		return source;
	}

	@Override
	public DamageSource lobecorp$copyDamageSource() {
		var original = (DamageSource) (Object) this;
		return lobecorp$copyAt(original.sourcePositionRaw(), lobecorp$hitboxMelee);
	}

	@Unique
	private DamageSource lobecorp$copyAt(@Nullable Vec3 position, @Nullable Boolean melee) {
		var original = (DamageSource) (Object) this;
		var source = new DamageSource(type, original.getDirectEntity(), original.getEntity(), position);
		var copy = (DamageSourceMixin) (Object) source;
		copy.lobecorp$equipmentAttack = lobecorp$equipmentAttack;
		copy.lobecorp$weaponAttribution = lobecorp$weaponAttribution;
		copy.lobecorp$modifiableTags = lobecorp$modifiableTags == null ? null : new HashSet<>(lobecorp$modifiableTags);
		copy.lobecorp$eliminateTags = lobecorp$eliminateTags == null ? null : new HashSet<>(lobecorp$eliminateTags);
		copy.lobecorp$hitboxMelee = melee;
		return source;
	}

	@Override
	public @Nullable Batch lobecorp$getDamageBatch() {
		return lobecorp$damageBatch;
	}

	@Override
	public void lobecorp$setDamageBatch(@Nullable Batch batch, boolean additional) {
		lobecorp$damageBatch = batch;
		lobecorp$additionalDamage = additional;
	}

	@Override
	public boolean lobecorp$isAdditionalDamage() {
		return lobecorp$additionalDamage;
	}

	@Override
	public @Nullable Boolean lobecorp$getHitboxMelee() {
		return lobecorp$hitboxMelee;
	}

	@Override
	public @Nullable EgoWeaponDamageContext lobecorp$getEquipmentAttack() {
		return lobecorp$equipmentAttack;
	}

	@Override
	public void lobecorp$setEquipmentAttack(EgoWeaponDamageContext context) {
		lobecorp$equipmentAttack = context;
	}

	@Override
	public void lobecorp$clearEquipmentAttack() {
		lobecorp$equipmentAttack = null;
	}

	@Override
	public @Nullable ItemStack lobecorp$getWeaponAttribution() {
		return lobecorp$weaponAttribution;
	}

	@Override
	public void lobecorp$setWeaponAttribution(ItemStack stack) {
		lobecorp$weaponAttribution = stack.copy();
	}

	@Override
	public Set<TagKey<DamageType>> lobecorp$getModifiableTags() {
		if (lobecorp$modifiableTags == null) {
			return Set.of();
		}

		Set<TagKey<DamageType>> hashSet = new HashSet<>(lobecorp$modifiableTags);
		if (lobecorp$eliminateTags != null) {
			hashSet.removeAll(lobecorp$eliminateTags);
		}
		return Collections.unmodifiableSet(hashSet);
	}

	@Override
	public Set<TagKey<DamageType>> lobecorp$getAllTags() {
		Set<TagKey<DamageType>> hashSet = lobecorp$modifiableTags == null
				? new HashSet<>() : new HashSet<>(lobecorp$modifiableTags);
		hashSet.addAll(type.tags().toList());
		if (lobecorp$eliminateTags != null) {
			hashSet.removeAll(lobecorp$eliminateTags);
		}
		return Collections.unmodifiableSet(hashSet);
	}

	@Override
	public boolean lobecorp$remove(TagKey<DamageType> tag) {
		// 非短路运算确保两个标签集合均完成更新。
		boolean removed = lobecorp$modifiableTags != null && lobecorp$modifiableTags.remove(tag);
		if (removed && lobecorp$modifiableTags.isEmpty()) {
			lobecorp$modifiableTags = null;
		}
		return removed | lobecorp$eliminateTagSet().add(tag);
	}

	@Override
	public boolean lobecorp$add(TagKey<DamageType> tag) {
		// 非短路运算确保两个标签集合均完成更新。
		boolean added = lobecorp$modifiableTagSet().add(tag);
		return added | (lobecorp$eliminateTags != null && lobecorp$eliminateTags.remove(tag));
	}

	@WrapMethod(method = "is(Lnet/minecraft/tags/TagKey;)Z")
	private boolean lobecorp$is(TagKey<DamageType> tag, Operation<Boolean> original) {
		if (DamageTypeTags.BYPASSES_ARMOR.equals(tag)) {
			var explicit = LcDamageType.resolveExplicit((DamageSource) (Object) this);
			if (explicit != null) {
				return explicit != LcDamageType.PHYSICS;
			}
		}

		return (lobecorp$eliminateTags == null || !lobecorp$eliminateTags.contains(tag))
				&& (lobecorp$modifiableTags != null && lobecorp$modifiableTags.contains(tag) || original.call(tag));
	}

	@Unique
	private Set<TagKey<DamageType>> lobecorp$modifiableTagSet() {
		if (lobecorp$modifiableTags == null) {
			lobecorp$modifiableTags = new HashSet<>();
		}
		return lobecorp$modifiableTags;
	}

	@Unique
	private Set<TagKey<DamageType>> lobecorp$eliminateTagSet() {
		if (lobecorp$eliminateTags == null) {
			lobecorp$eliminateTags = new HashSet<>();
		}
		return lobecorp$eliminateTags;
	}
}

package org.unitego.lobecorp.world.item.component.weapon;

import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;

/// 仅包含资源选择；不引用客户端类型，渲染实现由客户端解释。
public record WeaponVisuals(boolean icon, boolean geo, boolean huntingVariant, List<String> animations, Optional<Identifier> textureOverride)
		implements IWeaponComponent {
	public static final String ITEM_MODEL_PREFIX = "item/weapon/";
	public static final String WEAPON_MODEL_PREFIX = "equipment/item/weapon/";
	public static final String WEAPON_TEXTURE_PREFIX = "geckolib/textures/equipment/item/weapon/";
	public static final String WEAPON_TEXTURE_SUFFIX = ".png";
	public static final String HUNTING_TEXTURE_SUFFIX = "_hunting";
	public static final String HUNTING_GLOWMASK = WEAPON_TEXTURE_PREFIX + "red_eyes_tachi_glowmask.png";

	public WeaponVisuals(boolean icon, boolean geo, boolean huntingVariant, List<String> animations) {
		this(icon, geo, huntingVariant, animations, Optional.empty());
	}

	public WeaponVisuals {
		animations = List.copyOf(animations);
	}

	public static WeaponVisuals noneVisuals() {
		return new WeaponVisuals(false, false, false, List.of());
	}

	public static Identifier specialItemModel(Identifier itemId) {
		return itemId.withPath(ITEM_MODEL_PREFIX + itemId.getPath() + "_special");
	}

	public static WeaponVisuals geoVisuals() {
		return new WeaponVisuals(false, true, false, List.of());
	}

	public static WeaponVisuals iconVisuals() {
		return new WeaponVisuals(true, false, false, List.of());
	}

	public static WeaponVisuals geoIconVisuals() {
		return new WeaponVisuals(true, true, false, List.of());
	}

	public static WeaponVisuals huntingVisuals() {
		return new WeaponVisuals(true, true, true, List.of());
	}

	public WeaponVisuals withTexture(Identifier texture) {
		return new WeaponVisuals(icon, geo, huntingVariant, animations, Optional.of(texture));
	}
}

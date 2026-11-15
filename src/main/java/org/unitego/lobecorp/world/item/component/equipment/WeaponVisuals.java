package org.unitego.lobecorp.world.item.component.equipment;

import java.util.List;

/// 仅包含资源选择；不引用客户端类型，渲染实现由客户端解释。
public record WeaponVisuals(boolean icon, boolean geo, boolean huntingVariant, List<String> animations)
		implements IWeaponComponent {
	public WeaponVisuals {
		animations = List.copyOf(animations);
	}
}

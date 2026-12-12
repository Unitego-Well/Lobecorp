package org.unitego.lobecorp.world.hitbox;

/// 判断框的逻辑用途和调试显示类别。
public enum HitboxPurpose {
	/// 会产生伤害的判断框。
	DAMAGE,
	/// 只进行目标检测的判断框。
	DETECTION,
	MELEE
}

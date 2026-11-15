package org.unitego.lobecorp.world.entity.damage.continuous;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

/// detail为空匹配任意详情；按键详情采用GLFW键码的十进制字符串。
public record TriggerRule(Identifier action, String detail) {
	public static final Codec<TriggerRule> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Identifier.CODEC.fieldOf("action").forGetter(TriggerRule::action),
			Codec.STRING.optionalFieldOf("detail", "").forGetter(TriggerRule::detail)
	).apply(instance, TriggerRule::new));

	public boolean matches(Identifier action, String detail) {
		return this.action.equals(action) && (this.detail.isEmpty() || this.detail.equals(detail));
	}
}

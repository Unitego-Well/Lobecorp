package org.unitego.lobecorp.world.item.component.curio;

import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public record PendingCurioComponent(String translationKey) implements ICurioComponent {
	@Override
	public void appendTooltip(Consumer<Component> tooltip) {
		tooltip.accept(Component.translatable(translationKey));
	}
}

package org.unitego.lobecorp.world.item.operation;

import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;

public record ItemOperationHint(ItemOperation operation, ItemOperationPhase phase, Component label, boolean available,
                                @Nullable ItemOperation heldOperation, @Nullable IEntitySkill<?> skill) {
	public ItemOperationHint(ItemOperation operation, ItemOperationPhase phase, Component label, boolean available) {
		this(operation, phase, label, available, null, null);
	}
}

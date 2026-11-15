package org.unitego.lobecorp.world.item.operation;

import net.minecraft.network.chat.Component;

public record ItemOperationHint(ItemOperation operation, ItemOperationPhase phase, Component label, boolean available) {
}

package org.unitego.lobecorp.world.virtualentity;

import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.attachment.LcTransform;

import java.util.UUID;

public record VirtualModelAttachment(UUID id, UUID animation, Identifier texture, LcTransform offset) {
}

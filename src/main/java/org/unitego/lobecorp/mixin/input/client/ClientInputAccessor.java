package org.unitego.lobecorp.mixin.input.client;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.unitego.lobecorp.api.client.input.IClientInputAccess;

@Mixin(ClientInput.class)
public interface ClientInputAccessor extends IClientInputAccess {
	@Override
	@Accessor("moveVector")
	void lobecorp$setMoveVector(Vec2 vector);
}

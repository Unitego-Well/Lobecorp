package org.unitego.lobecorp.api.client.input;

import net.minecraft.world.phys.Vec2;
import org.unitego.lobecorp.api.NoMixinException;

public interface IClientInputAccess {
	default void lobecorp$setMoveVector(Vec2 vector) {
		throw new NoMixinException();
	}
}

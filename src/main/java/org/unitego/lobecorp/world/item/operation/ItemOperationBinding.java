package org.unitego.lobecorp.world.item.operation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record ItemOperationBinding(boolean immediate, int longPressTicks, int repeatTicks, int bufferTicks) {
	public static final Codec<ItemOperationBinding> CODEC =
			RecordCodecBuilder.create(instance -> instance.group(
					Codec.BOOL.fieldOf("immediate").forGetter(ItemOperationBinding::immediate),
					Codec.intRange(0, Integer.MAX_VALUE).fieldOf("long_press").forGetter(ItemOperationBinding::longPressTicks),
					Codec.intRange(0, Integer.MAX_VALUE).fieldOf("repeat").forGetter(ItemOperationBinding::repeatTicks),
					Codec.intRange(0, Integer.MAX_VALUE).fieldOf("buffer").forGetter(ItemOperationBinding::bufferTicks)
			).apply(instance, ItemOperationBinding::new));
	public static final ItemOperationBinding CLICK = new ItemOperationBinding(true, 0, 0, 0);
	public static final ItemOperationBinding COMBO = new ItemOperationBinding(true, 0, 0, 5);

	public ItemOperationBinding {
		if (longPressTicks < 0 || repeatTicks < 0 || bufferTicks < 0) {
			throw new IllegalArgumentException("Invalid operation timing");
		}
	}
}

package org.unitego.lobecorp.registry.world.block;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.containment.room.ContainmentCoreBlockEntity;

public class LcBlockEntities {
	private static final DeferredRegister<BlockEntityType<?>> REGISTER = Lobecorp.register(Registries.BLOCK_ENTITY_TYPE);
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ContainmentCoreBlockEntity>> CONTAINMENT_CORE =
			REGISTER.register("containment_core", () -> new BlockEntityType<>(ContainmentCoreBlockEntity::new, LcBlocks.CONTAINMENT_CORE.get()));

	public static void init(IEventBus bus) {
		REGISTER.register(bus);
	}
}

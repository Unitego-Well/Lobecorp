package org.unitego.lobecorp.registry.world.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.LangHandler;
import org.unitego.lobecorp.world.containment.room.AirtightDoorBlock;
import org.unitego.lobecorp.world.containment.room.ContainmentCoreBlock;

import java.util.function.Function;
import java.util.function.UnaryOperator;

public interface LcBlocks {
	DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(Lobecorp.NAMESPACE);
	DeferredBlock<ContainmentCoreBlock> CONTAINMENT_CORE = register(REGISTER,
			"containment_core", "Containment Core", "收容核心", ContainmentCoreBlock::new,
			properties -> properties.strength(4, 12).requiresCorrectToolForDrops());
	DeferredBlock<AirtightDoorBlock> AIRTIGHT_DOOR = register(REGISTER,
			"airtight_door", "Airtight Door", "气密隔离门", AirtightDoorBlock::new,
			properties -> properties.strength(4, 12).noOcclusion()
					.lightLevel(state -> state.getValue(AirtightDoorBlock.HALF) == DoubleBlockHalf.UPPER
							? state.getValue(AirtightDoorBlock.LAMP).lightLevel() : 0));

	static void init(IEventBus iEventBus) {
		REGISTER.register(iEventBus);
	}

	static <B extends Block> DeferredBlock<B> register(
			DeferredRegister.Blocks register,
			String name, String enUs, String zhCn,
			Function<BlockBehaviour.Properties, ? extends B> func,
			UnaryOperator<BlockBehaviour.Properties> properties
	) {
		DeferredBlock<B> holder = register.registerBlock(name, func, properties);
		LangHandler.creates(register.getNamespace(), enUs, zhCn,
				(langSet, txt) -> langSet.blockText(holder, txt));
		return holder;
	}

	static <B extends Block> DeferredBlock<B> register(
			DeferredRegister.Blocks register,
			String name, String enUs, String zhCn,
			Function<BlockBehaviour.Properties, ? extends B> func
	) {
		return register(register, name, enUs, zhCn, func, UnaryOperator.identity());
	}
}

package org.unitego.lobecorp.registry.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.network.tc.SpacetimeRiftPayload;

public interface SpacetimeRiftCommand {
	static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		var position = Commands.argument("pos", BlockPosArgument.blockPos())
				.executes(context -> {
					SpacetimeRiftPayload.play(context.getSource().getLevel(), BlockPosArgument.getLoadedBlockPos(context, "pos"), 27, 53, 11);
					return 1;
				});
		var close = Commands.argument("closeTicks", IntegerArgumentType.integer(0)).executes(context -> {
			SpacetimeRiftPayload.play(context.getSource().getLevel(), BlockPosArgument.getLoadedBlockPos(context, "pos"),
					IntegerArgumentType.getInteger(context, "openTicks"), IntegerArgumentType.getInteger(context, "holdTicks"),
					IntegerArgumentType.getInteger(context, "closeTicks"));
			return 1;
		});
		position.then(Commands.argument("openTicks", IntegerArgumentType.integer(0))
				.then(Commands.argument("holdTicks", IntegerArgumentType.integer(-1)).then(close)));
		dispatcher.register(Commands.literal(Lobecorp.NAMESPACE).then(Commands.literal("rift")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(Commands.literal("open").then(position))));
	}
}

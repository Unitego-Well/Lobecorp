package org.unitego.lobecorp.registry.client.animation;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.animation.player.LcPlayerCompositeExport;
import org.unitego.lobecorp.client.animation.player.LcPlayerCompositeExport.Part;
import org.unitego.lobecorp.registry.translation.CommandTranslationKeys;

import java.util.List;

public interface LcPlayerCompositeCommand {
	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		var name = Commands.argument("name", StringArgumentType.word())
				.executes(context -> export(context.getSource(), StringArgumentType.getString(context, "name"), List.of()));
		name.then(Commands.argument("bone", StringArgumentType.word())
				.then(Commands.argument("model", StringArgumentType.word())
						.then(Commands.argument("display_model", StringArgumentType.word())
								.then(Commands.argument("texture", StringArgumentType.word())
										.executes(context -> export(context.getSource(), StringArgumentType.getString(context, "name"),
												List.of(new Part(StringArgumentType.getString(context, "bone"),
														Identifier.parse(StringArgumentType.getString(context, "model")),
														Identifier.parse(StringArgumentType.getString(context, "display_model")),
														Identifier.parse(StringArgumentType.getString(context, "texture")), "fixed"))))))));
		dispatcher.register(Commands.literal(Lobecorp.NAMESPACE)
				.then(Commands.literal("player_model").then(Commands.literal("export").then(name))));
	}

	private static int export(CommandSourceStack source, String name, List<Part> parts) {
		try {
			var path = LcPlayerCompositeExport.export(name, parts);
			source.sendSuccess(() -> Component.translatable(CommandTranslationKeys.PLAYER_MODEL_EXPORTED, path.toString()), false);
			return 1;
		} catch (Exception exception) {
			Lobecorp.LOGGER.error("Failed to export composite player model", exception);
			source.sendFailure(Component.translatable(CommandTranslationKeys.PLAYER_MODEL_EXPORT_FAILED, exception.getMessage()));
			return 0;
		}
	}
}

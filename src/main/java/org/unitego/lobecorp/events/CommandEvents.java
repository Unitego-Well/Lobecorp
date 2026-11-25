package org.unitego.lobecorp.events;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.minecraft.commands.Commands;
import net.minecraft.world.InteractionHand;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.MagicBulletEffect;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.command.EncounterCommand;
import org.unitego.lobecorp.registry.command.HordeCommand;
import org.unitego.lobecorp.registry.command.LcAnimationCommand;
import org.unitego.lobecorp.registry.command.LcDebugCommand;
import org.unitego.lobecorp.registry.command.SpacetimeRiftCommand;

@EventBusSubscriber(modid = Lobecorp.NAMESPACE)
public class CommandEvents {
	@SubscribeEvent
	public static void onRegisterCommands(RegisterCommandsEvent event) {
		LcAnimationCommand.register(event.getDispatcher(), event.getBuildContext());
		if (!FMLEnvironment.isProduction()) {
			LcDebugCommand.registerServer(event.getDispatcher());
			if (Boolean.getBoolean("lobecorp.pitSmoke")) {
				event.getDispatcher().register(Commands.literal("pit_smoke").executes(context -> {
					var player = context.getSource().getPlayerOrException();
					var weapon = EgoWeaponItems.MAGIC_BULLET.get();
					var held = player.getMainHandItem();
					var source = held.is(weapon) ? held.copy() : weapon.getDefaultInstance();
					MagicBulletEffect.SHOT.shootFrom(context.getSource().getLevel(), player, weapon, InteractionHand.MAIN_HAND,
							source, weapon.plan(player, 4, source));
					return 1;
				}));
			}
		}
		HordeCommand.register(event.getDispatcher());
		EncounterCommand.register(event.getDispatcher());
		SpacetimeRiftCommand.register(event.getDispatcher());
	}
}

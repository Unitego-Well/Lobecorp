package org.unitego.lobecorp.registry.world.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.creative.CreativeTabLayout;
import org.unitego.lobecorp.registry.translation.CreativeTabTranslationKeys;
import org.unitego.lobecorp.util.entity.DangerLevelUtil;
import org.unitego.lobecorp.world.item.curio.EgoCurioItem;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public interface EgoCreativeTabLayouts {

	static void register() {
		var levels = Arrays.stream(DangerLevel.values())
				.map(level -> new CreativeTabLayout.Filter(Component.literal(level.name().substring(0, 1)).withColor(level.rgb()),
						Component.literal(level.name()), stack -> DangerLevelUtil.get(stack).orElse(null) == level))
				.toList();
		CreativeTabLayout.register(LcCreativeModeTabs.EGO_WEAPONS, equipment(levels, EgoCreativeTabLayouts::weaponGroup));
		CreativeTabLayout.register(LcCreativeModeTabs.EGO_ARMOR, equipment(levels, _ -> Optional.empty()));
		CreativeTabLayout.register(LcCreativeModeTabs.EGO_CURIOS, equipment(List.of(), stack ->
				stack.getItem() instanceof EgoCurioItem curio
						? Optional.of(new CreativeTabLayout.Group(curio.slot(), curioSlotName(curio.slot()))) : Optional.empty()));
		var devFilters = Arrays.stream(DevCreativeGroup.values())
				.map(group -> new CreativeTabLayout.Filter(group.shortLabel(), group.title(), group::matches))
				.toList();
		CreativeTabLayout.register(LcCreativeModeTabs.DEV, equipment(devFilters, EgoCreativeTabLayouts::devGroup));
	}

	private static Optional<CreativeTabLayout.Group> devGroup(ItemStack stack) {
		var group = DevCreativeGroup.classify(stack);
		return Optional.of(new CreativeTabLayout.Group(group, group.title()));
	}

	private static Component curioSlotName(String slot) {
		return EgoCurioSlots.BACK.equals(slot)
				? CreativeTabTranslationKeys.BACK
				: Component.translatableWithFallback(EgoCurioSlots.identifierTranslation(slot), slot);
	}

	private static CreativeTabLayout equipment(List<CreativeTabLayout.Filter> filters,
	                                           Function<ItemStack, Optional<CreativeTabLayout.Group>> grouping) {
		return new CreativeTabLayout(filters, grouping,
				stack -> DangerLevelUtil.get(stack).map(level -> List.of(level.getName())).orElseGet(List::of));
	}

	private static Optional<CreativeTabLayout.Group> weaponGroup(ItemStack stack) {
		return EgoWeaponType.find(stack)
				.map(type -> new CreativeTabLayout.Group(type, CreativeTabTranslationKeys.weaponType(type)));
	}
}

package org.unitego.lobecorp.generator;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.world.entity.EntityType;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.entity.LcEntityTypes;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;
import org.unitego.lobecorp.registry.world.item.EgoCurioSlots;
import org.unitego.lobecorp.world.item.curio.EgoCurioItem;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitItem;
import top.theillusivec4.curios.api.CuriosDataProvider;
import top.theillusivec4.curios.api.common.DropRule;

import java.util.concurrent.CompletableFuture;

public class CuriosGenerator extends CuriosDataProvider {
	private static final int SLOT_ORDER_START = 200;

	public CuriosGenerator(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(Lobecorp.NAMESPACE, output, registries);
	}

	@Override
	public void generate(HolderLookup.Provider registries) {
		for (int index = 0; index < EgoCurioSlots.ALL.size(); index++) {
			var slot = EgoCurioSlots.ALL.get(index);
			var id = EgoCurioSlots.identifier(slot);
			createSlot(id).size(1).order(SLOT_ORDER_START + index).addCosmetic(true).dropRule(DropRule.ALWAYS_KEEP)
					.addValidator(EgoCurioSlots.TAG_VALIDATOR).addEntity(EntityType.PLAYER);
			for (var entry : EgoCuriosItems.REGISTER.getEntries()) {
				if (!(entry.get() instanceof EgoCurioItem item)) {
					continue;
				}
				if (item.slot().equals(slot) || item.slot().equals(EgoCurioSlots.BACK)
						&& (slot.equals(EgoCurioSlots.LEFT_BACK) || slot.equals(EgoCurioSlots.RIGHT_BACK))) {
					tag(id).add(item);
				}
			}
		}

		var suitSlot = EgoCurioSlots.SUIT_IDENTIFIER;
		createSlot(suitSlot).size(1).order(SLOT_ORDER_START + EgoCurioSlots.ALL.size())
				.addCosmetic(false).dropRule(DropRule.ALWAYS_KEEP)
				.addValidator(EgoCurioSlots.TAG_VALIDATOR).addEntity(EntityType.PLAYER).addEntity(LcEntityTypes.FACILITY_EMPLOYEE.get());
		var suitTag = tag(suitSlot);
		for (var item : BuiltInRegistries.ITEM) {
			if (item instanceof EgoArmorSuitItem) {
				suitTag.add(item);
			}
		}
	}
}

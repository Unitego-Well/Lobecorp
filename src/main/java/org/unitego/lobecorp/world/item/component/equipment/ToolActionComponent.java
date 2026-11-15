package org.unitego.lobecorp.world.item.component.equipment;

import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.ItemAbility;

import java.util.List;
import java.util.Objects;

public record ToolActionComponent(Kind kind, int enchantability) implements IWeaponComponent {
	public ToolActionComponent {
		Objects.requireNonNull(kind);
	}

	private Item vanillaItem() {
		return switch (kind) {
			case SWORD -> Items.IRON_SWORD;
			case AXE -> Items.IRON_AXE;
		};
	}

	/// 使用原版剑／斧的构建规则；注册期不能读取其他 Item 尚未绑定的 components。
	public Item.Properties configure(Item.Properties properties) {
		properties.component(DataComponents.WEAPON, kind == Kind.SWORD
				? new Weapon(1) : new Weapon(2, Weapon.AXE_DISABLES_BLOCKING_FOR_SECONDS));
		if (kind == Kind.SWORD) {
			var blocks = BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.BLOCK);
			properties.component(DataComponents.TOOL, new Tool(List.of(
					Tool.Rule.minesAndDrops(HolderSet.direct(Blocks.COBWEB.builtInRegistryHolder()), 15),
					Tool.Rule.overrideSpeed(blocks.getOrThrow(BlockTags.SWORD_INSTANTLY_MINES), Float.MAX_VALUE),
					Tool.Rule.overrideSpeed(blocks.getOrThrow(BlockTags.SWORD_EFFICIENT), 1.5F)),
					1, 2, false));
		}

		return properties.enchantable(enchantability);
	}

	public InteractionResult useOn(UseOnContext context) {
		return kind == Kind.AXE ? Items.IRON_AXE.useOn(context) : InteractionResult.PASS;
	}

	public boolean canPerformAction(ItemInstance stack, ItemAbility ability) {
		return vanillaItem().canPerformAction(stack, ability);
	}

	public enum Kind {
		SWORD, AXE
	}
}

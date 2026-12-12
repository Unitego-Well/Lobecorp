package org.unitego.lobecorp.generator.tag;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.Tags;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.registry.world.item.EgoWeaponType;
import org.unitego.lobecorp.registry.world.tag.EquipmentItemTags;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorItem;

import java.util.concurrent.CompletableFuture;

public class ItemTagGenerator extends TagsProvider<Item> {
	public ItemTagGenerator(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
		super(output, Registries.ITEM, lookupProvider, Lobecorp.NAMESPACE);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		addArmorTags();
		addWeaponTags();
		addEquipmentTags();
	}

	private void addEquipmentTags() {
		tag(EquipmentItemTags.EGO_TOOL);
		tag(EquipmentItemTags.EGO)
				.addTag(EquipmentItemTags.EGO_ARMOUR)
				.addTag(EquipmentItemTags.EGO_WEAPON)
				.addTag(EquipmentItemTags.EGO_TOOL);
		tag(Tags.Items.TOOLS)
				.addTag(EquipmentItemTags.EGO_WEAPON)
				.addTag(EquipmentItemTags.EGO_TOOL)
				.addTag(EquipmentItemTags.SPECIAL)
				.addTag(EquipmentItemTags.REMOTE)
				.addTag(EquipmentItemTags.MELEE);
	}

	private void addArmorTags() {
		var armor = tag(EquipmentItemTags.EGO_ARMOUR);
		EgoArmorItems.SUITS.getEntries().forEach(entry -> armor.add(entry.getKey()));
		var chest = tag(ItemTags.CHEST_ARMOR);
		var legs = tag(ItemTags.LEG_ARMOR);
		var feet = tag(ItemTags.FOOT_ARMOR);
		var head = tag(ItemTags.HEAD_ARMOR);
		for (var armorEntry : EgoArmorItems.REGISTER.getEntries()) {
			if (!(armorEntry.get() instanceof EgoArmorItem item)) {
				continue;
			}

			armor.add(armorEntry.getKey());
			var target = switch (item.armorType()) {
				case CHESTPLATE -> chest;
				case LEGGINGS -> legs;
				case BOOTS -> feet;
				case HELMET -> head;
				default -> null;
			};
			if (target != null) {
				target.add(armorEntry.getKey());
			}
		}

		tag(Tags.Items.ARMORS)
				.addTag(EquipmentItemTags.EGO_ARMOUR);
	}

	private void addWeaponTags() {
		var weapons = tag(EquipmentItemTags.EGO_WEAPON);
		for (var weapon : EgoWeaponItems.REGISTER.getEntries()) {
			weapons.add(weapon.getKey());
		}
		for (var type : EgoWeaponType.values()) {
			var typeTag = tag(type.tag());
			for (var weapon : type.items()) {
				typeTag.add(weapon.getKey());
			}
		}
		tag(EquipmentItemTags.SPECIAL);
		tag(EquipmentItemTags.MELEE)
				.addTag(EquipmentItemTags.CUSTOM_RANGED)
				.addTag(EquipmentItemTags.KNIFE)
				.addTag(EquipmentItemTags.HAMMER)
				.addTag(EquipmentItemTags.FIST)
				.addTag(EquipmentItemTags.SPEAR)
				.addTag(EquipmentItemTags.MACE)
				.addTag(ItemTags.SWORDS);
		tag(EquipmentItemTags.GUN)
				.addTag(EquipmentItemTags.CANNON)
				.addTag(EquipmentItemTags.PISTOL)
				.addTag(EquipmentItemTags.RIFLE);
		tag(EquipmentItemTags.REMOTE)
				.addTag(EquipmentItemTags.CUSTOM_MELEE)
				.add(EgoWeaponItems.RED_EYES_TACHI.getKey())
				.addTag(Tags.Items.TOOLS_CROSSBOW)
				.addTag(Tags.Items.TOOLS_BOW)
				.addTag(EquipmentItemTags.GUN);

		// 来源没有 BOW 模板物品，保留空集合，不把其他远程武器补入弓分类。
		tag(ItemTags.BOW_ENCHANTABLE);
		tag(Tags.Items.TOOLS_BOW);
		tag(ItemTags.CROSSBOW_ENCHANTABLE).addTag(EquipmentItemTags.CROSSBOW);
		tag(Tags.Items.TOOLS_CROSSBOW).addTag(EquipmentItemTags.CROSSBOW);
		tag(ItemTags.AXES).addTag(EquipmentItemTags.AXE);
		tag(ItemTags.SWORDS)
				.add(EgoWeaponItems.COMPREHENSION_TETH.getKey())
				.add(EgoWeaponItems.COMPREHENSION_HE.getKey())
				.addTag(EquipmentItemTags.KNIFE);
		addMeleeEnchantmentTags();
		tag(ItemTags.BREAKS_DECORATED_POTS)
				.addTag(EquipmentItemTags.MELEE);
	}

	private void addMeleeEnchantmentTags() {
		// 26.1 的击退、抢夺直接消费此标签；锋利以它作为主要物品，并经 sharp_weapon 支持。
		// sharp_weapon -> melee_weapon，weapon -> sharp_weapon，fire_aspect -> melee_weapon 均由原版提供。
		tag(ItemTags.MELEE_WEAPON_ENCHANTABLE)
				.addTag(EquipmentItemTags.MELEE);
		// 横扫之刃独立消费 sweeping，原版只包含 swords，必须单独补入来源的剑附魔集合。
		tag(ItemTags.SWEEPING_ENCHANTABLE)
				.addTag(EquipmentItemTags.MELEE);
	}

	private TagAppender<ResourceKey<Item>, Item> tag(TagKey<Item> key) {
		return TagAppender.forBuilder(getOrCreateRawBuilder(key));
	}
}

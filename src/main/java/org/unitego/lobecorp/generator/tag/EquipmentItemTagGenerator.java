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
import net.neoforged.neoforge.registries.DeferredItem;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.item.EgoArmorItems;
import org.unitego.lobecorp.registry.world.item.EgoWeaponItems;
import org.unitego.lobecorp.registry.world.tag.EquipmentItemTags;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorItem;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class EquipmentItemTagGenerator extends TagsProvider<Item> {
	/// 按旧 DatagenItemTag 合并 KNIFE、HAMMER、FIST、SPEAR、MACE；AXE 不在该集合中。
	/// 旧远程自定义工厂实际登记为 MELEE，保留该来源差别，不用当前攻击组件反推分类。
	private static final List<DeferredItem<? extends Item>> MELEE = List.of(
			EgoWeaponItems.ENGULFING_DREAM,
			EgoWeaponItems.CHERRY_BLOSSOMS,
			EgoWeaponItems.SYRINX,
			EgoWeaponItems.IN_THE_NAME_OF_LOVE_AND_HATE,
			EgoWeaponItems.SOLEMN_LAMENT_BLACK,
			EgoWeaponItems.SOLEMN_LAMENT_WHITE,
			EgoWeaponItems.MAGIC_BULLET,
			EgoWeaponItems.FEATHER_OF_HONOR,
			EgoWeaponItems.PARADISE_LOST,
			EgoWeaponItems.SOUND_OF_A_STAR,
			EgoWeaponItems.PINK,
			EgoWeaponItems.ADORATION,
			EgoWeaponItems.WRIST_CUTTER,
			EgoWeaponItems.REGRET,
			EgoWeaponItems.LANTERN,
			EgoWeaponItems.LOGGING,
			EgoWeaponItems.LAMP,
			EgoWeaponItems.SO_CUTE,
			EgoWeaponItems.BEAR_PAWS,
			EgoWeaponItems.HORN,
			EgoWeaponItems.FRAGMENTS_FROM_SOMEWHERE,
			EgoWeaponItems.FROST_SPLINTER,
			EgoWeaponItems.HARVEST,
			EgoWeaponItems.GREEN_STEM,
			EgoWeaponItems.SPORE,
			EgoWeaponItems.HEAVEN,
			EgoWeaponItems.PENITENCE,
			EgoWeaponItems.WINGBEAT,
			EgoWeaponItems.RED_EYES,
			EgoWeaponItems.STANDARD_TRAINING_EGO,
			EgoWeaponItems.CHRISTMAS,
			EgoWeaponItems.DIFFRACTION);

	/// 旧近战自定义工厂实际登记为 REMOTE；赤瞳太刀虽调用 SWORDS 模板，最终也走此分支。
	private static final List<DeferredItem<? extends Item>> REMOTE = List.of(
			EgoWeaponItems.RED_EYES_TACHI,
			EgoWeaponItems.GRINDER_MK4,
			EgoWeaponItems.OUR_GALAXY,
			EgoWeaponItems.LIFE_FOR_A_DAREDEVIL,
			EgoWeaponItems.GAZE,
			EgoWeaponItems.PLEASURE,
			EgoWeaponItems.CRIMSON_SCAR,
			EgoWeaponItems.COBALT_SCAR,
			EgoWeaponItems.BLACK_SWAN,
			EgoWeaponItems.ECSTASY,
			EgoWeaponItems.THE_SWORD_SHARPENED_WITH_TEARS,
			EgoWeaponItems.DISCORD,
			EgoWeaponItems.MOONLIGHT,
			EgoWeaponItems.AMITA,
			EgoWeaponItems.MIMICRY,
			EgoWeaponItems.JUSTITIA,
			EgoWeaponItems.TWILIGHT,
			EgoWeaponItems.GOLD_RUSH,
			EgoWeaponItems.SMILE,
			EgoWeaponItems.CENSORED);

	/// GUN 只合并来源的 CANNON、PISTOL、RIFLE；特殊远程工厂不自动归枪。
	private static final List<DeferredItem<? extends Item>> GUN = List.of(
			EgoWeaponItems.FOURTH_MATCH_FLAME,
			EgoWeaponItems.HARMONY,
			EgoWeaponItems.EXUVIAE,
			EgoWeaponItems.SODA,
			EgoWeaponItems.SOLITUDE,
			EgoWeaponItems.BEAK,
			EgoWeaponItems.TODAY_IS_EXPRESSION,
			EgoWeaponItems.TOUGH,
			EgoWeaponItems.LAETITIA,
			EgoWeaponItems.HORNET);

	private static final List<DeferredItem<? extends Item>> CROSSBOWS = List.of(
			EgoWeaponItems.SCREAMING_WEDGE,
			EgoWeaponItems.FAINT_AROMA,
			EgoWeaponItems.HYPOCRISY);

	/// 来源将 KNIFE 并入 SWORDS；赤瞳太刀的自定义工厂未实际加入来源 SWORDS 集合。
	private static final List<DeferredItem<? extends Item>> SWORDS = List.of(
			EgoWeaponItems.COMPREHENSION_TETH,
			EgoWeaponItems.COMPREHENSION_HE,
			EgoWeaponItems.WRIST_CUTTER);

	public EquipmentItemTagGenerator(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
		super(output, Registries.ITEM, lookupProvider, Lobecorp.NAMESPACE);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		addEquipmentTags();
		addArmorTags();
		addWeaponTags();
	}

	private void addEquipmentTags() {
		var weapons = tag(EquipmentItemTags.EGO_WEAPON);
		for (var weapon : EgoWeaponItems.REGISTER.getEntries()) {
			weapons.add(weapon.getKey());
		}

		// 来源 EGO_TOOL、SPECIAL 无已登记成员，仍生成空标签供原层级引用。
		tag(EquipmentItemTags.EGO_TOOL);
		tag(EquipmentItemTags.SPECIAL);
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
		addItems(EquipmentItemTags.MELEE, MELEE);
		tag(EquipmentItemTags.MELEE)
				.addTag(ItemTags.SWORDS);
		addItems(EquipmentItemTags.GUN, GUN);
		addItems(EquipmentItemTags.REMOTE, REMOTE);
		tag(EquipmentItemTags.REMOTE)
				.addTag(Tags.Items.TOOLS_CROSSBOW)
				.addTag(Tags.Items.TOOLS_BOW)
				.addTag(EquipmentItemTags.GUN);

		// 来源没有 BOW 模板物品，保留空集合，不把其他远程武器补入弓分类。
		tag(ItemTags.BOW_ENCHANTABLE);
		tag(Tags.Items.TOOLS_BOW);
		addItems(ItemTags.CROSSBOW_ENCHANTABLE, CROSSBOWS);
		addItems(Tags.Items.TOOLS_CROSSBOW, CROSSBOWS);
		tag(ItemTags.AXES)
				.add(EgoWeaponItems.SANGUINE_DESIRE.getKey());
		addItems(ItemTags.SWORDS, SWORDS);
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

	private void addItems(TagKey<Item> key, List<DeferredItem<? extends Item>> items) {
		var appender = tag(key);
		for (var item : items) {
			appender.add(item.getKey());
		}
	}

	private TagAppender<ResourceKey<Item>, Item> tag(TagKey<Item> key) {
		return TagAppender.forBuilder(getOrCreateRawBuilder(key));
	}
}

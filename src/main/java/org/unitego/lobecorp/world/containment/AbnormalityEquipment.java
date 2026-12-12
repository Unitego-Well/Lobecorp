package org.unitego.lobecorp.world.containment;

import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;
import org.unitego.lobecorp.world.item.curio.EgoCurioItem;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorItem;
import org.unitego.lobecorp.world.item.equipment.armor.EgoArmorSuitItem;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class AbnormalityEquipment {
	public static final AbnormalityEquipment EMPTY = new AbnormalityEquipment(List.of(), List.of(), List.of(), List.of());

	private final List<Identifier> weapons;
	private final List<Identifier> armorPieces;
	private final List<Identifier> armorSuits;
	private final List<Identifier> curios;

	public AbnormalityEquipment(List<Identifier> weapons, List<Identifier> armorPieces,
	                           List<Identifier> armorSuits, List<Identifier> curios) {
		this.weapons = List.copyOf(weapons);
		this.armorPieces = List.copyOf(armorPieces);
		this.armorSuits = List.copyOf(armorSuits);
		this.curios = List.copyOf(curios);
	}

	public List<Identifier> weapons() {
		return weapons;
	}

	public List<Identifier> armorPieces() {
		return armorPieces;
	}

	public List<Identifier> armorSuits() {
		return armorSuits;
	}

	public List<Identifier> curios() {
		return curios;
	}

	public Set<String> invalidItems() {
		var invalid = new LinkedHashSet<String>();
		check(invalid, "weapons", weapons, IEgoWeapon.class);
		check(invalid, "armor_pieces", armorPieces, EgoArmorItem.class);
		check(invalid, "armor_suits", armorSuits, EgoArmorSuitItem.class);
		check(invalid, "curios", curios, EgoCurioItem.class);
		return Set.copyOf(invalid);
	}

	private static void check(Set<String> invalid, String group, List<Identifier> ids, Class<?> category) {
		for (var id : ids) {
			if (BuiltInRegistries.ITEM.getOptional(id).filter(category::isInstance).isEmpty()) {
				invalid.add(group + "/" + id);
			}
		}
	}
}

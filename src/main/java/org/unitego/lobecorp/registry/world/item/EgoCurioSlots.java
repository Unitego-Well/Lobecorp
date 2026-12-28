package org.unitego.lobecorp.registry.world.item;

import net.minecraft.resources.Identifier;

import java.util.List;

public interface EgoCurioSlots {
	String HEADWEAR = "headwear";
	String HEAD = "head";
	String HINDBRAIN = "hindbrain";
	String EYE = "eye";
	String FACE = "face";
	String CHEEK = "cheek";
	String MASK = "mask";
	String MOUTH = "mouth";
	String NECK = "neck";
	String BROOCH = "brooch";
	String HAND = "hand";
	String GLOVE = "glove";
	String LEFT_BACK = "left_back";
	String RIGHT_BACK = "right_back";
	String BACK = "back";
	String PREFIX = "ego_curios_";
	String SUIT_IDENTIFIER = org.unitego.egoequipment.api.SuitSlot.ID;
	String IDENTIFIER_TRANSLATION_PREFIX = "curios.identifier.";
	String MODIFIER_TRANSLATION_PREFIX = "curios.modifiers.";
	Identifier TAG_VALIDATOR = Identifier.fromNamespaceAndPath("curios", "tag");
	List<String> ALL = List.of(HEADWEAR, HEAD, HINDBRAIN, EYE, FACE, CHEEK, MASK, MOUTH, NECK, BROOCH,
			HAND, GLOVE, LEFT_BACK, RIGHT_BACK);

	static String identifier(String slot) {
		return PREFIX + slot;
	}

	static String identifierTranslation(String slot) {
		return IDENTIFIER_TRANSLATION_PREFIX + identifier(slot);
	}

	static String modifierTranslation(String slot) {
		return MODIFIER_TRANSLATION_PREFIX + identifier(slot);
	}
}

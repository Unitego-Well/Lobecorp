package org.unitego.lobecorp.client.item.tooltip;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.common.util.AttributeTooltipContext;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.registry.translation.EgoEquipmentTranslationKeys;
import org.unitego.lobecorp.registry.translation.EquipmentMigrationTranslationKeys;
import org.unitego.lobecorp.registry.world.entity.LcAttributes;
import org.unitego.lobecorp.world.entity.attribute.BasicAttribute;
import org.unitego.lobecorp.world.item.component.EquipmentPending;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ItemAttributeTooltipTest {
	private static final BasicAttribute HEALTH = new BasicAttribute("attribute.name.max_health", 20);

	private static List<Component> render(List<Component> original) {
		return render(original, Operation.ADD_VALUE, 10);
	}

	private static List<Component> render(List<Component> original, Operation lastOperation, double lastAmount) {
		var collected = new ItemAttributeTooltip();
		var context = collected.context(AttributeTooltipContext.of(null, TooltipContext.EMPTY, TooltipDisplay.DEFAULT, TooltipFlag.NORMAL));
		var last = original.getLast();
		for (var line : original) {
			if (line.getContents() instanceof TranslatableContents title
					&& title.getKey().startsWith("neoforge.modifier.")) {
				context.trackModifier(line, HEALTH, new AttributeModifier(Identifier.withDefaultNamespace("test"),
						line == last ? lastAmount : 10, line == last ? lastOperation : Operation.ADD_VALUE));
			}
			collected.accept(line);
		}
		var output = new ArrayList<Component>();
		collected.appendTo(output::add);
		return output;
	}

	@Test
	public void unknownExtensionPreventsPartialMerge() {
		var value = Component.translatable("neoforge.modifier.plus", "+10", "health");
		var original = List.<Component>of(Component.translatable("item.modifiers.mainhand"), value,
				Component.literal("third-party extension"), Component.empty(),
				Component.translatable("item.modifiers.offhand"), value, Component.empty());
		assertEquals(original, render(original));
	}

	@Test
	public void duplicateHeadersRemainUntouched() {
		var value = Component.translatable("neoforge.modifier.plus", "+10", "health");
		var original = List.<Component>of(Component.translatable("item.modifiers.mainhand"), value, Component.empty(),
				Component.translatable("item.modifiers.mainhand"), value, Component.empty(),
				Component.translatable("item.modifiers.offhand"), value, Component.empty());
		assertEquals(original, render(original));
	}

	@Test
	public void equalBackSectionsMergeWithoutRemovingFooter() {
		var name = Component.literal("失乐园");
		var footer = Component.literal("ego_curios:paradise_lost_curios");
		var value = Component.translatable("neoforge.modifier.plus", "+10", Component.translatable(HEALTH.getDescriptionId()));
		var tooltip = new ArrayList<Component>(List.of(name, Component.empty(),
				Component.translatable("curios.modifiers.ego_curios_left_back"), value, Component.empty(),
				Component.translatable("curios.modifiers.ego_curios_right_back"), value.copy(), Component.empty(), footer));
		var slots = ComponentUtils.formatList(List.of(Component.translatable("curios.identifier.ego_curios_left_back"),
				Component.translatable("curios.identifier.ego_curios_right_back")),
				Component.translatable(EgoEquipmentTranslationKeys.SLOT_SEPARATOR));
		var heading = Component.translatable(EgoEquipmentTranslationKeys.WHEN_IN_SLOTS, slots);
		assertEquals(List.of(name, Component.empty(), heading, value, Component.empty(), footer), render(tooltip));
	}

	@Test
	public void handsMergeOnlyWhenAttributeAndValueMatch() {
		var main = Component.translatable("item.modifiers.mainhand");
		var off = Component.translatable("item.modifiers.offhand");
		var mainSpeed = Component.translatable("neoforge.modifier.take", "-3.5", "主手攻击速度");
		var offSpeed = Component.translatable("neoforge.modifier.take", "-3.5", "副手攻击速度");
		var original = List.<Component>of(Component.empty(), main, mainSpeed, Component.empty(), off, offSpeed);
		assertEquals(original, render(original));
		var equalHands = List.<Component>of(Component.empty(), main, mainSpeed, Component.empty(), off, mainSpeed.copy());
		assertEquals(List.of(Component.empty(), Component.translatable(EgoEquipmentTranslationKeys.MAIN_OFF_HAND), mainSpeed), render(equalHands));
		assertEquals(equalHands, render(equalHands, Operation.ADD_MULTIPLIED_TOTAL, 10));
		assertEquals(equalHands, render(equalHands, Operation.ADD_VALUE, 10.001));
	}

	@Test
	public void sharedModifierMergesWhileDistinctRowsStayInTheirSlots() {
		var main = Component.translatable("item.modifiers.mainhand");
		var off = Component.translatable("item.modifiers.offhand");
		var shared = Component.translatable("neoforge.modifier.plus", "10", "health");
		var mainExtra = Component.translatable("neoforge.modifier.plus", "3", "main only");
		var offExtra = Component.translatable("neoforge.modifier.plus", "4", "off only");
		var original = List.<Component>of(Component.empty(), main, shared, mainExtra,
				Component.empty(), off, shared.copy(), offExtra);
		var heading = Component.translatable(EgoEquipmentTranslationKeys.MAIN_OFF_HAND);
		assertEquals(List.of(Component.empty(), main, mainExtra, Component.empty(), heading, shared,
				Component.empty(), off, offExtra), render(original));
	}

	@Test
	public void matchingModifierMergesAcrossArmorAndCurioSlots() {
		var head = Component.translatable("item.modifiers.head");
		var saddle = Component.translatable("item.modifiers.saddle");
		var ring = Component.translatable("curios.modifiers.ring");
		var shared = Component.translatable("neoforge.modifier.plus", "10", "health");
		var original = List.<Component>of(Component.empty(), head, shared, Component.empty(), saddle, shared.copy(),
				Component.empty(), ring, shared.copy());
		var slots = ComponentUtils.formatList(List.of(Component.translatable(EgoEquipmentTranslationKeys.SLOT_HEAD),
						Component.translatable(EgoEquipmentTranslationKeys.SLOT_SADDLE), Component.translatable("curios.identifier.ring")),
				Component.translatable(EgoEquipmentTranslationKeys.SLOT_SEPARATOR));
		assertEquals(List.of(Component.empty(), Component.translatable(EgoEquipmentTranslationKeys.WHEN_IN_SLOTS, slots), shared),
				render(original));
	}

	@Test
	public void overlappingArmorGroupsKeepBothModifiers() {
		var shared = Component.translatable("neoforge.modifier.plus", "10", "health");
		var original = List.<Component>of(Component.empty(), Component.translatable("item.modifiers.head"), shared,
				Component.empty(), Component.translatable("item.modifiers.armor"), shared.copy());
		assertEquals(original, render(original));
	}

	@Test
	public void equalHandAttackAttributesJoinOneSection() {
		var collected = new ItemAttributeTooltip();
		var context = collected.context(AttributeTooltipContext.of(null, TooltipContext.EMPTY, TooltipDisplay.DEFAULT, TooltipFlag.NORMAL));
		var mainSpeed = LcAttributes.ATTACK_SPEED_MAIN_HAND.value();
		var offSpeed = LcAttributes.ATTACK_SPEED_OFF_HAND.value();
		var mainDamage = LcAttributes.ATTACK_DAMAGE_MAIN_HAND.value();
		var offDamage = LcAttributes.ATTACK_DAMAGE_OFF_HAND.value();
		var speedModifier = new AttributeModifier(Identifier.withDefaultNamespace("speed"), -3.5, Operation.ADD_VALUE);
		var damageModifier = new AttributeModifier(Identifier.withDefaultNamespace("damage"), 2, Operation.ADD_VALUE);
		var main = Component.translatable("neoforge.modifier.take", "-3.5", Component.translatable(mainSpeed.getDescriptionId()));
		var off = Component.translatable("neoforge.modifier.take", "-3.5", Component.translatable(offSpeed.getDescriptionId()));
		var mainDamageLine = Component.translatable("neoforge.modifier.plus", "2", Component.translatable(mainDamage.getDescriptionId()));
		var offDamageLine = Component.translatable("neoforge.modifier.plus", "2", Component.translatable(offDamage.getDescriptionId()));
		context.trackModifier(main, mainSpeed, speedModifier);
		context.trackModifier(off, offSpeed, speedModifier);
		context.trackModifier(mainDamageLine, mainDamage, damageModifier);
		context.trackModifier(offDamageLine, offDamage, damageModifier);
		List.<Component>of(Component.empty(), Component.translatable("item.modifiers.mainhand"), mainDamageLine, main,
						Component.empty(), Component.translatable("item.modifiers.offhand"), offDamageLine, off)
				.forEach(collected);
		var output = new ArrayList<Component>();
		collected.appendTo(output::add);
		var speed = Component.translatable("neoforge.modifier.take", "-3.5",
				Component.translatable(Attributes.ATTACK_SPEED.value().getDescriptionId()));
		var damage = Component.translatable("neoforge.modifier.plus", "2",
				Component.translatable(Attributes.ATTACK_DAMAGE.value().getDescriptionId()));
		assertEquals(List.of(Component.empty(), Component.translatable(EgoEquipmentTranslationKeys.MAIN_OFF_HAND), damage, speed), output);
	}

	@Test
	public void solemnConfirmationDoesNotProduceALine() {
		var lines = new ArrayList<Component>();
		new EquipmentPending(List.of(EquipmentMigrationTranslationKeys.HITSCAN_TARGET_ORDER)).addToTooltip(lines::add);
		assertEquals(List.of(), lines);
	}
}

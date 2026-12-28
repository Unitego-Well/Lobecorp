package org.unitego.lobecorp.client.hud.weapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.item.ItemHands;
import org.unitego.lobecorp.client.hud.AbstractHud;
import org.unitego.lobecorp.config.client.WeaponHintConfig;
import org.unitego.lobecorp.registry.translation.WeaponHintTranslationKeys;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.util.entity.skill.WeaponSkillUtil;
import org.unitego.lobecorp.world.entity.skill.MultiStageSkill;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.weapon.SuspendedBellParameters;
import org.unitego.lobecorp.world.item.component.ItemSkillEntry;
import org.unitego.lobecorp.world.item.component.ItemSkills;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.item.operation.IItemOperations;
import org.unitego.lobecorp.world.item.operation.ItemOperation;
import org.unitego.lobecorp.world.item.operation.ItemOperationHint;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;

public class WeaponSkillHintsHud extends AbstractHud {
	public static final Identifier ID = Lobecorp.id("weapon_skill_hints");
	public static final WeaponSkillHintsHud INSTANCE = new WeaponSkillHintsHud();
	private static final int MARGIN = 8;
	private static final int LINE_HEIGHT = 12;
	private static final int MAX_ROWS = 12;

	private static int configuredCooldown(IEntitySkill<?> skill) {
		return skill.logic() instanceof MultiStageSkill<?> && skill instanceof ConfiguredSkill<?> configured
				? configured.settings().sequenceCooldown() : skill.cooldownTicks();
	}

	private static Component actionText(Minecraft minecraft, Player player, InteractionHand hand, ItemOperationHint hint) {
		var keys = Component.empty();
		if (hint.heldOperation() != null) {
			keys.append(keyName(minecraft, hint.heldOperation())).append("+");
		}

		var key = keyName(minecraft, hint.operation());
		keys.append(key);
		var suffix = Language.getInstance().getOrDefault(WeaponHintTranslationKeys.KEY_SUFFIX);
		if (!suffix.isEmpty() && !key.getString().endsWith(suffix)) {
			keys.append(suffix);
		}

		var label = hint.label();
		var skill = hint.skill();
		if (skill != null) {
			label = registeredName(skill, label);
		}

		var text = Component.translatable(switch (hint.phase()) {
			case LONG_PRESS -> WeaponHintTranslationKeys.LONG;
			case RELEASE -> WeaponHintTranslationKeys.RELEASE;
			default -> WeaponHintTranslationKeys.SHORT;
		}, keys).append(" ").append(label);
		if (skill != null && skill.logic() instanceof MultiStageSkill<?> sequence && sequence.stageCount() > 1) {
			int total = sequence.stageCount();
			var item = player.getItemInHand(hand).getItem();
			var entry = IEgoWeapon.provider(item) instanceof IEgoWeapon weapon ? WeaponSkillUtil.boundEntry(weapon, skill) : null;
			var runtime = entry != null && IEgoWeapon.provider(item) instanceof IEgoWeapon weapon
					? WeaponSkillUtil.activeEntry(player, weapon, hand, entry.id()) : null;
			var stages = runtime == null
					? Component.translatable(WeaponHintTranslationKeys.STAGE_COUNT, total)
					: Component.translatable(WeaponHintTranslationKeys.NEXT, Math.min(total, runtime.sequenceStage() + 2), total);
			text.append(" ").append(stages);
		}

		return text;
	}

	private static Component keyName(Minecraft minecraft, ItemOperation operation) {
		return (operation == ItemOperation.ATTACK ? minecraft.options.keyAttack : minecraft.options.keyUse)
				.getTranslatedKeyMessage();
	}

	private static Component registeredName(IEntitySkill<?> skill, Component fallback) {
		var key = skill.definition().id().toLanguageKey("entity_skill");
		return Language.getInstance().has(key) ? Component.translatable(key) : fallback;
	}

	@Override
	protected void renderContent(GuiGraphicsExtractor graphics, float x, float y, float width, float height) {
		var minecraft = Minecraft.getInstance();
		var player = minecraft.player;
		if (player == null || minecraft.screen != null) {
			return;
		}

		boolean showSkills = WeaponHintConfig.SKILLS.get();
		boolean showCombos = WeaponHintConfig.COMBOS.get();
		var skills = new LinkedHashSet<Line>();
		var combos = new LinkedHashMap<Component, Boolean>();
		for (var hand : InteractionHand.values()) {
			if (!ItemHands.canUse(player, hand)) {
				continue;
			}

			var stack = player.getItemInHand(hand);
			if (showSkills) {
				var data = stack.getOrDefault(LcDataComponents.ITEM_SKILLS, ItemSkills.EMPTY);
				var itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
				data.entries().forEach(entry -> entry.resolve(itemId).ifPresent(skill -> {
					int cooldown = EntitySkillUtil.cooldownTicks(player, skill);
					boolean primary = entry.id().equals(ItemSkills.PRIMARY) && IEgoWeapon.provider(stack.getItem()) instanceof IEgoWeapon weapon
							&& skill.definition() == weapon.attackSkill().definition();
					if (skill.isBasicAttack() || primary
							|| configuredCooldown(skill) <= 0 && cooldown <= 0) {
						return;
					}

					var name = name(entry, skill);
					var text = cooldown > 0 ? Component.translatable(WeaponHintTranslationKeys.COOLDOWN, name,
							String.format(Locale.ROOT, "%.1f", cooldown / 20.0)) : name;
					skills.add(new Line(text, cooldown > 0 ? 0xffaaaaaa : 0xffe8d9a4));
				}));
			}

			if (showCombos && IItemOperations.source(stack.getItem()) instanceof IItemOperations item) {
				for (var hint : item.hints(player, hand)) {
					combos.merge(actionText(minecraft, player, hand, hint), hint.available(), Boolean::logicalOr);
				}
			}
		}

		panel(graphics, skills, false);
		panel(graphics, combos.entrySet().stream()
				.map(hint -> new Line(hint.getKey(), hint.getValue() ? 0xffdce9ed : 0xff888888))
				.toList(), true);
	}

	private static Component name(ItemSkillEntry entry, IEntitySkill<?> skill) {
		if (skill instanceof ConfiguredSkill<?> configured) {
			var key = configured.configuration(SuspendedBellParameters.class)
					.map(parameters -> WeaponHintTranslationKeys.ACTIONS.get(parameters.motion()));
			if (key.isPresent()) {
				return Component.translatable(key.get());
			}
		}
		var id = entry.id();
		var label = id.equals(ItemSkills.PRIMARY) ? WeaponHintTranslationKeys.PRIMARY
				: id.equals(ItemSkills.SECONDARY) ? WeaponHintTranslationKeys.SECONDARY
				: id.equals(ItemSkills.AIM) ? WeaponHintTranslationKeys.AIM : WeaponHintTranslationKeys.UNKNOWN;
		var fallback = Component.translatable(label, id.toString());
		return registeredName(skill, fallback);
	}

	private static void panel(GuiGraphicsExtractor graphics, Collection<Line> lines, boolean right) {
		if (lines.isEmpty()) {
			return;
		}
		var font = Minecraft.getInstance().font;
		int panelWidth = Math.max(32, Math.min(220, (graphics.guiWidth() - 36) / 2));
		int count = Math.min(Math.min(MAX_ROWS, lines.size()), Math.max(1, (graphics.guiHeight() - 80) / LINE_HEIGHT));
		int left = right ? graphics.guiWidth() - MARGIN - panelWidth : MARGIN;
		int top = Math.max(MARGIN, graphics.guiHeight() - 64 - count * LINE_HEIGHT);
		var rows = lines.iterator();
		for (int index = 0; index < count; index++) {
			var line = rows.next();
			var text = font.substrByWidth(line.text(), panelWidth);
			int textX = right ? left + panelWidth - font.width(text) : left;
			graphics.text(font, text.getString(), textX, top + index * LINE_HEIGHT, line.color(), true);
		}
	}

	@Override
	protected void onSessionChanged() {
	}

	private record Line(Component text, int color) {
	}
}

package org.unitego.lobecorp.client.hud.weapon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.hud.AbstractHud;
import org.unitego.lobecorp.config.client.WeaponHintConfig;
import org.unitego.lobecorp.registry.translation.WeaponHintTranslationKeys;
import org.unitego.lobecorp.registry.world.item.LcDataComponents;
import org.unitego.lobecorp.util.entity.skill.EntitySkillUtil;
import org.unitego.lobecorp.world.entity.skill.MultiStageSkill;
import org.unitego.lobecorp.world.entity.skill.ConfiguredSkill;
import org.unitego.lobecorp.world.entity.skill.IEntitySkill;
import org.unitego.lobecorp.world.entity.skill.equipment.SuspendedBellParameters;
import org.unitego.lobecorp.world.item.component.ItemSkillEntry;
import org.unitego.lobecorp.world.item.component.ItemSkills;
import org.unitego.lobecorp.world.item.operation.IItemOperations;
import org.unitego.lobecorp.world.item.operation.ItemOperation;

import java.util.ArrayList;
import java.util.List;

public class WeaponSkillHintsHud extends AbstractHud {
	public static final net.minecraft.resources.Identifier ID = Lobecorp.id("weapon_skill_hints");
	public static final WeaponSkillHintsHud INSTANCE = new WeaponSkillHintsHud();
	private static final int MARGIN = 8;
	private static final int LINE_HEIGHT = 12;
	private static final int MAX_ROWS = 12;

	@Override
	protected void renderContent(GuiGraphicsExtractor graphics, float x, float y, float width, float height) {
		var minecraft = Minecraft.getInstance();
		var player = minecraft.player;
		if (player == null || minecraft.screen != null) {
			return;
		}
		var skills = new ArrayList<Line>();
		var combos = new ArrayList<Line>();
		for (var hand : InteractionHand.values()) {
			var stack = player.getItemInHand(hand);
			var data = stack.getOrDefault(LcDataComponents.ITEM_SKILLS, ItemSkills.EMPTY);
			data.entries().limit(MAX_ROWS).forEach(entry -> entry.resolve(
					net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem())).ifPresent(skill -> {
				if (skill.isBasicAttack() || entry.id().getPath().equals("primary")) {
					return;
				}
				int cooldown = EntitySkillUtil.cooldownTicks(player, skill);
				var name = name(entry, skill);
				skills.add(new Line(cooldown > 0 ? Component.translatable(WeaponHintTranslationKeys.COOLDOWN,
						name, cooldown / 20.0) : name, cooldown > 0 ? 0xffaaaaaa : 0xffe8d9a4));
			}));
			if (stack.getItem() instanceof IItemOperations item) {
				for (var hint : item.hints(player, hand)) {
					var key = hint.operation() == ItemOperation.ATTACK ? minecraft.options.keyAttack
							: minecraft.options.keyUse;
					var label = Component.translatable(switch (hint.phase()) {
						case LONG_PRESS -> WeaponHintTranslationKeys.LONG;
						case RELEASE -> WeaponHintTranslationKeys.RELEASE;
						default -> WeaponHintTranslationKeys.SHORT;
					}, key.getTranslatedKeyMessage()).append(" · ").append(hint.label());
					combos.add(new Line(label, hint.available() ? 0xffdce9ed : 0xff888888));
				}
			}
		}
		for (var runtime : EntitySkillUtil.getActiveSkills(player)) {
			if (runtime.skill().logic() instanceof MultiStageSkill<?> sequence) {
				combos.add(new Line(Component.translatable(WeaponHintTranslationKeys.NEXT,
						Math.min(sequence.stageCount(), runtime.sequenceStage() + 2), sequence.stageCount()), 0xffe8d9a4));
			}
		}
		if (WeaponHintConfig.SKILLS.get()) {
			panel(graphics, skills, false);
		}
		if (WeaponHintConfig.COMBOS.get()) {
			panel(graphics, combos, true);
		}
	}

	private static Component name(ItemSkillEntry entry, IEntitySkill<?> skill) {
		if (skill instanceof ConfiguredSkill<?> configured) {
			var key = configured.configuration(SuspendedBellParameters.class)
					.map(parameters -> WeaponHintTranslationKeys.ACTIONS.get(parameters.motion()));
			if (key.isPresent()) {
				return Component.translatable(key.get());
			}
		}
		return Component.translatable(switch (entry.id().getPath()) {
			case "primary" -> WeaponHintTranslationKeys.PRIMARY;
			case "secondary" -> WeaponHintTranslationKeys.SECONDARY;
			case "aim" -> WeaponHintTranslationKeys.AIM;
			default -> WeaponHintTranslationKeys.UNKNOWN;
		}, entry.id().getPath());
	}

	private static void panel(GuiGraphicsExtractor graphics, List<Line> lines, boolean right) {
		if (lines.isEmpty()) {
			return;
		}
		var font = Minecraft.getInstance().font;
		int panelWidth = Math.max(32, Math.min(220, (graphics.guiWidth() - 36) / 2));
		int count = Math.min(Math.min(MAX_ROWS, lines.size()), Math.max(1, (graphics.guiHeight() - 80) / LINE_HEIGHT));
		int left = right ? graphics.guiWidth() - MARGIN - panelWidth : MARGIN;
		int top = Math.max(MARGIN, graphics.guiHeight() - 64 - count * LINE_HEIGHT);
		for (int index = 0; index < count; index++) {
			var line = lines.get(index);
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

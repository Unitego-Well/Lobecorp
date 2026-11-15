package org.unitego.lobecorp.client.jade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.jade.LcEntityDataProvider;
import org.unitego.lobecorp.registry.translation.JadeTranslationKeys;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.JadeUI;

import java.util.Locale;

public enum LcEntityComponentProvider implements IEntityComponentProvider {
	INSTANCE;

	@Override
	public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
		var data = accessor.getServerData().getCompound(LcEntityDataProvider.DATA_KEY).orElse(null);
		if (data == null) {
			return;
		}

		int levelId = data.getIntOr("danger_level", -1);
		for (var level : DangerLevel.values()) {
			if (level.getId() == levelId) {
				tooltip.add(Math.min(1, tooltip.size()),
						Component.literal(level.name()).withColor(level.rgb()));
				break;
			}
		}

		if (data.contains(LcDamageType.PHYSICS.name())) {
			tooltip.add(Component.translatable(JadeTranslationKeys.RESISTANCES));
			for (var type : LcDamageType.values()) {
				var icon = Lobecorp.id("jade/" + type.name().toLowerCase(Locale.ROOT));
				tooltip.add(JadeUI.sprite(icon, 8, 8));
				tooltip.append(Component.translatable(label(type),
						String.format(Locale.ROOT, "%.2f", data.getDoubleOr(type.name(), 0))).withColor(color(type)));
			}
		}

		resource(tooltip, data, "rationality", "max_rationality", JadeTranslationKeys.RATIONALITY, 0xFFFFFF);
		resource(tooltip, data, "soul", "max_soul", JadeTranslationKeys.SOUL, 0x55FFFF);
	}

	@Override
	public Identifier getUid() {
		return LcEntityDataProvider.UID;
	}

	private static void resource(ITooltip tooltip, CompoundTag data, String current, String maximum,
	                             String label, int color) {
		if (!data.contains(maximum)) {
			return;
		}

		tooltip.add(Component.translatable(label,
				String.format(Locale.ROOT, "%.2f", data.getFloatOr(current, 0)),
				String.format(Locale.ROOT, "%.2f", data.getFloatOr(maximum, 0))).withColor(color));
	}

	private static String label(LcDamageType type) {
		return switch (type) {
			case PHYSICS -> JadeTranslationKeys.PHYSICS;
			case SPIRIT -> JadeTranslationKeys.SPIRIT;
			case EROSION -> JadeTranslationKeys.EROSION;
			case THE_SOUL -> JadeTranslationKeys.THE_SOUL;
		};
	}

	private static int color(LcDamageType type) {
		return switch (type) {
			case PHYSICS -> 0xFF5555;
			case SPIRIT -> 0xFFFFFF;
			case EROSION -> 0xAA00AA;
			case THE_SOUL -> 0x55FFFF;
		};
	}
}

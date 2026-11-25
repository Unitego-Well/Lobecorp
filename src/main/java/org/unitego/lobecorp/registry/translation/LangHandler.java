package org.unitego.lobecorp.registry.translation;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.data.loading.DatagenModLoader;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;

import java.util.HashMap;
import java.util.Collections;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

public class LangHandler {
	/// 按模组命名空间和语言代码保存的数据生成翻译集。
	private static final Map<String, Map<String, LangSet>> MOD_LANG_MAP = new HashMap<>();
	/// 美式英语语言代码。
	public static final String EN_US = "en_us";
	/// 简体中文语言代码。
	public static final String ZH_CN = "zh_cn";

	public static String getConfigTranslation(String modId, String... keys) {
		var builder = new StringBuilder(modId + ".configuration");

		for (String key : keys) {
			builder.append(".").append(key);
		}

		return builder.toString();
	}

	public static String translationKey(String prefix, String... suffix) {
		return prefix + "." + Lobecorp.NAMESPACE
				+ (suffix.length > 0 ? "." + String.join(".", suffix) : "");
	}

	public static LangSet getLang(String namespace, String lang) {
		return MOD_LANG_MAP.computeIfAbsent(namespace, _ -> new HashMap<>()).computeIfAbsent(lang, _ -> new LangSet());
	}

	public static void creates(String namespace, String enUs, String zhCn, BiConsumer<LangSet, String> unaryOperator) {
		create(namespace, EN_US, enUs, unaryOperator);
		create(namespace, ZH_CN, zhCn, unaryOperator);
	}

	public static void creates(DeferredRegister<?> register, String enUs, String zhCn, BiConsumer<LangSet, String> unaryOperator) {
		creates(register.getNamespace(), enUs, zhCn, unaryOperator);
	}

	public static void create(DeferredRegister<?> register, String lang, String txt, BiConsumer<LangSet, String> unaryOperator) {
		create(register.getNamespace(), lang, txt, unaryOperator);
	}

	public static String create(String namespace, String lang, String key) {
		create(namespace, lang, key, (langSet, txt) -> langSet.add(key, txt));
		return key;
	}

	public static String creates(String namespace, String key, String enUs, String zhCn) {
		creates(namespace, enUs, zhCn, (langSet, txt) -> langSet.add(key, txt));
		return key;
	}

	public static void create(String namespace, String lang, String txt, BiConsumer<LangSet, String> unaryOperator) {
		if (LangHandler.isDataGen()) {
			unaryOperator.accept(LangHandler.getLang(namespace, lang), txt);
		}
	}

	public static LangSet getEnUsLang(String namespace) {
		return getLang(namespace, EN_US);
	}

	public static LangSet getZhCnLang(String namespace) {
		return getLang(namespace, ZH_CN);
	}

	public static boolean isDataGen() {
		return DatagenModLoader.isRunningDataGen();
	}

	public static class LangSet {
		private final Map<Supplier<? extends MobEffect>, String> mobEffects = new HashMap<>();
		private final Map<Supplier<? extends Attribute>, String> attributes = new HashMap<>();
		private final Map<Supplier<? extends SoundEvent>, String> soundEvents = new HashMap<>();
		private final Map<Supplier<? extends Item>, String> items = new HashMap<>();
		private final Map<Supplier<? extends Block>, String> blocks = new HashMap<>();
		private final Map<Supplier<? extends EntityType<?>>, String> entityTypes = new HashMap<>();
		private final Map<TagKey<?>, String> tagKeys = new HashMap<>();
		private final Map<String, String> map = new HashMap<>();

		private static <K> void registerText(Map<K, String> translations, K key, String text) {
			var previous = translations.putIfAbsent(key, text);
			if (previous != null && !previous.equals(text)) {
				throw new IllegalStateException("翻译键存在不同文案：" + key + "（" + previous + " / " + text + "）");
			}
		}

		public Map<String, String> translations() {
			return Collections.unmodifiableMap(map);
		}

		public Map<Supplier<? extends MobEffect>, String> mobEffects() {
			return Collections.unmodifiableMap(mobEffects);
		}

		public Map<Supplier<? extends Attribute>, String> attributes() {
			return Collections.unmodifiableMap(attributes);
		}

		public Map<Supplier<? extends SoundEvent>, String> soundEvents() {
			return Collections.unmodifiableMap(soundEvents);
		}

		public Map<Supplier<? extends Item>, String> items() {
			return Collections.unmodifiableMap(items);
		}

		public Map<Supplier<? extends Block>, String> blocks() {
			return Collections.unmodifiableMap(blocks);
		}

		public Map<Supplier<? extends EntityType<?>>, String> entityTypes() {
			return Collections.unmodifiableMap(entityTypes);
		}

		public Map<TagKey<?>, String> tagKeys() {
			return Collections.unmodifiableMap(tagKeys);
		}

		public void add(String key, String txt) {
			registerText(map, key, txt);
		}

		public void tagKey(TagKey<?> key, String txt) {
			registerText(tagKeys, key, txt);
		}

		public void mobEffectText(Supplier<? extends MobEffect> supplier, String txt) {
			registerText(mobEffects, supplier, txt);
		}

		public void attributeText(Supplier<? extends Attribute> supplier, String txt) {
			registerText(attributes, supplier, txt);
		}

		public void soundEventText(Supplier<? extends SoundEvent> supplier, String txt) {
			registerText(soundEvents, supplier, txt);
		}

		public void itemText(Supplier<? extends Item> supplier, String txt) {
			registerText(items, supplier, txt);
		}

		public void blockText(Supplier<? extends Block> supplier, String txt) {
			registerText(blocks, supplier, txt);
		}

		public void entityTypeText(Supplier<? extends EntityType<?>> supplier, String txt) {
			registerText(entityTypes, supplier, txt);
		}

		@Override
		public String toString() {
			return mobEffects + "\n"
					+ attributes + "\n"
					+ soundEvents + "\n"
					+ items + "\n"
					+ blocks + "\n"
					+ entityTypes + "\n"
					+ tagKeys + "\n"
					+ map;
		}
	}
}

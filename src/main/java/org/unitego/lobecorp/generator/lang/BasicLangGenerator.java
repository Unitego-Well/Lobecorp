package org.unitego.lobecorp.generator.lang;

import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.data.LanguageProvider;
import org.unitego.lobecorp.mixin.generator.lang.LanguageProviderAccessor;
import org.unitego.lobecorp.registry.translation.LangHandler;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public class BasicLangGenerator extends LanguageProvider {
	protected final String modId;
	private final LangHandler.LangSet langSet;
	private final Path manualFile;

	public BasicLangGenerator(PackOutput output, String modId, String locale) {
		super(output, modId, locale);
		this.modId = modId;
		this.langSet = LangHandler.getLang(modId, locale);
		this.manualFile = manualLangDirectory(output.getOutputFolder()).resolve(locale + ".json");
	}

	private static Path manualLangDirectory(Path output) {
		var configured = System.getProperty("lobecorp.manualLangDirectory");
		if (configured != null) {
			var directory = Path.of(configured).toAbsolutePath().normalize();
			if (!Files.isDirectory(directory)) {
				throw new IllegalStateException("手写语言目录不存在：" + directory);
			}

			return directory;
		}

		for (var directory = output.toAbsolutePath().normalize(); directory != null; directory = directory.getParent()) {
			if (Files.isRegularFile(directory.resolve("settings.gradle.kts"))) {
				return directory.resolve("lang");
			}
		}

		throw new IllegalStateException("Data 输出位于工程外，请通过 -Dlobecorp.manualLangDirectory 指定手写语言目录：" + output);
	}

	public static String getFormattedKey(String namespace, String... key) {
		var builder = new StringBuilder(namespace);
		builder.append(".commands");

		for (String s : key) {
			builder.append(".").append(s);
		}

		return builder.toString();
	}

	public static String getConfigTranslation(String modId, String... keys) {
		if (keys.length == 0) {
			return modId + ".config";
		}

		var builder = new StringBuilder();

		for (String key : keys) {
			builder.append(".");
			builder.append(key);
		}

		return modId + ".config" + builder;
	}

	@Override
	public void addTranslations() {
		mergeManualEntries();
		LangHandler.LangSet lang = getLangSet();
		lang.translations().forEach(this::add);
		addMobEffectMap(lang.mobEffects());
		addAttributeMap(lang.attributes());
		addSoundEventMap(lang.soundEvents());
		addItemMap(lang.items());
		addBlockMap(lang.blocks());
		addEntityMap(lang.entityTypes());
		addTagKeyMap(lang.tagKeys());
	}

	public LangHandler.LangSet getLangSet() {
		return langSet;
	}

	public void mergeManualEntries() {
		var entries = new LinkedHashMap<String, String>();
		try (var reader = new JsonReader(Files.newBufferedReader(manualFile))) {
			reader.setStrictness(Strictness.STRICT);
			reader.beginObject();
			while (reader.hasNext()) {
				var key = reader.nextName();
				if (reader.peek() != JsonToken.STRING) {
					throw new IllegalStateException("翻译值必须是字符串：" + key);
				}

				if (entries.putIfAbsent(key, reader.nextString()) != null) {
					throw new IllegalStateException("翻译键重复：" + key);
				}
			}

			reader.endObject();
			if (reader.peek() != JsonToken.END_DOCUMENT) {
				throw new IllegalStateException("语言对象后存在多余内容");
			}
		} catch (NoSuchFileException ignored) {
			return;
		} catch (IOException exception) {
			throw new UncheckedIOException("读取手写翻译失败：" + manualFile, exception);
		} catch (IllegalStateException exception) {
			throw new IllegalStateException(manualFile + "：" + exception.getMessage(), exception);
		}

		entries.forEach(this::add);
	}

	public String getLocale() {
		return ((LanguageProviderAccessor) this).lobecorp$getLocale();
	}

	protected void addPackDescription(String a, String description) {
		add("pack." + a + ".description", description);
	}

	protected void addItemMap(Map<Supplier<? extends Item>, String> map) {
		map.forEach((holder, txt) -> add(holder.get(), txt));
	}

	protected void addBlockMap(Map<Supplier<? extends Block>, String> map) {
		map.forEach((holder, txt) -> add(holder.get(), txt));
	}

	protected void addEntityMap(Map<Supplier<? extends EntityType<?>>, String> map) {
		map.forEach((holder, txt) -> add(holder.get(), txt));
	}

	protected void addMobEffectMap(Map<Supplier<? extends MobEffect>, String> map) {
		map.forEach((holder, txt) -> add(holder.get(), txt));
	}

	protected void addAttributeMap(Map<Supplier<? extends Attribute>, String> map) {
		map.forEach((holder, txt) -> add(holder.get(), txt));
	}

	protected void addTagKeyMap(Map<TagKey<?>, String> map) {
		map.forEach(this::add);
	}

	/// 生物属性翻译
	protected void add(Attribute attribute, String name) {
		add(attribute.getDescriptionId(), name);
	}

	protected void addSoundEventMap(Map<Supplier<? extends SoundEvent>, String> map) {
		map.forEach((holder, txt) -> add(holder.get(), txt));
	}

	public void add(ModConfigSpec.ConfigValue<?> configValue, String value, String tooltipValue) {
		add(configValue, value);
		add(getConfigTranslation(modId, configValue.getPath().toArray(new String[0])), tooltipValue);
	}

	public void add(ModConfigSpec.ConfigValue<?> configValue, String value) {
		add(getConfigTranslation(modId, configValue.getPath().toArray(new String[0])), value);
	}

	protected <T> void add(DataComponentType<T> dataComponentType, String name) {
		add(dataComponentType.toString(), name);
	}

	/// 声音字幕翻译
	protected void addSoundEvent(Holder<SoundEvent> holder, String name) {
		add(holder.value(), name);
	}

	protected void add(SoundEvent damageType, String name) {
		add("sound." + damageType.location().toLanguageKey(), name);
	}

	/// 死亡消息翻译
	protected void addDeathMessage(ResourceKey<DamageType> damageType, String name) {
		add("death.attack." + damageType.identifier().getPath(), name);
	}

	/// 玩家死亡消息翻译
	protected void addPlayerDeathMessage(ResourceKey<DamageType> damageType, String name) {
		add("death.attack." + damageType.identifier().getPath() + ".player", name);
	}
}

package org.unitego.lobecorp.config.photon;

import com.lowdragmc.lowdraglib2.configurator.ui.ConfiguratorGroup;
import com.lowdragmc.lowdraglib2.configurator.ui.SelectorConfigurator;
import com.lowdragmc.lowdraglib2.editor.settings.Settings;
import com.lowdragmc.lowdraglib2.editor.ui.Editor;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.translation.PhotonEditorTranslationKeys;
import org.unitego.lobecorp.util.photon.editor.PhotonEditorTooltipUtil;

import java.util.LinkedHashMap;
import java.util.Map;

@SuppressWarnings("FieldMayBeFinal")
public class PhotonEditorSettings implements Settings {
	/// 扩展编辑器设置的配置 ID。
	public static final Identifier ID = Lobecorp.id("photon_editor");
	public static final Codec<PhotonEditorSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.unboundedMap(Codec.STRING, CompoundTag.CODEC).optionalFieldOf("presets", Map.of()).forGetter(s -> s.presets),
			Codec.STRING.optionalFieldOf("curveEasingPreset", PhotonEditorTranslationKeys.DEFAULT_CURVE_EASING_PRESET).forGetter(PhotonEditorSettings::curveEasingPreset)
	).apply(instance, PhotonEditorSettings::new));

	private Map<String, CompoundTag> presets;
	private String curveEasingPreset;

	public PhotonEditorSettings() {
		this(Map.of(), PhotonEditorTranslationKeys.DEFAULT_CURVE_EASING_PRESET);
	}

	private PhotonEditorSettings(Map<String, CompoundTag> presets, String curveEasingPreset) {
		this.presets = new LinkedHashMap<>(presets);
		setCurveEasingPreset(curveEasingPreset);
	}

	public static PhotonEditorSettings of(Editor editor) {
		return editor.editorSettings.getSettings(ID).filter(PhotonEditorSettings.class::isInstance)
				.map(PhotonEditorSettings.class::cast).orElseGet(PhotonEditorSettings::new);
	}

	public Map<String, CompoundTag> presets() {
		return presets;
	}

	public String curveEasingPreset() {
		return curveEasingPreset;
	}

	public void setCurveEasingPreset(String value) {
		curveEasingPreset = value != null && PhotonEditorTranslationKeys.CURVE_EASING_PRESETS.contains(value)
				? value : PhotonEditorTranslationKeys.DEFAULT_CURVE_EASING_PRESET;
	}

	@Override
	public Identifier getId() {
		return ID;
	}

	@Override
	public String getPath() {
		return "Lobecorp";
	}

	@Override
	public void onApply(Editor editor) {
		// 编辑器创建曲线和读取预设时直接使用当前设置。
	}

	@Override
	public void buildConfigurator(ConfiguratorGroup father) {
		var easing = new SelectorConfigurator<>(PhotonEditorTranslationKeys.CURVE_EASING_DEFAULT, this::curveEasingPreset,
				this::setCurveEasingPreset, PhotonEditorTranslationKeys.DEFAULT_CURVE_EASING_PRESET, false,
				PhotonEditorTranslationKeys.CURVE_EASING_PRESETS, PhotonEditorTranslationKeys::key);
		PhotonEditorTooltipUtil.tips(easing, PhotonEditorTranslationKeys.CURVE_EASING_TIP);
		father.addConfigurator(easing);
	}
}

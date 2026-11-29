package org.unitego.lobecorp.client.photon.playback;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.unitego.lobecorp.config.photon.playback.PhotonNamedLibrary;
import org.unitego.lobecorp.util.photon.compat.PhotonLosslessNbtUtil;
import org.unitego.lobecorp.util.photon.playback.PhotonNamedCodecUtil;
import org.unitego.lobecorp.util.photon.playback.PhotonProjectPreviewUtil;
import org.unitego.lobecorp.util.photon.playback.PhotonStageTagUtil;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class PhotonStageRoundTripTest {

	private static final String CONTROLLER = "lobecorp_animation_controller";
	private static final String CLIP_ID = "4329a72c-2790-4482-b809-e5769067dcc1";

	@TempDir
	Path directory;

	@Test
	void nativeProjectDoesNotAcquireAnEmptyStage() throws IOException {
		var project = project(nativeEffect());
		var reopened = saveAndReopen(project, project.copy());
		assertEquals(project, reopened);
		var published = publish(reopened, "native");
		assertEquals(nativeEffect(), published);
		assertFalse(published.toString().contains(CONTROLLER));
		assertFalse(published.toString().contains(PhotonStageTagUtil.FIELD));
	}

	@Test
	void namedProjectPublishesItsUnchangedDefinitionWithoutStage() throws IOException {
		var definition = definition(clip());
		var project = project(effect(definition));
		var reopened = saveAndReopen(project, project.copy());
		var published = publish(reopened, "named");
		assertEquals(definition, readDefinition(published));
		assertFalse(published.toString().contains(PhotonStageTagUtil.FIELD));
	}

	@Test
	void stageAndCurveSurviveWhilePreviewChangesStayInProject() throws IOException {
		var stage = new CompoundTag();
		for (var phase : new String[]{"enter", "loop", "exit"}) {
			stage.putString(phase, CLIP_ID);
		}
		var bloom = new CompoundTag();
		bloom.putString("target", CLIP_ID);
		var curve = new CompoundTag();
		var keys = new ListTag();
		for (double time : new double[]{0, 1}) {
			var key = new CompoundTag();
			key.putDouble("time", time);
			key.putDouble("value", 1 - time);
			keys.add(key);
		}
		curve.put("keys", keys);
		bloom.put("enter", curve);
		bloom.put("exit", curve.copy());
		stage.put("bloom", bloom);
		var stagedClip = PhotonStageTagUtil.edit(clip(), stage);
		var definition = definition(stagedClip);
		var project = project(effect(definition));
		var preview = PhotonProjectPreviewUtil.create();
		preview.putDouble("playhead", 2);
		project.getCompoundOrEmpty("data").put(PhotonProjectPreviewUtil.PROJECT_FIELD, preview);
		var updated = project.copy();
		var changedPreview = updated.getCompoundOrEmpty("data").getCompoundOrEmpty(PhotonProjectPreviewUtil.PROJECT_FIELD);
		changedPreview.putDouble("playhead", 8);
		var inputs = new CompoundTag();
		inputs.putFloat("intensity", 0.25f);
		changedPreview.put("trialParameters", inputs);
		var reopened = saveAndReopen(project, updated);
		assertNotEquals(project, reopened);
		assertEquals(updated, reopened);
		var published = publish(reopened, "stage");
		assertEquals(publish(project, "baseline"), published);
		assertEquals(definition, readDefinition(published));
		assertFalse(published.toString().contains(PhotonProjectPreviewUtil.PROJECT_FIELD));
	}

	private CompoundTag saveAndReopen(CompoundTag original, CompoundTag edited) throws IOException {
		var opened = writeAndRead(original, "source.fxproj");
		var saved = PhotonLosslessNbtUtil.changed(opened.getCompoundOrEmpty("data"),
				original.getCompoundOrEmpty("data"), edited.getCompoundOrEmpty("data"));
		opened.put("data", saved);
		return writeAndRead(opened, "saved.fxproj");
	}

	private CompoundTag publish(CompoundTag project, String name) throws IOException {
		return writeAndRead(project.getCompound("data").orElseThrow().getCompound("fx").orElseThrow(), name + ".fx");
	}

	private CompoundTag writeAndRead(CompoundTag data, String name) throws IOException {
		var path = directory.resolve(name);
		NbtIo.writeCompressed(data, path);
		return NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap());
	}

	private static CompoundTag project(CompoundTag effect) {
		var project = new CompoundTag();
		var data = new CompoundTag();
		data.put("fx", effect);
		project.put("data", data);
		return project;
	}

	private static CompoundTag nativeEffect() {
		var effect = new CompoundTag();
		effect.put("fxData", new CompoundTag());
		return effect;
	}

	private static CompoundTag effect(CompoundTag definition) {
		var effect = nativeEffect();
		var wrapper = new CompoundTag();
		wrapper.putString("type", CONTROLLER);
		var controller = new CompoundTag();
		controller.put("definition", definition);
		wrapper.put("data", controller);
		var objects = new ListTag();
		objects.add(wrapper);
		effect.getCompoundOrEmpty("fxData").put("objects", objects);
		return effect;
	}

	private static CompoundTag readDefinition(CompoundTag effect) throws IOException {
		var controller = effect.getCompoundOrEmpty("fxData").getListOrEmpty("objects").getCompoundOrEmpty(0);
		return PhotonNamedCodecUtil.read(controller.getCompoundOrEmpty("data").getCompound("definition").orElseThrow()).source();
	}

	private static CompoundTag definition(CompoundTag clip) {
		var definition = new CompoundTag();
		definition.putInt("version", PhotonNamedLibrary.VERSION);
		var animations = new ListTag();
		animations.add(clip);
		definition.put("animations", animations);
		return definition;
	}

	private static CompoundTag clip() {
		var clip = new CompoundTag();
		clip.putString("id", CLIP_ID);
		clip.putString("name", "show");
		return clip;
	}
}

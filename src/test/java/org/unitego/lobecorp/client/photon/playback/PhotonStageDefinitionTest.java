package org.unitego.lobecorp.client.photon.playback;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.client.photon.playback.PhotonEffectPhasePlan.Phase;
import org.unitego.lobecorp.config.photon.playback.PhotonNamedLibrary;
import org.unitego.lobecorp.util.photon.playback.PhotonNamedCodecUtil;
import org.unitego.lobecorp.util.photon.playback.PhotonStageTagUtil;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PhotonStageDefinitionTest {

	@Test
	void legacyAbsentAndFutureProtected() {
		var definition = new CompoundTag();
		assertEquals(definition, PhotonStageTagUtil.edit(definition, null));
		var future = new CompoundTag();
		future.putInt("version", 2);
		definition.put(PhotonStageTagUtil.FIELD, future);
		assertNull(PhotonStageTagUtil.read(definition));
		assertThrows(IllegalArgumentException.class, () -> PhotonStageTagUtil.edit(definition, null));
		assertEquals(future, definition.get(PhotonStageTagUtil.FIELD));
	}

	@Test
	void publishedDefinitionRoundTripsAndPreviewUsesSameSampler() throws Exception {
		var id = UUID.randomUUID().toString();
		var definition = new CompoundTag();
		definition.putString("id", id);
		definition.putString("name", "renamed");
		var stage = new CompoundTag();
		stage.putString("enter", id);
		var bloom = new CompoundTag();
		bloom.putString("target", UUID.randomUUID().toString());
		var curve = new CompoundTag();
		var keys = new ListTag();
		var point = new CompoundTag();
		point.putDouble("time", 0);
		point.putDouble("value", 0.5);
		keys.add(point);
		curve.put("keys", keys);
		bloom.put("enter", curve);
		stage.put("bloom", bloom);
		var animations = new ListTag();
		animations.add(PhotonStageTagUtil.edit(definition, stage));
		var source = new CompoundTag();
		source.putInt("version", PhotonNamedLibrary.VERSION);
		source.put("animations", animations);
		var library = PhotonNamedCodecUtil.read(PhotonNamedCodecUtil.read(source).source());
		assertEquals(source, library.source());
		var plan = PhotonEffectPhasePlan.compile(library, library.animations().getFirst());
		assertNotNull(plan);
		var contributions = new PhotonBloomContributions();
		Object target = new Object();
		Map<String, List<Float>> parameters = Map.of();
		try (var preview = new PhotonStagePreview(contributions)) {
			preview.submit(target, plan, Phase.ENTER, 10, 20, parameters, 0);
			assertEquals(plan.sampleBloom(Phase.ENTER, 10, 20, parameters, 0), contributions.intensity(target, 0));
		}
		assertEquals(0, contributions.intensity(target, 0));
	}
}

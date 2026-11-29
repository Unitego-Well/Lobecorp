package org.unitego.lobecorp.client.photon.playback;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;
import org.mesdag.particlestorm.PSGameClient;
import org.mesdag.particlestorm.data.DefinedParticleEffect;
import org.mesdag.particlestorm.particle.EmitterPreset;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class PhotonParticleStormPresetTest {
	@Test
	void decodesBundledPresetAndBuildsEmitterData() throws Exception {
		var register = PSGameClient.class.getDeclaredMethod("registerComponents");
		register.setAccessible(true);
		register.invoke(null);
		try (var input = DefinedParticleEffect.class.getResourceAsStream("/assets/particlestorm/particle_definitions/loading.particle.json")) {
			assertNotNull(input);
			var json = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
			var effect = DefinedParticleEffect.CODEC.parse(JsonOps.INSTANCE, json.get("particle_effect")).getOrThrow();
			var preset = new EmitterPreset(null, effect.orderedEmitterComponents, effect.events);
			assertFalse(preset.components.isEmpty());
		}
	}
}

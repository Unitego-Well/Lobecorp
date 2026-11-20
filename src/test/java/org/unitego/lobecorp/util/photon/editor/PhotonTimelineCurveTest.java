package org.unitego.lobecorp.util.photon.editor;

import com.google.gson.JsonParser;
import com.lowdragmc.photon.client.fx.timeline.AnimatedProperty;
import com.lowdragmc.photon.client.fx.timeline.property.SpeedPropertyType;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.util.photon.editor.automation.PhotonEffectEditUtil;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class PhotonTimelineCurveTest {
	@Test
	public void emptySpeedChannelUsesItsAuthoredBase() {
		var input = JsonParser.parseString("""
				{"tracks":[{"type":"speed","data":{"properties":[{"type":"speed","base":[2],"channels":[[]]}]}}]}
				""");
		var timeline = PhotonEffectEditUtil.timelineData(input.getAsJsonObject(), new CompoundTag(), RegistryAccess.EMPTY);
		var property = timeline.getListOrEmpty("tracks").getCompoundOrEmpty(0).getCompoundOrEmpty("data")
				.getListOrEmpty("properties").getCompoundOrEmpty(0);
		var decoded = SpeedPropertyType.INSTANCE.deserialize(RegistryAccess.EMPTY, property);
		assertEquals(2f, decoded.sampleChannelValue(0, 10));
		assertEquals(0f, decoded.channel(0).getSegments().getFirst().p0.x());
	}

	@Test
	public void writesFirstSpeedCurveWithoutExistingChannelTemplate() {
		var input = JsonParser.parseString("""
				{"tracks":[{"type":"speed","data":{"properties":[{"type":"speed","base":[2],
				"channels":[[[0,2,1,2,3,4,4,4]]]}]}}]}
				""");
		var timeline = PhotonEffectEditUtil.timelineData(input.getAsJsonObject(), new CompoundTag(), RegistryAccess.EMPTY);
		var property = timeline.getListOrEmpty("tracks").getCompoundOrEmpty(0).getCompoundOrEmpty("data")
				.getListOrEmpty("properties").getCompoundOrEmpty(0);
		var channels = AnimatedProperty.readChannels(RegistryAccess.EMPTY, property, 1);
		assertEquals(1, channels[0].getSegments().size());
		assertEquals(2f, channels[0].getSegments().getFirst().p0.y());
		assertEquals(4f, channels[0].getSegments().getFirst().p1.y());
	}
}

package org.unitego.lobecorp.client.photon.playback.timeline;

import com.lowdragmc.photon.client.fx.timeline.Clip;
import com.lowdragmc.photon.client.fx.timeline.Track;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.util.photon.playback.PhotonPlaybackTagUtil;

import java.util.List;
import java.util.UUID;

public final class PhotonParticleStormTimelineTrack extends Track {

	public static final String TYPE = "lobecorp_particlestorm";

	@Override
	protected Clip createClip(double start, double duration, float speed) {
		return new EmissionClip(start, duration, speed);
	}

	@Override
	protected void readClipExtra(Clip clip, CompoundTag tag, HolderLookup.Provider provider) {
		var emission = (EmissionClip) clip;
		emission.source = tag.copy();
		emission.cue();
	}

	@Override
	protected void writeClipExtra(Clip clip, CompoundTag tag, HolderLookup.Provider provider) {
		var source = ((EmissionClip) clip).source.copy();
		source.remove("clipTarget");
		tag.merge(source.merge(tag));
	}

	public List<PhotonParticleStormTrack.Cue> cues() {
		return clips.stream().map(EmissionClip.class::cast).map(EmissionClip::cue).toList();
	}

	private static final class EmissionClip extends Clip {
		private CompoundTag source = new CompoundTag();

		private EmissionClip(double start, double duration, float speed) {
			super(start, duration, speed);
			source.putString("id", UUID.randomUUID().toString());
			source.putString("preset", "particlestorm:loading");
		}

		private PhotonParticleStormTrack.Cue cue() {
			var action = PhotonParticleStormTrack.Action.valueOf(source.getStringOr("action", "INSTANT"));
			return new PhotonParticleStormTrack.Cue(PhotonPlaybackTagUtil.stableReference(source, "id"), action,
					start(), end(), action == PhotonParticleStormTrack.Action.STOP ? null
					: Identifier.parse(source.getStringOr("preset", "")), action != PhotonParticleStormTrack.Action.STOP ? null
					: PhotonPlaybackTagUtil.stableReference(source, "stopTarget"));
		}
	}
}

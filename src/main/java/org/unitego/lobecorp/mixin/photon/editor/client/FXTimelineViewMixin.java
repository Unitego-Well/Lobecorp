package org.unitego.lobecorp.mixin.photon.editor.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ScrollerView;
import com.lowdragmc.lowdraglib2.registry.LDLRegistry;
import com.lowdragmc.photon.gui.editor.view.timeline.TrackType;
import com.lowdragmc.photon.client.fx.timeline.Clip;
import com.lowdragmc.photon.client.fx.timeline.Marker;
import com.lowdragmc.photon.client.fx.timeline.Timeline;
import com.lowdragmc.photon.client.fx.timeline.Track;
import com.lowdragmc.photon.gui.editor.FXEditor;
import com.lowdragmc.photon.gui.editor.view.FXTimelineView;
import com.lowdragmc.photon.gui.editor.view.timeline.TimelineContext;
import com.lowdragmc.photon.gui.editor.view.timeline.TrackEditor;
import com.lowdragmc.photon.gui.editor.view.timeline.TrackUIState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.unitego.lobecorp.client.photon.editor.*;
import org.unitego.lobecorp.util.photon.clipboard.PhotonSubClipboardUtil;
import org.unitego.lobecorp.client.photon.editor.PhotonSystemClipboardUtil;
import org.unitego.lobecorp.util.photon.clipboard.PhotonTimelineClipboardUtil;
import org.unitego.lobecorp.util.photon.editor.PhotonEditorTimelineUtil;
import org.unitego.lobecorp.util.photon.editor.PhotonTimelineStateUtil;

import java.util.*;
import java.util.stream.StreamSupport;


@Mixin(FXTimelineView.class)
public abstract class FXTimelineViewMixin implements PhotonTimelinePanAccess, PhotonTimelineEditAccess {
	@Shadow
	private static int clipboardKind;
	@Shadow
	@Final
	private static List<?> clipboardClips;
	@Shadow
	@Final
	private static List<Track> clipboardTracks;
	@Shadow
	@Final
	public FXEditor fxEditor;
	@Shadow
	private Track selectedTrack;
	@Shadow
	private Clip selectedClip;
	@Shadow
	private Track selectedClipTrack;
	@Shadow
	@Final
	private LinkedHashSet<Clip> selectedClips;
	@Shadow
	private Marker selectedMarker;
	@Shadow
	private Marker dragMarker;
	@Shadow
	private float scale;
	@Shadow
	private float scrollTicks;
	@Shadow
	@Final
	private Map<Track, TrackUIState> states;
	@Shadow
	@Final
	private LinkedHashSet<Track> selectedTracks;
	@Shadow
	private int rowHeight;
	@Shadow
	private boolean markersVisible;
	@Shadow
	@Final
	private ScrollerView leftScroller;
	@Shadow
	@Final
	private ScrollerView rightScroller;

	@WrapOperation(method = "openAddTrackMenu", at = @At(value = "INVOKE", target = "Lcom/lowdragmc/lowdraglib2/registry/LDLRegistry$String;iterator()Ljava/util/Iterator;"))
	private Iterator<TrackType> lobecorp$mainTrackTypes(LDLRegistry.String<TrackType> registry, Operation<Iterator<TrackType>> original) {
		Iterable<TrackType> types = () -> original.call(registry);
		return StreamSupport.stream(types.spliterator(), false).filter(type -> !type.name().equals("lobecorp_child_animation")
				&& !type.name().equals("lobecorp_animation_call")).iterator();
	}

	@Inject(method = "copySelection", at = @At("RETURN"))
	private void lobecorp$isolateClipboard(CallbackInfo ci) {
		if (!(fxEditor instanceof PhotonEffectEditor)) {
			return;
		}

		if (clipboardKind == 1) {
			clipboardTracks.clear();
		} else if (clipboardKind == 2) {
			clipboardClips.clear();
		}
		if (clipboardKind == 1) {
			try {
				PhotonTimelineClipboardUtil.copyClips((TimelineContext) this);
			} catch (RuntimeException _) {
				PhotonTimelineClipboardUtil.invalid((TimelineContext) this);
			}
		}
	}

	@Inject(method = "copyTracksToClipboard", at = @At("RETURN"))
	private void lobecorp$copyTracks(Collection<Track> tracks, CallbackInfo ci) {
		if (!(fxEditor instanceof PhotonEffectEditor)) {
			return;
		}

		clipboardClips.clear();
		try {
			PhotonTimelineClipboardUtil.copyTracks((TimelineContext) this, tracks);
		} catch (RuntimeException _) {
			PhotonTimelineClipboardUtil.invalid((TimelineContext) this);
		}
	}

	@Inject(method = "pasteClipboard", at = @At("HEAD"), cancellable = true)
	private void lobecorp$pasteSystem(CallbackInfo ci) {
		if (!(fxEditor instanceof PhotonEffectEditor)) {
			return;
		}

		var view = (FXTimelineView) (Object) this;
		String kind = PhotonSystemClipboardUtil.kind();
		if (PhotonSystemClipboardUtil.KEYS.equals(kind) || PhotonSubClipboardUtil.KIND.equals(kind)) {
			clipboardKind = 3;
			return;
		}

		if (PhotonSystemClipboardUtil.CLIPS.equals(kind) || PhotonSystemClipboardUtil.TRACKS.equals(kind)) {
			ci.cancel();
			int index = fxEditor.runtime == null ? 0 : PhotonEditorTimelineUtil.of(view).tracks().size();
			PhotonTimelineClipboardUtil.paste(view, selectedTrack, index, PhotonSystemClipboardUtil.CLIPS.equals(kind));
		} else if (PhotonSystemClipboardUtil.hasContent()) {
			ci.cancel();
			PhotonTimelineClipboardUtil.invalid(view);
		}
	}

	@Inject(method = "pasteTracks", at = @At("HEAD"), cancellable = true)
	private void lobecorp$pasteSystemTracks(int index, CallbackInfo ci) {
		if (!(fxEditor instanceof PhotonEffectEditor)) {
			return;
		}

		if (!PhotonSystemClipboardUtil.hasContent()) {
			return;
		}

		ci.cancel();
		PhotonTimelineClipboardUtil.paste((FXTimelineView) (Object) this, selectedTrack, index, false);
	}

	@WrapOperation(method = {"openAddTrackMenu", "openTrackMenu"}, at = @At(value = "INVOKE", target = "Ljava/util/List;isEmpty()Z"))
	private boolean lobecorp$systemPasteMenu(List<?> instance, Operation<Boolean> original) {
		if (instance == clipboardTracks && fxEditor instanceof PhotonEffectEditor && PhotonSystemClipboardUtil.hasContent()) {
			return !PhotonSystemClipboardUtil.TRACKS.equals(PhotonSystemClipboardUtil.kind());
		}

		return original.call(instance);
	}

	@Shadow
	private void updateHScroller() {
		throw new AssertionError();
	}

	@Shadow
	private void repositionLaneItems() {
		throw new AssertionError();
	}

	@Shadow
	private TrackEditor editorFor(Track track) {
		throw new AssertionError();
	}

	@Shadow
	private float viewWidth() {
		throw new AssertionError();
	}

	@Shadow
	private void copySelection() {
		throw new AssertionError();
	}

	@Shadow
	private void pasteClipboard() {
		throw new AssertionError();
	}

	@Shadow
	public abstract void endClipGroupDrag(boolean commit);

	@Override
	public Map<Track, TrackUIState> lobecorp$states() {
		return Map.copyOf(states);
	}

	@Override
	public Set<Track> lobecorp$selectedTracks() {
		return Set.copyOf(selectedTracks);
	}

	@Override
	public TrackEditor lobecorp$trackEditor(Track track) {
		return editorFor(track);
	}

	@Override
	public void lobecorp$duplicateNative() {
		copySelection();
		pasteClipboard();
	}

	@Override
	public void lobecorp$cancelClipDrag() {
		endClipGroupDrag(false);
	}

	@Override
	public void lobecorp$pruneSelection(Timeline timeline) {
		selectedTracks.removeIf(track -> timeline.parentListOf(track) == null);
		if (timeline.parentListOf(selectedTrack) == null) {
			selectedTrack = null;
		}

		var clips = new LinkedHashSet<Clip>();
		for (var track : timeline.leafTracks(true)) {
			clips.addAll(track.clips());
		}

		selectedClips.retainAll(clips);
		if (!clips.contains(selectedClip)) {
			selectedClip = null;
			selectedClipTrack = null;
		}

		if (!timeline.markers().contains(selectedMarker)) {
			selectedMarker = null;
		}

		if (!timeline.markers().contains(dragMarker)) {
			dragMarker = null;
		}
	}

	@Shadow
	private void setMarkersVisible(boolean visible) {
		throw new AssertionError();
	}

	@Override
	public Object lobecorp$captureViewState() {
		var view = (FXTimelineView) (Object) this;
		return new PhotonTimelineViewState(scale, scrollTicks, rowHeight,
				new HashMap<>(states), new LinkedHashSet<>(selectedTracks), selectedTrack,
				new LinkedHashSet<>(selectedClips), selectedClip, selectedClipTrack, selectedMarker,
				markersVisible, leftScroller.verticalScroller.getNormalizedValue(),
				rightScroller.verticalScroller.getNormalizedValue(), PhotonTimelineStateUtil.capture(view),
				PhotonEditorTools.capturePreviewRange(fxEditor));
	}

	@Override
	@SuppressWarnings("DeconstructionCanBeUsed") // 保持快照字段在下方按职责恢复。
	public void lobecorp$restoreViewState(Object snapshot) {
		if (!(snapshot instanceof PhotonTimelineViewState state)) {
			return;
		}

		var view = (FXTimelineView) (Object) this;
		scale = state.scale();
		scrollTicks = state.scroll();
		rowHeight = state.rowHeight();
		states.clear();
		states.putAll(state.states());
		selectedTracks.clear();
		selectedTracks.addAll(state.tracks());
		selectedTrack = state.track();
		selectedClips.clear();
		selectedClips.addAll(state.clips());
		selectedClip = state.clip();
		selectedClipTrack = state.clipTrack();
		selectedMarker = state.marker();
		dragMarker = null;
		setMarkersVisible(state.markersVisible());
		PhotonTimelineStateUtil.restore(view, state.modes());
		PhotonEditorTools.restorePreviewRange(fxEditor, state.previewRange());

		lobecorp$pruneSelection(PhotonEditorTimelineUtil.of(view));
		view.rebuild();
		leftScroller.verticalScroller.setNormalizedValue(state.leftScroll());
		rightScroller.verticalScroller.setNormalizedValue(state.rightScroll());
		updateHScroller();
		repositionLaneItems();
	}

	@Inject(method = "updatePlaybackEnd", at = @At("HEAD"), cancellable = true)
	private void lobecorp$localPreviewEnd(CallbackInfo ci) {
		if (PhotonEditorTools.handlesPreviewEnd((FXTimelineView) (Object) this)) {
			ci.cancel();
		}
	}

	@SuppressWarnings("ConstantValue")
	@Override
	public void lobecorp$fitTime(double start, double end) {
		if (!Double.isFinite(start) || !Double.isFinite(end) || viewWidth() <= 1) {
			return;
		}

		double span = Math.max(1, end - start);
		scale = Math.clamp((float) (viewWidth() / (span + FXTimelineView.CONTENT_PAD)),
				FXTimelineView.MIN_SCALE, FXTimelineView.MAX_SCALE);
		scrollTicks = (float) Math.max(0, start - FXTimelineView.CONTENT_PAD / 2f);
		updateHScroller();
		repositionLaneItems();
	}

	@Override
	public void lobecorp$panTimeline(float pixels) {
		if (scale <= 0 || !Float.isFinite(pixels)) {
			return;
		}

		scrollTicks = Math.max(0, scrollTicks - pixels / scale);
		updateHScroller();
		repositionLaneItems();
	}
}

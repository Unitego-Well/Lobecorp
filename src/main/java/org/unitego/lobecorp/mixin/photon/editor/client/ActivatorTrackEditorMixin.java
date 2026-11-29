package org.unitego.lobecorp.mixin.photon.editor.client;

import com.lowdragmc.lowdraglib2.configurator.ui.ConfiguratorGroup;
import com.lowdragmc.lowdraglib2.gui.util.TreeBuilder;
import com.lowdragmc.photon.client.fx.timeline.ActivatorTrack;
import com.lowdragmc.photon.client.fx.timeline.Track;
import com.lowdragmc.photon.gui.editor.view.timeline.ActivatorTrackEditor;
import com.lowdragmc.photon.gui.editor.view.timeline.ClipTrackEditor;
import com.lowdragmc.photon.gui.editor.view.timeline.TimelineContext;
import org.spongepowered.asm.mixin.Mixin;
import org.unitego.lobecorp.client.photon.editor.PhotonActivationPanel;
import org.unitego.lobecorp.client.photon.editor.PhotonEffectEditor;
import org.unitego.lobecorp.registry.translation.PhotonEditorTranslationKeys;

@Mixin(ActivatorTrackEditor.class)
public abstract class ActivatorTrackEditorMixin extends ClipTrackEditor {
	@Override
	public void buildTrackMenu(TreeBuilder.Menu menu, TimelineContext context, Track track) {
		super.buildTrackMenu(menu, context, track);
		if (context.editor() instanceof PhotonEffectEditor editor && track instanceof ActivatorTrack activator) {
			menu.leaf(PhotonEditorTranslationKeys.CONTROL, () -> PhotonActivationPanel.open(editor, activator));
		}
	}

	@Override
	protected void buildHeaderConfigurator(ConfiguratorGroup group, TimelineContext context, Track track) {
		super.buildHeaderConfigurator(group, context, track);
		if (context.editor() instanceof PhotonEffectEditor editor && track instanceof ActivatorTrack activator) {
			var settings = new ConfiguratorGroup(PhotonEditorTranslationKeys.CONTROL, false);
			PhotonActivationPanel.configure(settings, activator, options -> PhotonActivationPanel.apply(editor, activator, options));
			group.addConfigurator(settings);
		}
	}
}

package org.unitego.lobecorp.client.hud;

import org.unitego.seedoflight.api.client.hud.PlayerHud;
import org.jspecify.annotations.NullMarked;
import org.unitego.lobecorp.client.hud.encounter.EncounterHud;

/// 左上区域只组合独立组件，堆叠和隐藏补位由通用容器处理。
@NullMarked
public class TopLeftHud extends AbstractHud {
	public static final TopLeftHud INSTANCE = new TopLeftHud();
	private static final int EDGE_MARGIN = 8;
	private static final int ELEMENT_GAP = 4;

	private TopLeftHud() {
		setPosition(EDGE_MARGIN, EDGE_MARGIN);
		setFitToScreen(false);
		setLayout(Layout.VERTICAL);
		setGap(ELEMENT_GAP);
		setAutoSize(true);
		add(EncounterHud.INSTANCE);
	}

	@Override
	protected void prepareFrame(float delta) {
		float height = PlayerHud.visiblePanelHeight();
		setPosition(EDGE_MARGIN, EDGE_MARGIN + (height > 0 ? Math.round(height) + ELEMENT_GAP : 0));
		EncounterHud.INSTANCE.prepare(delta);
	}

	@Override
	protected void onSessionChanged() {
		EncounterHud.INSTANCE.synchronizeSession();
	}

	@Override
	public void clear() {
		super.clear();
		EncounterHud.INSTANCE.clear();
	}

	@Override
	protected boolean hudVisible() {
		return true;
	}
}

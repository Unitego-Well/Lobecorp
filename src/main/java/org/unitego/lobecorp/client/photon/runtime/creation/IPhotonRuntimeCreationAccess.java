package org.unitego.lobecorp.client.photon.runtime.creation;

import com.lowdragmc.photon.client.fx.FXData;
import com.lowdragmc.photon.client.gameobject.IFXObject;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;

/// 原生构造器回调快照仅由受管租约复位，避免旧播放闭包留在池中。
public interface IPhotonRuntimeCreationAccess {
	void lobecorp$restoreCreationCallbacks();

	void lobecorp$resetCreationState(FXData data);

	interface LayoutInput {
		void lobecorp$setLayout(@Nullable UnaryOperator<Map<UUID, IFXObject>> layout);

		@Nullable UnaryOperator<Map<UUID, IFXObject>> lobecorp$takeLayout();
	}
}

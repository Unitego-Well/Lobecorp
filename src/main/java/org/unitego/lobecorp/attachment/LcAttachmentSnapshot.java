package org.unitego.lobecorp.attachment;

import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.unitego.seedoflight.api.transform.LcTransform;

/// 独立绑定快照不要求动画存在；世界变换始终是创建侧采样后的结果。
public record LcAttachmentSnapshot(UUID id, LcAnchorReference anchor, LcTransform offset,
                                   LcTransform worldTransform, @Nullable LcRenderAnchorReference renderAnchor,
                                   long revision, boolean preserveWorldTransform, LcTransform renderOffset) {
	public boolean sameVisualState(@Nullable LcAttachmentSnapshot previous) {
		return previous != null && id.equals(previous.id) && anchor.equals(previous.anchor)
				&& offset.equals(previous.offset) && Objects.equals(renderAnchor, previous.renderAnchor)
				&& revision == previous.revision && preserveWorldTransform == previous.preserveWorldTransform
				&& renderOffset.equals(previous.renderOffset)
				&& (anchor.kind() != LcAnchorReference.Kind.WORLD || worldTransform.equals(previous.worldTransform));
	}
}

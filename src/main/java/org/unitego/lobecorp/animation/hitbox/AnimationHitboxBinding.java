package org.unitego.lobecorp.animation.hitbox;

import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.attachment.ILcAttachmentAnchor;
import org.unitego.lobecorp.attachment.LcAttachmentBinding;
import org.unitego.lobecorp.world.hitbox.HitboxInstance;
import org.unitego.lobecorp.world.hitbox.HitboxManager;

/// 绑定拥有命中框的激活窗口与结束清理；不创建伤害或独立命中记录。
public class AnimationHitboxBinding implements AutoCloseable {
	private final LcAnimationInstance animation;
	private final HitboxInstance hitbox;
	private final LcAttachmentBinding spatial;
	private final double startSeconds;
	private final double endSeconds;
	private long revision;
	private long cycle;
	private boolean closed;

	public AnimationHitboxBinding(LcAnimationInstance animation, HitboxInstance hitbox,
	                              LcAttachmentBinding spatial, double startSeconds, double endSeconds) {
		this.animation = animation;
		this.hitbox = hitbox;
		this.spatial = spatial;
		this.startSeconds = startSeconds;
		this.endSeconds = endSeconds;
		this.revision = animation.timelineRevision();
		this.cycle = animation.loopCycle();
	}

	public boolean isClosed() {
		return closed;
	}

	/// 主动切锚不把不连续跳变当作攻击轨迹。
	public void switchAnchor(ILcAttachmentAnchor anchor, boolean preserveWorldTransform) {
		spatial.switchAnchor(anchor, preserveWorldTransform);
		hitbox.resetSweepHistory();
	}

	public void update() {
		if (closed) {
			return;
		}

		if (animation.isStopped() || spatial.isReleased() || hitbox.isRemoved()
				|| !animation.ownerTarget().isAvailable()) {
			close();
			return;
		}

		if (revision != animation.timelineRevision() || cycle != animation.loopCycle()) {
			hitbox.resetSweepHistory();
			revision = animation.timelineRevision();
			cycle = animation.loopCycle();
		}

		double time = animation.timeSeconds();
		boolean active = time >= startSeconds && time < endSeconds;
		if (active != hitbox.isActive()) {
			hitbox.resetSweepHistory();
			if (active) {
				hitbox.activate();
			} else {
				hitbox.deactivate();
			}
		}
	}

	@Override
	public void close() {
		if (closed) {
			return;
		}

		closed = true;
		spatial.release();
		hitbox.resetSweepHistory();
		HitboxManager.remove(hitbox.level(), hitbox.id());
	}
}

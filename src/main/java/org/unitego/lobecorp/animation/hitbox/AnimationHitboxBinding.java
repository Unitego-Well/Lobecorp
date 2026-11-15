package org.unitego.lobecorp.animation.hitbox;

import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.unitego.lobecorp.animation.attachment.LcAnimationAnchor;
import org.unitego.lobecorp.animation.runtime.LcAnimationInstance;
import org.unitego.lobecorp.attachment.ILcAttachmentAnchor;
import org.unitego.lobecorp.attachment.LcAttachmentAnchors;
import org.unitego.lobecorp.attachment.LcAttachmentBinding;
import org.unitego.lobecorp.attachment.LcTransform;
import org.unitego.lobecorp.world.hitbox.HitboxAnimationTarget;
import org.unitego.lobecorp.world.hitbox.HitboxInstance;
import org.unitego.lobecorp.world.hitbox.HitboxManager;
import org.unitego.lobecorp.world.hitbox.geometry.HitboxGeometry;

import java.util.ArrayList;
import java.util.Set;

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
	private double previousTime;
	private int samples;

	public AnimationHitboxBinding(LcAnimationInstance animation, HitboxInstance hitbox,
	                              LcAttachmentBinding spatial, double startSeconds, double endSeconds) {
		this.animation = animation;
		this.hitbox = hitbox;
		this.spatial = spatial;
		this.startSeconds = startSeconds;
		this.endSeconds = endSeconds;
		this.revision = animation.timelineRevision();
		this.cycle = animation.loopCycle();
		this.previousTime = animation.timeSeconds();
	}

	public void setTrajectorySamples(int samples) {
		if (closed || samples < 2) {
			return;
		}
		this.samples = samples;
	}

	public static AnimationHitboxBinding inactive(LcAnimationInstance animation, HitboxInstance hitbox) {
		var target = new HitboxAnimationTarget(hitbox, Set.of());
		var anchor = LcAttachmentAnchors.world(hitbox.level(), LcTransform.identity());
		var spatial = LcAttachmentBinding.inactive(target, anchor);
		var binding = new AnimationHitboxBinding(animation, hitbox, spatial, 0, 0);
		binding.closed = true;
		return binding;
	}

	public boolean isClosed() {
		return closed;
	}

	/// 主动切锚不把不连续跳变当作攻击轨迹。
	public void switchAnchor(ILcAttachmentAnchor anchor, boolean preserveWorldTransform) {
		if (closed) {
			return;
		}
		spatial.switchAnchor(anchor, preserveWorldTransform);
		samples = 0;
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
			previousTime = animation.timeSeconds();
		}

		double time = animation.timeSeconds();
		boolean active = time >= startSeconds && time < endSeconds;
		double from = Math.max(previousTime, startSeconds);
		double to = Math.min(time, Math.nextDown(endSeconds));
		boolean sampleWindow = samples > 0 && time > previousTime && from <= to
				&& spatial.anchor() instanceof LcAnimationAnchor;
		active |= sampleWindow;
		if (active != hitbox.isActive()) {
			hitbox.resetSweepHistory();
			if (active) {
				hitbox.activate();
			} else {
				hitbox.deactivate();
			}
		}
		if (sampleWindow && spatial.anchor() instanceof LcAnimationAnchor anchor) {
			var poses = new ArrayList<HitboxGeometry.Pose>(samples);
			for (int index = 0; index < samples; index++) {
				double seconds = from + (to - from) * index / (samples - 1);
				var transform = animation.sampleAnchor(seconds, anchor.bone(), anchor.locator()).compose(anchor.offset());
				var angles = transform.rotation().getEulerAnglesZYX(new Vector3f());
				poses.add(new HitboxGeometry.Pose(hitbox.size(), transform.position(),
						new Vec3(Math.toDegrees(angles.x), Math.toDegrees(angles.y), Math.toDegrees(angles.z))));
			}
			hitbox.setSampledSweep(poses);
		} else {
			hitbox.setSampledSweep(java.util.List.of());
		}
		previousTime = time;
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

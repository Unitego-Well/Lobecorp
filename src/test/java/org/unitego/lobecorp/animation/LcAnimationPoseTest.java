package org.unitego.lobecorp.animation;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.BoneSnapshots;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.animation.LcAnimationControllerRuntime.RotationHistory;
import org.unitego.lobecorp.animation.LcAnimationPose.Pose;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LcAnimationPoseTest {
	private static GeoBone bone(String name, GeoBone... children) {
		var bone = mock(GeoBone.class);
		when(bone.name()).thenReturn(name);
		when(bone.children()).thenReturn(children);
		return bone;
	}

	@Test
	void blendUnionsChannelsAndUsesIdentityWhenOneSideIsMissing() {
		var shared = bone("shared");
		var from = new Pose();
		var to = new Pose();
		from.include(shared, true, false, false);
		from.include(bone("leaving"), false, true, false);
		to.include(shared, false, false, true);
		to.include(bone("entering"), false, true, false);
		from.get("shared").orElseThrow().setScale(3, 4, 5).setTranslation(99, 0, 0);
		from.get("leaving").orElseThrow().setRotation(2, 0, 0);
		to.get("shared").orElseThrow().setTranslation(8, 0, 0).setScale(99, 1, 1);
		to.get("entering").orElseThrow().setRotation(4, 0, 0);

		var blended = LcAnimationPose.blendPoses(from, to, .25, LcRotationTransitionMode.NORMAL, new RotationHistory(), 1);
		var result = blended.get("shared").orElseThrow();
		assertEquals(2.5f, result.getScaleX());
		assertEquals(2f, result.getTranslateX());
		assertEquals(1.5f, blended.get("leaving").orElseThrow().getRotX());
		assertEquals(1f, blended.get("entering").orElseThrow().getRotX());
		assertEquals(3f, from.get("shared").orElseThrow().getScaleX());
		assertTrue(blended.get("unknown").isEmpty());
	}

	@Test
	void resolvesEachVisibleBoneOnceAndHonorsMaskWeightAndOverride() {
		var root = bone("root", bone("masked"), bone("zero"));
		var pose = new Pose();
		pose.include(root, true, false, false);
		var source = pose.get("root").orElseThrow();
		source.setScale(3, 1, 1).setTranslation(4, 0, 0).setRotation(1, 0, 0);
		pose.includeSubtree(root);
		assertSame(source, pose.get("root").orElseThrow());
		AnimationController<?> controller = mock(AnimationController.class, withSettings().extraInterfaces(LcAnimationControllerMask.class));
		var mask = LcAnimationControllerMask.of(controller);
		when(mask.lobecorp$isBoneInfluenced("root")).thenReturn(true);
		when(mask.lobecorp$isBoneInfluenced("zero")).thenReturn(true);
		var target = BoneSnapshot.create(root);
		var snapshots = mock(BoneSnapshots.class);
		when(snapshots.get("root")).thenReturn(Optional.of(target));
		LcAnimationPose.applyPose(pose, 1, false, LcRotationTransitionMode.NORMAL, controller, snapshots,
				new RotationHistory(), 1, Map.of("root", .5, "zero", 0.0));
		verify(snapshots).get("root");
		verifyNoMoreInteractions(snapshots);
		assertEquals(2f, target.getScaleX());
		assertEquals(2f, target.getTranslateX());
		assertEquals(.5f, target.getRotX());
	}
}

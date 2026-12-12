package org.unitego.lobecorp.client.photon.playback;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PhotonBloomContributionsTest {
	@Test
	void combinesCurrentOwnersAndReadsCurrentNativeBaseline() {
		var bloom = new PhotonBloomContributions();
		var target = new Object();
		var first = new Object();
		var second = new Object();
		bloom.put(target, first, 0.2);
		bloom.put(target, second, 0.3);
		assertEquals(0.6, bloom.intensity(target, 0.1f), 1e-6);
		bloom.put(target, first, 0.4);
		assertEquals(0.8, bloom.intensity(target, 0.1f), 1e-6);
		bloom.release(target, first);
		assertEquals(0.4, bloom.intensity(target, 0.1f), 1e-6);
		bloom.release(target, second);
		assertEquals(0.65f, bloom.intensity(target, 0.65f));
		assertEquals(0, bloom.owners(target));
	}

	@Test
	void clampsOnlyTheFinalSumAndUsesTargetIdentity() {
		var bloom = new PhotonBloomContributions();
		var target = new Object();
		var first = new Object();
		bloom.put(target, first, 1.5);
		assertEquals(1f, bloom.intensity(target, 0.1f));
		bloom.put(target, new Object(), -1.2);
		assertEquals(0.4, bloom.intensity(target, 0.1f), 1e-6);
		assertEquals(0.1f, bloom.intensity(new Object(), 0.1f));
	}
}

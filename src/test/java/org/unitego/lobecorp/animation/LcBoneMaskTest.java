package org.unitego.lobecorp.animation;

import com.geckolib.renderer.base.GeoRenderState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

public class LcBoneMaskTest {
	@Test
	public void fadesReverseIndependentlyOnNonPlayerBones() {
		var moving = new AtomicBoolean();
		var rule = new LcBoneMask(Set.of("fin_left"), _ -> moving.get(), 2, 4);
		var rules = List.of(rule);
		var first = new LcBoneMask.Playback();
		var second = new LcBoneMask.Playback();
		var state = mock(GeoRenderState.class);
		assertEquals(1.0, first.sample(0, rules, state, 0).get("fin_left"));
		moving.set(true);
		first.sample(0, rules, state, 1);
		assertEquals(0.5, first.sample(0, rules, state, 2).get("fin_left"));
		assertEquals(1.0, second.sample(0, rules, state, 2).get("fin_left"));
		moving.set(false);
		assertEquals(0.5, first.sample(0, rules, state, 2).get("fin_left"));
		assertEquals(0.25, first.sample(0, rules, state, 2.5).get("fin_left"));
		assertEquals(0.625, first.sample(0, rules, state, 4.5).get("fin_left"));
		var mirrored = rule.mirrored(_ -> "fin_right");
		assertEquals(Set.of("fin_right"), second.sample(1, List.of(mirrored), state, 5).keySet());
	}
}

package org.unitego.lobecorp.client.hud.status.bar;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class StatusGaugeAnimationTest {
	@Test
	public void advanceOwnsFlashAndTrailTime() {
		var gauge = new StatusGauge(93, 11, 78);
		gauge.advance(10, 10, 0.5F, true);
		assertEquals(2, gauge.getLightTicks(), 0.001F);

		gauge.advance(10, 10, 0.5F, true);
		assertEquals(1.5F, gauge.getLightTicks(), 0.001F);
		assertEquals(9.375F, gauge.getRenderedValue(), 0.001F);
	}

	@Test
	public void hiddenFramesDoNotConsumeFlashOrTrailUntilNextVisibleFrame() {
		var gauge = new StatusGauge(93, 11, 78);
		gauge.advance(10, 10, 0.5F, true);
		gauge.advance(10, 10, 0.5F, false);
		assertEquals(1.5F, gauge.getLightTicks(), 0.001F);

		gauge.advance(10, 10, 0.5F, false);
		assertEquals(1.5F, gauge.getLightTicks(), 0.001F);

		gauge.advance(10, 10, 0.5F, true);
		assertEquals(1.5F, gauge.getLightTicks(), 0.001F);
	}

	@Test
	public void valueLerpUsesAdvanceDeltaAndLossCreatesTrail() {
		var gauge = new StatusGauge(93, 11, 78);
		gauge.advance(10, 10, 0, true);
		gauge.advance(5, 10, 0.5F, true);
		assertEquals(3.75F, gauge.getRenderedValue(), 0.001F);
		assertEquals(2, gauge.getLightTicks(), 0.001F);
		assertEquals(39F, gauge.getLightWidth(), 0.001F);

		gauge.advance(5, 10, 0.25F, true);
		assertEquals(4.21875F, gauge.getRenderedValue(), 0.001F);
		assertEquals(1.5F, gauge.getLightTicks(), 0.001F);
		assertEquals(35.1F, gauge.getLightWidth(), 0.001F);
	}

	@Test
	public void firstVisibleHitDrawsFullFlashBeforeAnyDecay() {
		var gauge = new StatusGauge(93, 11, 78);
		gauge.advance(0, 10, 0, true);
		gauge.advance(5, 10, 0.5F, true);
		assertEquals(2, gauge.getLightTicks(), 0.001F);
		assertEquals(0, gauge.getLightWidth(), 0.001F);
	}

	@Test
	public void pausedDeltaKeepsAnimationState() {
		var gauge = new StatusGauge(93, 11, 78);
		gauge.advance(10, 10, 0, true);
		gauge.advance(10, 10, 0, true);
		assertEquals(2, gauge.getLightTicks(), 0.001F);
		assertEquals(0, gauge.getRenderedValue(), 0.001F);
	}

	@Test
	public void accessorsExposeLossSegmentWithoutAdvancingTime() {
		var gauge = new StatusGauge(93, 11, 78);
		gauge.advance(10, 10, 1, true);
		gauge.advance(5, 10, 1, true);
		assertEquals(0.5F, gauge.getFill(), 0.001F);
		assertEquals(39, gauge.getTrailStart(), 0.001F);
		assertEquals(39, gauge.getTrailWidth(), 0.001F);
		assertEquals(39, gauge.getTrailStart(), 0.001F);
		assertEquals(2, gauge.getLightTicks(), 0.001F);
	}

	@Test
	public void clearResetsAnimationStateForFreshPrepare() {
		var gauge = new StatusGauge(93, 11, 78);
		gauge.advance(10, 10, 0.5F, true);
		gauge.clear();
		assertEquals(0, gauge.getRenderedValue(), 0.001F);
		assertEquals(0, gauge.getLightTicks(), 0.001F);
		assertEquals(0, gauge.getLightWidth(), 0.001F);
	}

	@Test
	public void newRationalityGaugeUsesFullSignedRange() {
		var panel = new ProbePanel(true);
		var values = new float[]{-20, -10, 0, 10, 20};
		for (int index = 0; index < values.length; index++) {
			panel.prepare(values[index], 20, 1);
			assertEquals(index / 4F, panel.fill(), 0.001F);
		}
	}

	@Test
	public void newHealthGaugeKeepsUnsignedRange() {
		var panel = new ProbePanel(false);
		panel.prepare(10, 20, 1);
		assertEquals(0.5F, panel.fill(), 0.001F);
	}

	private static class ProbePanel extends PanelStatusBar {
		private ProbePanel(boolean rationality) {
			super(rationality, Identifier.fromNamespaceAndPath("lobecorp", "probe/box"),
					Identifier.fromNamespaceAndPath("lobecorp", "probe/icon"));
		}

		@Override
		protected float deltaTicks(float delta) {
			return delta;
		}

		private float fill() {
			return gauge.getFill();
		}
	}
}

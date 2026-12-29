package org.unitego.lobecorp.client.hud.boss;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.hud.AbstractHud;
import org.unitego.lobecorp.client.hud.RectangleHudRenderer;
import org.unitego.seedoflight.api.client.hud.TextHudRenderer;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.TheQueenOfHatred;

import java.util.Comparator;
import java.util.function.BiConsumer;

/// 憎恶皇后的程序化占位顶部 Boss 血条，按三阶段切换配色、阶段指示格与副标题。
@NullMarked
public final class QueenBossBarHud extends AbstractHud {
	public static final Identifier ID = Lobecorp.id("queen_boss_bar");
	public static final QueenBossBarHud INSTANCE = new QueenBossBarHud();
	private static final double DISPLAY_RANGE = 64.0;
	private static final float BAR_WIDTH = 240.0F;
	private static final float BAR_HEIGHT = 10.0F;
	private static final float BORDER = 1.5F;
	private static final float TOP_MARGIN = 14.0F;
	private static final float PIP_SIZE = 6.0F;
	private static final float PIP_GAP = 3.0F;

	private final RectangleHudRenderer outerFrame = new RectangleHudRenderer();
	private final RectangleHudRenderer trackBackground = new RectangleHudRenderer();
	private final RectangleHudRenderer trailFill = new RectangleHudRenderer();
	private final RectangleHudRenderer healthFill = new RectangleHudRenderer();
	private final RectangleHudRenderer[] phasePips = {
			new RectangleHudRenderer(),
			new RectangleHudRenderer(),
			new RectangleHudRenderer()
	};
	private final TextHudRenderer titleText = new TextHudRenderer();
	private final TextHudRenderer healthText = new TextHudRenderer();

	private int trackedEntityId = -1;
	private float displayedTrailRatio = 1.0F;
	@Nullable BiConsumer<GuiGraphicsExtractor, Runnable> overlay;

	private QueenBossBarHud() {
		setFitToScreen(true);
		titleText.setAlignment(TextHudRenderer.Alignment.CENTER);
		titleText.setShadow(true);
		healthText.setAlignment(TextHudRenderer.Alignment.CENTER);
		healthText.setShadow(true);

		add(outerFrame);
		add(trackBackground);
		add(trailFill);
		add(healthFill);
		for (RectangleHudRenderer pip : phasePips) {
			add(pip);
		}
		add(titleText);
		add(healthText);
	}

	@Override
	protected void onSessionChanged() {
		trackedEntityId = -1;
		displayedTrailRatio = 1.0F;
	}

	@Override
	protected void prepareFrame(float delta) {
		TheQueenOfHatred boss = findNearestBoss();
		if (boss == null) {
			setVisible(false);
			trackedEntityId = -1;
			return;
		}
		setVisible(true);

		float maxHealth = Math.max(1.0F, boss.getMaxHealth());
		float ratio = Mth.clamp(boss.getHealth() / maxHealth, 0.0F, 1.0F);
		if (trackedEntityId != boss.getId()) {
			trackedEntityId = boss.getId();
			displayedTrailRatio = ratio;
		} else if (ratio < displayedTrailRatio) {
			displayedTrailRatio = Mth.lerp(Math.min(1.0F, delta * 0.12F), displayedTrailRatio, ratio);
		} else {
			displayedTrailRatio = ratio;
		}

		int phase = boss.getPhase();
		int borderColor;
		int topFillColor;
		int bottomFillColor;
		int trailColor;
		int pipActiveColor;
		String phaseLabel;

		switch (phase) {
			case TheQueenOfHatred.PHASE_TWO -> {
				borderColor = 0xFF3A0A28;
				topFillColor = 0xFFE6399B;
				bottomFillColor = 0xFF8C1D6B;
				trailColor = 0xCCFF9BD2;
				pipActiveColor = 0xFFFF55B8;
				phaseLabel = "二阶段 · 歇斯底里";
			}
			case TheQueenOfHatred.PHASE_THREE -> {
				borderColor = 0xFF240306;
				topFillColor = 0xFFD61A2C;
				bottomFillColor = 0xFF6E0812;
				trailColor = 0xCCFF7A85;
				pipActiveColor = 0xFFFF2A3C;
				phaseLabel = "三阶段 · 失控的憎恶";
			}
			default -> {
				borderColor = 0xFF5A2044;
				topFillColor = 0xFFFFA6D6;
				bottomFillColor = 0xFFE86BB5;
				trailColor = 0xCCFFE0F2;
				pipActiveColor = 0xFFFFC2E5;
				phaseLabel = "一阶段 · 爱与正义的魔法少女";
			}
		}

		float centerX = getWidth() * 0.5F;
		float barLeft = centerX - BAR_WIDTH * 0.5F;
		float barTop = TOP_MARGIN + 13.0F;

		titleText.setText(Component.literal(boss.getDisplayName().getString() + "  [" + phaseLabel + "]"));
		titleText.setColor(0xFFFDF4FA);
		titleText.setPosition(centerX, TOP_MARGIN);

		outerFrame.setColor(borderColor);
		outerFrame.setPosition(barLeft - BORDER, barTop - BORDER);
		outerFrame.setSize(BAR_WIDTH + BORDER * 2.0F, BAR_HEIGHT + BORDER * 2.0F);

		trackBackground.setColor(0xD8140C14);
		trackBackground.setPosition(barLeft, barTop);
		trackBackground.setSize(BAR_WIDTH, BAR_HEIGHT);

		trailFill.setColor(trailColor);
		trailFill.setPosition(barLeft, barTop);
		trailFill.setSize(BAR_WIDTH * displayedTrailRatio, BAR_HEIGHT);

		healthFill.setColors(topFillColor, bottomFillColor);
		healthFill.setPosition(barLeft, barTop);
		healthFill.setSize(BAR_WIDTH * ratio, BAR_HEIGHT);

		int remainingBars = Math.clamp(4 - phase, 1, 3);
		float pipsTotalWidth = phasePips.length * PIP_SIZE + (phasePips.length - 1) * PIP_GAP;
		float pipsStartX = barLeft + BAR_WIDTH - pipsTotalWidth;
		float pipsY = barTop + BAR_HEIGHT + 3.0F;
		for (int index = 0; index < phasePips.length; index++) {
			RectangleHudRenderer pip = phasePips[index];
			pip.setColor(index < remainingBars ? pipActiveColor : 0x88352430);
			pip.setPosition(pipsStartX + index * (PIP_SIZE + PIP_GAP), pipsY);
			pip.setSize(PIP_SIZE, PIP_SIZE);
		}

		healthText.setText(Component.literal(String.format("%.0f / %.0f", boss.getHealth(), maxHealth)));
		healthText.setColor(0xFFEBDCE6);
		healthText.setPosition(centerX, barTop + BAR_HEIGHT + 2.0F);
	}

	@Override
	protected void renderContent(GuiGraphicsExtractor graphics, float x, float y, float width, float height) {
		if (overlay == null) {
			super.renderContent(graphics, x, y, width, height);
		} else {
			overlay.accept(graphics, () -> super.renderContent(graphics, x, y, width, height));
		}
	}

	private static @Nullable TheQueenOfHatred findNearestBoss() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null) {
			return null;
		}
		var player = minecraft.player;
		return minecraft.level.getEntitiesOfClass(
						TheQueenOfHatred.class,
						player.getBoundingBox().inflate(DISPLAY_RANGE),
						TheQueenOfHatred::isAlive)
				.stream()
				.min(Comparator.comparingDouble(player::distanceToSqr))
				.orElse(null);
	}
}

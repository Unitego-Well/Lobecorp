package org.unitego.lobecorp.client.hud.status.bar;

import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.NullMarked;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.util.entity.damage.LcShieldUtil;
import org.unitego.lobecorp.client.hud.TextureLayer;
import org.unitego.lobecorp.client.hud.status.StatusBarComponent;

/// 四色护盾条按伤害类型选择纹理；当前值为零时跳过条形绘制，数值文本沿用基类。
@NullMarked
public class ShieldBarComponent extends StatusBarComponent {
	private final LcDamageType type;

	public ShieldBarComponent(LcDamageType type) {
		super(new StatusGauge(93, 11, 78), createView(type));
		this.type = type;
	}

	private static StatusGaugeView createView(LcDamageType type) {
		String name = switch (type) {
			case PHYSICS -> "physic";
			case SPIRIT -> "spirit";
			case EROSION -> "erosion";
			case THE_SOUL -> "soul";
		};
		String path = "hud/bar/shield/" + name + "_shield_bar";
		return new StatusGaugeView(
				new TextureLayer(Identifier.fromNamespaceAndPath("seed_of_light", path + "_bottom"), 0, 0, 93, 11),
				new TextureLayer(Identifier.fromNamespaceAndPath("seed_of_light", path), 14, 2, 78, 7),
				new TextureLayer(Identifier.fromNamespaceAndPath("seed_of_light", path + "_light"), 0, 0, 93, 11));
	}

	@Override
	protected void renderGauge(GuiGraphicsExtractor graphics, float x, float y) {
		if (currentValue == 0) {
			return;
		}

		super.renderGauge(graphics, x, y);
	}

	@Override
	protected float getValueFromSource() {
		return player == null ? 0 : LcShieldUtil.remaining(player, type);
	}

	@Override
	protected float getMaximumFromSource() {
		return player == null ? 0 : LcShieldUtil.capacity(player, type);
	}
}

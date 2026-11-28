package org.unitego.lobecorp.client.particle.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.unitego.lobecorp.client.visual.text.GlyphFrame;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.network.tc.damage.DamageParticlePayload;

public class ScreenDamageContent implements IScreenParticleContent {
	private static final float ICON_SIZE = 9;
	private static final float ICON_GAP = 2;
	private static final Identifier PHYSICS = texture("physics");
	private static final Identifier SPIRIT = texture("spirit");
	private static final Identifier EROSION = texture("erosion");
	private static final Identifier THE_SOUL = texture("the_soul");
	private static final Identifier HEALTH_ADD = texture("full_add");
	private static final Identifier HEALTH_REDUCE = texture("full_reduce");
	private static final Identifier RATIONALITY_ADD = texture("rationality_add");
	private static final Identifier RATIONALITY_REDUCE = texture("rationality_reduce");
	private static final Identifier MAGIC = texture("magic");
	private static final Appearance PHYSICS_STYLE = new Appearance(0xFF3E1010, 0xFFD3211D, PHYSICS);
	private static final Appearance SPIRIT_STYLE = new Appearance(0xFF591437, 0xFFFFDDEF, SPIRIT);
	private static final Appearance EROSION_STYLE = new Appearance(0xFF1D002D, 0xFF7218BA, EROSION);
	private static final Appearance SOUL_STYLE = new Appearance(0xFF004264, 0xFF60F5FA, THE_SOUL);
	private static final Appearance HEALTH_STYLE = new Appearance(0xFF3E1010, 0xFFD3211D, HEALTH_REDUCE);
	private static final Appearance MAGIC_STYLE = new Appearance(0xFF1D002D, 0xFFC33ED9, MAGIC);
	private static final Appearance RECOVERY_STYLE = new Appearance(0xFF174719, 0xFFA2EA5F, HEALTH_ADD);
	private static final Appearance SOUL_RECOVERY_STYLE = new Appearance(0xFF174719, 0xFFA2EA5F, THE_SOUL);
	private static final Appearance RATIONALITY_GAIN_STYLE = new Appearance(0xFF003594, 0xFFA8F9FF, RATIONALITY_ADD);
	private static final Appearance RATIONALITY_LOSS_STYLE = new Appearance(0xFF3E1010, 0xFFD3211D, RATIONALITY_REDUCE);
	private final IScreenParticleContent text;
	private final ScreenTextureContent icon;

	public ScreenDamageContent(IScreenParticleContent text, Identifier texture) {
		this.text = text;
		this.icon = new ScreenTextureContent(texture, ICON_SIZE, ICON_SIZE);
	}

	public static Appearance appearanceFor(int kind, int channel) {
		return switch (kind) {
			case DamageParticlePayload.RECOVERY_SPIRIT -> RATIONALITY_GAIN_STYLE;
			case DamageParticlePayload.RATIONALITY_LOSS -> RATIONALITY_LOSS_STYLE;
			case DamageParticlePayload.DAMAGE_SPIRIT -> SPIRIT_STYLE;
			case DamageParticlePayload.DAMAGE_SOUL -> SOUL_STYLE;
			case DamageParticlePayload.DAMAGE -> channel == LcDamageType.THE_SOUL.ordinal() ? HEALTH_STYLE : damageAppearance(channel);
			case DamageParticlePayload.RECOVERY -> RECOVERY_STYLE;
			case DamageParticlePayload.RECOVERY_SOUL -> SOUL_RECOVERY_STYLE;
			default -> damageAppearance(channel);
		};
	}

	private static Appearance damageAppearance(int channel) {
		var types = LcDamageType.values();
		if (channel < 0 || channel >= types.length) {
			return MAGIC_STYLE;
		}

		return switch (types[channel]) {
			case PHYSICS -> PHYSICS_STYLE;
			case SPIRIT -> SPIRIT_STYLE;
			case EROSION -> EROSION_STYLE;
			case THE_SOUL -> SOUL_STYLE;
		};
	}

	private static Identifier texture(String name) {
		return Lobecorp.id("textures/particle/damage_type/" + name + ".png");
	}

	@Override
	public float width() {
		return ICON_SIZE + ICON_GAP + text.width();
	}

	@Override
	public float height() {
		return Math.max(ICON_SIZE, text.height());
	}

	@Override
	public void extract(GuiGraphicsExtractor graphics, float opacity) {
		extract(graphics, opacity, 0);
	}

	@Override
	public void extract(GuiGraphicsExtractor graphics, float opacity, float highlight) {
		extract(graphics, new GlyphFrame(GlyphFrame.STILL.rotation(), GlyphFrame.UNIT, 0, 0, opacity, highlight));
	}

	@Override
	public void extract(GuiGraphicsExtractor graphics, GlyphFrame frame) {
		var pose = graphics.pose();
		pose.pushMatrix();
		pose.translate((ICON_SIZE - width()) / 2, 0);
		icon.extract(graphics, frame.opacity());
		pose.popMatrix();
		pose.pushMatrix();
		pose.translate((ICON_SIZE + ICON_GAP) / 2, 0);
		text.extract(graphics, frame);
		pose.popMatrix();
	}

	public record Appearance(int outlineColor, int textColor, @Nullable Identifier icon) {
	}
}

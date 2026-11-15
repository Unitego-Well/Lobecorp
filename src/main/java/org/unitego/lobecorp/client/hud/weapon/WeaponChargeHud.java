package org.unitego.lobecorp.client.hud.weapon;

import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.hud.AbstractHud;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;
import org.unitego.lobecorp.world.item.component.equipment.ProjectileShotComponent;
import org.unitego.lobecorp.world.item.equipment.WeaponUseState;
import org.unitego.lobecorp.world.item.equipment.attack.RangedAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.EgoWeaponItem;

public class WeaponChargeHud extends AbstractHud {
	public static final Identifier CROSSHAIR_ID = Lobecorp.id("weapon_charge_crosshair");
	public static final Identifier HOTBAR_ID = Lobecorp.id("weapon_charge_hotbar");
	public static final WeaponChargeHud CROSSHAIR = new WeaponChargeHud(AttackIndicatorStatus.CROSSHAIR);
	public static final WeaponChargeHud HOTBAR = new WeaponChargeHud(AttackIndicatorStatus.HOTBAR);
	private static final Identifier REMOTE_BOTTOM = Lobecorp.id("equipment/hud_bar/remote_bottom");
	private static final Identifier REMOTE_GUN = Lobecorp.id("equipment/hud_bar/remote_gun");
	private static final Identifier REMOTE_MAGIC_BULLET = Lobecorp.id("equipment/hud_bar/remote_magic_bullet");
	private static final Identifier BIG_REMOTE_BOTTOM = Lobecorp.id("equipment/hud_bar/big_remote_bottom");
	private static final Identifier BIG_REMOTE_GUN = Lobecorp.id("equipment/hud_bar/big_remote_gun");
	private static final Identifier BIG_REMOTE_MAGIC_BULLET = Lobecorp.id("equipment/hud_bar/big_remote_magic_bullet");
	private final AttackIndicatorStatus placement;

	public WeaponChargeHud(AttackIndicatorStatus placement) {
		this.placement = placement;
	}

	@Override
	protected void renderContent(GuiGraphicsExtractor graphics, float x, float y, float width, float height) {
		var minecraft = Minecraft.getInstance();
		var player = minecraft.player;
		if (player == null || minecraft.options.attackIndicator().get() != placement
				|| placement == AttackIndicatorStatus.CROSSHAIR && !minecraft.options.getCameraType().isFirstPerson()) {
			return;
		}

		var state = player.getExistingDataOrNull(LcAttachmentTypes.WEAPON_USE);
		if (state == null) {
			return;
		}

		renderHand(graphics, state, InteractionHand.MAIN_HAND);
		renderHand(graphics, state, InteractionHand.OFF_HAND);
	}

	private void renderHand(GuiGraphicsExtractor graphics, WeaponUseState state, InteractionHand hand) {
		var player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}

		var stack = player.getItemInHand(hand);
		if (stack.is(org.unitego.lobecorp.registry.world.item.EgoWeaponItems.MAGIC_BULLET.get())
				|| stack.is(org.unitego.lobecorp.registry.world.item.EgoWeaponItems.SOLEMN_LAMENT_BLACK.get())
				|| stack.is(org.unitego.lobecorp.registry.world.item.EgoWeaponItems.SOLEMN_LAMENT_WHITE.get())) {
			return;
		}
		if (!(stack.getItem() instanceof EgoWeaponItem weapon)
				|| !(weapon.attackDefinition() instanceof RangedAttackDefinition ranged) || !ranged.allows(hand)) {
			return;
		}

		var current = state.get(hand);
		if (current.isEmpty()) {
			return;
		}

		var charge = current.get();
		if (!charge.weapon().equals(BuiltInRegistries.ITEM.getKey(weapon))
				|| charge.mode() == WeaponUseState.Mode.COOLDOWN) {
			return;
		}

		float progress = charge.progress(player.level().getGameTime());
		if (progress <= 0) {
			return;
		}

		boolean right = (player.getMainArm() == HumanoidArm.RIGHT) == (hand == InteractionHand.MAIN_HAND);
		boolean crosshair = placement == AttackIndicatorStatus.CROSSHAIR;
		boolean magic = ranged.shot() instanceof ProjectileShotComponent projectile && projectile.throughBlocks();
		int size = crosshair ? 16 : 32;
		int left = graphics.guiWidth() / 2 + (crosshair ? (right ? 7 : -23) : (right ? 91 : -120));
		int top = crosshair ? graphics.guiHeight() / 2 - 8 : graphics.guiHeight() - 32;
		var bottom = crosshair ? REMOTE_BOTTOM : BIG_REMOTE_BOTTOM;
		var fill = crosshair ? (magic ? REMOTE_MAGIC_BULLET : REMOTE_GUN)
				: (magic ? BIG_REMOTE_MAGIC_BULLET : BIG_REMOTE_GUN);
		graphics.lobecorp$blitSprite(RenderPipelines.GUI_TEXTURED, bottom, left, top, size, size);
		int filled = (int) (progress * size);
		if (filled > 0) {
			graphics.lobecorp$blitSprite(RenderPipelines.GUI_TEXTURED, fill, size, size,
					0, size - filled, left, top + size - filled, size, filled, -1);
		}
	}

	@Override
	protected void onSessionChanged() {
	}
}

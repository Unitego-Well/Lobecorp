package org.unitego.lobecorp.client.conductor;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import org.unitego.lobecorp.client.conductor.input.ConductorManualSkillControl;
import org.unitego.lobecorp.client.conductor.render.ConductorCamera;
import org.unitego.lobecorp.client.conductor.render.ConductorCamera.View;
import org.unitego.lobecorp.client.visual.input.PlayerInteractionControl;
import org.unitego.lobecorp.conductor.ability.ConductorTargetingResolver;
import org.unitego.lobecorp.conductor.ability.EntitySkillConductorAbility;
import org.unitego.lobecorp.conductor.ability.IConductorTargeting;
import org.unitego.lobecorp.config.ConductorRules;
import org.unitego.lobecorp.conductor.data.ConductorData;
import org.unitego.lobecorp.conductor.data.ConductorDirectory;
import org.unitego.lobecorp.network.ts.ConductorCommandPayload;
import org.unitego.lobecorp.network.ts.ConductorViewPayload;
import org.unitego.lobecorp.registry.client.conductor.ConductorKeyMappings;
import org.unitego.lobecorp.registry.world.entity.skill.TheQueenOfHatredSkills;
import org.unitego.lobecorp.util.entity.combat.CombatUtil;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.LaserSkill;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;


public class ConductorControls {
	/// 拖动开始判定的最小距离，单位为 GUI 像素。
	private static final double DRAG_THRESHOLD = 5.0D;
	/// 选择与确认操作使用的左键编号。
	private static final int MOUSE_LEFT = GLFW.GLFW_MOUSE_BUTTON_LEFT;
	/// 取消与相机拖动使用的右键编号。
	private static final int MOUSE_RIGHT = GLFW.GLFW_MOUSE_BUTTON_RIGHT;
	/// 指挥家视角中需要隐藏的原版 HUD 图层。
	private static final Set<Identifier> HIDDEN_HUD_LAYERS = Set.of(
			VanillaGuiLayers.CROSSHAIR, VanillaGuiLayers.HOTBAR, VanillaGuiLayers.PLAYER_HEALTH,
			VanillaGuiLayers.ARMOR_LEVEL, VanillaGuiLayers.FOOD_LEVEL, VanillaGuiLayers.AIR_LEVEL,
			VanillaGuiLayers.CONTEXTUAL_INFO_BAR_BACKGROUND, VanillaGuiLayers.EXPERIENCE_LEVEL,
			VanillaGuiLayers.CONTEXTUAL_INFO_BAR, VanillaGuiLayers.SELECTED_ITEM_NAME);
	/// 双击识别的最大时间间隔，单位为毫秒。
	private static final long DOUBLE_CLICK_MS = 250L;
	/// 相机平移使用的中键编号。
	private static final int MOUSE_MIDDLE = GLFW.GLFW_MOUSE_BUTTON_MIDDLE;
	/// 当前选择成员的有序 UUID 集合。
	private static final ConductorSelection SELECTED = new ConductorSelection();
	private static boolean active;
	private static boolean following;
	private static UUID followedUnit;
	private static UUID lastClickedUnit;
	private static long lastUnitClick;
	private static boolean moveUp;
	private static boolean moveDown;
	private static boolean moveLeft;
	private static boolean moveRight;
	private static boolean rotateLeft;
	private static boolean rotateRight;
	private static boolean dragging;
	private static double dragX;
	private static double dragY;
	private static boolean rightPressed;
	private static boolean rightDragging;
	private static double rightDownX;
	private static double rightDownY;
	private static ConductorCommandPayload.Action pending;
	private static String pendingSkill = "";
	private static UUID pendingSkillUnit;
	/// 鼠标进入 HUD 时保留的上一次世界瞄准位置。
	private static Vec3 lastAimPosition;

	public static void onGuiLayer(RenderGuiLayerEvent.Pre event) {
		if (active && HIDDEN_HUD_LAYERS.contains(event.getName())) {
			event.setCanceled(true);
		}
	}

	public static boolean active() {
		return active;
	}

	public static boolean following() {
		return following;
	}

	public static void exitFromHud(Minecraft minecraft) {
		if (active) {
			exit(minecraft);
		}
	}

	public static void cancelCurrentAction() {
		if (pending != null) {
			setPending(null);
		} else if (following) {
			cancelFollowing();
		}
	}

	public static boolean handleKeyboard(long handle, KeyEvent event, int action) {
		if (!active) {
			return false;
		}

		Minecraft minecraft = Minecraft.getInstance();

		if (handle != minecraft.getWindow().handle()) {
			return false;
		}

		if (minecraft.screen != null) {
			return false;
		}

		if (minecraft.options.keyDebugModifier.matches(event) || minecraft.options.keyDebugModifier.isDown()
				|| minecraft.options.keyDebugOverlay.matches(event) || minecraft.options.keyScreenshot.matches(event)
				|| minecraft.options.keyFullscreen.matches(event)) {
			return false;
		}

		if (ConductorHud.INSTANCE.handleSearchKey(event, action)) {
			return true;
		}

		if (ConductorHud.INSTANCE.handleSkillKey(event, action)) {
			return true;
		}

		if (action == InputConstants.PRESS && event.isEscape()) {
			if (pending != null) {
				setPending(null);
			} else if (following) {
				cancelFollowing();
			} else {
				exit(minecraft);
			}
			return true;
		}

		boolean down = action != InputConstants.RELEASE;

		if (minecraft.options.keyUp.matches(event)) {
			moveUp = down;
		}

		if (minecraft.options.keyDown.matches(event)) {
			moveDown = down;
		}

		if (minecraft.options.keyLeft.matches(event)) {
			moveLeft = down;
		}

		if (minecraft.options.keyRight.matches(event)) {
			moveRight = down;
		}

		if (ConductorKeyMappings.matchesRotateLeft(event)) {
			rotateLeft = down;
		}

		if (ConductorKeyMappings.matchesRotateRight(event)) {
			rotateRight = down;
		}
		return minecraft.options.keyUp.matches(event) || minecraft.options.keyDown.matches(event)
				|| minecraft.options.keyLeft.matches(event) || minecraft.options.keyRight.matches(event)
				|| ConductorKeyMappings.matchesRotateLeft(event) || ConductorKeyMappings.matchesRotateRight(event);
	}

	public static boolean handleCharTyped(long handle, CharacterEvent event) {
		return active && Minecraft.getInstance().screen == null
				&& ConductorHud.INSTANCE.handleCharTyped(handle, event);
	}

	public static List<UUID> selected() {
		return SELECTED.ordered();
	}

	public static boolean isSelected(UUID member) {
		return SELECTED.contains(member);
	}

	public static boolean isTargeted(UUID entity) {
		return active && SELECTED.isTargeted(entity, ConductorClient.snapshot());
	}

	public static boolean isAttackTarget(UUID entity) {
		return active && SELECTED.isAttackTarget(entity, ConductorClient.snapshot());
	}

	public static List<UUID> controlledSelection() {
		var directory = ConductorClient.snapshot();
		return selected().stream().filter(id -> directory.unit(id) != null).toList();
	}

	public static boolean hasControlledSelection() {
		var directory = ConductorClient.snapshot();
		for (var member : selected()) {
			if (directory.unit(member) != null) {
				return true;
			}
		}
		return false;
	}

	public static boolean isDrag(double startX, double startY, double endX, double endY) {
		return Math.abs(endX - startX) + Math.abs(endY - startY) >= DRAG_THRESHOLD;
	}

	public static void cancelDoubleClick() {
		lastClickedUnit = null;
	}

	public static void clickedUnit(UUID member) {
		ConductorHud.INSTANCE.setFocusedMember(member);
		long now = System.currentTimeMillis();

		if (member.equals(lastClickedUnit) && now - lastUnitClick < DOUBLE_CLICK_MS) {
			followUnit(member, false);
			lastClickedUnit = null;
		} else {
			lastClickedUnit = member;
		}
		lastUnitClick = now;
	}

	public static void followUnit(UUID member, boolean toggle) {
		Minecraft minecraft = Minecraft.getInstance();

		if (minecraft.level == null || !(minecraft.level.getEntity(member) instanceof LivingEntity living) || !living.isAlive()) {
			return;
		}

		SELECTED.add(member);
		ConductorHud.INSTANCE.setFocusedMember(member);

		if (toggle && following && member.equals(followedUnit)) {
			cancelFollowing();
		} else {
			followedUnit = member;
			following = true;
			ConductorCamera.focus(living.position());
		}
	}

	private static void cancelFollowing() {
		if (following) {
			ConductorCamera.releaseFollowing();
		}
		following = false;
		followedUnit = null;
	}

	public static void selectMember(UUID member, boolean multiple) {
		if (!multiple) {
			SELECTED.clear();
		}

		if (multiple && SELECTED.contains(member)) {
			SELECTED.remove(member);
		} else {
			SELECTED.add(member);
		}
	}

	public static void selectRange(List<UUID> members, UUID anchor, UUID member) {
		int start = members.indexOf(anchor);
		int end = members.indexOf(member);

		if (end < 0) {
			return;
		}

		if (start < 0) {
			start = end;
		}
		members.subList(Math.min(start, end), Math.max(start, end) + 1).forEach(SELECTED::add);
	}

	public static List<UUID> skillUnits(UUID current) {
		Minecraft minecraft = Minecraft.getInstance();
		Entity source = minecraft.level == null || current == null ? null : minecraft.level.getEntity(current);

		if (source == null) {
			return current != null && ConductorClient.unit(current) != null ? List.of(current) : List.of();
		}

		List<UUID> units = selected().stream().filter(member -> {
			Entity entity = minecraft.level.getEntity(member);
			return entity instanceof Mob && entity.getType() == source.getType()
					&& ConductorClient.unit(member) != null;
		}).toList();
		return units;
	}

	public static void removeMember(UUID member) {
		SELECTED.remove(member);
	}

	public static boolean focusMember(UUID member) {
		Minecraft minecraft = Minecraft.getInstance();
		Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(member);

		if (entity == null) {
			return false;
		}

		ConductorCamera.focus(entity.position());
		return true;
	}

	public static void releaseCameraKeys() {
		clearCameraKeys();
	}

	public static boolean dragging() {
		return dragging;
	}

	public static double dragStartX() {
		return dragX;
	}

	public static double dragStartY() {
		return dragY;
	}

	public static ConductorCommandPayload.Action pendingAction() {
		return pending;
	}

	public static void setPending(ConductorCommandPayload.Action action) {
		pending = action;
		pendingSkill = "";
		pendingSkillUnit = null;
		lastAimPosition = null;
	}

	public static boolean isPendingSkill(String skill, UUID unit) {
		return pending == ConductorCommandPayload.Action.CAST && pendingSkill.equals(skill)
				&& unit != null && unit.equals(pendingSkillUnit);
	}

	public static String pendingSkill() {
		return pendingSkill;
	}

	public static UUID pendingSkillUnit() {
		return pendingSkillUnit;
	}

	public static void castFacing() {
		Minecraft minecraft = Minecraft.getInstance();

		if (minecraft.level == null || pendingSkillUnit == null
				|| !(minecraft.level.getEntity(pendingSkillUnit) instanceof Mob mob)) {
			return;
		}

		IConductorTargeting targeting = ConductorTargetingResolver.find(mob, pendingSkill);

		if (targeting == null || !targeting.directional()
				|| targeting instanceof EntitySkillConductorAbility entitySkill && !entitySkill.canBeginCast(mob)) {
			return;
		}

		ConductorData.Unit unit = ConductorClient.unit(pendingSkillUnit);

		if (unit == null) {
			return;
		}

		ConductorClient.sendTarget(ConductorCommandPayload.Action.CAST, unit.team(), "", skillUnits(pendingSkillUnit),
				null, 0, 0, 0, ConductorData.ControlMode.FULL, true, pendingSkill,
				ConductorCommandPayload.TargetSelection.POSITION);

		if (targeting instanceof EntitySkillConductorAbility.Laser) {
			ConductorManualSkillControl.track(skillUnits(pendingSkillUnit), Identifier.parse(pendingSkill));
		}
	}

	public static void setPendingSkill(String skill, UUID unit) {
		if (!isPendingSkill(skill, unit)) {
			lastAimPosition = null;
		}
		pending = ConductorCommandPayload.Action.CAST;
		pendingSkill = skill;
		pendingSkillUnit = unit;
	}

	public static void setPendingSkill(String skill) {
		var selection = selected();
		setPendingSkill(skill, selection.isEmpty() ? null : selection.getFirst());
	}

	public static void selectTeam(String team) {
		SELECTED.clear();
		ConductorClient.snapshot().units().forEach((id, unit) -> {
			if (unit.team().equals(team)) {
				SELECTED.add(UUID.fromString(id));
			}
		});
	}

	public static String selectedTeam() {
		for (UUID uuid : selected()) {
			ConductorData.Unit unit = ConductorClient.unit(uuid);

			if (unit != null) {
				return unit.team();
			}
		}

		return "";
	}

	public static void clearSession() {
		clearSessionState();
		ConductorHud.INSTANCE.setFocusedMember(null);
		ConductorClient.reset();
	}

	public static void onTick(ClientTickEvent.Post event) {
		Minecraft minecraft = Minecraft.getInstance();

		if (minecraft.player == null || minecraft.level == null || !minecraft.player.isAlive()) {
			if (active) {
				exit(minecraft);
			}
			return;
		}
		while (ConductorKeyMappings.consumeToggle()) {
			if (minecraft.screen == null) {
				if (active) {
					exit(minecraft);
				} else {
					enter(minecraft);
				}
			}
		}

		if (!active) {
			return;
		}

		if (!ConductorCamera.valid(minecraft)) {
			exit(minecraft);
			return;
		}
		if (PlayerInteractionControl.keyboardBlocked()) {
			clearCameraKeys();
			rightPressed = false;
			rightDragging = false;
			return;
		}

		if (minecraft.player.tickCount % ConductorRules.VIEW_SYNC_INTERVAL_TICKS == 0) {
			syncView(minecraft, true);
		}

		if (following && (!(minecraft.level.getEntity(followedUnit) instanceof LivingEntity target) || !target.isAlive())) {
			cancelFollowing();
		}

		if (minecraft.screen != null || !minecraft.isWindowActive()) {
			rightPressed = false;
			rightDragging = false;
			clearCameraKeys();
			if (!minecraft.mouseHandler.isMouseGrabbed()) {
				GLFW.glfwSetInputMode(minecraft.getWindow().handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
			}
		} else {
			if (minecraft.mouseHandler.isMouseGrabbed()) {
				minecraft.mouseHandler.releaseMouse();
			}
			GLFW.glfwSetInputMode(minecraft.getWindow().handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
		}
		ConductorManualSkillControl.tick(minecraft, predicate -> pickLivingEntity(minecraft, predicate));
	}

	public static @Nullable View cameraFrame(float partialTick) {
		Minecraft minecraft = Minecraft.getInstance();

		if (!active) {
			return null;
		}

		if (!ConductorCamera.valid(minecraft)) {
			exit(minecraft);
			return null;
		}

		boolean input = minecraft.screen == null && minecraft.isWindowActive();

		if (input) {
			updateRightDrag(minecraft);
		}
		int forward = input ? (moveUp ? 1 : 0) - (moveDown ? 1 : 0) : 0;
		int sideways = input ? (moveRight ? 1 : 0) - (moveLeft ? 1 : 0) : 0;
		int turning = input && !rightDragging ? (rotateRight ? 1 : 0) - (rotateLeft ? 1 : 0) : 0;

		if (forward != 0 || sideways != 0) {
			cancelFollowing();
		}
		return ConductorCamera.frame(partialTick, forward, sideways, turning, following ? followedUnit : null);
	}

	private static void syncView(Minecraft minecraft, boolean observing) {
		if (minecraft.getConnection() != null && minecraft.level != null) {
			ClientPacketDistributor.sendToServer(new ConductorViewPayload(observing,
					minecraft.level.dimension().identifier(), ConductorCamera.center()));
		}
	}

	private static void enter(Minecraft minecraft) {
		active = true;
		PlayerInteractionControl.acquire(ConductorControls.class, 100, () -> active,
				PlayerInteractionControl.Policy.OBSERVER, () -> {
				});
		clearCameraKeys();
		KeyMapping.releaseAll();
		ConductorHud.INSTANCE.resetLayout();
		cancelFollowing();
		ConductorCamera.open(minecraft);
		syncView(minecraft, true);
		minecraft.mouseHandler.releaseMouse();
		ConductorClient.requestSnapshot();
	}

	private static void exit(Minecraft minecraft) {
		if (active) {
			syncView(minecraft, false);
		}

		clearSessionState();

		if (minecraft.screen == null) {
			minecraft.mouseHandler.grabMouse();
		} else {
			GLFW.glfwSetInputMode(minecraft.getWindow().handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
		}
	}

	/// 卸载和注销只清理本地状态，不重新抓取鼠标或向已关闭连接发送消息。
	private static void clearSessionState() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.getWindow() != null && !minecraft.mouseHandler.isMouseGrabbed()) {
			GLFW.glfwSetInputMode(minecraft.getWindow().handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
		}
		active = false;
		PlayerInteractionControl.release(ConductorControls.class);
		cancelFollowing();
		lastClickedUnit = null;
		clearCameraKeys();
		KeyMapping.releaseAll();
		dragging = false;
		rightPressed = false;
		rightDragging = false;
		pending = null;
		pendingSkill = "";
		pendingSkillUnit = null;
		SELECTED.clear();
		lastAimPosition = null;
		ConductorHud.INSTANCE.resetLayout();
		ConductorManualSkillControl.clear();
		ConductorCamera.close();
	}

	private static void clearCameraKeys() {
		moveUp = false;
		moveDown = false;
		moveLeft = false;
		moveRight = false;
		rotateLeft = false;
		rotateRight = false;
	}

	public static void onMovement(MovementInputUpdateEvent event) {
		PlayerInteractionControl.movement(event);
	}

	public static void onScroll(InputEvent.MouseScrollingEvent event) {
		if (active && Minecraft.getInstance().screen == null) {
			Minecraft minecraft = Minecraft.getInstance();

			if (ConductorHud.INSTANCE.scroll(minecraft, event.getScrollDeltaY())) {
				event.setCanceled(true);
				return;
			}

			ConductorCamera.zoom(event.getScrollDeltaY());
			event.setCanceled(true);
		}
	}

	public static void onMouse(InputEvent.MouseButton.Pre event) {
		Minecraft minecraft = Minecraft.getInstance();

		if (!active || minecraft.screen != null) {
			return;
		}

		if (event.getButton() == MOUSE_MIDDLE) {
			handleMiddleMouse(event, minecraft);
		} else if (event.getButton() == MOUSE_LEFT) {
			handleLeftMouse(event, minecraft);
		} else if (event.getButton() == MOUSE_RIGHT) {
			handleRightMouse(event, minecraft);
		} else {
			event.setCanceled(true);
		}
	}

	/// 保留原中键跟随成员的处理顺序。
	private static void handleMiddleMouse(InputEvent.MouseButton.Pre event, Minecraft minecraft) {
		if (event.getAction() == InputConstants.PRESS) {
			UUID member = ConductorHud.INSTANCE.memberAtPointer(minecraft);

			if (member == null && !ConductorHud.INSTANCE.contains(minecraft)) {
				LivingEntity living = pickLivingEntity(minecraft);

				if (living != null) {
					member = living.getUUID();
				}
			}

			if (member != null) {
				followUnit(member, true);
			}
		}

		event.setCanceled(true);
	}

	/// 保留原左键选择与拖选的处理顺序。
	private static void handleLeftMouse(InputEvent.MouseButton.Pre event, Minecraft minecraft) {
		if (event.getAction() == InputConstants.PRESS) {
			if (ConductorHud.INSTANCE.click(minecraft)) {
				dragging = false;
				event.setCanceled(true);
				return;
			}

			if (pending != null) {
				order(minecraft);
				dragging = false;
				event.setCanceled(true);
				return;
			}

			dragging = true;
			dragX = minecraft.mouseHandler.xpos();
			dragY = minecraft.mouseHandler.ypos();
		} else if (event.getAction() == InputConstants.RELEASE && ConductorHud.INSTANCE.release()) {
			dragging = false;
			event.setCanceled(true);
			return;
		} else if (event.getAction() == InputConstants.RELEASE && dragging) {
			dragging = false;
			double endX = minecraft.mouseHandler.xpos();
			double endY = minecraft.mouseHandler.ypos();

			if (Math.abs(endX - dragX) + Math.abs(endY - dragY) >= DRAG_THRESHOLD) {
				lastClickedUnit = null;
				selectBox(minecraft, dragX, dragY, endX, endY);
			} else {
				LivingEntity entity = pickLivingEntity(minecraft);

				if (entity != null) {
					selectMember(entity.getUUID(), minecraft.hasControlDown());

					if (SELECTED.contains(entity.getUUID())) {
						clickedUnit(entity.getUUID());
					} else {
						lastClickedUnit = null;
					}
				} else {
					if (!minecraft.hasControlDown()) {
						SELECTED.clear();
					}
					lastClickedUnit = null;
				}
			}
		}

		event.setCanceled(true);
	}

	/// 保留原右键命令与相机拖动的处理顺序。
	private static void handleRightMouse(InputEvent.MouseButton.Pre event, Minecraft minecraft) {
		if (event.getAction() == InputConstants.PRESS && ConductorHud.INSTANCE.rightClick(minecraft)) {
			rightPressed = false;
			event.setCanceled(true);
			return;
		}

		if (event.getAction() == InputConstants.PRESS) {
			if (pending != null) {
				pending = null;
				pendingSkill = "";
				pendingSkillUnit = null;
				rightPressed = false;
			} else if (!ConductorHud.INSTANCE.contains(minecraft)) {
				rightPressed = true;
				rightDragging = false;
				rightDownX = minecraft.mouseHandler.xpos();
				rightDownY = minecraft.mouseHandler.ypos();
				ConductorCamera.beginDrag(rightDownX);
			}
		} else if (event.getAction() == InputConstants.RELEASE && rightPressed) {
			updateRightDrag(minecraft);

			if (!rightDragging && !ConductorHud.INSTANCE.contains(minecraft)) {
				order(minecraft);
			}

			rightPressed = false;
			rightDragging = false;
		}

		event.setCanceled(true);
	}

	private static void updateRightDrag(Minecraft minecraft) {
		if (!rightPressed) {
			return;
		}

		if (isDrag(rightDownX, rightDownY, minecraft.mouseHandler.xpos(), minecraft.mouseHandler.ypos())) {
			rightDragging = true;
		}

		if (rightDragging) {
			ConductorCamera.drag(minecraft.mouseHandler.xpos());
		}
	}

	private static void selectBox(Minecraft minecraft, double x1, double y1, double x2, double y2) {
		Camera camera = minecraft.gameRenderer.getMainCamera();
		Matrix4f matrix = camera.getViewRotationProjectionMatrix(new Matrix4f());
		double minX = Math.min(x1, x2);
		double maxX = Math.max(x1, x2);
		double minY = Math.min(y1, y2);
		double maxY = Math.max(y1, y2);
		SELECTED.clear();

		for (Entity entity : minecraft.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity mob) || !mob.isAlive()) {
				continue;
			}

			Vec3 relative = mob.getBoundingBox().getCenter().subtract(camera.position());
			var point = new Vector4f((float) relative.x, (float) relative.y, (float) relative.z, 1.0F).mul(matrix);

			if (point.w <= 0.0F) {
				continue;
			}

			double screenX = (point.x / point.w + 1.0D) * minecraft.getWindow().getWidth() / 2.0D;
			double screenY = (1.0D - point.y / point.w) * minecraft.getWindow().getHeight() / 2.0D;

			if (screenX >= minX && screenX <= maxX && screenY >= minY && screenY <= maxY) {
				SELECTED.add(mob.getUUID());
			}
		}

		SELECTED.preferTeam(ConductorHud.INSTANCE.selectedTeam(), ConductorClient.snapshot());
	}

	private static LivingEntity pickLivingEntity(Minecraft minecraft) {
		return pickLivingEntity(minecraft, LivingEntity::isAlive);
	}

	private static LivingEntity pickLivingEntity(Minecraft minecraft, Predicate<LivingEntity> predicate) {
		Camera camera = minecraft.gameRenderer.getMainCamera();
		Vec3 start = camera.position();
		Vec3 ray = ConductorCamera.pointerRay(minecraft);
		Vec3 end = start.add(ray.scale(ConductorCamera.pickDistance(minecraft, ray)));
		BlockHitResult block = minecraft.level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, minecraft.player));
		double limit = block.getLocation().distanceToSqr(start);
		LivingEntity picked = null;

		for (Entity candidate : minecraft.level.entitiesForRendering()) {
			if (!(candidate instanceof LivingEntity entity)) {
				continue;
			}

			if (!predicate.test(entity)) {
				continue;
			}

			var hit = entity.getBoundingBox().inflate(0.3D).clip(start, end);

			if (hit.isPresent() && hit.get().distanceToSqr(start) < limit) {
				limit = hit.get().distanceToSqr(start);
				picked = entity;
			}
		}

		return picked;
	}

	public static LivingEntity hoveredLivingEntity(Minecraft minecraft) {
		return active && minecraft.level != null && minecraft.screen == null
				&& !ConductorHud.INSTANCE.contains(minecraft) ? pickLivingEntity(minecraft) : null;
	}

	public static @Nullable AimPreview aimPreview(Minecraft minecraft) {
		AimPreview fallback = null;

		for (UUID unit : skillUnits(pendingSkillUnit)) {
			AimPreview preview = aimPreview(minecraft, unit);

			if (preview == null) {
				continue;
			}

			if (fallback == null) {
				fallback = preview;
			}

			if (preview.valid() && ConductorClient.abilityCooldownTicks(unit, Identifier.parse(pendingSkill)) == 0) {
				return preview;
			}
		}

		return fallback;
	}

	private static @Nullable AimPreview aimPreview(Minecraft minecraft, UUID caster) {
		if (!active || pending != ConductorCommandPayload.Action.CAST || minecraft.player == null
				|| minecraft.level == null
				|| caster == null || !(minecraft.level.getEntity(caster) instanceof Mob mob)) {
			return null;
		}

		IConductorTargeting targeting = ConductorTargetingResolver.find(mob, pendingSkill);

		if (targeting == null || !ConductorClient.hasAbility(mob.getUUID(), Identifier.parse(pendingSkill))) {
			return null;
		}

		boolean overHud = targeting.directional() && ConductorHud.INSTANCE.contains(minecraft);
		LivingEntity target = overHud ? null : pickLivingEntity(minecraft, entity -> entity != minecraft.player && entity != mob
				&& targeting.canTarget(mob, entity)
				&& CombatUtil.canTarget(mob, entity, ConductorClient.snapshot().allied(mob.getUUID(), entity.getUUID())));
		Vec3 position = overHud ? lastAimPosition != null ? lastAimPosition : targeting.facingPosition(mob)
				: ConductorCamera.pickGround(minecraft);

		if (!overHud && position != null) {
			lastAimPosition = position;
		}

		if (position == null && targeting.targetKind() == IConductorTargeting.TargetKind.POSITION) {
			return null;
		}

		if (position == null) {
			position = mob.position();
		}
		IConductorTargeting.TargetKind kind = targeting.targetKind();
		ConductorCommandPayload.TargetSelection selection = switch (kind) {
			case SELF -> ConductorCommandPayload.TargetSelection.NONE;
			case ENTITY -> ConductorCommandPayload.TargetSelection.ENTITY;
			case POSITION -> ConductorCommandPayload.TargetSelection.POSITION;
			case EITHER -> target == null ? ConductorCommandPayload.TargetSelection.POSITION
					: ConductorCommandPayload.TargetSelection.ENTITY;
		};
		boolean valid = CombatUtil.acceptsControl(mob) && targeting.isAvailable(mob)
				&& ConductorClient.abilityCooldownTicks(mob.getUUID(), Identifier.parse(pendingSkill)) == 0
				&& (!(targeting instanceof EntitySkillConductorAbility entitySkill) || entitySkill.canBeginCast(mob));
		boolean rangeLimited = false;
		Vec3 requested = position;

		if (selection == ConductorCommandPayload.TargetSelection.ENTITY) {
			if (target == null || !targeting.canTarget(mob, target)
					|| !CombatUtil.canTarget(mob, target, ConductorClient.snapshot().allied(mob.getUUID(), target.getUUID()))) {
				valid = false;
			} else {
				requested = targeting.targetPosition(mob, target, position);
				rangeLimited = targeting.hasRange(mob) && !targeting.isWithinRange(mob, requested);

				if (rangeLimited && kind == IConductorTargeting.TargetKind.EITHER) {
					selection = ConductorCommandPayload.TargetSelection.POSITION;
					target = null;
				} else if (rangeLimited) {
					valid = false;
				}
			}
		}

		if (selection == ConductorCommandPayload.TargetSelection.POSITION) {
			rangeLimited = targeting.hasRange(mob) && !targeting.isWithinRange(mob, requested);
		}

		Vec3 effective = targeting.correctPosition(mob, requested);

		if (selection == ConductorCommandPayload.TargetSelection.POSITION
				&& !targeting.canTargetPosition(mob, effective)) {
			valid = false;
		}

		if (targeting instanceof EntitySkillConductorAbility.Laser) {
			effective = LaserSkill.aimPosition(mob, target, requested);
		}
		return new AimPreview(mob, targeting, target, requested, effective, selection, valid, rangeLimited);
	}

	private static void order(Minecraft minecraft) {
		if (selected().isEmpty() || minecraft.player == null || minecraft.level == null) {
			return;
		}

		String team = selectedTeam();

		if (pending == ConductorCommandPayload.Action.CAST && pendingSkillUnit != null) {
			ConductorData.Unit unit = ConductorClient.unit(pendingSkillUnit);

			if (unit != null) {
				team = unit.team();
			}
		}

		if (team.isBlank()) {
			return;
		}

		boolean smartOrder = pending == null;
		ConductorCommandPayload.Action action = pending;
		LivingEntity target;

		if (smartOrder) {
			target = pickCommandTarget(minecraft, selected());
			action = target == null ? ConductorCommandPayload.Action.MOVE : ConductorCommandPayload.Action.ATTACK;
		} else if (action == ConductorCommandPayload.Action.ATTACK) {
			LivingEntity rawTarget = pickLivingEntity(minecraft);
			target = pickCommandTarget(minecraft, selected());

			if (target == null && rawTarget != null) {
				return;
			}
		} else {
			target = null;
		}

		Vec3 pos = ConductorCamera.pickGround(minecraft);

		if (pos == null) {
			if (target == null && action != ConductorCommandPayload.Action.CAST) {
				return;
			}

			pos = target == null ? Vec3.ZERO : target.position();
		}

		ConductorCommandPayload.TargetSelection targetSelection = ConductorCommandPayload.TargetSelection.NONE;

		if (action == ConductorCommandPayload.Action.CAST) {
			AimPreview preview = aimPreview(minecraft);

			if (preview == null || !preview.valid()) {
				return;
			}

			target = preview.target();
			targetSelection = preview.targetSelection();
			pos = preview.requestedPosition();
		}

		if (action == ConductorCommandPayload.Action.ATTACK && target == null) {
			action = ConductorCommandPayload.Action.ATTACK_POINT;
		}

		List<UUID> units = action == ConductorCommandPayload.Action.CAST && pendingSkillUnit != null
				? skillUnits(pendingSkillUnit) : controlledSelection();
		ConductorClient.sendTarget(action, team, "", units,
				(targetSelection == ConductorCommandPayload.TargetSelection.ENTITY
						|| action == ConductorCommandPayload.Action.ATTACK) && target != null
						? target.getUUID() : null,
				pos.x, pos.y, pos.z, ConductorData.ControlMode.FULL, false, pendingSkill, targetSelection);

		if (action == ConductorCommandPayload.Action.CAST && pendingSkill.equals(TheQueenOfHatredSkills.LASER.getId().toString())) {
			ConductorManualSkillControl.track(units, Identifier.parse(pendingSkill));
		}

		if (action != ConductorCommandPayload.Action.CAST) {
			setPending(null);
		}
	}

	private static LivingEntity pickCommandTarget(Minecraft minecraft, List<UUID> units) {
		ConductorDirectory snapshot = ConductorClient.snapshot();
		return pickLivingEntity(minecraft, entity -> entity != minecraft.player
				&& !units.contains(entity.getUUID())
				&& units.stream().anyMatch(uuid -> snapshot.unit(uuid) != null
				&& (minecraft.level != null && minecraft.level.getEntity(uuid) instanceof Mob mob
				? CombatUtil.acceptsControl(mob) && CombatUtil.canTarget(mob, entity, snapshot.allied(uuid, entity.getUUID()))
				: !snapshot.allied(uuid, entity.getUUID()))));
	}

	public static void openPanel() {
		openPanel(ConductorLdlibScreen.Tab.TEAMS);
	}

	public static void openPanel(ConductorLdlibScreen.Tab tab) {
		Minecraft minecraft = Minecraft.getInstance();

		if (active && (minecraft.screen == null || minecraft.screen instanceof ConductorLdlibScreen)) {
			minecraft.setScreen(ConductorLdlibScreen.create(tab));
			ConductorClient.requestSnapshot();
		}
	}

	public record AimPreview(Mob caster, IConductorTargeting targeting, @Nullable LivingEntity target,
	                         Vec3 requestedPosition, Vec3 effectivePosition,
	                         ConductorCommandPayload.TargetSelection targetSelection,
	                         boolean valid, boolean rangeLimited) {
	}
}

package org.unitego.lobecorp.client.visual.camera;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.unitego.lobecorp.world.entity.state.EntityStateTypes;

import java.util.Map;
import java.util.WeakHashMap;

/// 角色显示姿态和显式强制相机各自从当前角度过渡，服务端判定直接使用目标方向。
public class AttackFacingClient {
	/// 进入、切换和离开攻击朝向的客户端过渡长度，单位为游戏刻。
	private static final double TURN_TICKS = 3;
	private static final Map<LivingEntity, Turn> MODELS = new WeakHashMap<>();
	private static final Map<LocalPlayer, Turn> VIEWS = new WeakHashMap<>();

	public static void applyModel(LivingEntity entity, LivingEntityRenderState state, float partialTick) {
		float yaw = EntityStateTypes.LOCK_BODY_YAW.resolve(entity);
		float pitch = EntityStateTypes.LOCK_ATTACK_PITCH.resolve(entity);
		boolean alignsToHead = Float.isNaN(yaw) && EntityStateTypes.ALIGN_BODY_TO_HEAD.resolve(entity);
		var turn = MODELS.get(entity);
		if (entity.isPassenger() || !entity.isAlive() || turn == null && Float.isNaN(yaw) && !alignsToHead && !(entity instanceof Player)) {
			MODELS.remove(entity);
			return;
		}

		boolean unlocked = Float.isNaN(yaw) && !alignsToHead;
		if (turn != null && unlocked && (!Float.isNaN(turn.yaw) || turn.alignsToHead)) {
			turn.releasedAt = entity.tickCount;
		}

		float sign = state.isUpsideDown ? -1 : 1;
		// 解锁当刻，原版渲染快照可能还在混合攻击前的身体角度。
		float originalBody = turn != null && unlocked && turn.releasedAt == entity.tickCount
				? entity.yBodyRot : state.bodyRot;
		var original = new Facing(originalBody, state.bodyRot + state.yRot * sign, state.xRot * sign);
		double tick = entity.tickCount + (double) partialTick;
		if (turn == null) {
			turn = new Turn(original, yaw, pitch, alignsToHead, tick);
			MODELS.put(entity, turn);
		}

		var facing = turn.sample(original, yaw, pitch, alignsToHead, tick);
		state.bodyRot = facing.body;
		state.yRot = Mth.wrapDegrees(facing.head - facing.body) * sign;
		state.xRot = facing.pitch * sign;
		if (unlocked && !(entity instanceof Player) && tick - turn.began >= TURN_TICKS) {
			MODELS.remove(entity);
		}
	}

	public static void updateView(LivingEntity entity, float partialTick) {
		var player = Minecraft.getInstance().player;
		if (entity != player || player == null) {
			return;
		}

		float yaw = EntityStateTypes.LOCK_BODY_YAW.resolve(player);
		float pitch = EntityStateTypes.LOCK_ATTACK_PITCH.resolve(player);
		if (!EntityStateTypes.FORCE_ATTACK_VIEW.resolve(player) || Float.isNaN(yaw) || Float.isNaN(pitch)) {
			VIEWS.remove(player);
			return;
		}

		double tick = player.tickCount + (double) partialTick;
		var original = new Facing(player.getYRot(), player.getYRot(), player.getXRot());
		var turn = VIEWS.computeIfAbsent(player, _ -> new Turn(original, yaw, pitch, false, tick));
		var facing = turn.sample(original, yaw, pitch, false, tick);
		player.setYRot(facing.body);
		player.setXRot(facing.pitch);
	}

	private static class Turn {
		private Facing from;
		private Facing current;
		private float yaw;
		private float pitch;
		private boolean alignsToHead;
		private double began;
		private int releasedAt = -1;

		private Turn(Facing original, float yaw, float pitch, boolean alignsToHead, double began) {
			this.from = original;
			this.current = original;
			this.yaw = yaw;
			this.pitch = pitch;
			this.alignsToHead = alignsToHead;
			this.began = Float.isNaN(yaw) && !alignsToHead ? began - TURN_TICKS : began;
		}

		private Facing sample(Facing original, float yaw, float pitch, boolean alignsToHead, double tick) {
			if (this.alignsToHead != alignsToHead || Float.compare(this.yaw, yaw) != 0 || Float.compare(this.pitch, pitch) != 0) {
				from = current;
				this.yaw = yaw;
				this.pitch = pitch;
				this.alignsToHead = alignsToHead;
				began = tick;
			}

			float t = (float) Math.clamp((tick - began) / TURN_TICKS, 0, 1);
			float weight = t * t * (3 - 2 * t);
			float body = alignsToHead ? original.head : Float.isNaN(yaw) ? original.body : yaw;
			float head = Float.isNaN(pitch) || Float.isNaN(yaw) ? original.head : yaw;
			float headPitch = Float.isNaN(pitch) ? original.pitch : pitch;
			current = new Facing(Mth.rotLerp(weight, from.body, body),
					Mth.rotLerp(weight, from.head, head), Mth.lerp(weight, from.pitch, headPitch));
			return current;
		}
	}

	private static class Facing {
		private final float body;
		private final float head;
		private final float pitch;

		private Facing(float body, float head, float pitch) {
			this.body = body;
			this.head = head;
			this.pitch = pitch;
		}
	}
}

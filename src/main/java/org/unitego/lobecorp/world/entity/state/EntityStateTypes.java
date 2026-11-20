package org.unitego.lobecorp.world.entity.state;

import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import org.unitego.lobecorp.Lobecorp;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class EntityStateTypes {
	private static final Map<Identifier, EntityStateType<?>> TYPES = new LinkedHashMap<>();
	public static final EntityStateType<Boolean> BLOCK_MOVE_INPUT = register(new EntityStateType<>(
			Lobecorp.id("block_move_input"), Codec.BOOL, false, values -> values.stream().anyMatch(Boolean::booleanValue)));
	public static final EntityStateType<Boolean> BLOCK_SLOT_SWITCH = register(new EntityStateType<>(
			Lobecorp.id("block_slot_switch"), Codec.BOOL, false, values -> values.stream().anyMatch(Boolean::booleanValue)));
	public static final EntityStateType<Boolean> BLOCK_ITEM_DROP = register(new EntityStateType<>(
			Lobecorp.id("block_item_drop"), Codec.BOOL, false, values -> values.stream().anyMatch(Boolean::booleanValue)));
	/// 施放时固定角色头部俯仰，与本地相机分离。
	public static final EntityStateType<Float> LOCK_ATTACK_PITCH = register(new EntityStateType<>(
			Lobecorp.id("lock_attack_pitch"), Codec.FLOAT, Float.NaN, List::getLast));
	/// 仅需要实际转动相机的攻击声明此状态。
	public static final EntityStateType<Boolean> FORCE_ATTACK_VIEW = register(new EntityStateType<>(
			Lobecorp.id("force_attack_view"), Codec.BOOL, false, values -> values.stream().anyMatch(Boolean::booleanValue)));
	public static final EntityStateType<Float> LOCK_BODY_YAW = register(new EntityStateType<>(
			Lobecorp.id("lock_body_yaw"), Codec.FLOAT, Float.NaN, List::getLast));
	/// 出招期间把身体朝向对齐到头部水平朝向，服务端与客户端共用同一判定。
	public static final EntityStateType<Boolean> ALIGN_BODY_TO_HEAD = register(new EntityStateType<>(
			Lobecorp.id("align_body_to_head"), Codec.BOOL, false, values -> values.stream().anyMatch(Boolean::booleanValue)));

	private EntityStateTypes() {
	}

	private static <T> EntityStateType<T> register(EntityStateType<T> type) {
		if (TYPES.putIfAbsent(type.id(), type) != null) {
			throw new IllegalArgumentException("Duplicate entity state type: " + type.id());
		}
		return type;
	}

	@SuppressWarnings("unchecked")
	public static <T> EntityStateType<T> get(Identifier id) {
		return (EntityStateType<T>) TYPES.get(id);
	}

	public static Map<Identifier, EntityStateType<?>> all() {
		return Map.copyOf(TYPES);
	}
}

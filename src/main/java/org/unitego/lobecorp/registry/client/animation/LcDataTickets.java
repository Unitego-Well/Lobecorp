package org.unitego.lobecorp.registry.client.animation;

import com.geckolib.constant.dataticket.DataTicket;
import com.google.common.reflect.TypeToken;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.animation.player.LcPlayerModelPose;
import org.unitego.lobecorp.client.animation.player.LcPlayerPoseBridge;
import org.unitego.lobecorp.world.entity.ordeal.indigo.SweeperVariant;

import java.util.UUID;
import java.util.Map;
import org.unitego.lobecorp.client.item.equipment.LcEquipmentPose;

public interface LcDataTickets {
	DataTicket<String> CURIO_SLOT = create("curio_slot", String.class);
	DataTicket<UUID> CURIO_ANIMATION = create("curio_animation", UUID.class);
	DataTicket<Map<String, LcEquipmentPose.Part>> EQUIPMENT_POSE =
			create("equipment_pose", new TypeToken<>() {});
	DataTicket<LcPlayerPoseBridge.Scope> PLAYER_POSE_SCOPE = create("player_pose_scope", LcPlayerPoseBridge.Scope.class);
	DataTicket<LcPlayerModelPose> PLAYER_COMPOSED_POSE = create("player_composed_pose", LcPlayerModelPose.class);

	/// 清道夫变体
	DataTicket<SweeperVariant> SWEEPER_VARIANT = create("sweeper_variant", SweeperVariant.class);
	/// 清道夫当前生物质占上限的比例
	DataTicket<Float> SWEEPER_BIOMASS_RATIO = createFloat("sweeper_biomass_ratio");
	/// 清道夫发光强度
	DataTicket<Float> SWEEPER_GLOW_STRENGTH = createFloat("sweeper_glow_strength");
	DataTicket<Float> VIOLET_ORDEAL_GLOW_STRENGTH = createFloat("violet_ordeal_glow_strength");
	/// 最大生命值
	DataTicket<Float> HEALTHY = createFloat("healthy");
	/// 是否是尸体
	DataTicket<Boolean> IS_CORPSE = createFloatBoolean("is_corpse");
	/// 女皇当前阶段的渲染数据票据，由同步实体状态提供值。
	DataTicket<Integer> QUEEN_PHASE = create("queen_phase", Integer.class);
	DataTicket<Boolean> QUEEN_BEAM_ANIMATION = createFloatBoolean("queen_beam_animation");

	static <T> DataTicket<T> create(String id, Class<? extends T> objectType) {
		return DataTicket.create(Lobecorp.name(id), objectType);
	}

	static <T> DataTicket<T> create(String id, TypeToken<T> token) {
		return DataTicket.create(Lobecorp.name(id), token);
	}

	static <T> DataTicket<Float> createFloat(String id) {
		return create(id, TypeToken.of(Float.class));
	}

	static <T> DataTicket<Boolean> createFloatBoolean(String id) {
		return create(id, TypeToken.of(Boolean.class));
	}
}

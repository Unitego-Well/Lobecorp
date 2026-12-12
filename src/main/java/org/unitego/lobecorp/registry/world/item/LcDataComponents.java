package org.unitego.lobecorp.registry.world.item;

import org.unitego.lobecorp.world.item.component.BorrowedToolData;

import com.mojang.serialization.Codec;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.api.DangerLevel;
import org.unitego.lobecorp.world.item.component.DormantEggData;
import org.unitego.lobecorp.world.item.component.FacilityLinkerData;
import org.unitego.lobecorp.world.item.component.*;

import java.util.UUID;

public interface LcDataComponents {
	DeferredRegister<DataComponentType<?>> REGISTER = Lobecorp.register(Registries.DATA_COMPONENT_TYPE);
	DeferredHolder<DataComponentType<?>, DataComponentType<BorrowedToolData>> BORROWED_ABNORMALITY_TOOL = register(
			"borrowed_abnormality_tool", BorrowedToolData.CODEC, BorrowedToolData.STREAM_CODEC);
	DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> EGO_REINFORCEMENT = register(
			"ego_reinforcement", Codec.intRange(0, 3), ByteBufCodecs.VAR_INT);
	DeferredHolder<DataComponentType<?>, DataComponentType<ItemSkills>> ITEM_SKILLS = register(
			"item_skills", ItemSkills.CODEC, ItemSkills.STREAM_CODEC);
	DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> WEAPON_SOURCE_ID = register(
			"weapon_source_id", UUIDUtil.CODEC, UUIDUtil.STREAM_CODEC.cast());
	DeferredHolder<DataComponentType<?>, DataComponentType<WarpAnchor>> WARP_ANCHOR = register(
			"warp_anchor", WarpAnchor.CODEC, WarpAnchor.STREAM_CODEC);
	/// 物品危险等级；组件缺失即为无等级。实体危险等级使用附件。
	DeferredHolder<DataComponentType<?>, DataComponentType<DangerLevel>> DANGER_LEVEL = register(
			"danger_level", DangerLevel.CODEC, DangerLevel.STREAM_CODEC);
	DeferredHolder<DataComponentType<?>, DataComponentType<VirtueRequirements>> VIRTUE_REQUIREMENTS = register(
			"virtue_requirements", VirtueRequirements.CODEC, VirtueRequirements.STREAM_CODEC);
	DeferredHolder<DataComponentType<?>, DataComponentType<WeaponDamageTypes>> WEAPON_DAMAGE_TYPES = register(
			"weapon_damage_types", WeaponDamageTypes.CODEC, WeaponDamageTypes.STREAM_CODEC);
	DeferredHolder<DataComponentType<?>, DataComponentType<EquipmentPending>> EQUIPMENT_PENDING = register(
			"equipment_pending", EquipmentPending.CODEC, EquipmentPending.STREAM_CODEC);
	DeferredHolder<DataComponentType<?>, DataComponentType<DormantEggData>> DORMANT_EGG = register(
			"dormant_egg", DormantEggData.CODEC, DormantEggData.STREAM_CODEC);
	DeferredHolder<DataComponentType<?>, DataComponentType<FacilityLinkerData>> FACILITY_LINKER = register(
			"facility_linker", FacilityLinkerData.CODEC, FacilityLinkerData.STREAM_CODEC);

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}

	static <T> DeferredHolder<DataComponentType<?>, DataComponentType<T>> register(
			String name, Codec<T> codec, StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec) {
		return REGISTER.register(name, () -> DataComponentType.<T>builder()
				.persistent(codec).networkSynchronized(streamCodec).build());
	}
}

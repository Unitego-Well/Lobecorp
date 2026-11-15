package org.unitego.lobecorp.registry.world.virtualentity;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.RepelSkill.RepelWaveEffect;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.effect.QueenStarfallEffect;
import org.unitego.lobecorp.world.entity.skill.effect.equipment.ParadiseSpikeEffect;
import org.unitego.lobecorp.world.entity.skill.effect.equipment.WeaponBurstEffect;
import org.unitego.lobecorp.world.entity.skill.effect.equipment.WeaponShotEffect;
import org.unitego.lobecorp.world.virtualentity.DynamicVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.StaticVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.SuspendedBellHead;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;

public interface VirtualEntityTypes {
	DeferredRegister<VirtualEntityType<?>> REGISTER = Lobecorp.register(LcRegistrieKeys.VIRTUAL_ENTITY_TYPE);
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<SuspendedBellHead>> SUSPENDED_BELL_HEAD =
			REGISTER.register("suspended_bell_head", () -> new VirtualEntityType<>(SuspendedBellHead::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<StaticVirtualEntity>> STATIC =
			REGISTER.register("static", () -> new VirtualEntityType<>(StaticVirtualEntity::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<DynamicVirtualEntity>> DYNAMIC =
			REGISTER.register("dynamic", () -> new VirtualEntityType<>(DynamicVirtualEntity::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<WeaponShotEffect>> WEAPON_SHOT =
			REGISTER.register("weapon_shot", () -> new VirtualEntityType<>(WeaponShotEffect::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<WeaponBurstEffect>> WEAPON_BURST =
			REGISTER.register("weapon_burst", () -> new VirtualEntityType<>(WeaponBurstEffect::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<ParadiseSpikeEffect>> PARADISE_SPIKE =
			REGISTER.register("paradise_spike", () -> new VirtualEntityType<>(ParadiseSpikeEffect::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<QueenStarfallEffect>> QUEEN_STARFALL =
			REGISTER.register("queen_starfall", () -> new VirtualEntityType<>(QueenStarfallEffect::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<RepelWaveEffect>> QUEEN_REPEL =
			REGISTER.register("queen_repel", () -> new VirtualEntityType<>(RepelWaveEffect::new, 96));

	static void init(IEventBus bus) {
		REGISTER.register(bus);
	}
}

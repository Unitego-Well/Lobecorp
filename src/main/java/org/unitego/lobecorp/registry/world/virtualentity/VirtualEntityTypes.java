package org.unitego.lobecorp.registry.world.virtualentity;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.LcRegistrieKeys;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.RepelSkill.RepelWaveEffect;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.effect.QueenHelixBeamEffect;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.effect.QueenStarfallEffect;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.ParadiseSpikeEffect;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.MagicBulletEffect;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.WeaponBurstEffect;
import org.unitego.lobecorp.world.entity.skill.effect.weapon.WeaponShotEffect;
import org.unitego.lobecorp.world.virtualentity.DynamicVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.MagicStarVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.StaticVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.SuspendedBellHead;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;
import org.unitego.lobecorp.world.virtualentity.VirtualEntity;
import org.unitego.lobecorp.world.virtualentity.curio.ComprehensionBack;
import java.util.function.Supplier;

public interface VirtualEntityTypes {
	DeferredRegister<VirtualEntityType<?>> REGISTER = Lobecorp.register(LcRegistrieKeys.VIRTUAL_ENTITY_TYPE);
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<SuspendedBellHead>> SUSPENDED_BELL_HEAD =
			register("suspended_bell_head", () -> new VirtualEntityType<>(SuspendedBellHead::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<StaticVirtualEntity>> STATIC =
			register("static", () -> new VirtualEntityType<>(StaticVirtualEntity::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<ComprehensionBack>> COMPREHENSION_BACK =
			register("comprehension_back", () -> new VirtualEntityType<>(ComprehensionBack::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<DynamicVirtualEntity>> DYNAMIC =
			register("dynamic", () -> new VirtualEntityType<>(DynamicVirtualEntity::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<WeaponShotEffect>> WEAPON_SHOT =
			register("weapon_shot", () -> new VirtualEntityType<>(WeaponShotEffect::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<MagicBulletEffect>> MAGIC_BULLET =
			register("magic_bullet", () -> new VirtualEntityType<>(MagicBulletEffect::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<WeaponBurstEffect>> WEAPON_BURST =
			register("weapon_burst", () -> new VirtualEntityType<>(WeaponBurstEffect::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<ParadiseSpikeEffect>> PARADISE_SPIKE =
			register("paradise_spike", () -> new VirtualEntityType<>(ParadiseSpikeEffect::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<QueenStarfallEffect>> QUEEN_STARFALL =
			register("queen_starfall", () -> new VirtualEntityType<>(QueenStarfallEffect::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<RepelWaveEffect>> QUEEN_REPEL =
			register("queen_repel", () -> new VirtualEntityType<>(RepelWaveEffect::new, 96));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<QueenHelixBeamEffect>> QUEEN_HELIX_BEAM =
			register("queen_helix_beam", () -> new VirtualEntityType<>(QueenHelixBeamEffect::new, 128));
	DeferredHolder<VirtualEntityType<?>, VirtualEntityType<MagicStarVirtualEntity>> MAGIC_STAR =
			register("magic_star", () -> new VirtualEntityType<>(MagicStarVirtualEntity::new, 96));

	private static <T extends VirtualEntity> DeferredHolder<VirtualEntityType<?>, VirtualEntityType<T>> register(
			String name, Supplier<VirtualEntityType<T>> factory) {
		return REGISTER.register(name, factory);
	}

	static void init(IEventBus bus) {
		VioletVirtualEntityTypes.init(bus);
		REGISTER.register(bus);
	}
}

package org.unitego.lobecorp.world.entity.skill.effect.weapon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.api.LcDamageType;
import org.unitego.lobecorp.registry.world.virtualentity.VirtualEntityTypes;
import org.unitego.lobecorp.util.item.weapon.EgoWeaponUtil;
import org.unitego.lobecorp.world.hitbox.*;
import org.unitego.lobecorp.world.hitbox.geometry.BoxSize;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;
import org.unitego.lobecorp.world.virtualentity.SkillVirtualEntity;
import org.unitego.lobecorp.world.virtualentity.VirtualEntityType;

import java.util.List;

/// 地面尖刺：八 tick 前摇后开启单 tick、最多一次成功命中的判断框。
public class ParadiseSpikeEffect extends SkillVirtualEntity {
	private final LivingEntity owner;
	private final IEgoWeapon weapon;
	private final ItemStack sourceStack;
	private final List<LcDamageType> channels;
	private final float damage;
	private HitboxInstance hitbox;

	public ParadiseSpikeEffect(VirtualEntityType<?> type,
	                           Level level) {
		super(type, level);
		owner = null;
		weapon = null;
		sourceStack = ItemStack.EMPTY;
		channels = List.of();
		damage = 0;
	}

	public ParadiseSpikeEffect(ServerLevel level, LivingEntity owner, IEgoWeapon weapon, Vec3 ground, int targetCount,
	                          ItemStack sourceStack, List<LcDamageType> channels) {
		super(VirtualEntityTypes.PARADISE_SPIKE.get(),
				level, ground, 10, owner, true, null, false);
		this.owner = owner;
		this.weapon = weapon;
		this.sourceStack = sourceStack.copy();
		this.channels = List.copyOf(channels);
		this.damage = targetCount >= 6 ? 20 : targetCount >= 2 ? 23 : 28;
	}

	@Override
	protected void tickEffect() {
		// TODO：来源只有几何，缺少尖刺纹理与动画；粒子仅是临时表现，尚未视觉验收。
		serverLevel().sendParticles(ParticleTypes.END_ROD, position().x, position().y + .1, position().z, 4, .7, .05, .7, .01);
		if (ageTicks() != 8) {
			return;
		}
		var template = new HitboxTemplate(new BoxSize(2, 2.5, 2),
				entity -> entity instanceof LivingEntity target && EgoWeaponUtil.accepts(owner, target, weapon),
				context -> {
					if (!host().isAvailable(this) || !owner.isAlive()) {
						return false;
					}
					if (!(context.target() instanceof LivingEntity target)) {
						return false;
					}
					boolean success = EgoWeaponUtil.damageOnContact(owner, target, weapon, damage, false, channels, sourceStack, context);
					if (success) {
						target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 10, 3));
					}
					return success;
				});
		hitbox = HitboxManager.create(template, serverLevel(), position().add(0, 1.25, 0), 1);
		hitbox.setSource(owner);
		hitbox.setLineOfSightMode(HitboxLineOfSightMode.UNRESTRICTED);
		hitbox.setHitPolicy(new HitboxHitPolicy(HitboxHitMode.ONCE, 0, 1, 1));
		hitbox.activate();
		serverLevel().sendParticles(ParticleTypes.END_ROD, position().x, position().y + 1.25, position().z, 32, .7, 1.2, .7, .05);
	}

	@Override
	protected void onRemoved() {
		if (hitbox != null) {
			HitboxManager.remove(serverLevel(), hitbox.id());
		}
	}
}

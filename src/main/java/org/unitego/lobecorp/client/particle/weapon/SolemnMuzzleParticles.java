package org.unitego.lobecorp.client.particle.weapon;

import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.integration.ModContributions;
import org.unitego.lobecorp.world.item.component.weapon.HitscanShotComponent;
import org.unitego.lobecorp.world.item.equipment.weapon.attack.RangedAttackDefinition;
import org.unitego.lobecorp.world.item.equipment.weapon.IEgoWeapon;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class SolemnMuzzleParticles {
	private static final Map<Player, List<Shot>> PENDING = new WeakHashMap<>();
	private static @Nullable Matrix4f firstPersonWorld;

	public static void fired(Player player, HumanoidArm arm, Item gun) {
		if (gun instanceof IEgoWeapon weapon && weapon.attackDefinition() instanceof RangedAttackDefinition ranged
				&& ranged.shot() instanceof HitscanShotComponent shot && shot.impactParticle().isPresent()) {
			var shots = PENDING.computeIfAbsent(player, _ -> new ArrayList<>());
			long now = player.level().getGameTime();
			shots.removeIf(pending -> pending.expires < now);
			shots.add(new Shot(arm, gun, shot.impactParticle().get().get(), now + 4));
		}
	}

	public static void submitFirstPerson(Matrix4f worldFromRender, Runnable renderHand) {
		var previous = firstPersonWorld;
		firstPersonWorld = worldFromRender;
		try {
			renderHand.run();
		} finally {
			firstPersonWorld = previous;
		}
	}

	public static void capture(Player shooter, RenderPassInfo<GeoRenderState> pass) {
		var shots = PENDING.get(shooter);
		if (shots == null || !(shooter.level() instanceof ClientLevel level)) {
			return;
		}
		long now = level.getGameTime();
		shots.removeIf(shot -> shot.expires < now);
		if (shots.isEmpty()) {
			PENDING.remove(shooter);
			return;
		}
		var state = pass.renderState();
		var view = state.getGeckolibData(DataTickets.ITEM_RENDER_PERSPECTIVE);
		if (view == null || !view.firstPerson() && view != ItemDisplayContext.THIRD_PERSON_LEFT_HAND
				&& view != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
			return;
		}
		var client = Minecraft.getInstance();
		if (client.level != level || (shooter == client.getCameraEntity() && client.options.getCameraType().isFirstPerson()
				&& !view.firstPerson() && firstPersonWorld == null)) {
			return;
		}
		var gun = state.getGeckolibData(GeoItemRenderer.CURRENT_ITEM);
		var arm = view.leftHand() ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
		if (shots.stream().noneMatch(shot -> shot.arm == arm && shot.gun == gun)) {
			return;
		}
		var camera = pass.cameraState();
		Vec3 origin = firstPersonWorld == null ? camera.pos : Vec3.ZERO;
		var world = firstPersonWorld == null ? new Matrix4f() : new Matrix4f(firstPersonWorld);
		if (firstPersonWorld == null && view.firstPerson()) {
			world.mul(new Matrix4f(camera.viewRotationMatrix).invert());
		}
		world.mul(pass.getPreRenderMatrixState());
		var points = new Vec3[2];
		for (int index = 0; index < points.length; index++) {
			int slot = index;
			pass.addLocatorPositionListener(slot == 0 ? "muzzle" : "bore", (_, _, local) -> {
				if (local == null) {
					return;
				}
				points[slot] = local;
				if (points[0] != null && points[1] != null) {
					var direction = points[0].subtract(points[1]).toVector3f();
					var axis = new Vec3(world.transformDirection(direction)).normalize();
					var muzzle = origin.add(new Vec3(world.transformPosition(points[0].toVector3f())));
					shots.removeIf(shot -> {
						if (shot.arm != arm || shot.gun != gun) {
							return false;
						}
						emit(level, shot.particle, muzzle, axis);
						return true;
					});
				}
			});
		}
	}

	private static void emit(ClientLevel level, SimpleParticleType particle, Vec3 muzzle, Vec3 axis) {
		var bridge = ModContributions.active();
		if (bridge != null) {
			for (var speed : bridge.muzzleVelocities(axis, level.getRandom())) {
				level.addParticle(particle, muzzle.x, muzzle.y, muzzle.z, speed.x, speed.y, speed.z);
			}
			return;
		}


		var side = axis.cross(axis.horizontalDistanceSqr() < 1.0e-8 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
		var up = side.cross(axis);
		var random = level.getRandom();
		int count = 10 + random.nextInt(5);
		int outerCount = count - 2;
		double spacing = Math.TAU / outerCount;
		double phase = random.nextDouble() * Math.TAU;
		double ringSlope = .35 + random.nextDouble() * .15;
		double ringSpeed = .14 + random.nextDouble() * .08;
		for (int index = 0; index < count; index++) {
			Vec3 speed;
			if (index < outerCount) {
				double angle = phase + (index + (random.nextDouble() - .5) * .25) * spacing;
				var radial = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
				var direction = axis.add(radial.scale(ringSlope));
				speed = direction.normalize().scale(ringSpeed * (.94 + random.nextDouble() * .12));
			} else {
				var direction = axis.add(up.scale((random.nextDouble() - .5) * .08))
						.add(side.scale((random.nextDouble() - .5) * .06));
				speed = direction.normalize().scale(.12 + random.nextDouble() * .12);
			}
			level.addParticle(particle, muzzle.x, muzzle.y, muzzle.z, speed.x, speed.y, speed.z);
		}
	}

	private record Shot(HumanoidArm arm, Item gun, SimpleParticleType particle, long expires) {}
}

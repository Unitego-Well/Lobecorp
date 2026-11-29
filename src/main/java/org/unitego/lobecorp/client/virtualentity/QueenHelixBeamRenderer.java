package org.unitego.lobecorp.client.virtualentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.unitego.lobecorp.client.animation.ILcAnimationDisplay;
import org.unitego.lobecorp.world.entity.abnormalitie.the_queen_of_hatred.skill.effect.QueenHelixBeamEffect;

/// 爱恨穹光客户端渲染器：绘制中心球形光核、双正交 3D 旋转光环、前摇 8 道立体预警线与爆发期 8 道 3D 旋转光束。
public final class QueenHelixBeamRenderer implements IVirtualEntityRenderer<QueenHelixBeamEffect> {
	private static final int SPHERE_LAT_SEGMENTS = 10;
	private static final int SPHERE_LON_SEGMENTS = 16;
	private static final int RING_SEGMENTS = 32;
	private static final float WARNING_LINE_WIDTH = 2.5F;

	@Override
	public ILcAnimationDisplay.Frame extract(QueenHelixBeamEffect entity, float partialTick) {
		float elapsed = entity.ageTicks() + partialTick;
		boolean sweeping = elapsed >= QueenHelixBeamEffect.WINDUP_TICKS;
		Vec3 origin = entity.position();

		Vec3[] beamVectors = new Vec3[QueenHelixBeamEffect.BEAM_COUNT];
		for (int index = 0; index < QueenHelixBeamEffect.BEAM_COUNT; index++) {
			Vec3 direction = QueenHelixBeamEffect.beamDirection(index, elapsed);
			Vec3 end = QueenHelixBeamEffect.clipEndpoint(entity.level(), origin, direction);
			beamVectors[index] = end.subtract(origin);
		}

		Quaternionf ringRotationA = new Quaternionf()
				.rotateY((float) Math.toRadians(elapsed * 5.0F))
				.rotateX((float) Math.toRadians(35.0F + elapsed * 2.5F));
		Quaternionf ringRotationB = new Quaternionf()
				.rotateY((float) Math.toRadians(-elapsed * 4.0F))
				.rotateZ((float) Math.toRadians(55.0F - elapsed * 3.0F));

		float chargeProgress = Mth.clamp(elapsed / QueenHelixBeamEffect.WINDUP_TICKS, 0.0F, 1.0F);
		float pulse = 1.0F + 0.08F * Mth.sin(elapsed * 0.6F);
		float coreRadius = (sweeping ? 1.18F : Mth.lerp(chargeProgress, 0.25F, 1.12F)) * pulse;

		return (poseStack, collector, camera, light) -> {
			if (!sweeping) {
				collector.submitCustomGeometry(poseStack, RenderTypes.lines(), (pose, buffer) -> {
					int warningColor = (entity.ageTicks() / 3) % 2 == 0 ? 0xFFFF3878 : 0xFFFF9CC8;
					for (Vec3 beam : beamVectors) {
						drawLine(pose, buffer, Vec3.ZERO, beam, warningColor);
					}
				});
			}
		};
	}

	private static void drawCrossedBeam(PoseStack.Pose pose, VertexConsumer buffer, Vec3 beam,
	                                    float halfWidth, int red, int green, int blue, int alpha) {
		double length = beam.length();
		if (length <= 0.05) {
			return;
		}
		Vec3 dir = beam.scale(1.0 / length);
		Vec3 reference = Math.abs(dir.y) > 0.98 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
		Vec3 side = dir.cross(reference).normalize().scale(halfWidth);
		Vec3 up = side.cross(dir).normalize().scale(halfWidth);

		addDoubleSidedQuad(pose, buffer,
				side.scale(-1.0), side, beam.add(side), beam.subtract(side),
				red, green, blue, alpha);
		addDoubleSidedQuad(pose, buffer,
				up.scale(-1.0), up, beam.add(up), beam.subtract(up),
				red, green, blue, alpha);
	}

	private static void drawSphere(PoseStack.Pose pose, VertexConsumer buffer, float radius,
	                               int red, int green, int blue, int alpha) {
		for (int lat = 0; lat < SPHERE_LAT_SEGMENTS; lat++) {
			double phi0 = Math.PI * lat / SPHERE_LAT_SEGMENTS - Math.PI * 0.5;
			double phi1 = Math.PI * (lat + 1) / SPHERE_LAT_SEGMENTS - Math.PI * 0.5;
			double y0 = Math.sin(phi0) * radius;
			double r0 = Math.cos(phi0) * radius;
			double y1 = Math.sin(phi1) * radius;
			double r1 = Math.cos(phi1) * radius;

			for (int lon = 0; lon < SPHERE_LON_SEGMENTS; lon++) {
				double theta0 = Math.TAU * lon / SPHERE_LON_SEGMENTS;
				double theta1 = Math.TAU * (lon + 1) / SPHERE_LON_SEGMENTS;
				Vec3 p00 = new Vec3(Math.cos(theta0) * r0, y0, Math.sin(theta0) * r0);
				Vec3 p10 = new Vec3(Math.cos(theta1) * r0, y0, Math.sin(theta1) * r0);
				Vec3 p11 = new Vec3(Math.cos(theta1) * r1, y1, Math.sin(theta1) * r1);
				Vec3 p01 = new Vec3(Math.cos(theta0) * r1, y1, Math.sin(theta0) * r1);
				addDoubleSidedQuad(pose, buffer, p00, p10, p11, p01, red, green, blue, alpha);
			}
		}
	}

	private static void addDoubleSidedQuad(PoseStack.Pose pose, VertexConsumer buffer,
	                                       Vec3 a, Vec3 b, Vec3 c, Vec3 d,
	                                       int red, int green, int blue, int alpha) {
		buffer.addVertex(pose, (float) a.x, (float) a.y, (float) a.z).setColor(red, green, blue, alpha);
		buffer.addVertex(pose, (float) b.x, (float) b.y, (float) b.z).setColor(red, green, blue, alpha);
		buffer.addVertex(pose, (float) c.x, (float) c.y, (float) c.z).setColor(red, green, blue, alpha);
		buffer.addVertex(pose, (float) d.x, (float) d.y, (float) d.z).setColor(red, green, blue, alpha);

		buffer.addVertex(pose, (float) d.x, (float) d.y, (float) d.z).setColor(red, green, blue, alpha);
		buffer.addVertex(pose, (float) c.x, (float) c.y, (float) c.z).setColor(red, green, blue, alpha);
		buffer.addVertex(pose, (float) b.x, (float) b.y, (float) b.z).setColor(red, green, blue, alpha);
		buffer.addVertex(pose, (float) a.x, (float) a.y, (float) a.z).setColor(red, green, blue, alpha);
	}

	private static void drawTiltedRing(PoseStack.Pose pose, VertexConsumer buffer, float radius,
	                                   Quaternionf rotation, int color) {
		Vector3f v0 = new Vector3f();
		Vector3f v1 = new Vector3f();
		for (int segment = 0; segment < RING_SEGMENTS; segment++) {
			double a0 = Math.TAU * segment / RING_SEGMENTS;
			double a1 = Math.TAU * (segment + 1) / RING_SEGMENTS;
			v0.set((float) (Math.cos(a0) * radius), 0.0F, (float) (Math.sin(a0) * radius));
			v1.set((float) (Math.cos(a1) * radius), 0.0F, (float) (Math.sin(a1) * radius));
			rotation.transform(v0);
			rotation.transform(v1);
			drawLine(pose, buffer, new Vec3(v0.x, v0.y, v0.z), new Vec3(v1.x, v1.y, v1.z), color);
		}
	}

	private static void drawLine(PoseStack.Pose pose, VertexConsumer buffer, Vec3 start, Vec3 end, int color) {
		Vec3 diff = end.subtract(start);
		double len = diff.length();
		if (len <= 1.0E-4) {
			return;
		}
		float nx = (float) (diff.x / len);
		float ny = (float) (diff.y / len);
		float nz = (float) (diff.z / len);
		buffer.addVertex(pose, (float) start.x, (float) start.y, (float) start.z)
				.setColor(color).setNormal(pose, nx, ny, nz).setLineWidth(WARNING_LINE_WIDTH);
		buffer.addVertex(pose, (float) end.x, (float) end.y, (float) end.z)
				.setColor(color).setNormal(pose, nx, ny, nz).setLineWidth(WARNING_LINE_WIDTH);
	}
}

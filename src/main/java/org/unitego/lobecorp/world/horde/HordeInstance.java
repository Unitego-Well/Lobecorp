package org.unitego.lobecorp.world.horde;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.horde.Hordes;
import org.unitego.lobecorp.integration.ModContributions;
import org.unitego.lobecorp.util.horde.HordeTimingUtil;

import java.util.UUID;

public class HordeInstance {
	private static final String ENCOUNTER_KEY = "encounter";
	private final UUID id;
	private final Identifier profile;
	private final ResourceKey<Level> dimension;
	private final HordeRules rules;
	private final HordeRoute route;
	private double speed;
	private long tick;
	private long stopAt;
	private long revision;
	private @Nullable Identifier encounter;

	public HordeInstance(UUID id, Identifier profile, ResourceKey<Level> dimension, HordeRules rules, HordeRoute route) {
		this.id = id;
		this.profile = profile;
		this.dimension = dimension;
		this.rules = rules;
		this.route = route;
		var definition = Hordes.profile(profile);
		this.speed = definition == null ? 0 : definition.movementSpeed();
		if (!Double.isFinite(speed) || speed <= 0) {
			throw new IllegalArgumentException("事件奔跑速度必须大于零");
		}
		this.stopAt = rules.duration();
	}

	public static HordeInstance load(CompoundTag tag) {
		if (tag.getIntOr("format", 0) != 1) {
			throw new IllegalArgumentException("不支持的群体事件数据版本");
		}
		var event = new HordeInstance(UUID.fromString(tag.getStringOr("id", "")),
				Identifier.parse(tag.getStringOr("profile", "")),
				ResourceKey.create(Registries.DIMENSION, Identifier.parse(tag.getStringOr("dimension", ""))),
				HordeRules.load(tag.getCompoundOrEmpty("rules")),
				HordeRoute.load(tag.getCompoundOrEmpty("route")));
		event.tick = Math.max(0, tag.getLongOr("tick", 0));
		event.speed = tag.getDoubleOr("speed", event.speed);
		if (!Double.isFinite(event.speed) || event.speed <= 0) {
			throw new IllegalArgumentException("存档中的事件奔跑速度无效");
		}
		event.stopAt = Math.max(0, tag.getLongOr("stop", event.rules.duration()));
		event.revision = tag.getLongOr("revision", 0);
		event.encounter = readEncounter(tag, event.profile);
		return event;
	}

	public static @Nullable Identifier readEncounter(CompoundTag tag, Identifier profile) {
		if (tag.contains(ENCOUNTER_KEY)) {
			return tag.getString(ENCOUNTER_KEY).map(Identifier::tryParse).orElse(null);
		}

		return tag.getBooleanOr("presentation", false) ? profile : null;
	}

	public @Nullable Identifier encounter() {
		return encounter;
	}

	public void setEncounter(Identifier encounter) {
		this.encounter = encounter;
	}

	public boolean presentationEnabled() {
		return encounter != null;
	}

	public void presentationEnabled(boolean value) {
		if (!value) {
			encounter = null;
		} else if (encounter == null) {
			encounter = profile;
		}
	}

	public UUID id() {
		return id;
	}

	public Identifier profile() {
		return profile;
	}

	public ResourceKey<Level> dimension() {
		return dimension;
	}

	public HordeRules rules() {
		return rules;
	}

	public HordeRoute route() {
		return route;
	}

	public long tick() {
		return tick;
	}

	public long revision() {
		return revision;
	}

	public long stopAt() {
		return stopAt;
	}

	public boolean running() {
		return tick < stopAt;
	}

	public boolean finished() {
		return tick >= stopAt + travelTicks();
	}

	public long travelTicks() {
		return (long) Math.ceil(route.length() / speed);
	}

	public double movementSpeed() {
		return speed;
	}

	public void advance() {
		tick++;
	}

	public void changed() {
		revision++;
	}

	public void stop() {
		stopAt = Math.min(stopAt, tick);
		changed();
	}

	public double head() {
		return ModContributions.active().marchDistance(tick, speed, route.length());
	}

	public double tail() {
		return ModContributions.active().marchDistance(tick - stopAt, speed, route.length());
	}

	public boolean covers(Vec3 point) {
		// 必须落在当前波带 [tail, head] 内，而不是“离波头一个半径内”：否则宽度500时波头前方250格的目标
		// 也会被判定覆盖，真实清道夫/粒子会在浪潮到达前提前出现在远处目标身边。
		return Double.isFinite(coveredDistanceSqr(point, route.nearest(point, 0, route.length())));
	}

	private double coveredDistanceSqr(Vec3 point, double station) {
		if (station < tail() - 0.001 || station > head() + 0.001) {
			return Double.POSITIVE_INFINITY;
		}

		double distance = route.point(station, 0).distanceToSqr(point);
		double radius = rules.width() / 2 + rules.margin();
		return distance <= radius * radius ? distance : Double.POSITIVE_INFINITY;
	}

	public boolean canSpawnAt(Vec3 point) {
		return Double.isFinite(spawnDistanceSqr(point));
	}

	/// 返回候选点距活动路线的平方距离。已完成、未覆盖或已到当地补员截止时返回无穷大。
	public double spawnDistanceSqr(Vec3 point) {
		if (finished()) {
			return Double.POSITIVE_INFINITY;
		}

		double station = route.nearest(point, 0, route.length());
		double distance = coveredDistanceSqr(point, station);
		if (!Double.isFinite(distance) || closingRemaining(station) < 0) {
			return Double.POSITIVE_INFINITY;
		}

		double activeStation = Math.clamp(station, tail(), head());
		return activeStation == station ? distance : route.point(activeStation, 0).distanceToSqr(point);
	}

	public int spawnCutoffTicks() {
		var profile = Hordes.profile(this.profile);
		return profile == null ? 0 : profile.spawnCutoffTicks();
	}

	public double closingRemaining(Vec3 point) {
		return closingRemaining(route.nearest(point, 0, route.length()));
	}

	public double closingRemaining(double station) {
		return HordeTimingUtil.closingRemaining(stopAt, station, speed, tick, spawnCutoffTicks());
	}

	public double station(Vec3 point) {
		return Math.clamp(route.nearest(point, 0, route.length()), tail(), head());
	}

	public CompoundTag header() {
		var tag = new CompoundTag();
		tag.putInt("format", 1);
		tag.putString("id", id.toString());
		tag.putString("profile", profile.toString());
		tag.putString("dimension", dimension.identifier().toString());
		tag.putLong("tick", tick);
		tag.putLong("stop", stopAt);
		tag.putLong("revision", revision);
		tag.putBoolean("presentation", presentationEnabled());
		if (encounter != null) {
			tag.putString(ENCOUNTER_KEY, encounter.toString());
		}

		tag.putInt("spawn_cutoff", spawnCutoffTicks());
		tag.putDouble("length", route.length());
		tag.putDouble("speed", movementSpeed());
		tag.putInt("node_count", route.size());
		tag.put("rules", rules.save());
		return tag;
	}

	public CompoundTag save() {
		var tag = header();
		tag.put("route", route.save());
		return tag;
	}
}

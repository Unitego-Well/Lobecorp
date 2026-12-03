package org.unitego.lobecorp.config.server;

import net.neoforged.neoforge.common.ModConfigSpec;

public class ContainmentConfig {
	public static final ModConfigSpec.IntValue WILD_REGION_WIDTH;
	public static final ModConfigSpec.IntValue WILD_SHELL_TIMEOUT;
	public static final ModConfigSpec.IntValue FACILITY_CAPACITY;
	public static final ModConfigSpec.IntValue SUPERVISOR_CAPACITY;
	public static final ModConfigSpec.IntValue MIGRATION_COOLDOWN;
	public static final ModConfigSpec.IntValue MIN_ROOM_WIDTH;
	public static final ModConfigSpec.IntValue MIN_ROOM_LENGTH;
	public static final ModConfigSpec.IntValue MIN_ROOM_HEIGHT;
	public static final ModConfigSpec.IntValue MAX_ROOM_WIDTH;
	public static final ModConfigSpec.IntValue MAX_ROOM_LENGTH;
	public static final ModConfigSpec.IntValue MAX_ROOM_HEIGHT;
	public static final ModConfigSpec.DoubleValue DEATH_ATTRIBUTE_PENALTY;
	public static final ModConfigSpec.IntValue EMERGENCY_SETTLED_ENERGY_PENALTY;
	public static final ModConfigSpec.BooleanValue AUTO_RECONTAIN;
	public static final ModConfigSpec.BooleanValue HIGH_RISK_WALL_DAMAGE;
	public static final ModConfigSpec.IntValue MELTDOWN_INTERVAL_TICKS;
	public static final ModConfigSpec.IntValue MELTDOWN_DURATION_TICKS;
	public static final ModConfigSpec.IntValue MELTDOWN_ENERGY_PENALTY;
	public static final ModConfigSpec.IntValue EXTRACTION_COST;
	public static final ModConfigSpec.BooleanValue ENABLE_MELTDOWN_ORDEALS;
	public static final ModConfigSpec.IntValue ORDEAL_MELTDOWN_THRESHOLD;

	static {
		var builder = ServerConfig.section("containment", ServerConfig.translation("containment"));
		WILD_REGION_WIDTH = builder.comment("野外区域网格宽度，单位为格。")
				.defineInRange("wild_region_width", 256, 1, Integer.MAX_VALUE);
		WILD_SHELL_TIMEOUT = builder.comment("野外卵壳超时，单位为游戏刻。")
				.defineInRange("wild_shell_timeout", 12_000, 1, Integer.MAX_VALUE);
		FACILITY_CAPACITY = builder.defineInRange("facility_capacity", 24, 1, Integer.MAX_VALUE);
		SUPERVISOR_CAPACITY = builder.defineInRange("supervisor_capacity", 48, 1, Integer.MAX_VALUE);
		MIGRATION_COOLDOWN = builder.comment("迁移冷却，单位为游戏刻。")
				.defineInRange("migration_cooldown", 1_200, 0, Integer.MAX_VALUE);
		MIN_ROOM_WIDTH = builder.defineInRange("min_room_width", 5, 1, 32);
		MIN_ROOM_LENGTH = builder.defineInRange("min_room_length", 5, 1, 32);
		MIN_ROOM_HEIGHT = builder.defineInRange("min_room_height", 4, 1, 32);
		MAX_ROOM_WIDTH = builder.defineInRange("max_room_width", 15, 1, 32);
		MAX_ROOM_LENGTH = builder.defineInRange("max_room_length", 15, 1, 32);
		MAX_ROOM_HEIGHT = builder.defineInRange("max_room_height", 10, 1, 32);
		DEATH_ATTRIBUTE_PENALTY = builder.defineInRange("death_attribute_penalty", 0.0, 0.0, 1.0);
		EMERGENCY_SETTLED_ENERGY_PENALTY = builder.defineInRange("emergency_settled_energy_penalty", 0, 0, Integer.MAX_VALUE);
		AUTO_RECONTAIN = builder.define("auto_recontain", false);
		HIGH_RISK_WALL_DAMAGE = builder.define("high_risk_wall_damage", false);
		MELTDOWN_INTERVAL_TICKS = builder.defineInRange("meltdown_interval_ticks", 2400, 1, Integer.MAX_VALUE);
		MELTDOWN_DURATION_TICKS = builder.defineInRange("meltdown_duration_ticks", 1200, 1, Integer.MAX_VALUE);
		MELTDOWN_ENERGY_PENALTY = builder.defineInRange("meltdown_energy_penalty", 10, 0, Integer.MAX_VALUE);
		EXTRACTION_COST = builder.defineInRange("extraction_cost", 30, 0, Integer.MAX_VALUE);
		ENABLE_MELTDOWN_ORDEALS = builder.define("enable_meltdown_ordeals", false);
		ORDEAL_MELTDOWN_THRESHOLD = builder.defineInRange("ordeal_meltdown_threshold", 3, 1, Integer.MAX_VALUE);
		builder.pop();
	}

	public static void init() {
	}
}

package org.unitego.lobecorp.world.encounter.archive;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.world.encounter.midnightcleanup.MidnightCleanupEncounter;
import org.unitego.lobecorp.world.entity.ordeal.indigo.Sweeper;
import org.unitego.lobecorp.world.entity.ordeal.indigo.SweeperVariant;
import org.unitego.lobecorp.world.horde.HordeInstance;
import org.unitego.lobecorp.world.horde.HordeRules;
import org.unitego.lobecorp.world.horde.HordeSavedData;
import org.unitego.lobecorp.world.horde.HordeSpawnContext;

import java.util.UUID;
import java.util.Locale;

public final class ArchiveEncounter extends MidnightCleanupEncounter {
	public enum Mode {
		MEMORY("memory", 900, 16, 1),
		TRACE("trace", 1200, 20, 2),
		MIRROR("mirror", 1800, 24, 4);

		private final Identifier id;
		private final int duration;
		private final double width;
		private final int quota;

		Mode(String id, int duration, double width, int quota) {
			this.id = Lobecorp.id("special_archive/" + id);
			this.duration = duration;
			this.width = width;
			this.quota = quota;
		}

		public Identifier id() { return id; }
		public int duration() { return duration; }
		public double width() { return width; }
	}

	private final Mode mode;

	public ArchiveEncounter(Mode mode) {
		this.mode = mode;
	}

	@Override
	public Identifier id() {
		return mode.id;
	}

	@Override
	public String faction() {
		return "archive_" + mode.name().toLowerCase(Locale.ROOT);
	}

	@Override
	public HordeRules defaults() {
		var rules = super.defaults();
		return new HordeRules(mode.duration, mode.width, rules.margin(), mode.quota,
				mode == Mode.MIRROR ? 5 : rules.maximumMultiplier(), rules.reinforceTicks(), rules.unreachableTicks(),
				rules.retryTicks(), rules.outsideTicks(), rules.scanTicks(), rules.fadeTicks(), rules.transitionTicks(),
				rules.regionMargin(), rules.splitTicks(), rules.spawnDistance());
	}

	@Override
	public Mob createParticipant(ServerLevel level, HordeSpawnContext context) {
		var participant = super.createParticipant(level, context);
		if (participant instanceof Sweeper sweeper) {
			if (mode == Mode.MEMORY) {
				sweeper.setVariant(SweeperVariant.A);
			} else if (mode == Mode.MIRROR) {
				sweeper.setVariant(level.getRandom().nextBoolean() ? SweeperVariant.C : SweeperVariant.D);
			}
		}
		return participant;
	}

	@Override
	public void start(MinecraftServer server, HordeInstance instance) {}

	@Override
	public void tick(MinecraftServer server, HordeSavedData data) {}

	@Override
	public void finish(MinecraftServer server, HordeInstance instance) {}

	@Override
	public void skip(ServerPlayer player, UUID instance) {}

	@Override
	public void clear(MinecraftServer server) {}
}

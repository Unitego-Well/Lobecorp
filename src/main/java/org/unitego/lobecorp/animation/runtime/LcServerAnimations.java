package org.unitego.lobecorp.animation.runtime;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.animation.player.LcAnimationTermination;
import org.unitego.lobecorp.animation.resource.LcGeckoResources;
import org.unitego.lobecorp.attachment.ILcTransformTarget;
import org.unitego.lobecorp.attachment.LcAttachments;
import org.unitego.lobecorp.attachment.adapter.EntityAnimationTarget;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitions;
import org.unitego.lobecorp.registry.animation.LcAnimationDefinitionRef;

import java.util.*;
import java.util.function.Consumer;

/// 世界只持有播放与空间绑定；目标对象仍由自身系统管理，卸载时显式释放世界引用。
public class LcServerAnimations {
	private static final Map<ServerLevel, LcServerAnimations> LEVELS = new IdentityHashMap<>();
	private static final Map<ServerLevel, Boolean> CLEARING_LEVELS = new IdentityHashMap<>();
	private static final Map<MinecraftServer, Boolean> CLEARING_SERVERS = new IdentityHashMap<>();
	private final Map<UUID, LcAnimationInstance> instances = new LinkedHashMap<>();
	private final Map<Entity, Map<UUID, LcAnimationInstance>> entityInstances = new IdentityHashMap<>();
	private final Map<Entity, Map<UUID, LcAnimationSnapshot>> terminalSnapshots = new IdentityHashMap<>();

	public static @Nullable LcAnimationInstance play(Entity entity, Identifier definitionId) {
		var owner = new EntityAnimationTarget(entity, Set.of(EntityAnimationTarget.Channel.POSITION));
		return play(entity, owner, definitionId);
	}

	public static @Nullable LcAnimationInstance play(Entity entity, LcAnimationDefinitionRef definition) {
		var owner = new EntityAnimationTarget(entity, Set.of(EntityAnimationTarget.Channel.POSITION));
		return play(entity, owner, definition);
	}

	public static @Nullable LcAnimationInstance play(Entity entity, ILcTransformTarget owner, LcAnimationDefinitionRef definition) {
		return play(entity, owner, definition, Set.of());
	}

	public static @Nullable LcAnimationInstance playHeld(Player player, LcAnimationDefinitionRef definition,
	                                                     InteractionHand hand, ItemStack source) {
		return playHeld(player, definition, Set.of(LcHeldItemTrack.capture(LcHeldItemTrack.arm(player, hand), source)));
	}

	public static @Nullable LcAnimationInstance playHeld(Player player, LcAnimationDefinitionRef definition,
	                                                     Set<LcHeldItemTrack> tracks) {
		var owner = new EntityAnimationTarget(player, Set.of(EntityAnimationTarget.Channel.POSITION));
		return play(player, owner, definition, tracks);
	}

	private static @Nullable LcAnimationInstance play(Entity entity, ILcTransformTarget owner,
	                                                  LcAnimationDefinitionRef definition, Set<LcHeldItemTrack> tracks) {
		if (!(entity.level() instanceof ServerLevel level) || !playable(level)
				|| owner.level() != level || !owner.isAvailable()) {
			return null;
		}
		var resolved = LcAnimationDefinitions.resolve(definition);
		var content = LcGeckoResources.serverContent(resolved.modelId(), resolved.animationId());
		var instance = new LcAnimationInstance(level, entity, owner, definition.id(), resolved, content);
		instance.setItemTracks(tracks);
		add(level, instance);
		return instance;
	}

	public static @Nullable LcAnimationInstance play(Entity entity, ILcTransformTarget owner, Identifier definitionId) {
		if (!(entity.level() instanceof ServerLevel level) || !playable(level)
				|| owner.level() != level || !owner.isAvailable()) {
			return null;
		}
		var definition = LcAnimationDefinitions.resolve(definitionId);
		var content = LcGeckoResources.serverContent(definition.modelId(), definition.animationId());
		var instance = new LcAnimationInstance(level, entity, owner, definitionId, definition, content);
		add(level, instance);
		return instance;
	}

	public static @Nullable LcAnimationInstance play(ServerLevel level, ILcTransformTarget owner, LcAnimationDefinitionRef reference) {
		if (!playable(level) || owner.level() != level || !owner.isAvailable()) {
			return null;
		}
		var definition = LcAnimationDefinitions.resolve(reference);
		var content = LcGeckoResources.serverContent(definition.modelId(), definition.animationId());
		var instance = new LcAnimationInstance(level, null, owner, reference.id(), definition, content);
		add(level, instance);
		return instance;
	}

	public static @Nullable LcAnimationInstance play(ServerLevel level, ILcTransformTarget owner, Identifier definitionId) {
		if (!playable(level) || owner.level() != level || !owner.isAvailable()) {
			return null;
		}
		var definition = LcAnimationDefinitions.resolve(definitionId);
		var content = LcGeckoResources.serverContent(definition.modelId(), definition.animationId());
		var instance = new LcAnimationInstance(level, null, owner, definitionId, definition, content);
		add(level, instance);
		return instance;
	}

	public static void tick(Entity entity) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return;
		}

		LcServerAnimations runtime = LEVELS.get(level);

		if (runtime != null) {
			var owned = runtime.entityInstances.get(entity);
			if (owned != null) {
				new ArrayList<>(owned.values()).forEach(LcAnimationInstance::advance);
			}
		}
	}

	public static void finishTick(ServerLevel level) {
		LcServerAnimations runtime = LEVELS.get(level);

		if (runtime == null) {
			return;
		}

		var current = new ArrayList<>(runtime.instances.values());
		current.forEach(LcAnimationInstance::advance);
		for (var instance : current) {
			if (!instance.isFullyStopped() || instance.playerPolicy() == null || !instance.termination().allowsFade()) {
				continue;
			}

			var snapshot = runtime.snapshot(instance);

			if (snapshot != null) {
				runtime.terminalSnapshots.computeIfAbsent(instance.sourceEntity(), _ -> new LinkedHashMap<>())
						.putIfAbsent(instance.id(), snapshot);
			}
		}
		runtime.instances.values().removeIf(instance -> {
			if (!instance.isFullyStopped()) {
				return false;
			}
			runtime.removeEntityInstance(instance);
			return true;
		});
		long tick = level.getGameTime();
		runtime.terminalSnapshots.values().removeIf(group -> {
			group.values().removeIf(snapshot -> terminalExpired(snapshot, tick));
			return group.isEmpty();
		});

		if (runtime.instances.isEmpty() && runtime.terminalSnapshots.isEmpty()) {
			LEVELS.remove(level, runtime);
		}
	}

	private static boolean terminalExpired(LcAnimationSnapshot snapshot, long tick) {
		var policy = snapshot.playerPolicy();
		return policy == null || tick > snapshot.stoppedTick() + Math.max(1, policy.transitions().fadeOutTicks());
	}

	public static List<LcAnimationSnapshot> snapshots(Entity entity) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return List.of();
		}

		var runtime = LEVELS.get(level);
		if (runtime == null) {
			return List.of();
		}

		var snapshots = new ArrayList<LcAnimationSnapshot>();
		var owned = runtime.entityInstances.get(entity);
		if (owned != null) {
			runtime.collectActive(owned.values(), snapshots);
		}
		var tails = runtime.terminalSnapshots.get(entity);
		if (tails != null) {
			collectTails(tails, level.getGameTime(), snapshots);
		}
		return List.copyOf(snapshots);
	}

	public static List<LcAnimationSnapshot> snapshots(ServerLevel level) {
		LcServerAnimations runtime = LEVELS.get(level);
		if (runtime == null) {
			return List.of();
		}

		// 帧末结算之后停止的玩家播放也要立即发送终止帧，避免先被当作失效来源硬移除。
		var snapshots = new ArrayList<LcAnimationSnapshot>();
		runtime.collectActive(runtime.instances.values(), snapshots);
		long tick = level.getGameTime();
		runtime.terminalSnapshots.values().forEach(tails -> collectTails(tails, tick, snapshots));
		return List.copyOf(snapshots);
	}

	private static void collectTails(Map<UUID, LcAnimationSnapshot> tails, long tick, List<LcAnimationSnapshot> snapshots) {
		tails.values().forEach(snapshot -> snapshots.add(snapshot.atServerTick(tick)));
	}

	private void collectActive(Collection<LcAnimationInstance> selected, List<LcAnimationSnapshot> snapshots) {
		for (var instance : List.copyOf(selected)) {
			if (instance.isFullyStopped() && (instance.playerPolicy() == null || !instance.termination().allowsFade())) {
				continue;
			}

			var snapshot = snapshot(instance);

			if (snapshot != null) {
				snapshots.add(snapshot);
			}
		}
	}

	public static void clear(Entity entity) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return;
		}

		LcServerAnimations runtime = LEVELS.get(level);

		if (runtime != null) {
			runtime.terminalSnapshots.remove(entity);
			var owned = runtime.entityInstances.get(entity);
			if (owned != null) {
				cleanAll(new ArrayList<>(owned.values()), instance -> instance.stop(LcAnimationTermination.UNAVAILABLE));
			}
		}
	}

	public static void clear(ServerLevel level) {
		if (CLEARING_LEVELS.put(level, true) != null) {
			return;
		}

		try {
			LcServerAnimations runtime = LEVELS.remove(level);

			if (runtime != null) {
				cleanAll(new ArrayList<>(runtime.instances.values()),
						instance -> instance.stop(LcAnimationTermination.WORLD_CLEAR));
			}
		} finally {
			CLEARING_LEVELS.remove(level);
		}
	}

	public static List<ServerLevel> prune(MinecraftServer server) {
		var active = new ArrayList<ServerLevel>();
		server.getAllLevels().forEach(active::add);
		var unloaded = LEVELS.keySet().stream().filter(level -> level.getServer() == server && !active.contains(level)).toList();
		cleanAll(unloaded, LcServerAnimations::clear);
		return unloaded;
	}

	public static void clear(MinecraftServer server) {
		if (CLEARING_SERVERS.put(server, true) != null) {
			return;
		}

		try {
			cleanAll(LEVELS.keySet().stream().filter(level -> level.getServer() == server).toList(), LcServerAnimations::clear);
		} finally {
			CLEARING_SERVERS.remove(server);
		}
	}

	private static boolean playable(ServerLevel level) {
		return !CLEARING_LEVELS.containsKey(level) && !CLEARING_SERVERS.containsKey(level.getServer());
	}

	private static void add(ServerLevel level, LcAnimationInstance instance) {
		if (!playable(level) || instance.definition().rootMotion() != null
				&& !LcAttachments.tryClaim(level, instance.ownerTarget().identity(), instance)) {
			instance.stop(LcAnimationTermination.UNAVAILABLE);
			return;
		}

		var runtime = LEVELS.computeIfAbsent(level, _ -> new LcServerAnimations());
		runtime.instances.put(instance.id(), instance);
		var entity = instance.sourceEntity();
		if (entity != null) {
			runtime.entityInstances.computeIfAbsent(entity, _ -> new LinkedHashMap<>()).put(instance.id(), instance);
		}

		try {
			instance.startActions();
		} catch (RuntimeException | Error exception) {
			runtime.instances.remove(instance.id());
			runtime.removeEntityInstance(instance);

			try {
				instance.stop();
			} catch (RuntimeException | Error cleanup) {
				exception.addSuppressed(cleanup);
			}

			if (runtime.instances.isEmpty() && runtime.terminalSnapshots.isEmpty()) {
				LEVELS.remove(level, runtime);
			}

			if (exception instanceof Error error) {
				throw error;
			}
			Lobecorp.LOGGER.warn("Animation start callback failed; playback stopped: {}", instance.id(), exception);
		}
	}

	/// 一个运行回调失败时记录诊断，继续释放其余实例。
	private static <T> void cleanAll(List<T> values, Consumer<T> cleanup) {
		for (T value : values) {
			try {
				cleanup.accept(value);
			} catch (RuntimeException exception) {
				Lobecorp.LOGGER.warn("Animation cleanup callback failed", exception);
			}
		}
	}

	private @Nullable LcAnimationSnapshot snapshot(LcAnimationInstance instance) {
		try {
			return instance.snapshot();
		} catch (RuntimeException failure) {
			instances.remove(instance.id());
			removeEntityInstance(instance);
			var tails = terminalSnapshots.get(instance.sourceEntity());
			if (tails != null) {
				tails.remove(instance.id());
				if (tails.isEmpty()) {
					terminalSnapshots.remove(instance.sourceEntity());
				}
			}

			try {
				instance.stop(LcAnimationTermination.UNAVAILABLE);
			} catch (RuntimeException cleanup) {
				failure.addSuppressed(cleanup);
			}

			Lobecorp.LOGGER.warn("Failed to create animation snapshot; playback removed: {}", instance.id(), failure);
			return null;
		}
	}

	private void removeEntityInstance(LcAnimationInstance instance) {
		var entity = instance.sourceEntity();
		var owned = entityInstances.get(entity);
		if (owned != null) {
			owned.remove(instance.id(), instance);
			if (owned.isEmpty()) {
				entityInstances.remove(entity);
			}
		}
	}
}

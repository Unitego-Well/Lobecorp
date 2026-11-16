package org.unitego.lobecorp.world.virtualentity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.api.virtualentity.VirtualEntities;

import java.util.UUID;

public sealed interface IVirtualEntityHost {
	static IVirtualEntityHost level(Level level) {
		return new LevelHost(level);
	}

	static IVirtualEntityHost chunk(Level level) {
		return new ChunkHost(level);
	}

	static IVirtualEntityHost block(Level level, BlockPos position) {
		return new BlockHost(level, position.immutable());
	}

	static IVirtualEntityHost entity(Entity entity) {
		return new EntityHost(entity.level(), entity.getId(), entity.getUUID());
	}

	static IVirtualEntityHost parent(VirtualEntity parent) {
		return new ParentHost(parent.level(), parent.id(), parent.isMirror());
	}

	Level level();

	boolean isAvailable(VirtualEntity entity);

	default @Nullable ChunkPos chunk(VirtualEntity entity) {
		return null;
	}

	default @Nullable VirtualEntity parent() {
		return null;
	}

	record LevelHost(Level level) implements IVirtualEntityHost {
		@Override
		public boolean isAvailable(VirtualEntity entity) {
			return entity.level() == level;
		}
	}

	record ChunkHost(Level level) implements IVirtualEntityHost {
		@Override
		public boolean isAvailable(VirtualEntity entity) {
			return entity.level() == level && level.hasChunkAt(BlockPos.containing(entity.position()));
		}

		@Override
		public ChunkPos chunk(VirtualEntity entity) {
			return ChunkPos.containing(BlockPos.containing(entity.position()));
		}
	}

	record BlockHost(Level level, BlockPos position) implements IVirtualEntityHost {
		public BlockHost {
			position = position.immutable();
		}

		@Override
		public boolean isAvailable(VirtualEntity entity) {
			return entity.level() == level && level.hasChunkAt(position);
		}

		@Override
		public ChunkPos chunk(VirtualEntity entity) {
			return ChunkPos.containing(position);
		}
	}

	record EntityHost(Level level, int entityId, UUID uuid) implements IVirtualEntityHost {
		public @Nullable Entity resolve() {
			var entity = level.getEntity(entityId);
			return entity != null && uuid.equals(entity.getUUID()) ? entity : null;
		}

		@Override
		public boolean isAvailable(VirtualEntity entity) {
			var owner = resolve();
			return entity.level() == level && owner != null && !owner.isRemoved();
		}
	}

	record ParentHost(Level level, long id, boolean mirror) implements IVirtualEntityHost {
		@Override
		public @Nullable VirtualEntity parent() {
			return VirtualEntities.find(level, id, mirror);
		}

		@Override
		public boolean isAvailable(VirtualEntity entity) {
			var parent = parent();
			return entity.level() == level && parent != null && parent.isAvailable();
		}
	}
}

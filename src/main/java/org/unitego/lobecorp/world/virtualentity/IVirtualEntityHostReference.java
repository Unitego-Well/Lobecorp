package org.unitego.lobecorp.world.virtualentity;

import org.unitego.lobecorp.network.LcWireEnums;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.level.Level;

import java.util.UUID;

public sealed interface IVirtualEntityHostReference {
	static IVirtualEntityHostReference of(IVirtualEntityHost host) {
		return switch (host) {
			case IVirtualEntityHost.LevelHost _ -> new World();
			case IVirtualEntityHost.ChunkHost _ -> new Chunk();
			case IVirtualEntityHost.BlockHost(_, var position) -> new Block(position);
			case IVirtualEntityHost.EntityHost(_, int id, var uuid) -> new Entity(id, uuid);
			case IVirtualEntityHost.ParentHost(_, long id, _) -> new Parent(id);
		};
	}

	static IVirtualEntityHostReference read(RegistryFriendlyByteBuf buffer) {
		return switch (LcWireEnums.VIRTUAL_HOST.read(buffer)) {
			case LEVEL -> new World();
			case CHUNK -> new Chunk();
			case BLOCK -> new Block(buffer.readBlockPos());
			case ENTITY -> new Entity(buffer.readVarInt(), buffer.readUUID());
			case PARENT -> new Parent(buffer.readVarLong());
		};
	}

	IVirtualEntityHost resolve(Level level);

	default void write(RegistryFriendlyByteBuf buffer) {
		switch (this) {
			case World _ -> LcWireEnums.VIRTUAL_HOST.write(buffer, Kind.LEVEL);
			case Chunk _ -> LcWireEnums.VIRTUAL_HOST.write(buffer, Kind.CHUNK);
			case Block(var position) -> {
				LcWireEnums.VIRTUAL_HOST.write(buffer, Kind.BLOCK);
				buffer.writeBlockPos(position);
			}
			case Entity(int id, var uuid) -> {
				LcWireEnums.VIRTUAL_HOST.write(buffer, Kind.ENTITY);
				buffer.writeVarInt(id);
				buffer.writeUUID(uuid);
			}
			case Parent(long id) -> {
				LcWireEnums.VIRTUAL_HOST.write(buffer, Kind.PARENT);
				buffer.writeVarLong(id);
			}
		}
	}

	enum Kind {
		LEVEL, CHUNK, BLOCK, ENTITY, PARENT
	}

	record World() implements IVirtualEntityHostReference {
		@Override
		public IVirtualEntityHost resolve(Level level) {
			return IVirtualEntityHost.level(level);
		}
	}

	record Chunk() implements IVirtualEntityHostReference {
		@Override
		public IVirtualEntityHost resolve(Level level) {
			return IVirtualEntityHost.chunk(level);
		}
	}

	record Block(BlockPos position) implements IVirtualEntityHostReference {
		@Override
		public IVirtualEntityHost resolve(Level level) {
			return IVirtualEntityHost.block(level, position);
		}
	}

	record Entity(int id, UUID uuid) implements IVirtualEntityHostReference {
		@Override
		public IVirtualEntityHost resolve(Level level) {
			return new IVirtualEntityHost.EntityHost(level, id, uuid);
		}
	}

	record Parent(long id) implements IVirtualEntityHostReference {
		@Override
		public IVirtualEntityHost resolve(Level level) {
			return new IVirtualEntityHost.ParentHost(level, id, true);
		}
	}
}

package org.unitego.lobecorp.util.serialization;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class EnumStreamCodecUtil {
	public static final class Mapping<T extends Enum<T>> {
		private final List<T> byId;
		private final Map<T, Integer> ids;
		private final Class<T> type;

		public Mapping(Class<T> type, List<T> protocolOrder) {
			this.type = type;
			byId = List.copyOf(protocolOrder);
			var index = new EnumMap<T, Integer>(type);
			for (int id = 0; id < byId.size(); id++) {
				if (index.put(byId.get(id), id) != null) {
					throw new IllegalArgumentException("Duplicate wire enum in " + type.getSimpleName() + ": " + byId.get(id));
				}
			}
			ids = Map.copyOf(index);
		}

		public int id(T value) {
			var id = ids.get(value);
			if (id == null) {
				throw new IllegalArgumentException("No wire ID for " + type.getSimpleName() + ": " + value);
			}
			return id;
		}

		public T requireId(int id) {
			if (id < 0 || id >= byId.size()) {
				throw new DecoderException("Invalid " + type.getSimpleName() + " wire ID: " + id);
			}
			return byId.get(id);
		}

		public T read(ByteBuf buffer) {
			return requireId(ByteBufCodecs.VAR_INT.decode(buffer));
		}

		public void write(ByteBuf buffer, T value) {
			ByteBufCodecs.VAR_INT.encode(buffer, id(value));
		}

		public <B extends ByteBuf> StreamCodec<B, T> codec() {
			return StreamCodec.of(this::write, this::read);
		}
	}
}

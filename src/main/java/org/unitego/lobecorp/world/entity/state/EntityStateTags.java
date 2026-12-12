package org.unitego.lobecorp.world.entity.state;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;

public class EntityStateTags {
	public static Identifier key(String path) {
		return Lobecorp.id(path);
	}

	public static boolean has(Entity entity, Identifier key) {
		var attachment = entity.getExistingDataOrNull(LcAttachmentTypes.ENTITY_STATES);
		return attachment != null && attachment.hasTag(key);
	}

	public static Lease retain(Entity entity, Identifier key) {
		return new Lease(entity.getData(LcAttachmentTypes.ENTITY_STATES), key);
	}

	public static final class Lease implements AutoCloseable {
		private @Nullable EntityStateAttachment attachment;
		private final Identifier key;

		Lease(EntityStateAttachment attachment, Identifier key) {
			this.attachment = attachment;
			this.key = key;
			attachment.retainTag(key);
		}

		@Override
		public void close() {
			if (attachment == null) {
				return;
			}

			attachment.releaseTag(key);
			attachment = null;
		}
	}
}

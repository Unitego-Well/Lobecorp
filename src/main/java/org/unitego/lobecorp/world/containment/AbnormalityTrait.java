package org.unitego.lobecorp.world.containment;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.unitego.lobecorp.world.containment.data.SpecimenData;

import java.util.UUID;

public interface AbnormalityTrait {
	default void onWorkStart(Context context) {}
	default void onWorkComplete(Context context) {}
	default void onCounterZero(Context context) {}
	default void onSuppressed(Context context) {}
	default void onInteract(Context context) {}

	final class Context {
		private final MinecraftServer server;
		private final UUID facilityId;
		private final UUID specimenId;
		private final SpecimenData specimen;
		private final @Nullable LivingEntity worker;
		private final long elapsedTicks;

		public Context(MinecraftServer server, UUID facilityId, UUID specimenId, SpecimenData specimen,
		               @Nullable LivingEntity worker) {
			this(server, facilityId, specimenId, specimen, worker, 0);
		}

		public Context(MinecraftServer server, UUID facilityId, UUID specimenId, SpecimenData specimen,
		               @Nullable LivingEntity worker, long elapsedTicks) {
			this.server = server;
			this.facilityId = facilityId;
			this.specimenId = specimenId;
			this.specimen = specimen;
			this.worker = worker;
			this.elapsedTicks = elapsedTicks;
		}

		public MinecraftServer server() { return server; }
		public UUID facilityId() { return facilityId; }
		public UUID specimenId() { return specimenId; }
		public SpecimenData specimen() { return specimen; }
		public @Nullable LivingEntity worker() { return worker; }
		public long elapsedTicks() { return elapsedTicks; }
	}
}

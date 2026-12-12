package org.unitego.lobecorp.events;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.unitego.lobecorp.generator.SourceTree;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventRoutingTest {
	@Test
	void sharedEventsHaveOneSubscriberOutsideBusinessClasses() throws IOException {
		var sources = SourceTree.resolve(Path.of("src/main/java/org/unitego/lobecorp"));
		var owners = new HashMap<String, List<String>>();
		try (var files = Files.walk(sources)) {
			for (var file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
				if (!Files.readString(file).contains("@SubscribeEvent")) {
					continue;
				}

				assertTrue(file.startsWith(sources.resolve("events")), file::toString);
				var name = sources.relativize(file).toString().replace('\\', '/').replace(".java", ".class");
				try (var bytes = getClass().getResourceAsStream("/org/unitego/lobecorp/" + name)) {
					assertNotNull(bytes, name);
					new ClassReader(bytes).accept(subscriptions(name, owners), ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
				}
			}
		}

		for (var event : List.of("LivingDeathEvent", "HordeStoppedEvent", "ChunkEvent$Load", "ServerTickEvent$Post",
				"PlayerEvent$StartTracking", "PlayerEvent$PlayerChangedDimensionEvent", "CurioAttributeModifierEvent",
				"EntityRenderersEvent$AddLayers")) {
			var registrations = owners.getOrDefault(event, List.of());
			assertEquals(1, registrations.size(), () -> event + ": " + registrations);
		}
	}

	private static ClassVisitor subscriptions(String name, Map<String, List<String>> owners) {
		return new ClassVisitor(Opcodes.ASM9) {
			@Override
			public MethodVisitor visitMethod(int access, String method, String descriptor, String signature, String[] exceptions) {
				return new MethodVisitor(Opcodes.ASM9) {
					@Override
					public AnnotationVisitor visitAnnotation(String annotation, boolean visible) {
						if (annotation.equals(Type.getDescriptor(SubscribeEvent.class))) {
							String event = Type.getArgumentTypes(descriptor)[0].getInternalName();
							if (!name.startsWith("events/client/") || event.startsWith("net/neoforged/neoforge/client/")) {
								owners.computeIfAbsent(event.substring(event.lastIndexOf('/') + 1), _ -> new ArrayList<>())
										.add(name + "#" + method);
							}
						}
						return null;
					}
				};
			}
		};
	}

	@Test
	void gateQueueDropsUnloadedReplacedAndStoppedLevelsBeforeReadingSavedData() {
		var server = mock(MinecraftServer.class, withSettings().mockMaker(MockMakers.INLINE));
		var tick = mock(ServerTickEvent.Post.class, withSettings().mockMaker(MockMakers.INLINE));
		when(tick.getServer()).thenReturn(server);
		var level = mock(ServerLevel.class);
		when(level.getServer()).thenReturn(server);
		when(level.dimension()).thenReturn(Level.OVERWORLD);
		var replacement = mock(ServerLevel.class);
		when(server.getLevel(Level.OVERWORLD)).thenReturn(replacement);
		var chunk = mock(LevelChunk.class);
		when(chunk.getPos()).thenReturn(new ChunkPos(1, 2));
		var load = mock(ChunkEvent.Load.class, withSettings().mockMaker(MockMakers.INLINE));
		when(load.getLevel()).thenReturn(level);
		when(load.getChunk()).thenReturn(chunk);
		try {
			ContainmentEvents.onGateChunkLoad(load);
			ContainmentEvents.clearGateChunks(level);
			ContainmentEvents.reconcileLoadedGateChunks(tick);
			verify(server, never()).getLevel(Level.OVERWORLD);

			ContainmentEvents.onGateChunkLoad(load);
			ContainmentEvents.reconcileLoadedGateChunks(tick);
			ContainmentEvents.onGateChunkLoad(load);
			ContainmentEvents.clearGateChunks(server);
			ContainmentEvents.reconcileLoadedGateChunks(tick);
			verify(server).getLevel(Level.OVERWORLD);
			verify(server, never()).overworld();
		} finally {
			ContainmentEvents.clearGateChunks(server);
		}
	}
}

package org.unitego.lobecorp.client.visual.text;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public final class WorldGlyphPrograms {
	private static final Set<RenderPipeline> OWNED = Collections.newSetFromMap(new WeakHashMap<>());
	private WorldGlyphPrograms() {}
	static synchronized void mark(RenderPipeline pipeline) { OWNED.add(pipeline); }
	public static synchronized boolean owns(RenderPipeline pipeline) { return OWNED.contains(pipeline); }
}

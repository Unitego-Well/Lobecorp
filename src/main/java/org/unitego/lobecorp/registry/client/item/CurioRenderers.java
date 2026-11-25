package org.unitego.lobecorp.registry.client.item;

import org.unitego.lobecorp.Lobecorp;
import org.unitego.lobecorp.client.item.curio.ComprehensionBackCurioRenderer;
import org.unitego.lobecorp.client.item.curio.GeoCurioRenderer;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;
import org.unitego.lobecorp.util.resource.BuiltinAssetUtil;
import top.theillusivec4.curios.api.client.ICurioRenderer;

public interface CurioRenderers {
	public static void register() {
		var comprehension = EgoCuriosItems.COMPREHENSION_BACK.get();
		ICurioRenderer.register(comprehension,
				() -> new ComprehensionBackCurioRenderer(EgoCuriosItems.COMPREHENSION_BACK.getId().getPath()));
		for (var entry : EgoCuriosItems.REGISTER.getEntries()) {
			var item = entry.get();
			var name = entry.getId().getPath();
			if (item != comprehension && BuiltinAssetUtil.exists(Lobecorp.id("geckolib/models/curio/" + name + ".geo.json"))) {
				ICurioRenderer.register(item, () -> new GeoCurioRenderer(name));
			}
		}
	}
}

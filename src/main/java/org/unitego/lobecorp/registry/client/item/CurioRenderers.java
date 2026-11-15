package org.unitego.lobecorp.registry.client.item;

import org.unitego.lobecorp.client.item.curio.ComprehensionBackCurioRenderer;
import org.unitego.lobecorp.client.item.curio.GeoCurioRenderer;
import org.unitego.lobecorp.registry.world.item.EgoCuriosItems;
import top.theillusivec4.curios.api.client.ICurioRenderer;

public interface CurioRenderers {
	public static void register() {
		ICurioRenderer.register(EgoCuriosItems.IN_THE_NAME_OF_LOVE_AND_HATE.get(), () -> new GeoCurioRenderer("in_the_name_of_love_and_hate"));
		ICurioRenderer.register(EgoCuriosItems.MAGIC_BULLET.get(), () -> new GeoCurioRenderer("magic_bullet"));
		ICurioRenderer.register(EgoCuriosItems.COMPREHENSION_BACK.get(), ComprehensionBackCurioRenderer::new);
		ICurioRenderer.register(EgoCuriosItems.PARADISE_LOST.get(), () -> new GeoCurioRenderer("paradise_lost"));
	}
}

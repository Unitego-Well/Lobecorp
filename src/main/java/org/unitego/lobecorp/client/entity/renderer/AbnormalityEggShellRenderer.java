package org.unitego.lobecorp.client.entity.renderer;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import org.unitego.lobecorp.world.containment.AbnormalityEggShellEntity;

public class AbnormalityEggShellRenderer extends ThrownItemRenderer<AbnormalityEggShellEntity> {
	public AbnormalityEggShellRenderer(EntityRendererProvider.Context context) {
		super(context, 1.2F, false);
	}
}

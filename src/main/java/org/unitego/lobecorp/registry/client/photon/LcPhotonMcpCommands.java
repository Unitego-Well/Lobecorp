package org.unitego.lobecorp.registry.client.photon;

import org.unitego.lobecorp.client.photon.editor.automation.PhotonEffectAutomation;
import xyz.langyo.minecraft.mcp.common.McpExtensionRegistry;
import xyz.langyo.minecraft.mcp.common.ScreenshotHelper;
import org.unitego.lobecorp.util.photon.editor.automation.PhotonEffectViewUtil;

import java.util.List;

public class LcPhotonMcpCommands {
	public static final String MOD_ID = "mcpmod";
	private static final List<String> READ_COMMANDS = List.of("effect_capabilities", "effect_state",
			"effect_resources", "effect_resource_read", "effect_view_state", "effect_animation_state", "effect_resource_audit");
	private static final List<String> WRITE_COMMANDS = List.of("effect_create", "effect_edit_batch", "effect_preview",
			"effect_save", "effect_export", "effect_history", "effect_open", "effect_close", "effect_resource_write",
			"effect_texture_import", "effect_view", "effect_animation_edit", "effect_animation_control");
	private static boolean registered;

	public static void register() {
		if (registered) {
			return;
		}

		ScreenshotHelper.registerEditorWindowTarget(PhotonEffectViewUtil::detachedTarget);
		for (var command : READ_COMMANDS) {
			McpExtensionRegistry.register(command, false, request -> PhotonEffectAutomation.execute(command, request, false));
		}

		for (var command : WRITE_COMMANDS) {
			McpExtensionRegistry.register(command, true, request -> PhotonEffectAutomation.execute(command, request, true));
		}

		registered = true;
	}
}

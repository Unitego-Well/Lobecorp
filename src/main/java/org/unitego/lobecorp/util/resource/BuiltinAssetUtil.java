package org.unitego.lobecorp.util.resource;

import net.minecraft.resources.Identifier;
import net.neoforged.fml.ModList;
import org.unitego.lobecorp.Lobecorp;

import java.nio.file.Files;

public interface BuiltinAssetUtil {
	static boolean exists(Identifier asset) {
		var contents = ModList.get().getModFileById(Lobecorp.NAMESPACE).getFile().getContents();
		var path = "assets/" + asset.getNamespace() + "/" + asset.getPath();
		return contents.getContentRoots().stream().anyMatch(root -> Files.isRegularFile(root.resolve(path)));
	}
}

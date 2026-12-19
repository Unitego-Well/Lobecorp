# Minecraft MCP release artifacts

Source repository: the independent `minecraft-mcp` checkout beside the main Lobecorp checkout. See [artifact boundaries](../../docs/tooling/minecraft-mcp/minecraft-mcp-artifacts.md).

The adjacent JAR and `bridge` directory are generated release artifacts, tracked by Git. Do not edit these outputs or rebuild them in consumer worktrees. Upgrade from the external repository's IDEA distribution configuration and update `artifacts.json` with the source commit and SHA256 hashes. Preserve all bridge chunks and licenses. Consumer configuration and independent ports are described in [the project distribution guide](../../docs/tooling/minecraft-mcp/minecraft-mcp-artifacts.md).

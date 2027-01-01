# Minecraft MCP release artifacts

The [Minecraft MCP manifest](artifacts.json) pins the NeoForge mod and Minecraft bridge. The [Photon MCP manifest](../photon-mcp/artifacts.json) pins the separate editor bridge and probes. Both bridges connect to the Lobecorp client through `MC_MCP_PORT`. See [artifact boundaries](../../docs/tooling/minecraft-mcp/minecraft-mcp-artifacts.md).

Use the distribution outputs from the independent `minecraft-mcp` and `photon-mcp` checkouts. Preserve generated files, licenses, and notices. Update each manifest with its source commit and SHA-256 hashes.

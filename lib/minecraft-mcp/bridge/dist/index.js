import {
  AUTH,
  DEFAULT_FABRIC_LOADER_VERSION,
  GAME,
  JAVA,
  LAUNCHER,
  MCP,
  MOD,
  PATHS,
  PLAYER,
  SERVER,
  accountAccessToken,
  accountUserType,
  accountUsername,
  accountUuid,
  addAccount,
  assetsDir,
  classpathSeparator,
  classpathSeparator2,
  collectAllArgs,
  crossHomedir,
  defaults_exports,
  detectJavas,
  detectRuntime,
  downloadFile,
  downloadLoaderVersion,
  downloadVersion,
  downloadWithNativeFallback,
  ensureVersionInstalled,
  fetchVersionJson,
  fetchVersionManifest,
  findJavaForVersion,
  gameDirPath,
  getNativeClassifier,
  getVersion,
  getVersionById,
  getVersionForLoader,
  getVersions,
  isMacos,
  isWindows,
  javaExec,
  javaExecPath,
  jdkHome,
  launcherDir,
  librariesDir,
  libraryMavenPath,
  libraryPath,
  listInstalledVersions,
  loadConfig,
  loadVersion,
  loadVersionJson,
  loadVersionMerged,
  loadVersionsData,
  loaders,
  mcDir,
  nativesDir,
  removeAccount,
  resolveClasspath,
  saveConfig,
  selectedAccount,
  shouldApply,
  versionsDir
} from "./chunk-7JUCWAEM.js";

// src/api/modClient.ts
import { execSync } from "child_process";

// src/consts.ts
var configuredPort = process.env.MC_MCP_PORT;
var fixedPort = configuredPort === void 0 ? void 0 : Number(configuredPort);
if (fixedPort !== void 0 && (!Number.isInteger(fixedPort) || fixedPort < 1 || fixedPort > 65535)) {
  throw new Error("MC_MCP_PORT must be an integer in range 1..65535");
}
var PORT_START = fixedPort ?? MCP.portStart;
var PORT_END = fixedPort ?? MCP.portEnd;
var HEARTBEAT_TIMEOUT_MS = MCP.heartbeatTimeoutMs;
function isModStatus(obj) {
  if (typeof obj !== "object" || obj === null) return false;
  const o = obj;
  return o.ok === true && o.type === MOD.statusType && typeof o.port === "number";
}

// src/discovery/scanner.ts
async function probePort(port) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), HEARTBEAT_TIMEOUT_MS);
  try {
    const resp = await fetch(`http://${MCP.bindAddress}:${port}${MOD.statusEndpoint}`, {
      signal: controller.signal,
      redirect: "error"
    });
    if (!resp.ok) return null;
    const body = await resp.json();
    return isModStatus(body) && body.port === port ? body : null;
  } catch {
    return null;
  } finally {
    clearTimeout(timer);
  }
}
async function findMod(startPort = PORT_START, endPort = PORT_END) {
  for (let port = startPort; port >= endPort; port--) {
    const status = await probePort(port);
    if (status) return status;
  }
  return null;
}
async function waitForMod(startPort = PORT_START, endPort = PORT_END, timeoutMs = MCP.waitTimeoutMs, pollIntervalMs = MCP.pollIntervalMs) {
  const deadline = Date.now() + timeoutMs;
  while (Date.now() < deadline) {
    const status = await findMod(startPort, endPort);
    if (status) return status;
    await sleep(Math.min(pollIntervalMs, deadline - Date.now()));
  }
  return null;
}
async function findFreePort(startPort = PORT_START, endPort = PORT_END) {
  const { createServer } = await import("net");
  for (let port = startPort; port >= endPort; port--) {
    const ok = await new Promise((resolve3) => {
      const srv = createServer();
      srv.once("error", () => {
        resolve3(false);
        srv.close();
      });
      srv.listen(port, MCP.bindAddress, () => {
        srv.close();
        resolve3(true);
      });
    });
    if (ok) return port;
  }
  throw new Error(`No free port in range ${startPort}-${endPort}`);
}
function sleep(ms) {
  return new Promise((r) => setTimeout(r, Math.max(0, ms)));
}

// src/api/modClient.ts
function hasIdentity(status) {
  return typeof status.instanceId === "string" && status.instanceId.length > 0 && Number.isSafeInteger(status.pid) && status.pid > 0;
}
function sameInstance(first, second) {
  return first.port === second.port && first.instanceId === second.instanceId && first.pid === second.pid;
}
var ModClient = class {
  binding = null;
  observed = null;
  issue = null;
  invalidated = false;
  needsControl = false;
  modAlive = false;
  observation = 0;
  lastObserved = 0;
  selection = 0;
  launchedPort;
  mcProcess = null;
  get connected() {
    return this.binding !== null && this.modAlive && !this.invalidated;
  }
  getStatus() {
    return {
      connected: this.connected,
      backend: this.binding?.backend ?? null,
      loader: this.binding?.loader ?? null,
      version: this.binding?.version ?? null,
      port: this.binding?.port ?? null,
      processAlive: this.modAlive || this.mcProcess !== null && this.mcProcess.exitCode === null && !this.mcProcess.signalCode,
      instanceId: this.binding?.instanceId ?? null,
      pid: this.binding?.pid ?? null,
      candidate: this.observed && (!this.binding || !sameInstance(this.binding, this.observed)) ? { port: this.observed.port, instanceId: this.observed.instanceId, pid: this.observed.pid } : null,
      issue: this.issue,
      needsControl: this.needsControl
    };
  }
  async discover() {
    const binding = this.binding;
    const port = binding?.port ?? this.launchedPort;
    return this.observe(binding, port === void 0 ? findMod() : probePort(port));
  }
  async waitForConnection(timeoutMs = MCP.waitTimeoutMs) {
    if (this.binding) return this.discover();
    return this.observe(null, waitForMod(this.launchedPort ?? PORT_START, this.launchedPort ?? PORT_END, timeoutMs));
  }
  async observe(binding, probe) {
    const observation = ++this.observation;
    const selection = this.selection;
    const status = await probe;
    if (selection !== this.selection) return null;
    if (!binding && this.launchedPort !== void 0 && status && status.pid !== this.mcProcess?.pid) {
      this.issue = "A different process owns the launch port. Check the desired Minecraft instance.";
      this.observed = null;
      return null;
    }
    if (this.binding !== binding) {
      if (!binding && status && hasIdentity(status) && this.binding && status.instanceGuard === true && sameInstance(this.binding, status) && !this.invalidated) return this.binding;
      return null;
    }
    if (observation < this.lastObserved) {
      return binding && status && hasIdentity(status) && status.instanceGuard === true && sameInstance(binding, status) && !this.invalidated ? binding : null;
    }
    this.lastObserved = observation;
    if (status && (!hasIdentity(status) || status.instanceGuard !== true || binding && !sameInstance(binding, status))) {
      this.invalidated = binding !== null;
      this.modAlive = false;
      this.observed = hasIdentity(status) && status.instanceGuard === true ? status : null;
      this.issue = this.observed ? "Minecraft instance replaced. Confirm candidate.instanceId with get_minecraft_status(selectInstanceId), then enter_control_mode." : "Minecraft mod lacks protected instance identity. Upgrade the game mod before connecting.";
      return null;
    }
    if (observation === this.observation || !binding && status) {
      this.observed = status && hasIdentity(status) ? status : null;
      this.modAlive = status !== null && !this.invalidated;
      if (!this.invalidated) this.issue = status ? null : "Minecraft runtime is temporarily unreachable.";
    }
    if (!status || !hasIdentity(status) || this.invalidated) return null;
    this.binding ??= status;
    return this.binding;
  }
  async checkAlive() {
    return await this.discover() !== null;
  }
  async selectInstance(instanceId) {
    const previous = this.binding;
    const port = previous?.port ?? this.observed?.port;
    if (port === void 0) throw new Error("Call get_minecraft_status to discover the candidate first.");
    const status = await probePort(port);
    if (this.binding !== previous) throw new Error("Minecraft selection changed. Check status again.");
    if (!status || !hasIdentity(status) || status.instanceGuard !== true || status.instanceId !== instanceId) {
      throw new Error("Requested instance is not available on the selected port. Check status again.");
    }
    this.selection++;
    this.binding = status;
    this.observed = status;
    this.invalidated = false;
    this.modAlive = true;
    this.issue = null;
    this.needsControl = true;
  }
  async captureTarget() {
    const target = this.binding ?? await this.discover();
    if (!target) throw new Error(this.issue ?? "Minecraft runtime is not connected.");
    this.assertTarget(target);
    return target;
  }
  assertTarget(target) {
    if (this.binding !== target || this.invalidated) {
      throw new Error(this.issue ?? "Minecraft selection changed. Check status before sending another command.");
    }
  }
  async sendCommand(method, params, target) {
    target ??= await this.captureTarget();
    this.assertTarget(target);
    if (this.needsControl && method !== "enter_control_mode") {
      throw new Error("Enter control mode explicitly after selecting the Minecraft instance.");
    }
    if (method === "release_mouse") {
      return { mouse_released: false, platform: "internal", reason: "Native cursor changes are disabled" };
    }
    if (method === "paste_text" && !target.backend) method = "type_text";
    const result = await this.request(target, "/api/bound/cmd", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ ...params, cmd: method })
    });
    this.assertTarget(target);
    if (method === "enter_control_mode" && result?.control_mode === true) {
      this.needsControl = false;
    }
    return result;
  }
  async request(target, path, options = {}) {
    this.assertTarget(target);
    const observation = ++this.observation;
    try {
      const headers = new Headers(options.headers);
      headers.set("X-MCP-Instance-Id", target.instanceId);
      const resp = await fetch(`http://${MCP.bindAddress}:${target.port}${path}`, {
        ...options,
        signal: AbortSignal.timeout(25e3),
        headers,
        redirect: "error"
      });
      this.assertTarget(target);
      if (resp.status === 409 || resp.status === 404) {
        this.invalidated = true;
        this.modAlive = false;
        this.issue = resp.status === 409 ? "Minecraft instance rejected this request. Check status and explicitly select the instance." : "Minecraft server lacks the protected endpoint. Check status and upgrade the game mod if needed.";
        throw new Error(this.issue);
      }
      if (!resp.ok) {
        throw new Error(`Mod returned ${resp.status}: ${await resp.text()}`);
      }
      const result = await resp.json();
      this.assertTarget(target);
      if (observation === this.observation) {
        this.modAlive = true;
        this.issue = null;
      }
      return result;
    } catch (error) {
      if (error instanceof TypeError && this.binding === target && !this.invalidated && observation === this.observation) {
        this.modAlive = false;
        this.issue = "Minecraft connection failed. The current instance binding is retained.";
      }
      throw error;
    }
  }
  async screenshot(params = {}, target) {
    target ??= await this.captureTarget();
    const query = new URLSearchParams();
    if (params.maxSize !== void 0) query.set("maxSize", String(params.maxSize));
    return this.request(target, "/api/bound/screenshot?" + query);
  }
  async screenshotToFile(params) {
    return this.sendCommand("screenshot_to_file", { maxSize: params.maxSize, path: params.path });
  }
  assertLaunchAvailable() {
    const previous = this.mcProcess;
    const otherInstance = this.binding && this.binding.pid !== previous?.pid;
    if (otherInstance || previous && previous.exitCode === null && !previous.signalCode) {
      throw new Error("This bridge already owns a Minecraft instance. Use a separate port and bridge for another client.");
    }
  }
  setMcProcess(proc, port) {
    this.selection++;
    this.binding = null;
    this.observed = null;
    this.invalidated = false;
    this.modAlive = false;
    this.needsControl = false;
    this.issue = null;
    this.launchedPort = port;
    this.mcProcess = proc;
    proc.once("error", () => {
      if (this.mcProcess === proc) this.mcProcess = null;
    });
  }
  getMcProcess() {
    return this.mcProcess;
  }
  killMc() {
    if (this.mcProcess?.pid && this.mcProcess.exitCode === null && !this.mcProcess.signalCode) {
      if (process.platform === "win32") {
        try {
          execSync(`taskkill /PID ${this.mcProcess.pid} /T /F`, { stdio: "ignore", windowsHide: true });
        } catch {
        }
      } else {
        this.mcProcess.kill("SIGTERM");
      }
      this.mcProcess = null;
      this.launchedPort = void 0;
      this.selection++;
      this.binding = null;
      this.observed = null;
      this.modAlive = false;
      this.invalidated = false;
      this.needsControl = true;
    }
  }
};

// src/mcp/transport.ts
import { McpServer } from "@modelcontextprotocol/sdk/server/mcp.js";
import { StdioServerTransport } from "@modelcontextprotocol/sdk/server/stdio.js";

// src/mcp/tools.ts
import { z } from "zod";
function zOpt(schema) {
  return schema.optional();
}
var MouseButton = z.enum(["left", "right", "middle"]);
var ScreenshotOptions = {
  region: z.literal("game").optional().describe("Capture the Minecraft framebuffer."),
  maxSize: z.number().int().positive().max(2147483647).optional().describe("Maximum image edge in pixels. Preserves aspect ratio; omitted means native size.")
};
var TOOLS = [
  {
    name: "ping",
    description: 'Ping the Minecraft runtime. Always available. Returns "pong".',
    inputSchema: z.object({})
  },
  {
    name: "screenshot",
    description: "Capture the Minecraft framebuffer. Returns base64 PNG, coordinate grid, output size and native source size.",
    inputSchema: z.object(ScreenshotOptions)
  },
  {
    name: "screenshot_to_file",
    description: "Capture a screenshot and save to disk. Returns file path and size.",
    inputSchema: z.object({
      ...ScreenshotOptions,
      path: z.string().optional().describe("File path to save to. Defaults to screenshots/vtty/ directory.")
    })
  },
  {
    name: "get_player_info",
    description: "Get player state: position, rotation, health, hunger, game mode, dimension, etc.",
    inputSchema: z.object({})
  },
  {
    name: "get_world_info",
    description: "Get world state: seed, time, weather, difficulty, loaded chunks, entities, etc.",
    inputSchema: z.object({})
  },
  {
    name: "debug_fields",
    description: "Get the debug overlay fields (F3 screen data): FPS, coordinates, biome, etc.",
    inputSchema: z.object({})
  },
  {
    name: "get_screen_buttons",
    description: "List all interactive buttons on the current GUI screen with IDs, labels, bounds.",
    inputSchema: z.object({})
  },
  {
    name: "enumerate_widgets",
    description: "Enumerate the full widget tree of the current GUI screen.",
    inputSchema: z.object({})
  },
  {
    name: "enter_control_mode",
    description: "Enable game-internal input for the selected instance. The project NeoForge development client activates once during startup; production clients retain manual activation via PauseScreen button or overlay click.",
    inputSchema: z.object({})
  },
  {
    name: "exit_control_mode",
    description: "Exit MCP control mode \u2014 returns to normal Minecraft input handling.",
    inputSchema: z.object({})
  },
  {
    name: "release_mouse",
    description: "Compatibility query. Native mouse ownership cannot be changed by MCP.",
    inputSchema: z.object({})
  },
  {
    name: "pause_game",
    description: "Pause the game (open pause screen).",
    inputSchema: z.object({})
  },
  {
    name: "close_screen",
    description: "Close the current GUI screen.",
    inputSchema: z.object({}),
    requiresControl: true
  },
  {
    name: "open_chat",
    description: "Open the chat input box.",
    inputSchema: z.object({}),
    requiresControl: true
  },
  {
    name: "set_gamemode",
    description: "Change the player's game mode.",
    inputSchema: z.object({
      mode: z.enum(["survival", "creative", "adventure", "spectator"]).describe("Game mode to set.")
    })
  },
  {
    name: "click",
    description: "Click at the specified screen coordinates. Requires control mode.",
    inputSchema: z.object({
      x: z.number().int().describe("X coordinate in screen pixels."),
      y: z.number().int().describe("Y coordinate in screen pixels."),
      button: zOpt(MouseButton.describe('Mouse button. Defaults to "left".')).default("left")
    }),
    requiresControl: true
  },
  {
    name: "right_click",
    description: "Perform a right-click (use item / place block). Requires control mode.",
    inputSchema: z.object({}),
    requiresControl: true
  },
  {
    name: "mouse_drag",
    description: "Drag mouse from one point to another. Requires control mode.",
    inputSchema: z.object({
      x_start: z.number().int().describe("Start X."),
      y_start: z.number().int().describe("Start Y."),
      x_end: z.number().int().describe("End X."),
      y_end: z.number().int().describe("End Y."),
      button: zOpt(MouseButton).default("left")
    }),
    requiresControl: true
  },
  {
    name: "scroll",
    description: "Scroll the mouse wheel. Requires control mode.",
    inputSchema: z.object({
      clicks: z.number().int().describe("Number of scroll clicks. Positive = up, negative = down.")
    }),
    requiresControl: true
  },
  {
    name: "scroll_at",
    description: "Scroll at specific coordinates. Requires control mode.",
    inputSchema: z.object({
      x: z.number().int(),
      y: z.number().int(),
      clicks: z.number().int()
    }),
    requiresControl: true
  },
  {
    name: "press_key",
    description: "Press a keyboard key. Requires control mode.",
    inputSchema: z.object({
      key: z.string().describe('Key name (e.g. "key.keyboard.w", "key.keyboard.space", "A").'),
      hold_seconds: zOpt(z.number().finite().min(0).max(10).describe("Duration to hold the key in seconds.")).default(0)
    }),
    requiresControl: true
  },
  {
    name: "type_text",
    description: "Type text into the focused text field. Requires control mode.",
    inputSchema: z.object({
      text: z.string().max(4096).describe("Text to type."),
      press_enter: zOpt(z.boolean().describe("Whether to press Enter after typing.")).default(false)
    }),
    requiresControl: true
  },
  {
    name: "paste_text",
    description: "Send Unicode text directly to the focused game widget. Requires control mode.",
    inputSchema: z.object({
      text: z.string().max(4096).describe("Text to paste."),
      press_enter: zOpt(z.boolean()).default(false)
    }),
    requiresControl: true
  },
  {
    name: "hotkey",
    description: "Press a key combination (e.g. Ctrl+S). Requires control mode.",
    inputSchema: z.object({
      keys: z.string().describe('Comma-separated key names, e.g. "key.keyboard.left control,key.keyboard.s".')
    }),
    requiresControl: true
  },
  {
    name: "click_button_id",
    description: "Click a GUI button by its numeric ID. Requires control mode.",
    inputSchema: z.object({
      id: z.number().int().describe("Button ID from get_screen_buttons.")
    }),
    requiresControl: true
  },
  {
    name: "click_button_index",
    description: "Click a GUI button by its index (0-based). Requires control mode.",
    inputSchema: z.object({
      index: z.number().int().describe("Button index.")
    }),
    requiresControl: true
  },
  {
    name: "switch_tab",
    description: "Switch to a tab by index in a tabbed GUI. Requires control mode.",
    inputSchema: z.object({
      index: z.number().int().describe("Tab index.")
    }),
    requiresControl: true
  },
  {
    name: "execute_command",
    description: 'Execute a Minecraft slash command (e.g. "/gamemode creative"). Requires control mode.',
    inputSchema: z.object({
      command: z.string().describe("The command string, with or without leading /.")
    }),
    requiresControl: true
  },
  {
    name: "set_view_angle",
    description: "Set the player's view angles. Requires control mode.",
    inputSchema: z.object({
      yaw: z.number().describe("Yaw angle in degrees (-180 to 180)."),
      pitch: z.number().describe("Pitch angle in degrees (-90 to 90).")
    }),
    requiresControl: true
  },
  {
    name: "look_delta",
    description: "Rotate view by a delta. Requires control mode.",
    inputSchema: z.object({
      delta_yaw: z.number().describe("Yaw change in degrees."),
      delta_pitch: z.number().describe("Pitch change in degrees.")
    }),
    requiresControl: true
  },
  {
    name: "use_item",
    description: "Use the currently held item. Requires control mode.",
    inputSchema: z.object({}),
    requiresControl: true
  },
  {
    name: "place_block",
    description: "Place a block at the current target position. Requires control mode.",
    inputSchema: z.object({}),
    requiresControl: true
  },
  {
    name: "overlay_click",
    description: "Click on the MCP overlay (e.g. the resume/transfer button).",
    inputSchema: z.object({
      x: z.number().int(),
      y: z.number().int()
    })
  },
  {
    name: "wait",
    description: "Wait for a specified duration. Useful for sequencing actions.",
    inputSchema: z.object({
      seconds: z.number().positive().describe("Seconds to wait.")
    })
  },
  {
    name: "launch_minecraft",
    description: "Start a hidden Minecraft 26.1.2 client with the Java 25 startup agent. Defaults to vanilla. Use MC_MCP_AGENT_JAR to select the trusted local agent.",
    inputSchema: z.object({
      version: z.literal("26.1.2").default("26.1.2"),
      loader: z.enum(["vanilla", "forge", "fabric", "neoforge"]).default("vanilla"),
      memory: zOpt(z.number()).describe("Max memory pool in MB (default: 2048)"),
      min_memory: zOpt(z.number()).describe("Min memory pool in MB"),
      jvm_args: zOpt(z.string()).describe("Extra JVM arguments (space-separated)"),
      game_args: zOpt(z.string()).describe("Extra game arguments (space-separated)"),
      fullscreen: z.literal(false).optional(),
      width: zOpt(z.number()).describe("Window width in pixels"),
      height: zOpt(z.number()).describe("Window height in pixels"),
      server: zOpt(z.string()).describe("Auto-connect to this server host on launch"),
      server_port: zOpt(z.number()).describe("Server port (default: 25565)")
    })
  },
  {
    name: "kill_minecraft",
    description: "Kill the running Minecraft process.",
    inputSchema: z.object({})
  },
  {
    name: "get_minecraft_status",
    description: "Get Minecraft connection and instance status. To accept a replacement, pass its candidate.instanceId as selectInstanceId, then call enter_control_mode.",
    inputSchema: z.object({ selectInstanceId: z.string().min(1).optional() })
  },
  {
    name: "install_version",
    description: "Download and install a Minecraft version with the specified mod loader. Downloads base MC + loader (Forge/Fabric/NeoForge).",
    inputSchema: z.object({
      version: z.string().describe('Minecraft version, e.g. "1.21.7", "26.1.2". Use list_supported_versions to see available versions.'),
      loader: zOpt(z.enum(["forge", "fabric", "neoforge"])).default("forge")
    })
  },
  {
    name: "list_supported_versions",
    description: "List all supported Minecraft versions with their Java requirements, available loaders, and version IDs.",
    inputSchema: z.object({})
  },
  {
    name: "list_installed_versions",
    description: "List all locally installed Minecraft versions.",
    inputSchema: z.object({})
  },
  {
    name: "detect_java",
    description: "Detect all Java installations on the system. Returns version, vendor, and path for each.",
    inputSchema: z.object({})
  },
  {
    name: "create_offline_account",
    description: "Create an offline Minecraft account for launching without authentication.",
    inputSchema: z.object({
      username: z.string().describe("Player username for the offline account.")
    })
  },
  {
    name: "list_accounts",
    description: "List all configured Minecraft accounts (offline and Microsoft).",
    inputSchema: z.object({})
  },
  {
    name: "install_server",
    description: "Download and set up a Minecraft server. Supports vanilla, Paper, and Spigot frameworks. Generates server.properties with custom settings.",
    inputSchema: z.object({
      version: z.string().describe('Minecraft version, e.g. "1.21.11", "26.1.2".'),
      loader: zOpt(z.enum(["forge", "fabric", "neoforge"])).default("forge"),
      server_type: zOpt(z.enum(["vanilla", "spigot", "craftbukkit", "paper", "forge", "fabric", "neoforge"])).describe("Server framework (default: vanilla)"),
      port: zOpt(z.number()).describe("Server port (default: 25565)"),
      motd: zOpt(z.string()).describe("Server MOTD message"),
      max_players: zOpt(z.number()).describe("Max players (default: 20)"),
      gamemode: zOpt(z.enum(["survival", "creative", "adventure", "spectator"])).describe("Default gamemode"),
      difficulty: zOpt(z.enum(["peaceful", "easy", "normal", "hard"])).describe("Difficulty"),
      online_mode: zOpt(z.boolean()).describe("Enable online authentication (default: false)"),
      level_seed: zOpt(z.string()).describe("World seed"),
      level_name: zOpt(z.string()).describe("World save name (default: world)"),
      level_type: zOpt(z.string()).describe("World type (default: flat)"),
      white_list: zOpt(z.boolean()).describe("Enable whitelist")
    })
  },
  {
    name: "launch_server",
    description: "Launch a Minecraft server. Supports vanilla, Paper, and Spigot frameworks. Auto-installs if not present.",
    inputSchema: z.object({
      version: z.string().describe("Minecraft version."),
      loader: zOpt(z.enum(["forge", "fabric", "neoforge"])).default("forge"),
      server_type: zOpt(z.enum(["vanilla", "spigot", "craftbukkit", "paper", "forge", "fabric", "neoforge"])).describe("Server framework (default: vanilla)"),
      memory: zOpt(z.number()).describe("Server max memory in MB (default: 1024)"),
      min_memory: zOpt(z.number()).describe("Server min memory in MB"),
      jvm_args: zOpt(z.string()).describe("Extra JVM arguments (space-separated)"),
      game_args: zOpt(z.string()).describe("Extra server arguments (space-separated)"),
      port: zOpt(z.number()).describe("Server port (default: 25565)"),
      motd: zOpt(z.string()).describe("Server MOTD message"),
      max_players: zOpt(z.number()).describe("Max players (default: 20)"),
      gamemode: zOpt(z.enum(["survival", "creative", "adventure", "spectator"])).describe("Default gamemode"),
      difficulty: zOpt(z.enum(["peaceful", "easy", "normal", "hard"])).describe("Difficulty")
    })
  },
  {
    name: "serve",
    description: "Launch a 26.1.2 server and connect a hidden vanilla client using the startup agent.",
    inputSchema: z.object({
      version: z.string().describe("Minecraft version."),
      loader: zOpt(z.enum(["forge", "fabric", "neoforge"])).default("forge"),
      server_type: zOpt(z.enum(["vanilla", "spigot", "craftbukkit", "paper", "forge", "fabric", "neoforge"])).describe("Server framework (default: vanilla)"),
      memory: zOpt(z.number()).describe("Client max memory in MB (default: 2048)"),
      server_memory: zOpt(z.number()).describe("Server max memory in MB (default: 1024)"),
      fullscreen: z.literal(false).optional(),
      width: zOpt(z.number()).describe("Client window width in pixels"),
      height: zOpt(z.number()).describe("Client window height in pixels"),
      port: zOpt(z.number()).describe("Server port (default: 25565)"),
      motd: zOpt(z.string()).describe("Server MOTD message"),
      max_players: zOpt(z.number()).describe("Max players (default: 20)"),
      gamemode: zOpt(z.enum(["survival", "creative", "adventure", "spectator"])).describe("Default gamemode"),
      difficulty: zOpt(z.enum(["peaceful", "easy", "normal", "hard"])).describe("Difficulty")
    })
  }
];

// src/mcp/handlers.ts
import { spawn } from "child_process";
import { dirname as dirname2, join as join3, resolve as resolve2 } from "path";

// src/mc/launch.ts
import { existsSync as existsSync2, mkdirSync as mkdirSync2, readFileSync, writeFileSync, readdirSync as readdirSync2, copyFileSync } from "fs";
import { join as join2, extname, basename as basename2, resolve } from "path";
import { inflateRawSync } from "zlib";

// src/mc/javaDownload.ts
import { existsSync, mkdirSync, createWriteStream, readdirSync, rmSync } from "fs";
import { join, basename, dirname } from "path";
function javaCacheDir() {
  return join(launcherDir(), PATHS.javaDirName);
}
function getPlatform() {
  if (isWindows()) return "windows";
  if (isMacos()) return "mac";
  return "linux";
}
function getArch() {
  const arch = process.arch;
  if (arch === "arm64") return "aarch64";
  return "x64";
}
function installedJavaHome(javaVersion) {
  const dir = join(javaCacheDir(), `jdk-${javaVersion}`);
  if (!existsSync(dir)) return null;
  const entries = readdirSync(dir, { withFileTypes: true });
  const jdkDir = entries.find((e) => e.isDirectory() && !e.name.startsWith("."));
  if (!jdkDir) return null;
  const home = join(dir, jdkDir.name);
  const exe = isWindows() ? join(home, "bin", "java.exe") : join(home, "bin", "java");
  return existsSync(exe) ? home : null;
}
async function fetchJdkUrl(javaVersion) {
  const platform = getPlatform();
  const arch = getArch();
  const apiUrl = `${JAVA.adoptiumApiUrl}/${javaVersion}/hotspot?architecture=${arch}&image_type=jdk&os=${platform}&vendor=eclipse`;
  const res = await fetch(apiUrl);
  if (!res.ok) throw new Error(`Adoptium API error: ${res.status} ${res.statusText}`);
  const assets = await res.json();
  if (!assets || assets.length === 0) throw new Error(`No JDK ${javaVersion} found for ${platform}-${arch}`);
  const pkg = assets[0].binary.package;
  return { url: pkg.link, name: pkg.name };
}
async function downloadFile2(url, dest, expectedSize, onProgress) {
  onProgress?.(`Downloading ${basename(dest)}...`);
  mkdirSync(dirname(dest), { recursive: true });
  try {
    await streamDownload(url, dest, expectedSize, onProgress);
    return;
  } catch (err) {
    if (existsSync(dest)) try {
      rmSync(dest, { force: true });
    } catch {
    }
    onProgress?.(`  Node fetch failed (${err.cause?.code || err.message}), resuming via native download...`);
    await downloadWithNativeFallback(url, dest);
  }
  if (expectedSize > 0) {
    const { statSync } = await import("fs");
    try {
      const got = statSync(dest).size;
      if (got < expectedSize * 0.95) throw new Error(`Download incomplete: got ${got} bytes, expected ~${expectedSize}`);
    } catch (e) {
      throw e;
    }
  }
}
async function streamDownload(url, dest, expectedSize, onProgress) {
  const res = await fetch(url, { redirect: "follow" });
  if (!res.ok) throw new Error(`Download failed: ${res.status}`);
  if (!res.body) throw new Error("No response body");
  const total = parseInt(res.headers.get("content-length") ?? "0");
  let downloaded = 0;
  let lastPct = -1;
  const fileStream = createWriteStream(dest);
  const reader = res.body;
  for await (const chunk of reader) {
    fileStream.write(chunk);
    downloaded += chunk.length;
    if (total > 0) {
      const pct = Math.floor(downloaded / total * 100);
      if (pct !== lastPct && pct % 10 === 0) {
        lastPct = pct;
        onProgress?.(`Downloading ${basename(dest)}... ${pct}%`);
      }
    }
  }
  fileStream.end();
  await new Promise((resolve3, reject) => {
    fileStream.on("finish", resolve3);
    fileStream.on("error", reject);
  });
  if (expectedSize > 0 && downloaded < expectedSize * 0.95) {
    try {
      rmSync(dest, { force: true });
    } catch {
    }
    throw new Error(`Download incomplete: got ${downloaded} bytes, expected ~${expectedSize}`);
  }
}
async function extractArchive(archive, outDir) {
  mkdirSync(outDir, { recursive: true });
  if (isWindows()) {
    const { execFileSync } = await import("child_process");
    const escArchive = archive.replace(/'/g, "''");
    const escOutDir = outDir.replace(/'/g, "''");
    const psScript = `Add-Type -AssemblyName System.IO.Compression.FileSystem; [System.IO.Compression.ZipFile]::ExtractToDirectory('${escArchive}', '${escOutDir}')`;
    execFileSync("powershell", ["-NoProfile", "-Command", psScript], {
      stdio: "pipe",
      timeout: JAVA.extractTimeoutMs
    });
  } else {
    const { execSync: execSync2 } = await import("child_process");
    execSync2(`tar -xzf "${archive}" -C "${outDir}"`, { stdio: "pipe", timeout: JAVA.extractTimeoutMs });
  }
}
async function ensureJavaInstalled(javaVersion, onProgress) {
  const existing = installedJavaHome(javaVersion);
  if (existing) return existing;
  const fromGradle = jdkHome(javaVersion);
  if (fromGradle) {
    onProgress?.(`Java ${javaVersion} found at ${fromGradle}`);
    return fromGradle;
  }
  const cacheDir = join(javaCacheDir(), `jdk-${javaVersion}`);
  const tmpDir = join(javaCacheDir(), "tmp");
  onProgress?.(`Java ${javaVersion} not found, downloading from Adoptium...`);
  const { url, name } = await fetchJdkUrl(javaVersion);
  const archivePath = join(tmpDir, name);
  if (existsSync(archivePath)) {
    const { statSync } = await import("fs");
    if (statSync(archivePath).size < 1e7) {
      const { unlinkSync } = await import("fs");
      try {
        unlinkSync(archivePath);
      } catch {
      }
    }
  }
  if (!existsSync(archivePath)) {
    mkdirSync(tmpDir, { recursive: true });
    await downloadFile2(url, archivePath, 0, onProgress);
  }
  onProgress?.(`Extracting JDK ${javaVersion}...`);
  rmSync(cacheDir, { recursive: true, force: true });
  await extractArchive(archivePath, cacheDir);
  const home = installedJavaHome(javaVersion);
  if (!home) throw new Error(`JDK ${javaVersion} installation failed: no valid home found in ${cacheDir}`);
  onProgress?.(`Java ${javaVersion} installed at ${home}`);
  rmSync(archivePath, { force: true });
  return home;
}

// src/mc/launch.ts
var NATIVE_EXTS = /* @__PURE__ */ new Set([".dll", ".so", ".dylib", ".jnilib"]);
function ensureOptionsTxt(gameDir) {
  const optionsPath = join2(gameDir, "options.txt");
  if (existsSync2(optionsPath)) return;
  if (!GAME.defaultOptionsTxt) return;
  try {
    writeFileSync(optionsPath, GAME.defaultOptionsTxt + "\n", "utf-8");
  } catch {
  }
}
function deployModToModsDir(gameDir, modJar) {
  const modsDir = join2(gameDir, SERVER.modsDirName);
  if (!existsSync2(modsDir)) mkdirSync2(modsDir, { recursive: true });
  const dest = join2(modsDir, modJar.split(/[/\\]/).pop());
  if (!existsSync2(dest)) {
    copyFileSync(modJar, dest);
  }
}
function getNativeOsKey() {
  if (isWindows()) return "windows";
  if (isMacos()) return "osx";
  return "linux";
}
function extractNatives(libraries, nDir) {
  if (existsSync2(nDir)) {
    const existing = readdirSync2(nDir).filter((f) => NATIVE_EXTS.has(extname(f).toLowerCase()));
    if (existing.length > 0) return;
  }
  mkdirSync2(nDir, { recursive: true });
  const osKey = getNativeOsKey();
  for (const lib of libraries) {
    if (lib.rules && !shouldApply(lib.rules)) continue;
    let nativePath = null;
    if (lib.natives && lib.natives[osKey]) {
      const nativeClass = lib.natives[osKey];
      if (lib.downloads?.classifiers?.[nativeClass]) {
        const relPath = lib.downloads.classifiers[nativeClass].path;
        if (relPath) nativePath = join2(librariesDir(), relPath);
      }
      if (!nativePath) {
        const constructed = libraryPath(`${lib.name}:${nativeClass}`);
        if (existsSync2(constructed)) nativePath = constructed;
      }
    }
    if (!nativePath && lib.name.includes("natives")) {
      nativePath = libraryPath(lib.name);
    }
    if (!nativePath || !existsSync2(nativePath)) continue;
    extractNativeJar(nativePath, nDir);
  }
}
function extractNativeJar(jarPath, outDir) {
  const buf = readFileSync(jarPath);
  let endPos = -1;
  for (let i = buf.length - 22; i >= 0; i--) {
    if (buf[i] === 80 && buf[i + 1] === 75 && buf[i + 2] === 5 && buf[i + 3] === 6) {
      endPos = i;
      break;
    }
  }
  if (endPos < 0) return;
  const cdOffset = buf.readUInt32LE(endPos + 16);
  const cdSize = buf.readUInt32LE(endPos + 12);
  const cdEnd = cdOffset + cdSize;
  let pos = cdOffset;
  while (pos + 46 <= cdEnd) {
    if (buf.readUInt32LE(pos) !== 33639248) break;
    const nameLen = buf.readUInt16LE(pos + 28);
    const extraLen = buf.readUInt16LE(pos + 30);
    const commentLen = buf.readUInt16LE(pos + 32);
    const localOffset = buf.readUInt32LE(pos + 42);
    const name = buf.subarray(pos + 46, pos + 46 + nameLen).toString("utf-8");
    pos += 46 + nameLen + extraLen + commentLen;
    if (name.endsWith("/")) continue;
    const ext = extname(name).toLowerCase();
    if (!NATIVE_EXTS.has(ext)) continue;
    const fileName = basename2(name);
    const outPath = join2(outDir, fileName);
    if (existsSync2(outPath)) continue;
    const lNameLen = buf.readUInt16LE(localOffset + 26);
    const lExtraLen = buf.readUInt16LE(localOffset + 28);
    const lMethod = buf.readUInt16LE(localOffset + 8);
    const lCSize = buf.readUInt32LE(localOffset + 18);
    const dataStart = localOffset + 30 + lNameLen + lExtraLen;
    if (lMethod === 0) {
      writeFileSync(outPath, buf.subarray(dataStart, dataStart + lCSize));
    } else if (lMethod === 8) {
      const compressed = buf.subarray(dataStart, dataStart + lCSize);
      const decompressed = inflateRawSync(compressed);
      writeFileSync(outPath, decompressed);
    }
  }
}
var LEGACY_JVM_ARGS = [
  "--add-opens",
  "java.base/java.lang=ALL-UNNAMED",
  "--add-opens",
  "java.base/java.lang.reflect=ALL-UNNAMED",
  "--add-opens",
  "java.base/java.util.jar=ALL-UNNAMED",
  "--add-opens",
  "java.base/java.util.zip=ALL-UNNAMED",
  "--add-opens",
  "java.base/jdk.internal.loader=ALL-UNNAMED",
  "--add-opens",
  "java.base/java.io=ALL-UNNAMED",
  "--add-opens",
  "java.base/sun.nio.ch=ALL-UNNAMED"
];
function inferJavaFromVersion(vj) {
  const id = (vj.inheritsFrom ?? vj.id ?? "").replace(/-/g, ".");
  if (/^26\./.test(id)) return 25;
  const m = id.match(/1\.(\d+)/);
  if (!m) return GAME.javaVersionFallback;
  const minor = parseInt(m[1]);
  if (minor >= 20) return 21;
  if (minor >= 17) return 17;
  return 8;
}
function findExactJava(targetVersion) {
  const home = jdkHome(targetVersion);
  if (home) {
    const exe = isWindows() ? join2(home, "bin", "java.exe") : join2(home, "bin", "java");
    if (existsSync2(exe)) return exe;
  }
  const all = detectJavas();
  const match = all.find((j) => j.version === targetVersion);
  if (match) {
    const exe = isWindows() ? join2(match.path, "bin", "java.exe") : join2(match.path, "bin", "java");
    if (existsSync2(exe)) return exe;
  }
  return null;
}
async function ensureJavaForLaunch(config, vj, data, onProgress) {
  if (config.javaPath && existsSync2(config.javaPath)) return config.javaPath;
  const vd = data ?? loadVersionsData();
  let versionInfo = getVersionById(vd, config.versionId);
  if (!versionInfo) {
    const mcVer = vj.inheritsFrom ?? vj.id ?? config.versionId;
    versionInfo = getVersionById(vd, mcVer);
  }
  const targetJava = versionInfo?.java ?? inferJavaFromVersion(vj);
  const cached = installedJavaHome(targetJava);
  if (cached) {
    return isWindows() ? join2(cached, "bin", "java.exe") : join2(cached, "bin", "java");
  }
  const exact = findExactJava(targetJava);
  if (exact) return exact;
  const home = await ensureJavaInstalled(targetJava, onProgress);
  return isWindows() ? join2(home, "bin", "java.exe") : join2(home, "bin", "java");
}
function buildLaunchCommand(config, vj, data) {
  const vd = data ?? loadVersionsData();
  if (config.agentJar) {
    if (config.modJar) throw new Error("Choose a single MCP backend for this launch.");
    if (!existsSync2(config.agentJar)) throw new Error("Minecraft MCP agent JAR not found.");
    if ((vj.inheritsFrom ?? vj.id) !== "26.1.2") throw new Error("The startup agent targets Minecraft 26.1.2.");
  }
  const mcDir2 = config.mcDir ?? join2(crossHomedir(), ".minecraft");
  ensureOptionsTxt(mcDir2);
  if (config.modJar && existsSync2(config.modJar)) {
    deployModToModsDir(mcDir2, config.modJar);
  }
  let versionInfo = getVersionById(vd, config.versionId);
  if (!versionInfo) {
    const mcVer = vj.inheritsFrom ?? vj.id ?? config.versionId;
    versionInfo = getVersionById(vd, mcVer);
  }
  const targetJavaVersion = versionInfo?.java ?? inferJavaFromVersion(vj);
  const java = config.javaPath || findJavaForVersion(targetJavaVersion);
  const classpathPaths = resolveClasspath(vj.libraries);
  const inheritsFrom = vj.inheritsFrom ?? versionInfo?.mc_version ?? config.versionId;
  const bootstrapLayout = (vj.libraries ?? []).some(
    (l) => typeof l.name === "string" && l.name.startsWith("cpw.mods:bootstraplauncher")
  );
  const baseJar = join2(versionsDir(), inheritsFrom, `${inheritsFrom}.jar`);
  if (existsSync2(baseJar) && !bootstrapLayout) classpathPaths.push(baseJar);
  const versionJar = join2(versionsDir(), config.versionId, `${config.versionId}.jar`);
  if (existsSync2(versionJar) && versionJar !== baseJar) classpathPaths.push(versionJar);
  const needsSortFix = needsLegacySortFix(config.versionId, targetJavaVersion);
  let sortFixApplied = false;
  if (needsSortFix) {
    const sortFixJar = join2(launcherDir(), "legacyfix", "sortfix-tweaker.jar");
    if (existsSync2(sortFixJar)) {
      classpathPaths.unshift(sortFixJar);
      sortFixApplied = true;
    }
  }
  const sep = classpathSeparator2();
  const classpath = classpathPaths.join(sep);
  const { jvmArgs, gameArgs } = collectAllArgs(vj);
  const ndir = nativesDir(config.versionId);
  extractNatives(vj.libraries, ndir);
  const aDir = assetsDir();
  const assetsIndex = vj.assets ?? inheritsFrom;
  const libDir = librariesDir();
  const allArgs = [];
  if (config.maxMemoryMb) allArgs.push(`-Xmx${config.maxMemoryMb}m`);
  if (config.minMemoryMb) allArgs.push(`-Xms${config.minMemoryMb}m`);
  if (existsSync2(ndir)) {
    allArgs.push(`-Djava.library.path=${ndir}`);
  }
  if (config.mcpPort) {
    allArgs.push(`-Dmcp.port=${config.mcpPort}`);
  }
  allArgs.push("-Dmcp.mod.version=" + LAUNCHER.version);
  allArgs.push(`-Dmcp.mod.loader=${config.loader ?? "forge"}`);
  if (targetJavaVersion >= 9) {
    allArgs.push(...LEGACY_JVM_ARGS);
  }
  if (versionInfo && isLegacyForge(config.versionId, versionInfo)) {
    allArgs.push("-Dfml.ignoreInvalidMinecraftCertificates=true");
  }
  if (config.extraJvmArgs) {
    for (const arg of config.extraJvmArgs.split(/\s+/)) {
      if (arg) allArgs.push(arg);
    }
  }
  const hasCpInJvm = jvmArgs.some((a) => a.includes("${classpath}"));
  const resolvedJvm = jvmArgs.map(
    (arg) => arg.replace(/\$\{natives_directory\}/g, ndir).replace(/\$\{launcher_name\}/g, LAUNCHER.name).replace(/\$\{launcher_version\}/g, LAUNCHER.version).replace(/\$\{classpath\}/g, classpath).replace(/\$\{classpath_separator\}/g, sep).replace(/\$\{library_directory\}/g, libDir).replace(/\$\{version_name\}/g, config.versionId).replace(/\$\{game_directory\}/g, mcDir2).replace(/\$\{assets_root\}/g, aDir).replace(/\$\{game_assets\}/g, aDir).replace(/\$\{assets_index_name\}/g, assetsIndex)
  );
  allArgs.push(...resolvedJvm);
  if (!hasCpInJvm && classpath) {
    allArgs.push("-cp", classpath);
  }
  if (config.agentJar) {
    allArgs.push("-Djava.awt.headless=true", "-Dmcp.hidden=true", "-javaagent:" + resolve(config.agentJar));
  }
  allArgs.push(vj.mainClass);
  const playerName = config.playerName ?? PLAYER.defaultName;
  const uuid = config.uuid ?? PLAYER.defaultUuid;
  const accessToken = config.accessToken ?? PLAYER.defaultAccessToken;
  const userType = config.userType ?? PLAYER.defaultUserType;
  const resolvedGame = gameArgs.map(
    (arg) => arg.replace(/\$\{auth_player_name\}/g, playerName).replace(/\$\{version_name\}/g, config.versionId).replace(/\$\{game_directory\}/g, mcDir2).replace(/\$\{assets_root\}/g, aDir).replace(/\$\{game_assets\}/g, aDir).replace(/\$\{assets_index_name\}/g, assetsIndex).replace(/\$\{auth_uuid\}/g, uuid).replace(/\$\{auth_access_token\}/g, accessToken).replace(/\$\{user_type\}/g, userType).replace(/\$\{version_type\}/g, LAUNCHER.versionType).replace(/\$\{natives_directory\}/g, ndir).replace(/\$\{launcher_name\}/g, LAUNCHER.nameGame).replace(/\$\{launcher_version\}/g, LAUNCHER.version).replace(/\$\{classpath\}/g, classpath).replace(/\$\{classpath_separator\}/g, sep).replace(/\$\{library_directory\}/g, libDir).replace(/\$\{resolution_width\}/g, String(config.width ?? GAME.defaultWidth)).replace(/\$\{resolution_height\}/g, String(config.height ?? GAME.defaultHeight)).replace(/\$\{clientid\}/g, "").replace(/\$\{auth_xuid\}/g, "").replace(/\$\{user_properties\}/g, "{}")
  );
  allArgs.push(...resolvedGame);
  if (sortFixApplied) {
    allArgs.push("--tweakClass", "mcp.fix.SortFixTweaker");
  }
  if (config.fullscreen && !config.agentJar) {
    allArgs.push("--fullscreen");
  }
  if (config.extraGameArgs) {
    for (const arg of config.extraGameArgs.split(/\s+/)) {
      if (arg) allArgs.push(arg);
    }
  }
  return { java, args: allArgs, classpath, mainClass: vj.mainClass, javaVersion: targetJavaVersion };
}
var SORT_FIX_PREFIXES = ["1.7.2", "1.7.10", "1.6", "1.5"];
function needsLegacySortFix(versionId, javaVersion) {
  if (javaVersion !== 8) return false;
  return SORT_FIX_PREFIXES.some((p) => versionId.startsWith(p));
}
function isLegacyForge(versionId, info) {
  if (!info.forge) return false;
  const mc = info.mc_version;
  const parts = mc.split(".").map(Number);
  if (parts.length < 2) return false;
  return parts[0] === 1 && parts[1] <= 12;
}

// src/mc/auth.ts
async function startDeviceAuth() {
  const resp = await fetch(AUTH.deviceCodeUrl, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      client_id: AUTH.microsoftClientId,
      scope: AUTH.oauthScope
    })
  });
  if (!resp.ok) {
    const body = await resp.text();
    throw new Error(`Device code request failed (${resp.status}): ${body}`);
  }
  return resp.json();
}
async function pollDeviceAuth(deviceCode) {
  const oauthTokens = await pollForTokens(deviceCode);
  const accessToken = oauthTokens.access_token;
  const refreshToken2 = oauthTokens.refresh_token;
  const expiresIn = oauthTokens.expires_in || AUTH.defaultExpiresIn;
  const expiresAt = nowTimestamp() + expiresIn;
  return authChain(accessToken, refreshToken2, expiresAt);
}
async function refreshToken(refreshToken2) {
  const resp = await fetch(AUTH.tokenUrl, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "refresh_token",
      client_id: AUTH.microsoftClientId,
      refresh_token: refreshToken2,
      scope: AUTH.oauthScope
    })
  });
  if (!resp.ok) {
    const body2 = await resp.text();
    throw new Error(`Token refresh failed (${resp.status}): ${body2}`);
  }
  const body = await resp.json();
  const accessToken = body.access_token;
  const newRefreshToken = body.refresh_token;
  const expiresIn = body.expires_in || AUTH.defaultExpiresIn;
  const expiresAt = nowTimestamp() + expiresIn;
  return authChain(accessToken, newRefreshToken, expiresAt);
}
async function pollForTokens(deviceCode) {
  while (true) {
    const resp = await fetch(AUTH.tokenUrl, {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams({
        grant_type: "urn:ietf:params:oauth:grant-type:device_code",
        client_id: AUTH.microsoftClientId,
        device_code: deviceCode
      })
    });
    const body = await resp.json();
    const error = body.error;
    if (error) {
      switch (error) {
        case "authorization_pending":
          await sleep2(AUTH.pollIntervalMs);
          continue;
        case "slow_down":
          await sleep2(AUTH.slowDownIntervalMs);
          continue;
        case "expired_token":
          throw new Error("Device code expired. Please try again.");
        case "cancelled":
          throw new Error("Authentication was cancelled.");
        default:
          throw new Error(`OAuth error: ${error} - ${body.error_description ?? "Unknown"}`);
      }
    }
    return body;
  }
}
async function authChain(liveAccessToken, refreshToken2, expiresAt) {
  const [uhs, xstsToken] = await xboxAuth(liveAccessToken);
  const mcToken = await minecraftLogin(uhs, xstsToken);
  const [uuid, username] = await minecraftProfile(mcToken);
  return { uuid, username, access_token: mcToken, refresh_token: refreshToken2, expires_at: expiresAt };
}
async function xboxAuth(liveAccessToken) {
  const xblResp = await postJson(AUTH.xblAuthUrl, {
    Properties: {
      AuthMethod: "RPS",
      SiteName: AUTH.xblSiteName,
      RpsTicket: `d=${liveAccessToken}`
    },
    RelyingParty: AUTH.xblRelyingParty,
    TokenType: "JWT"
  });
  const xblToken = xblResp.Token;
  const displayClaims = xblResp.DisplayClaims;
  const uhsValue = displayClaims.xui[0].uhs;
  const xstsResp = await postJson(AUTH.xstsAuthUrl, {
    Properties: { SandboxId: AUTH.xstsSandboxId, UserTokens: [xblToken] },
    RelyingParty: AUTH.xstsRelyingParty,
    TokenType: "JWT"
  });
  const xstsToken = xstsResp.Token;
  return [uhsValue, xstsToken];
}
async function minecraftLogin(uhs, xstsToken) {
  const resp = await postJson(AUTH.mcLoginUrl, {
    identityToken: `XBL3.0 x=${uhs};${xstsToken}`
  });
  return resp.access_token;
}
async function minecraftProfile(mcAccessToken) {
  const resp = await fetch(AUTH.mcProfileUrl, {
    headers: { Authorization: `Bearer ${mcAccessToken}` }
  });
  const body = await resp.json();
  return [body.id, body.name];
}
async function postJson(url, body) {
  const resp = await fetch(url, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body)
  });
  return await resp.json();
}
function nowTimestamp() {
  return Math.floor(Date.now() / 1e3);
}
function sleep2(ms) {
  return new Promise((r) => setTimeout(r, ms));
}
function createOfflineUuid(username) {
  let h = 0;
  for (let i = 0; i < username.length; i++) {
    h = Math.imul(31, h) + username.charCodeAt(i) | 0;
  }
  const hash = h >>> 0;
  const t = Date.now();
  return `${hash.toString(16).padStart(8, "0")}-${(hash >> 16 & 65535).toString(16).padStart(4, "0")}-${(hash & 65535 ^ 16384).toString(16).padStart(4, "0")}-${((t >> 16 ^ 32768) & 65535).toString(16).padStart(4, "0")}-${(hash ^ t >> 32).toString(16).padStart(8, "0")}${(t & 65535).toString(16).padStart(4, "0")}`;
}

// src/mcp/handlers.ts
import { existsSync as existsSync3, mkdirSync as mkdirSync3 } from "fs";
function backgroundAgent(version) {
  if (version !== "26.1.2") throw new Error("Background launches require Minecraft 26.1.2.");
  const bridge = dirname2(process.argv[1]);
  const filename = "minecraft-mcp-0.4.0-agent.jar";
  const candidates = process.env.MC_MCP_AGENT_JAR ? [resolve2(process.env.MC_MCP_AGENT_JAR)] : [
    resolve2(bridge, filename),
    resolve2(bridge, "..", filename),
    resolve2(bridge, "../../libs", filename),
    resolve2(bridge, "../../../build/libs", filename)
  ];
  const agent = candidates.find((file) => existsSync3(file));
  if (!agent) throw new Error("Set MC_MCP_AGENT_JAR to the built startup agent. No client was launched.");
  return agent;
}
function registerHandlers(server, mod) {
  for (const tool of TOOLS) {
    server.registerTool(tool.name, {
      description: tool.description,
      inputSchema: tool.inputSchema
    }, async (params) => {
      try {
        const result = await handleTool(tool.name, params, mod);
        return { content: [{ type: "text", text: formatResult(result) }] };
      } catch (err) {
        return {
          content: [{ type: "text", text: `Error: ${err.message}` }],
          isError: true
        };
      }
    });
  }
}
async function handleTool(name, params, mod) {
  switch (name) {
    case "ping":
      return mod.sendCommand("ping");
    case "screenshot":
      return mod.screenshot(params);
    case "screenshot_to_file":
      return mod.screenshotToFile(params);
    case "get_player_info":
      return mod.sendCommand("get_player_info");
    case "get_world_info":
      return mod.sendCommand("get_world_info");
    case "debug_fields":
      return mod.sendCommand("debug_fields");
    case "get_screen_buttons":
      return mod.sendCommand("get_screen_buttons");
    case "enumerate_widgets":
      return mod.sendCommand("enumerate_widgets");
    case "enter_control_mode":
      return mod.sendCommand("enter_control_mode");
    case "exit_control_mode":
      return mod.sendCommand("exit_control_mode");
    case "release_mouse":
      return mod.sendCommand("release_mouse");
    case "pause_game":
      return mod.sendCommand("pause_game");
    case "close_screen":
      return mod.sendCommand("close_screen");
    case "open_chat":
      return mod.sendCommand("open_chat");
    case "set_gamemode":
      return mod.sendCommand("set_gamemode", params);
    case "click":
      return mod.sendCommand("click", params);
    case "right_click":
      return mod.sendCommand("right_click");
    case "mouse_drag":
      return mod.sendCommand("mouse_drag", mapDragParams(params));
    case "scroll":
      return mod.sendCommand("scroll", params);
    case "scroll_at":
      return mod.sendCommand("scroll_at", params);
    case "press_key":
      return mod.sendCommand("press_key", params);
    case "type_text":
      return mod.sendCommand("type_text", params);
    case "paste_text":
      return mod.sendCommand("paste_text", params);
    case "hotkey":
      return mod.sendCommand("hotkey", params);
    case "click_button_id":
      return mod.sendCommand("click_button_id", params);
    case "click_button_index":
      return mod.sendCommand("click_button_index", params);
    case "switch_tab":
      return mod.sendCommand("switch_tab", params);
    case "execute_command":
      return mod.sendCommand("execute_command", params);
    case "set_view_angle":
      return mod.sendCommand("set_view_angle", params);
    case "look_delta":
      return mod.sendCommand("look_delta", params);
    case "use_item":
      return mod.sendCommand("use_item");
    case "place_block":
      return mod.sendCommand("place_block");
    case "overlay_click":
      return mod.sendCommand("overlay_click", params);
    case "wait": {
      const seconds = Number(params.seconds) || 1;
      await new Promise((r) => setTimeout(r, seconds * 1e3));
      return { waited: seconds };
    }
    case "launch_minecraft": {
      return await launchMinecraft(params, mod);
    }
    case "kill_minecraft": {
      mod.killMc();
      return { killed: true };
    }
    case "get_minecraft_status": {
      if (params.selectInstanceId !== void 0) {
        if (typeof params.selectInstanceId !== "string" || !params.selectInstanceId) {
          throw new Error("selectInstanceId must be a non-empty string.");
        }
        await mod.selectInstance(params.selectInstanceId);
      } else {
        await mod.checkAlive();
      }
      return mod.getStatus();
    }
    case "install_version": {
      return await installVersion(params);
    }
    case "list_supported_versions": {
      return listSupportedVersions();
    }
    case "list_installed_versions": {
      const installed = listInstalledVersions();
      return { versions: installed, count: installed.length };
    }
    case "detect_java": {
      const javas = detectJavas();
      return javas.map((j) => ({
        version: j.version,
        vendor: j.vendor,
        isJdk: j.isJdk,
        path: j.path
      }));
    }
    case "create_offline_account": {
      const username = String(params.username || "");
      if (!username) throw new Error("Parameter 'username' is required.");
      const uuid = createOfflineUuid(username);
      const account = { type: "offline", uuid, username };
      const config = loadConfig();
      addAccount(config, account);
      if (!config.selected_account) config.selected_account = uuid;
      saveConfig(config);
      return { created: true, username, uuid };
    }
    case "list_accounts": {
      const config = loadConfig();
      return config.accounts.map((a) => ({
        username: accountUsername(a),
        uuid: accountUuid(a),
        type: a.type,
        selected: accountUuid(a) === config.selected_account
      }));
    }
    case "install_server": {
      return await installServerTool(params);
    }
    case "launch_server": {
      return await launchServerTool(params, mod);
    }
    case "serve": {
      return await serveTool(params, mod);
    }
    default:
      throw new Error(`Unknown tool: ${name}`);
  }
}
async function launchMinecraft(params, mod) {
  mod.assertLaunchAvailable();
  const version = String(params.version ?? "26.1.2");
  const agentJar = backgroundAgent(version);
  const loader = params.loader === void 0 ? "vanilla" : String(params.loader);
  if (loader !== "vanilla" && loader !== "neoforge" && loader !== "forge" && loader !== "fabric") {
    throw new Error("Unsupported Minecraft loader.");
  }
  if (params.fullscreen) throw new Error("A background client cannot request fullscreen.");
  const logs = [];
  const versionId = await ensureVersionInstalled(version, loader, (msg) => logs.push(msg));
  const vj = loadVersionMerged(versionId);
  const config = loadConfig();
  const account = selectedAccount(config);
  const mcpPort = process.env.MC_MCP_PORT ? Number(process.env.MC_MCP_PORT) : config.mcp_port ?? await findFreePort();
  const directory = gameDirPath(config);
  const extraJvmParts = [];
  if (config.java_args) extraJvmParts.push(config.java_args);
  if (params.jvm_args) extraJvmParts.push(String(params.jvm_args));
  const extraGameParts = [];
  if (config.game_args) extraGameParts.push(config.game_args);
  if (params.game_args) extraGameParts.push(String(params.game_args));
  if (params.server) {
    extraGameParts.push("--quickPlayMultiplayer", String(params.server) + ":" + String(params.server_port ?? GAME.defaultServerPort));
  }
  const launch = {
    versionId,
    loader,
    mcpPort,
    mcDir: directory,
    agentJar,
    maxMemoryMb: Number(params.memory) || config.max_memory_mb,
    minMemoryMb: Number(params.min_memory) || config.min_memory_mb,
    extraJvmArgs: extraJvmParts.length > 0 ? extraJvmParts.join(" ") : void 0,
    extraGameArgs: extraGameParts.length > 0 ? extraGameParts.join(" ") : void 0,
    javaPath: javaExecPath(config) ?? void 0,
    playerName: account ? accountUsername(account) : PLAYER.defaultName,
    uuid: account ? accountUuid(account) : PLAYER.defaultUuid,
    accessToken: account ? accountAccessToken(account) : PLAYER.defaultAccessToken,
    userType: account ? accountUserType(account) : PLAYER.defaultUserType,
    width: Number(params.width) || config.width,
    height: Number(params.height) || config.height,
    fullscreen: false
  };
  const versions = loadVersionsData();
  launch.javaPath = await ensureJavaForLaunch(launch, vj, versions);
  mkdirSync3(directory, { recursive: true });
  const cmd = buildLaunchCommand(launch, vj, versions);
  mod.assertLaunchAvailable();
  const child = spawn(cmd.java, cmd.args, {
    cwd: directory,
    stdio: "ignore",
    windowsHide: true,
    env: { ...process.env, ALSOFT_DRIVERS: "null" },
    detached: true
  });
  child.unref();
  mod.setMcProcess(child, mcpPort);
  await new Promise((resolve3, reject) => {
    child.once("spawn", resolve3);
    child.once("error", reject);
  });
  return { launched: true, version: versionId, backend: "agent", loader, pid: child.pid, mcpPort, javaVersion: cmd.javaVersion, logs };
}
async function installVersion(params) {
  const version = String(params.version || "");
  const loader = String(params.loader || "forge");
  if (!version) throw new Error("Parameter 'version' is required. Use list_supported_versions to see available versions.");
  const data = loadVersionsData();
  const vi = getVersion(data, version);
  if (!vi) {
    const available = getVersions(data).map((v) => v.mc_version).join(", ");
    throw new Error(`Unknown version: "${version}". Available: ${available}`);
  }
  const mcVersion = vi.mc_version;
  const baseVersionDir = join3(versionsDir(), mcVersion);
  const baseJsonPath = join3(baseVersionDir, `${mcVersion}.json`);
  const logs = [];
  if (!existsSync3(baseJsonPath)) {
    logs.push(`Downloading base MC ${mcVersion}...`);
    const manifest = await fetchVersionManifest();
    const mv = manifest.versions.find((v) => v.id === mcVersion);
    if (!mv) throw new Error(`Base MC version ${mcVersion} not found in manifest.`);
    const baseVj = await fetchVersionJson(mv.url);
    await downloadVersion(baseVj, (msg) => logs.push(msg));
  } else {
    logs.push(`Base MC ${mcVersion} already installed.`);
  }
  let loaderVersion;
  if (loader === "forge" && vi.forge) loaderVersion = vi.forge;
  else if (loader === "neoforge" && vi.neoforge) loaderVersion = vi.neoforge;
  else if (loader === "fabric") loaderVersion = DEFAULT_FABRIC_LOADER_VERSION;
  if (loaderVersion) {
    logs.push(`Installing ${loader} ${loaderVersion}...`);
    await downloadLoaderVersion(mcVersion, loader, loaderVersion, (msg) => logs.push(msg));
  }
  const versionId = getVersionForLoader(data, version, loader) ?? vi.version_id;
  return { installed: true, versionId, loader, loaderVersion, logs };
}
function listSupportedVersions() {
  const data = loadVersionsData();
  const versions = getVersions(data);
  return versions.map((v) => ({
    mc_version: v.mc_version,
    java: v.java,
    loaders: loaders(v),
    version_id: v.version_id
  }));
}
function mapDragParams(params) {
  return {
    x1: params.x_start,
    y1: params.y_start,
    x2: params.x_end,
    y2: params.y_end,
    button: params.button
  };
}
function formatResult(result) {
  if (result === null || result === void 0) return "null";
  if (typeof result === "string") return result;
  return JSON.stringify(result, null, 2);
}
async function installServerTool(params) {
  const { installServer } = await import("./server-VOIOF54D.js");
  const version = String(params.version || "");
  const loader = String(params.loader || "forge");
  const serverType = params.server_type || "vanilla";
  if (!version) throw new Error("Parameter 'version' is required.");
  const serverProps = {};
  if (params.port) serverProps.serverPort = Number(params.port);
  if (params.motd) serverProps.motd = String(params.motd);
  if (params.max_players) serverProps.maxPlayers = Number(params.max_players);
  if (params.gamemode) serverProps.gamemode = String(params.gamemode);
  if (params.difficulty) serverProps.difficulty = String(params.difficulty);
  if (params.online_mode != null) serverProps.onlineMode = params.online_mode === true;
  if (params.level_seed) serverProps.levelSeed = String(params.level_seed);
  if (params.level_name) serverProps.levelName = String(params.level_name);
  if (params.level_type) serverProps.levelType = String(params.level_type);
  if (params.white_list != null) serverProps.whiteList = params.white_list === true;
  const logs = [];
  const setup = await installServer(version, loader, (msg) => logs.push(msg), serverType, serverProps);
  return { installed: true, serverDir: setup.serverDir, jarPath: setup.jarPath, versionId: setup.versionId, serverType: setup.serverType, logs };
}
async function launchServerTool(params, _mod) {
  const { installServer, launchServer } = await import("./server-VOIOF54D.js");
  const version = String(params.version || "");
  const loader = String(params.loader || "forge");
  const serverType = params.server_type || "vanilla";
  const memory = Number(params.memory) || GAME.defaultServerMemoryMb;
  if (!version) throw new Error("Parameter 'version' is required.");
  const serverProps = {};
  if (params.port) serverProps.serverPort = Number(params.port);
  if (params.motd) serverProps.motd = String(params.motd);
  if (params.max_players) serverProps.maxPlayers = Number(params.max_players);
  if (params.gamemode) serverProps.gamemode = String(params.gamemode);
  if (params.difficulty) serverProps.difficulty = String(params.difficulty);
  const setup = await installServer(version, loader, void 0, serverType, serverProps);
  const srv = launchServer(setup, {
    maxMemoryMb: memory,
    minMemoryMb: params.min_memory ? Number(params.min_memory) : void 0,
    extraJvmArgs: params.jvm_args ? String(params.jvm_args) : void 0,
    extraGameArgs: params.game_args ? String(params.game_args) : void 0,
    port: params.port ? Number(params.port) : void 0,
    javaVersion: setup.javaVersion
  });
  return { launched: true, pid: srv.process.pid, port: srv.port, dir: srv.dir, serverType: setup.serverType };
}
async function serveTool(params, mod) {
  const { installServer, launchServer } = await import("./server-VOIOF54D.js");
  const version = String(params.version || "");
  const loader = String(params.loader || "forge");
  const serverType = params.server_type || "vanilla";
  backgroundAgent(version);
  mod.assertLaunchAvailable();
  const serverMem = Number(params.server_memory) || GAME.defaultServerMemoryMb;
  if (!version) throw new Error("Parameter 'version' is required.");
  const serverProps = {};
  if (params.port) serverProps.serverPort = Number(params.port);
  if (params.motd) serverProps.motd = String(params.motd);
  if (params.max_players) serverProps.maxPlayers = Number(params.max_players);
  if (params.gamemode) serverProps.gamemode = String(params.gamemode);
  if (params.difficulty) serverProps.difficulty = String(params.difficulty);
  const setup = await installServer(version, loader, void 0, serverType, serverProps);
  const serverPort = Number(params.port) || GAME.defaultServerPort;
  const srv = launchServer(setup, { maxMemoryMb: serverMem, port: serverPort, javaVersion: setup.javaVersion });
  const { waitForServer } = await import("./server-VOIOF54D.js");
  await waitForServer(setup.serverDir);
  const client = await launchMinecraft({ ...params, loader: "vanilla", server: SERVER.connectHost, server_port: srv.port }, mod);
  return {
    server: { pid: srv.process.pid, port: srv.port, dir: setup.serverDir, serverType: setup.serverType },
    client: { ...client, connectingTo: SERVER.connectHost + ":" + srv.port }
  };
}

// src/mcp/controlHandlers.ts
import { z as z3 } from "zod";

// src/mcp/controlTools.ts
import { z as z2 } from "zod";
var mode = z2.enum(["direct", "simulate"]).default("simulate");
var position = z2.object({ x: z2.number().finite(), y: z2.number().finite(), z: z2.number().finite() });
var blockPosition = z2.object({ x: z2.number().int(), y: z2.number().int(), z: z2.number().int() });
var hand = z2.enum(["main", "off"]).default("main");
var inputKeys = z2.object({
  forward: z2.boolean().optional(),
  backward: z2.boolean().optional(),
  left: z2.boolean().optional(),
  right: z2.boolean().optional(),
  jump: z2.boolean().optional(),
  sneak: z2.boolean().optional(),
  sprint: z2.boolean().optional(),
  attack: z2.boolean().optional(),
  use: z2.boolean().optional()
});
var controls = [
  {
    name: "gui_control",
    description: "Inspect GUI widgets with screenId/widgetId. Direct mode invokes visible enabled buttons, focuses widgets or sets EditBox text. Simulate mode sends click/drag/scroll/type/key/close through the current screen. Mutations require the latest screenId and MCP control mode. Coordinates explicitly use GUI units or framebuffer pixels; no OS input is used. accepted means the GUI handled the event, not that a workflow completed.",
    inputSchema: {
      action: z2.enum(["list", "move", "click", "drag", "scroll", "type", "key", "close", "set_text", "focus"]),
      mode,
      screenId: z2.string().min(1).optional(),
      widgetId: z2.string().min(1).optional(),
      coordinateSpace: z2.enum(["gui", "framebuffer"]).default("gui"),
      x: z2.number().finite().nonnegative().optional(),
      y: z2.number().finite().nonnegative().optional(),
      endX: z2.number().finite().nonnegative().optional(),
      endY: z2.number().finite().nonnegative().optional(),
      button: z2.number().int().min(0).max(2).default(0),
      scrollX: z2.number().finite().min(-100).max(100).default(0),
      scrollY: z2.number().finite().min(-100).max(100).optional(),
      text: z2.string().max(4096).optional(),
      key: z2.number().int().min(0).max(348).optional(),
      modifiers: z2.number().int().min(0).max(15).default(0)
    }
  },
  {
    name: "player_control",
    description: "Read local player/inventory. Direct integrated-server actions: teleport, set_state(health/food/saturation), gamemode, set_slot(item/count), select_slot. Simulate actions: input(keys held for 1..200 client ticks), release, look(yaw/pitch), select_slot, attack current aimed entity, use held item. Input is released on expiry, GUI opening, player change or control exit. Multiplayer simulation uses normal game networking; direct mutations require the integrated server. Mutations require MCP control mode.",
    inputSchema: {
      action: z2.enum(["get", "inventory", "teleport", "set_state", "gamemode", "set_slot", "select_slot", "input", "release", "look", "attack", "use"]),
      mode,
      position: position.optional(),
      state: z2.object({
        health: z2.number().finite().nonnegative().optional(),
        food: z2.number().int().min(0).max(20).optional(),
        saturation: z2.number().finite().min(0).max(20).optional()
      }).optional(),
      gamemode: z2.enum(["survival", "creative", "adventure", "spectator"]).optional(),
      slot: z2.number().int().nonnegative().optional(),
      item: z2.string().min(1).optional(),
      count: z2.number().int().nonnegative().optional(),
      keys: inputKeys.optional(),
      ticks: z2.number().int().min(1).max(200).optional(),
      yaw: z2.number().finite().min(-180).max(180).optional(),
      pitch: z2.number().finite().min(-90).max(90).optional(),
      hand
    }
  },
  {
    name: "entity_control",
    description: "List/get client-loaded entities by UUID, radius<=128 and optional type; list is capped at 256. Direct integrated-server actions: spawn, teleport, set_state(name/health/noAi/invulnerable/glowing), navigate(position/speed), stop navigation, remove. Direct mutation of players is rejected. Simulate attack/interact requires the named UUID to be the current crosshair target, in reach and visible; normal server rules apply. Mutations require MCP control mode.",
    inputSchema: {
      action: z2.enum(["list", "get", "spawn", "teleport", "set_state", "navigate", "stop", "remove", "attack", "interact"]),
      mode,
      uuid: z2.string().uuid().optional(),
      center: position.optional(),
      radius: z2.number().finite().min(0).max(128).default(32),
      limit: z2.number().int().min(1).max(256).default(64),
      type: z2.string().min(1).optional(),
      position: position.optional(),
      speed: z2.number().finite().min(0.01).max(4).optional(),
      state: z2.object({
        name: z2.string().max(256).optional(),
        health: z2.number().finite().nonnegative().optional(),
        noAi: z2.boolean().optional(),
        invulnerable: z2.boolean().optional(),
        glowing: z2.boolean().optional()
      }).optional(),
      hand
    }
  },
  {
    name: "block_control",
    description: "Read a loaded client block and state properties. Direct integrated-server set/fill/break uses normal world updates; fill is inclusive and capped at 4096 loaded blocks with full bounds preflight. Supply registry block ID and optional string properties; block-entity NBT is not modified. Simulate start_break/continue_break/stop_break/use/place uses the held item and current crosshair BlockHitResult within player reach. accepted is not proof of a completed break or placement. Mutations require MCP control mode.",
    inputSchema: {
      action: z2.enum(["get", "set", "fill", "break", "start_break", "continue_break", "stop_break", "use", "place"]),
      mode,
      position: blockPosition.optional(),
      to: blockPosition.optional(),
      block: z2.string().min(1).optional(),
      properties: z2.record(z2.string()).optional(),
      drops: z2.boolean().default(false),
      hand
    }
  }
];
var delay = z2.number().int().min(0).max(200).optional().describe("Client ticks after the previous step.");
var guiStep = z2.object({
  ...controls[0].inputSchema,
  action: z2.enum(["move", "click", "drag", "scroll", "type", "key", "close", "set_text", "focus"]),
  screenId: z2.string().min(1),
  delay
});
var playerStep = z2.object({
  action: z2.enum(["input", "release", "look", "select_slot", "attack", "use"]),
  keys: inputKeys.optional(),
  ticks: z2.number().int().min(1).max(200).optional(),
  slot: z2.number().int().min(0).max(8).optional(),
  yaw: z2.number().min(-180).max(180).optional(),
  pitch: z2.number().min(-90).max(90).optional(),
  hand,
  delay
});
var CONTROL_TOOLS = [
  ...controls,
  {
    name: "live_control",
    description: "Observe the current GUI, widgets, player, target and tick. Set image=true for a fresh game-only frame. Observe with afterTick to wait up to 2s for a newer tick. Queue 1\u201364 ordered GUI/player steps starting on the next client tick with at most 200 total delay ticks. GUI steps require the observed screenId. Read run.status and each result (accepted indicates game handling). Cancel with runId to stop pending steps and release simulated keys.",
    inputSchema: {
      action: z2.enum(["observe", "run", "cancel"]).default("observe"),
      afterTick: z2.number().int().nonnegative().max(2147483647).optional(),
      steps: z2.array(z2.union([guiStep, playerStep])).min(1).max(64).optional(),
      runId: z2.string().uuid().optional(),
      image: z2.boolean().default(false),
      maxSize: z2.number().int().min(64).max(2048).default(960)
    }
  }
];

// src/mcp/controlHandlers.ts
var CONTROL_RESPONSE_SCHEMA = z3.object({
  ok: z3.boolean(),
  data: z3.record(z3.unknown()).nullable(),
  error: z3.object({ code: z3.string(), message: z3.string() }).nullable()
});
function registerControlHandlers(server, mod) {
  for (const tool of CONTROL_TOOLS) {
    server.registerTool(tool.name, {
      description: tool.description,
      inputSchema: tool.inputSchema,
      outputSchema: CONTROL_RESPONSE_SCHEMA.shape,
      annotations: {
        readOnlyHint: false,
        destructiveHint: true,
        idempotentHint: false,
        openWorldHint: false
      }
    }, async (params) => {
      try {
        const target = await mod.captureTarget();
        const raw = await mod.sendCommand(tool.name, params, target);
        const parsed = CONTROL_RESPONSE_SCHEMA.safeParse(
          typeof raw === "object" && raw !== null && !Array.isArray(raw) ? {
            ok: raw.ok,
            data: raw.data ?? null,
            error: raw.error ?? null
          } : null
        );
        if (!parsed.success || parsed.data.ok === (parsed.data.error !== null)) {
          return failure("INVALID_RESPONSE", "Game control returned an invalid structured response.");
        }
        const result = parsed.data;
        const content = [];
        if (tool.name === "live_control" && result.ok && params.image === true) {
          try {
            const capture = await mod.screenshot({ maxSize: params.maxSize }, target);
            const prefix = "data:image/png;base64,";
            if (!capture.original?.startsWith(prefix)) throw new Error("Expected a game PNG.");
            content.push({ type: "image", mimeType: "image/png", data: capture.original.slice(prefix.length) });
          } catch (error) {
            if (result.data) result.data.imageError = error instanceof Error ? error.message : "Capture failed.";
          }
        }
        content.unshift({ type: "text", text: JSON.stringify(result) });
        return {
          content,
          structuredContent: result,
          isError: !result.ok
        };
      } catch (error) {
        return failure("TRANSPORT_ERROR", error instanceof Error ? error.message : "Game control request failed.");
      }
    });
  }
}
function failure(code, message) {
  const result = { ok: false, data: null, error: { code, message } };
  return {
    content: [{ type: "text", text: JSON.stringify(result) }],
    structuredContent: result,
    isError: true
  };
}

// src/mcp/transport.ts
function createMcpServer(mod) {
  const mcpServer = new McpServer({
    name: LAUNCHER.mcpServerName,
    version: LAUNCHER.version
  });
  registerHandlers(mcpServer, mod);
  registerControlHandlers(mcpServer, mod);
  return mcpServer;
}
async function connectStdio(mcpServer) {
  const transport = new StdioServerTransport();
  await mcpServer.connect(transport);
}

// src/server.ts
async function startServer(opts = {}) {
  const mod = new ModClient();
  const mcpServer = createMcpServer(mod);
  await connectStdio(mcpServer);
  if (opts.autoDiscover !== false) {
    discoverInBackground(mod, opts.discoverTimeout);
  }
}
function discoverInBackground(mod, timeout) {
  (async () => {
    log(`Scanning for Minecraft mod (${PORT_START}-${PORT_END})...`);
    const status = await mod.discover();
    if (status) {
      log(`Found mod: ${status.version}-${status.loader} (pid ${status.pid}) on port ${status.port}`);
    } else {
      log("No mod found. Background scanning every 5s...");
      const t = timeout || MCP.discoverTimeoutMs;
      const result = await mod.waitForConnection(t);
      if (result) {
        log(`Mod connected: ${result.version}-${result.loader} on port ${result.port}`);
      } else {
        log("Discover timeout. Will keep retrying on tool calls.");
      }
    }
  })().catch((err) => {
    log(`Discovery error: ${err.message}`);
  });
}
function log(msg) {
  console.error(`[${SERVER.userAgent}] ${msg}`);
}
export {
  defaults_exports as DEFAULTS,
  ModClient,
  PORT_END,
  PORT_START,
  TOOLS,
  accountAccessToken,
  accountUserType,
  accountUsername,
  accountUuid,
  addAccount,
  assetsDir,
  buildLaunchCommand,
  classpathSeparator2 as classpathSeparator,
  collectAllArgs,
  createOfflineUuid,
  crossHomedir,
  detectJavas,
  detectRuntime,
  downloadFile,
  downloadVersion,
  ensureJavaForLaunch,
  ensureJavaInstalled,
  ensureVersionInstalled,
  fetchVersionJson,
  fetchVersionManifest,
  findFreePort,
  findMod,
  gameDirPath,
  getNativeClassifier,
  getVersion,
  getVersionById,
  getVersionForLoader,
  getVersions,
  installedJavaHome,
  isMacos,
  isWindows,
  javaExec,
  javaExecPath,
  librariesDir,
  libraryMavenPath,
  listInstalledVersions,
  loadConfig,
  loadVersion,
  loadVersionJson,
  loadVersionMerged,
  loadVersionsData,
  loaders,
  mcDir,
  pollDeviceAuth,
  refreshToken,
  removeAccount,
  resolveClasspath,
  classpathSeparator as runtimeCpSep,
  saveConfig,
  selectedAccount,
  shouldApply,
  startDeviceAuth,
  startServer,
  versionsDir,
  waitForMod
};

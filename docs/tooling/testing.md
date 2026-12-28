# 测试、Bench与验证入口

维护：2026-12-28；Java 25、Minecraft 26.1.2、NeoForge 26.1.2.130。实际版本以[版本目录](../../gradle/libs.versions.toml)为准。

| 类型 | 位置 | 本轮盘点与职责 |
|---|---|---|
| JVM 测试源码 | src/test/java | 包含纯代码、外部运行环境及无头游戏夹具；文件数不是用例数 |
| 游戏基准夹具 | src/bench/java | 独立 source set 与显式运行任务，不自动进入生产 main |
| 功能内诊断入口 | src/main/java下debug、photon/performance、photon/acceptance等 | 按命令/开关与功能契约保留；包名不意味着可随意迁移删除或启动即执行 |
| 工具回归与分析 | tools | 分类见[工具索引](../../tools/README.md)，test_*.py等为真实源码 |
| 结果与过程 | build/modBench、.agent、.local | 来源/日期/未验证分别记录；历史报告不是当前验收，不批改生成输出 |

## 不启动游戏的代码回归

使用 JDK 25 运行 `./gradlew test`，按类筛选可用 `./gradlew test --tests '*.FacilityResearchTest'`。Windows 入口为 `./gradlew.bat`，缓存完整时可追加 `--offline`。默认排除临时服用例 `headless-game` 和驱动、外部进程或真实连接用例 `external-runtime`。`-PcodeTestsOnly=true` 仍可显式指定纯代码模式。混合测试类按方法标记，漏标时 `HeadlessTestServer.start` 会在创建世界前拒绝启动。其他外部调用仍须主动加标签。

`./gradlew localCheck` 合并 `test`、`verifyGeneratedResources` 和 `verifyBenchSelectionContracts`，适用于已有 Data 输出的工作树。默认不运行 Data 或游戏，不组装 Lobecorp 发行 JAR，也不读取或递增发行编号。[同级工程](../architecture/independent-mods.md)仍会按测试类路径需要生成依赖 JAR。只需编译基准时用 `compileBenchJava` 或 IDEA 的 `BenchMod Compile`。

## 完整验收

获准运行游戏后，`./gradlew runtimeTest` 可单独执行默认排除的两类测试。直接运行 `./gradlew test -PcodeTestsOnly=false` 会在同一任务中选择全部测试。默认的 `check` 和 `build` 同时执行 `test` 和 `runtimeTest`，并保留 Bench 登记、生产包隔离和发行资源校验，会打包并预留编号。显式设置 `codeTestsOnly` 时两者沿用指定的 `test` 选择，设为 `true` 会省略运行环境测试，不能作为完整验收。

## 编译与运行分开

### 干净检出与发行资源

[CI 工作流](../../.github/workflows/build.yml)在 `push` 和 `pull_request` 时保留 `Build / build` 检查。推送比较上一次提交与当前检出，PR 比较目标分支基线与合并结果。只有非空差异全部属于根目录 `README.md`、`AGENTS.md` 或 `docs/` 下的 Markdown 时才省略构建。重命名同时检查新旧路径。[Photon 基线](../systems/photon-resource-baseline-20261019.json)是测试输入，仍走完整构建。标签、首次推送、缺少基线或空差异也走完整构建。

[Photon 资源清单测试](../../src/test/java/org/unitego/lobecorp/util/photon/compat/PhotonResourceBaselineTest.java)要求源码资源和测试用 FXPack 目录存在、非空且扫描成功。`run/client` 下的开发资源、开发包、包缓存与编辑器布局由客户端生成。只有确认某个目录不存在时才记录 `R0_ROOT_ABSENT`，不创建目录。已有目录逐项扫描，路径类型错误或资源损坏仍会导致测试失败。历史基线的归档哈希与往返校验由 `PhotonResourceAcceptanceInputsTest` 负责。

完整 CI 按工作流中 `Checkout required module revisions` 固定的提交，将 SeedOfLight、EGO-Abnormalities、EGO-Curios、EGO-Equipment 和 Containment 检出到 Lobecorp 的同级目录，供 [Gradle 组合构建](../../settings.gradle.kts)使用。制品版本相同也可能有 API 差异。更新依赖时核对本地联调所用的完整提交号，先让五仓的对应提交在远端可取，再同步主仓。取不到指定提交或目录与模块标识不符时 CI 直接报错，不回退到分支最新版本。

普通 Java 编译不生成 Data。完整 CI 分两次调用 Gradle，先运行 `runData`，再运行 `build`。Data 启动前会处理已有资源，第二次调用才能把新生成的资源作为输入重新处理。CI 的 Data 步骤在 Linux 虚拟显示环境运行，构建使用 Java 25。

本地只校验发行资源可按以下顺序执行。`verifyReleaseResources` 会取得本次发行 JAR，对照 `src/generated/resources/assets` 和 `data` 的每个文件内容，并检查 JAR 根部没有 `.cache/`。`jar` 先按 [Data Provider](../../src/main/java/org/unitego/lobecorp/generator/ModGenerator.java) 的输出类别核对两种语言、声音、粒子、物品定义与模型、城市世界数据、Curios、伤害类型和标签等。即使某一类文件与对应缓存同时缺失，也会按类别报错。有 Data 缓存时再逐条核对其中的文件路径。`build` 和内部测试包 `internalTestBundle` 都包含 `verifyReleaseResources` 和 `verifyProductionJarHasNoBenchContent`。输入内容是否符合最新源码，以本轮 Data 的结果为准。

```powershell
.\gradlew.bat runData
.\gradlew.bat verifyReleaseResources
```

MCP 开发客户端、Photon MCP 客户端及探针按环境变量、Gradle 属性、工作区配置的顺序读取 `MC_MCP_PORT`。CI 的 Data、编译和发行校验可在没有个人端口配置的检出中执行。Bench 的筛选与归档回放见[场景选择](benchmod.md#选择场景与校验已有报告)。

2026-11-26 按本地 Data 快照核对，12 个 Provider 共登记 796 个生成文件。逐次在内存中移除一个 Provider 的全部输出并忽略缓存，12 种缺失均命中对应类别，其中粒子描述为 13 项。上述检查覆盖发行输入规则，实际 CI 构建结果另计。

### 只编译代码

```powershell
.\gradlew.bat --console=plain compileJava compileBenchJava compileTestJava
```

`compileTestJava` 只编译测试源码，`compileBenchJava` 只编译基准夹具。按影响选择编译任务和无需启动游戏的针对性代码测试。`build`、`check` 或 `verifyBench*` 的依赖任务须先核对。Data、客户端、服务端、无头游戏与运行验收按[项目验证边界](../standards/validation-and-testing.md)执行。

## 窗口与日志

独立字体驱动测试：`./gradlew test --tests '*.GlyphGpuProgramTest' -PoffscreenClientJar=<与当前版本匹配的原版客户端JAR>`。该参数显式开启隐藏 GLFW 上下文，提供原版着色器导入；不能与 `-PcodeTestsOnly=true` 同用。检查世界和 GUI 变体的编译、链接与图集像素，不启动完整游戏客户端，也不测量帧率。

普通Client默认不铺满、不限制最小化。专项策略仅由-Dlobecorp.developmentWindowTestPolicy=true启用；Gradle bench运行显式设置，手写IDE/profile需明确传入。不抢焦点、不控制实体鼠标，不改maxFps/VSync/Options；窗口和后台帧率须独立验收。

默认关闭的类别、Photon诊断与保留失败日志见[调试入口](debugging.md)。功能预热与诊断是不同开关。构建/静态检查不证明游戏画面、帧率、鼠标和窗口行为。

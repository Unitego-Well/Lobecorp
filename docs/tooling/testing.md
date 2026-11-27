# 测试、Bench与验证入口

维护：2026-11-07；当前dev，Java25、Minecraft26.1.2、NeoForge26.1.2.100。维护职责与执行边界；具体矩阵及历史结果仍在所属系统正文，不复制为本轮通过成绩。

| 类型 | 位置 | 本轮盘点与职责 |
|---|---|---|
| 普通JVM测试源码 | src/test/java | 111份Java文件，JUnit平台由build.gradle.kts配置；文件数不是方法数或通过数 |
| 游戏基准夹具 | src/bench/java | 70份Java文件，独立source set与显式运行任务，不自动进入生产main |
| 功能内诊断入口 | src/main/java下debug、photon/performance、photon/acceptance等 | 按命令/开关与功能契约保留；包名不意味着可随意迁移删除或启动即执行 |
| 工具回归与分析 | tools | 分类见[工具索引](../../tools/README.md)，test_*.py等为真实源码 |
| 结果与过程 | build/modBench、.agent、.local | 来源/日期/未验证分别记录；历史报告不是当前验收，不批改生成输出 |

机器扫描覆盖全部跟踪Java；人工深读聚焦窗口、日志门禁、命令与构建，不声称逐测试人工审查或全项目语义验收。没有可无损移除重复测试的证据，保留111份测试与70份Bench源码及名称，不为整齐扩大迁移。

## 编译与运行分开

### 干净检出与发行资源

普通 Java 编译不生成 Data。干净检出的 CI 分两次调用 Gradle，先运行 `runData`，再运行 `build`。Data 启动前会处理已有资源，第二次调用才能把新生成的资源作为输入重新处理。CI 的 Data 步骤在 Linux 虚拟显示环境运行，构建使用 Java 25。[CI 工作流](../../.github/workflows/build.yml)

本地发行可按相同顺序执行以下命令。`verifyReleaseResources` 会取得本次发行 JAR，对照 `src/generated/resources/assets` 和 `data` 的每个文件内容，并检查 JAR 根部没有 `.cache/`。`jar` 先按 [12 个 Data Provider](../../src/main/java/org/unitego/lobecorp/generator/ModGenerator.java) 的输出类别核对两种语言、声音、粒子、物品定义与模型、城市世界数据、Curios、伤害类型和四类标签。即使某一类文件与对应缓存同时缺失，也会按类别报错。有 Data 缓存时再逐条核对其中的文件路径。普通 `build` 和内部测试包都包含发行资源校验。输入内容是否符合最新源码，以本轮 Data 的结果为准。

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

`compileTestJava` 只编译测试源码，`compileBenchJava` 只编译基准夹具。按影响选择编译任务和无需启动游戏的针对性代码测试。`build`、`check` 或 `verifyBench*` 的依赖任务须先核对。Data、客户端、服务端、无头游戏与运行验收按[项目验证边界](../standards/workflow/validation-and-delivery.md#版本与验证边界)执行。

## 窗口与日志

普通Client默认不铺满、不限制最小化。专项策略仅由-Dlobecorp.developmentWindowTestPolicy=true启用；Gradle bench运行显式设置，手写IDE/profile需明确传入。不抢焦点、不控制实体鼠标，不改maxFps/VSync/Options；窗口和后台帧率须独立验收。

默认关闭的类别、Photon诊断与保留失败日志见[调试入口](debugging.md)。功能预热与诊断是不同开关。构建/静态检查不证明游戏画面、帧率、鼠标和窗口行为。

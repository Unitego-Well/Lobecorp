# 特效规范与憎恶女王工作日志

日期：2026-11-30

## 已完成

- 全局协议：全操作须先获「确定执行」；采用锁定执行范围的模板；修改须提交并以 Markdown 留档；沟通保持轻松活泼。新增全局技能 `strict-execution-workflow`，已同步 Magpie Library。
- 项目特效规范：更新 `.agents/skills/lobecorp-photon/SKILL.md` 和 `docs/reference/effects/effect-authoring-lessons.md`，确立 084 画风基准、优先复用纹理、先预览再实机、入场／持续／出场三段硬分离，并要求动工前先摸清 Photon 扩展与 `laser_spell`。

## `queen_arcana_cast` 当前进展

- 拆解《边狱巴士》（084）《阿卡纳光破斩》原版参考后，舍弃笨重的 3D 实心曲面网格，改以纯白双环花纹、玫粉外晕、电光青蓝双层发光爱心核心与四角星芒构成清晰的发光层次。
- 新版 084 原版风格概念预览已获方向认可；实机重构暂缓，先摸清项目现有纹理与 Photon 扩展，尚未进行实机验证。

## 下一步：待审批

收到「确定执行」后，仅开展只读调研：梳理 `laser_spell` 与配套法阵工程、项目对 Photon 的非动画进度周期动画与防循环消失扩展，以及 `assets/lobecorp/textures/particle/the_queen_of_hatred/` 下的可用纹理。调研完成后再拟定 `queen_arcana_cast` 实机重构方案。

## 2026-11-30：工程、守卫与纹理摸底

### 工程实证

只读解码 `src/main/resources/assets/lobecorp/fx/the_queen_of_hatred/` 四份 `.fxproj` 的 `data.fx.fxData`。下表贴图名指对象引用的外部材质所绑定的 PNG；粒子对象还序列化了原生 `photon:textures/particle/circle.png`，不能把这条内嵌引用当成外部材质的贴图。

| 工程 | 对象与外部贴图映射 | 时间轴 |
| --- | --- | --- |
| `laser_spell` | 六个 `lobecorp_emitter_spawner`：`circle/circle2/circle3` 分别指向三个法阵，另有 `light_ball`、`accumulate_particle`、`laser` 指向对应子定义；一个命名控制器、两个 `empty`（`circle_empty3`、`accumulate_light_ball_empty`）。根对象无直接女皇 PNG 引用 | 主轨 6、Marker 0；命名调用编排蓄力和释放 |
| `magic_circle` | 两个 `particle_emitter`：`magic_circle` → `magic_circle_1.png`，`magic_circle_1` → `magic_circle_2.png`；一个命名控制器、一个 `empty` | 无主轨；`expand`/`fade` 各 20t、非循环、HOLD |
| `magic_circle2` | 一个 `particle_emitter`：`magic_circle2` → `magic_circle2.png`；一个 `empty`、一个命名控制器 | 同上 |
| `magic_circle3` | 四个 `particle_emitter`：`magic_circle3`、`magic_circle3_1`、`magic_circle3_2`、`magic_circle3_3` 依次引用 `magic_circle3_1.png` 至 `magic_circle3_4.png`；一个 `empty`、一个命名控制器 | 同上 |

- **不重置**：父工程六个子生成器均为 `ONE_SHOT`、调度 20t、非循环、`instanceLifetime=0`、无寿命覆盖；父级不是靠重复启动维持法阵。命名段结束保持末值，常驻部分交给已发射粒子的年龄时钟。激光及重复爆发有 `RESTART + clearOnRestart=false` 的专门策略：重置计数而非清空现存实例；仅 CONTINUE 不会替已结束的单次调度补发。见 [激光法术](../systems/effects/laser-spell.md#命名动画)。
- **非动画进度周期**：法阵粒子的 emitter 持久配置为 100t、循环开启，`startLifetime` 均为常量 0。大小周期均为 20t：`magic_circle` 两层分别偏移 `(0.2,0.2,0.3)`、`(0,0,0)`，`magic_circle2` 为 `(0.1,0.1,0.1)`，`magic_circle3` 第一、第四层分别为 `(0.2,0.2,0.2)`、`(0.3,0.3,0.3)`；旋转是 `magic_circle` 第一层及 `magic_circle2` 的 40t、`magic_circle3` 后三层的 20t，已启用者旋转偏移均为零。偏移单位为 tick，不是缩放或角度增量。相位是 `fraction((age + offset) / period)`；旋转额外累积每个完整周期的角度差，避免跨周期跳回起始角。源码：`RotationOverLifetimeRuntimeMixin.java:78`；[周期说明](../systems/photon/photon-editor.md)。
- **不因循环消失**：分别核对子实例时限、发射器调度、粒子寿命和轨道启停。子实例不设外部时限、发射器可循环、法阵保留 `startLifetime=0` 这套粒子配置；周期采样本身既不刷新也不延长寿命。不要把 0 泛化为所有来源的无限寿命，也不要只停发射来清理无限寿命粒子；退场先做独立淡出，再明确清理。长时行为未实机复测。

### 扩展与守卫

- `src/main/java/org/unitego/lobecorp/util/photon/editor/PhotonEditorProjectGuardUtil.java:255` 按结构校验命名控制器、子动画轨、ParticleStorm 轨和子生成器；扩展 Activator 只在合法轨包装及数据中放行。旧 `lobecorp_model_emitter`/`lobecorp_model_animation` 直接拦截，`lobecorp_animation_call` 仅测试工程分支例外；已标识旧字段默认拒绝，允许的无效旧字段仅是被明确识别的占位。原生轨仍须校验数据，不接受混入不受支持的扩展。
- 同文件 `:343` 仅在版本 2 的发射器配置按支持形状识别固定渲染、视线深度排序、不透明像素遮挡；粒子类型按模块放行旋转、大小、UV、受力、速度、颜色周期。`：369` 起要求布尔字段类型正确、周期为正整数、偏移轴和值合法，不是看 `lobecorp$` 前缀即放行。渲染排序/阈值不影响生命周期，见 `docs/systems/photon/photon-editor.md:16`。
- 持续类可选已校验的命名 `enter/loop/exit` + `playPhased`，或原生 Sections 的一次入场、无限中段、Release 退场；现有法阵的 HOLD + 粒子年龄周期也可用于独立持续层。避免在每次循环启用时反复做清空式重启；使用原生 Control 延续或合法 Activator CONTINUE，并按有限寿命排空、无限寿命明确清理的区别设计收尾。证据：`PhotonEffectPlayback.java:95`、`SpacetimeRiftPhases.java:29`、`docs/systems/photon/photon-editor.md:305`。本轮核对的是守卫源码，不宣称四份工程已在客户端逐个通过守卫。

### 女皇粒子纹理

目录为 `src/main/resources/assets/lobecorp/textures/particle/the_queen_of_hatred/`。像素尺寸取自 PNG IHDR。同名材质均为 `type=texture` 并绑定同名 PNG；下列模式是序列化 `hdrMode`，不是对 GPU 混合因子的推定。使用栏区分三个法阵的直接引用和 `laser_spell` 通过法阵子定义的间接引用。

| PNG | 宽×高 | 材质 HDR 模式 | 已核对引用 |
| --- | --- | --- | --- |
| `accumulate_power.png` | 32×160 | MULTIPLICATIVE | 四份工程无直接引用 |
| `heart_break.png` | 16×128 | 无同名材质 | 同上 |
| `laser_tail.png` | 32×128 | ADDITIVE | 同上 |
| `magic_circle.png` | 64×64 | MULTIPLICATIVE | 同上 |
| `magic_circle2.png` | 58×57 | MULTIPLICATIVE | 第二法阵；父工程间接 |
| `magic_circle3.png` | 128×128 | MULTIPLICATIVE | 四份工程无直接引用 |
| `magic_circle3_1.png` | 60×90 | MULTIPLICATIVE | 第三法阵；父工程间接 |
| `magic_circle3_2.png` | 33×96 | MULTIPLICATIVE | 第三法阵；父工程间接 |
| `magic_circle3_3.png` | 33×96 | MULTIPLICATIVE | 第三法阵；父工程间接 |
| `magic_circle3_4.png` | 32×32 | MULTIPLICATIVE | 第三法阵；父工程间接 |
| `magic_circle_1.png` | 42×42 | MULTIPLICATIVE | 第一法阵；父工程间接 |
| `magic_circle_2.png` | 28×28 | MULTIPLICATIVE | 第一法阵；父工程间接 |
| `particle.png` | 16×112 | ADDITIVE | 四份工程无直接引用 |
| `particle2.png` | 16×112 | ADDITIVE | 同上 |
| `particle3.png` | 16×80 | ADDITIVE | 同上 |
| `shock_wave.png` | 32×224 | 无同名材质 | 同上 |
| `treat.png` | 16×128 | 无同名材质 | 同上 |

施法阵优先复用 `magic_circle_1.png` / `magic_circle_2.png` 做可独立控制的双层，`magic_circle2.png` 作补层，`magic_circle3_1.png` 至 `_4.png` 作局部装饰候选；三色加色粒子只做少量点缀。合成观感仍须后续预览确认；本轮不改游戏资产，不启动客户端。

## 阶段 A：Photon 编辑器切屏保护

- LDLib2 `26.1.2.47` 的 `EditorWindow.java:124` 在 `hostAsScreen()` 内直接调用 `setScreen`，没有线程或窗口保护。项目手动入口 `PhotonEffectEditor.java:49` 与自动化宿主 `PhotonEffectProjectUtil.java:162`、`:459`、`:487` 均调用此方法。项目自动化入口及文件后台任务的完成回调已向客户端线程派发。历史日志仅记录工作线程告警，没有调用栈，不能反推 `19888` 的具体触发命令。
- `EditorWindowMixin.java:24` 在统一宿主入口将切屏交回客户端线程。仅在窗口句柄和鼠标处理器就绪时切屏；已抓鼠则先 `releaseMouse()`。不前置窗口，不主动聚焦，不改原生弹出窗口策略。
- JDK 25 下 `compileJava compileTestJava` 与定向 `ConductorSessionCleanupTest`、`PhotonResourceReaderTest` 均成功，退出码 0，共 30 项通过。这些是邻近回归，不覆盖实际 Mixin 注入或鼠标行为。未打包、未启动客户端；阶段 B 前仍需单独验证后台切屏不锁鼠或抢焦点。

## 阶段 B：后台切屏冒烟受阻

- 检查时 `19888` 无监听。现有 `.run/Client_MCP_Controls.run.xml` 的 JVM 参数和环境变量均指向 `19878`，工作目录为 `run/client`。未确认可后台启动的 `19888` 配置，未借用其他端口或启动实例。
- 未运行切屏冒烟。`run/client/logs/latest.log:9397` 是此前的非主线程告警，不是本轮结果。未改写施法阵工程或导出，未启用 MCP 接管，未生成截图或提交。

## 2026-12-01：预热去重与旧女皇特效退役

- 女皇预热在启动异步批次前认领当前资源周期。同步遍历按资源 ID 记录成功、缺失和失败，失败不再进入周期性调度重试。新资源应用后清空记录并重新入队。异步原生预载与同步遍历仍各自读取资源，尚未验证两个阶段共用逐 ID 失败结果。
- 删除旧女皇特效 25 对和专属着色器，解绑动画定义并停用旧预加载注册。库存测试改用裂隙原型，子动画绑定与历史模型检查改读既有测试包。
- JDK 25 编译及退役相关定向测试 49 项通过。较广 Photon 回归执行 311 项，10 项失败，1 项跳过。其中两项基线失败随后已在定向回归中通过。其余涉及验收清单定位、索引映射、材质注入清单、持久化元数据、命名动画与工程预览。未打包，未操作客户端。
- 收尾：工程预览用例改用裂隙工程的临时副本并写入预览夹具，验证预览可读及文件字节不变。JDK 25 编译及退役、预热、裂隙、迁跃锚、区段契约定向回归退出 0。广域失败的旧 XML 已被后续定向报告覆盖；根据上次失败记录和当前断言核对，未改验收清单定位（两项）、索引映射（两项）、材质 Mixin 清单、持久化解析器反射签名及命名控制器守卫（各一项）。未宣称广域回归全绿。

## 阶段 B：实机重构与切屏复验

- IDEA `Client` 启动后 `19888/api/status` 返回 `ok:true`。玩家就绪后打开 Photon，回读 `ModularUIScreen`。本次 `latest.log` 未匹配 `setScreen called from non-game thread`；退出接管回读 `control_mode:false`，关闭测试客户端后端口拒绝连接。
- 施法阵复用女皇贴图：`magic_circle_1` 外环、`magic_circle2` 蕾丝环、`magic_circle_2` 核心、`shock_wave` 入场冲击、`particle` 和 `particle2` 星屑。前三层无限寿命并沿用年龄周期设置。原生区段为 `enter@0`、`loop@8`（`repeat=0`）、`exit@28`，释放立即跳转，末尾信号在 38 刻，星屑使用 `drain`。
- 实测进入首轮持续、持续到 `pass:8`，发出释放返回 `accepted:true`，进入 `exit` 并抵达 38 刻。确认法阵在第九轮仍可见；旋转接缝与末帧残留未逐帧核验。原生导出通过校验，`warnings:[]`；工程时间轴随后与导出的原生序列化结果对齐，磁盘时间轴逐项一致。对齐后未再次启动客户端。
- 实机截图均为 1225 × 641：`run/client/screenshots/queen_arcana_cast_enter.png`、`run/client/screenshots/queen_arcana_cast_loop_1.png`、`run/client/screenshots/queen_arcana_cast_loop_multi.png`、`run/client/screenshots/queen_arcana_cast_exit.png`。未提交或打包。

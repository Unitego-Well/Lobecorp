# 独立 Mod 迁移矩阵

基准为联调仓 `87813d47`，对应光之种 `7987236`、异想体 `966c9ba`、装备 `a519ddb`、饰品 `1a39cde`、收容 `907f7de`。审计范围包括旧宿主生产 Java、独立工程生产 Java 与测试入口。资源另由[导出检查](independent-mods.md#迁移边界)覆盖。`bench`、`headless` 和 `clientSmoke` 是验证夹具，不计入生产覆盖率。

在联调仓用 JDK 25 运行 `java tools/MigrationAudit.java`。脚本按最长路径前缀将旧源码展开至 `build/migration-audit/sources.tsv`，检查所有权、代表实现、测试入口与跨仓导入。新增未分类路径、悬空规则、缺失实现和非法依赖均报错。分类只表示责任归属，不把类名相同、接入事件或编译成功视为玩法等价。

状态针对表内描述的能力。**通过**有具体回归证据，**差异**已有实现但边界不同，**简化**使用替代机制，**缺失**没有对应实现，**留宿主**为联调或开发工具。没有用户确认废弃的功能。首个路径相对 `src/main/java/org/unitego/lobecorp`，多个前缀用空格分隔；目标列为独立仓类名，测试列可引用联调夹具。每次迁移同步更新状态、证据和缺口。

| 编号 | 旧源码前缀 | 责任仓 | 状态 | 代表实现 | 验证入口 | 已核实范围与下一项验收 |
|---|---|---|---|---|---|---|
| L01 | util/entity/combat | SeedOfLight | 通过 | CombatRelations | CombatDataTest | 阵营关系与原账本 NBT、参战者友伤和仇恨记忆。战斗数据和接口只由光之种提供，CombatUtil 通过 ModContributions 调用光之种的 CombatTargeting，整合端保留受击记忆生命周期。IndependentModsTest 验证模块外实体的天然盟友。 |
| L02 | api/damage api/virtue world/entity/damage world/entity/attribute world/effect event/damage registry/world/damage | SeedOfLight | 差异 | CombatResources | IndependentWorldTest | 四色护盾、负理智与灵魂溢出。普通物理和隐式红伤应用抗性与固定防御后顺序扣盾。显式四色按标签入对应通道。整合端 LcDamageContext 先合并套装与危险等级，再通过 IndependentMods 复用 CombatResources.mitigate。CombatShieldsTest 已测取消与同容器防重入，四色结算支持固定防御、负系数恢复和缺属性换算。已接三类恐慌和两类灵魂惩罚。自然恢复按双通道属性和服务端刻推进，区分首领与普通实体。新生非玩家生物首次入场按最大生命的一半初始化，加载和重入保留原值。无头世界复核首次入场和恢复暂停、间隔。四色通道在固定防御和护盾前应用输出与承伤倍率，生命余量仅结算一次。已测旧比例与独立绝对余额、耗尽标记、追踪首包和稳定刻去重。已接三种恐慌和两种灵魂的同步注册、第三方耗尽及恢复回调。重载、扩展与多人追踪待验收。可取消攻击使用 CombatHit 按伤害容器延迟到 Pre 扣盾和资源，已测嵌套同源、取消、纯资源和多段追击。旧即时入口保留。 |
| L03 | world/entity/skill world/entity/ai world/entity/state world/entity/level util/entity registry/world/entity/skill | SeedOfLight | 简化 | CommandSkills | CommandSkillsTest | 指挥技能查询与调用，实体冷却按剩余刻、速度和小数进度推进。果实已接动作互斥、阶段锁和中断，清道夫已接普攻、飞扑和工作指令，监守者经 Lookup 适配音爆。完整运行时待复核 |
| L04 | animation attachment client/animation client/attachment util/animation util/attachment registry/animation mixin/geckolib | SeedOfLight | 差异 | PlayerClips | WeaponMotionTest | 原片段、镜像、骨架与手持校正。已测覆盖片段与回退、中途追踪、换手换栈、收招和活动轨迹隔离。完整叠层及客户端重载画面待验收 |
| L05 | world/hitbox/geometry | SeedOfLight | 通过 | HitboxSweep | EquipmentTest | 九个动作窗口的扫掠、离界和左右手采样，非全部形状穷举 |
| L06 | world/hitbox client/hitbox api/hitbox | SeedOfLight | 差异 | ServerHitbox | ServerHitboxTest | 六条触手末端接触。已接连续命中窗口，复核高速扫掠、遮挡、去重、中断和换维度释放。目标复筛和失败回调重新检查窗口及来源，世界级调度和调试显示待迁 |
| L07 | world/virtualentity client/virtualentity api/virtualentity api/client/virtualentity registry/world/virtualentity | SeedOfLight | 差异 | VirtualSpace | VirtualSpaceTest | 世界容器、动态挂载父先子后、寿命、范围与区块筛选。已测两名观察者的首次追踪、重入、同速移位、到期和静止去重。旧自定义状态与事件协议待按消费者迁移 |
| L08 | api/client/render/volume util/client/render/volume | SeedOfLight | 通过 | SdfOutline | CutEventTest | 表达式、空间快照、打包和一次接管；地形切洞不在此项 |
| L09 | client/render | SeedOfLight | 简化 | CutRenderer | ClientSmoke | 魔弹已接方块遮罩、坑壁、模型裁剪和深度写入，原版与 Sodium、GeckoLib 注入经静态核对。Iris 后端已接可选注入和安全回退，实际绘制仍待验收 |
| L10 | client/photon util/photon config/photon mixin/photon | SeedOfLight | 简化 | WorldEffects | WorldEffectsTest | 可选原生 FX 与缺装回退。已测刀光回退、退出段、资源重载和换世界释放。客户端实机、编辑器、命名时间轴已接运行时释放与有限复用，业务 FX 资源和对象池性能待验收 |
| L11 | world/horde api/horde client/horde util/horde | SeedOfLight | 差异 | HordeBatch | HordeBatchTransformTest | 跨段行号和客户端拾取复用服务端行军公式。按掩码压缩实例，多个可见段合并提交。已测 170400 个逻辑身份、10224 个实例的 CPU 准备及离屏着色器链接。实际可见数量与场景、视距和遮挡有关。原生管线需要 GeckoLib，不支持 Iris。 |
| L12 | world/entity/EntityCorpse.java world/entity/CorpseAppearance.java client/entity/corpse | SeedOfLight | 差异 | Remains | RemainsLoadTest | 收容处理死亡离场，卵壳或召回接管时跳过遗骸。无头测试已测万具同型和混装、同刻万次轻量死亡与重试、出生包隔离、快照回读和原身份重组。整合端共用静止判定。清道夫注册专属倒卧模型、贴图和发光遮罩，客户端批绘画面待验收 |
| L13 | client/entity/player | SeedOfLight | 差异 | FirstPersonHands | FirstPersonHandsTest | 第一人称动作接管与恢复、第三人称换栈有前序验收。背饰、持图、双持、瞄准和隐身分支已编译，实际视觉待验收 |
| L14 | client/hud client/gui client/visual mixin/text util/visual | SeedOfLight | 差异 | PlayerStatusHud | PlayerStatusHudTest | 浮点布局、裁剪和文字关键帧。已测生命、正负理智、灵魂灰度头像与四色护盾布局，状态栏配置、穿甲错位和会话清理。文字效果 API、粒子状态和材质层已接回，光之种从 seed_of_light 加载四个着色器阶段和五个图层片段。Style 复制、继承、判等、编解码与客户端字形注入已通过独审，旧宿主共装时禁用独立文字注入。隐藏客户端已验证描边管线和顶点构建 |
| L15 | network serialization util/serialization | SeedOfLight | 简化 | HordeWave | HordeWaveTest | 单功能编解码，旧协议需要按调用方逐项核对 |
| L16 | api util world/entity | SeedOfLight | 差异 | SeedOfLight | IndependentWorldTest | 通用接口与工具；查明引用和注册所有者后才能删除旧实现 |
| L17 | jade client/jade registry/jade | SeedOfLight | 差异 | EntityInformation | IndependentWorldTest | 已验证可选插件加载、目录等级、负理智读数和追踪时余额恢复。旧等级附件与紫罗兰刷怪蛋查询已接入，待运行核验；客户端提示排版与第三方最终承伤修正待验收 |
| L18 | event events | SeedOfLight | 差异 | WorkCompletedEvent | FacilityServiceTest | 三级眩晕已覆盖物品使用、右键交互、挖掘和主动中断。死亡克隆接回四德基础值和永久修饰。克隆及其余事件的运行顺序待验收 |
| L19 | registry | SeedOfLight | 差异 | EquipmentComponents | IndependentWorldTest | 通用注册与序列化。恐慌与灵魂保留旧注册 ID 和未识别的扩展数据，运行兼容待验收 |
| L20 | config client/config | SeedOfLight | 简化 | CombatShields | CombatShieldsTest | 已接回 combat.shields 的多盾、破盾保护和每级容量。独立玩家状态栏已接生命、理智和护盾样式。其余配置待逐键核对 |
| C09 | config/server/ContainmentConfig.java | Containment | 简化 | FacilityRules | FacilityLedgerTest | 收容已接野外网格、卵壳期限、房间长宽高上下限、设施与主管容量。死亡四德与紧急终止扣款采用原配置项。已接封存迁移冷却、三项融毁配置、提取费用、考验开关和阈值，数据包、Java 与 TOML 的优先级待实测。自动回收默认关闭，复活和离线补发待实测。其余配置待逐键核对 |
| L21 | mixin | SeedOfLight | 差异 | ItemInHandLayerMixin | ClientSmoke | 独立模式在 Mob.serverAiStep 入口暂停强眩晕实体决策，保留移动物理。无头世界已测果实强眩晕暂停冷却、保留 AI 标记和解除后近战。其他注入点待复核 |
| L22 | particle client/particle client/LcColors.java client/entity | SeedOfLight | 简化 | WorldEffects | ClientSmoke | 已接独立受击与低理智滤镜、女皇法阵与光束、清道夫刀光与扬尘、圣宣蝶群。女皇缺少正式特效或后端时跳过演出，实机视觉待验收 |
| L23 | api/client/window client/window mixin/minecraft/client/SubWindowPositionMixin.java | SeedOfLight | 差异 | SubWindowManager | SubWindowFollowTest | 透明共享副窗、主窗跟随、失焦暂停、窗内合成与隐藏 WGL 状态恢复；独立女皇已接入，桌面越界视觉待验收 |
| A01 | world/entity/abnormalitie/training_rabbits | EGO-Abnormalities | 通过 | AnimatedSpecimen | CatalogEntitiesTest | 训练兔兔模型、受击片段和资源完整性。85 份档案均有刷怪蛋和独立模型路径，女皇保留专属图标 |
| A02 | world/entity/abnormalitie/the_queen_of_hatred client/entity/abnormalitie | EGO-Abnormalities | 差异 | QueenCombat | IndependentWorldTest | 22 技能、阶段、悬浮和守护。出逃选敌按阶段区分敌对与反击、无差别攻击。九类世界演出调用八个资源，部分正式资源缺失，汇聚星由原版下界之星图集映射提供，冲击波使用第二帧，光束复用裁剪端点。女皇指挥和自动决策共用剩余刻冷却，忽略旧到期时间并保留当前附件。QueenCalloutTest 覆盖台词载荷、冷却、图层回收、FREE 与 FIT。副窗台词按阶段颜色使用 TextLayer.Outline 描边。已测光束截断、光柱锁点、命中与失败冷却、普攻续段和中断。无头世界验证替换落点目标受伤。加护与标记由 ego_abnormalities 统一注册，已测通用入伤倍率、叠乘、驱散和重载后不从旧名单补发标记。直接资源伤害已按通用倍率结算，星陨已接实体和地面选点。实际点击、跨窗视觉与持续跟瞄待验收。连续光束已接起手瞄准、跟随、丢失目标保向和中断清理。 |
| A03 | world/entity/abnormalitie registry/world/entity/AbnormalitieEntityTypes.java world/containment/AbnormalityCatalog.java world/containment/AbnormalityDefinition.java | EGO-Abnormalities | 差异 | CatalogEntities | CatalogEntitiesTest | 85 档案含 83 个原代理；通用代理按有效 definition 恢复外观与档案身份，未知定义保留且不认领。旧档重进待实测 |
| A04 | world/entity/projectile/MagicStarProjectile.java client/entity/projectile world/virtualentity/MagicStarVirtualEntity.java | EGO-Abnormalities | 差异 | QueenStars | IndependentWorldTest | 三种魔法星保留原实体 ID，星陨由虚拟对象计时；实体星已接恒速、追踪、扫掠截断和命中分裂。实际轨迹、来源与旧虚拟星体协议仍有差异待验收 |
| E01 | world/item/equipment/weapon world/entity/skill/weapon world/entity/skill/effect/weapon registry/world/item/EgoWeaponItems.java client/item/weapon | EGO-Equipment | 差异 | Combo | EquipmentTest | 69 件基础属性和危险等级、43 件使用要求、24 个主动入口、两套连段。28 件缺图标。圣宣只注册黑白两种实际开火声。已测 42 件普通近战减速、切手、空挥、格挡与杖击时序。三把弩接回原版装填发射和原要求，已测箭矢、烟花及强化倍率。决死之心五段普攻与特殊攻击共八个窗口，已测冷却、取消和续段。失乐园主手普通尖刺锁定地面后第 8 刻按当刻目标判定。尖刺运行效果与魔弹按中心线命中实体并同步穿孔，方块保留连续扫掠。拟态、杖击和决死按实际栈读取技能和冷却倍率，方块输入优先级已接回。17 件普通远程左键连发、魔弹和圣宣瞄准已接入。已恢复三弩工具和附魔标签、圣宣双色声音及蝶群，两套原动画已导入。普通近战追击按首次实损，多段弹道独立判定，杖击在发射刻固定来源栈。其余专属动作待核对 |
| E02 | world/item/equipment/armor registry/world/item/EgoArmorItems.java client/item/armor | EGO-Equipment | 差异 | ArmorSuits | EquipmentTest | 保留 63 套整甲、管理阶蓝图、危险等级和说明，移除 189 个分件 ID 及混穿路径。独立端已测换装、资格与停槽、员工穿脱和属性清理。整合端已测主槽、套装联动判定、四色抗性、卸下及旧蓝图失效。61 套缺专属图标，两套 Geo 外观待目视验收。 |
| E03 | world/entity/projectile/LoveAndHateStar.java | EGO-Equipment | 差异 | LoveAndHateStar | SkillFlightTest | 旧实体 ID 与存档字段往返，新发射走虚拟弹道，队友擦边恢复与去重。跨区重追踪和实机渲染待验收 |
| E04 | world/item client/item | EGO-Equipment | 差异 | EquipmentEffects | EquipmentTest | 武器读取旧四德条件组件，支持评级、原值和有效值。凝视、因乐癫狂和爱慕的周期伤害按目标保存并兼容旧模板。卸载暂停及重进续算待实测。旧 weapon_damage_types 支持固定、同时和随机通道。三把剑与一把斧恢复工具能力，实际采掘与多通道命中待验收。其余旧组件待核对 |
| G01 | world/item/curio client/item/curio registry/world/item/EgoCuriosItems.java registry/world/item/EgoCurioSlots.java | EGO-Curios | 差异 | GiftItems | GiftItemsTest | 72 件、14 槽、魔弹穿脱、不和恐慌边界、谐奏放射器与被删节按实际损失返还。小小银河按栈计时及谐奏攻速到期已测。Da Capo、Pink、Noise 复核整甲主槽与当前四德。逐件校验 14 槽和 5 件末影面具，同刻换装、停槽、左右背饰互斥与旧系数清理已测。效果边界、伤害源和穿戴分段已静态接回。60 件饰品缺原图、穿戴模型和纹理，实际佩戴外观和其余专属效果待核对 |
| G02 | world/virtualentity/curio | EGO-Curios | 差异 | BackMotion | ClientSmoke | 原片段、IK、末端、同次去重。换维度事件已测试清理动作与命中状态，第一人称已接左右背槽和展示槽，客户端重追踪待实测 |
| C01 | world/containment world/item/block world/item/tool registry/world/containment registry/world/block client/containment network/containment | Containment | 差异 | StandaloneFacilities | FacilityServiceTest | 站点、账本、研究、掉落表、定向培训与 Java 覆盖；已测旧身份冲突及跨维度补发，离线旧档副本两次重进核对核心、主管和能源。已接跨维度容量计数、转化、出逃和延迟释放。封存记录迁移期限，退款按原实付值。拆除回收、休眠卵核销、重启重试与手动释放已测。旧代理、工具和标本回收统一复核档案身份。开启自动回收后原核心仍有效则等待 200 刻复活，失效时交付未绑定休眠卵。触媒按工作与工具方案核验等级，10 种限时工具恢复异常结束反噬，借用按标本单独清理。开班按空房生成一条待审批造访，总控台审批或拒绝，交付时复核容量并在收工时清理。总控台汇总同设施研究，研发台使用同设施蓝图，收容导入 629 对旧档案正文和编号译文。时钟充能、冷却及镜子冷却只读写现行标本状态。肖像只消费含员工、设施与期限的当前附件。旧独立核心按加载补账，首次升级期间未加载的独立核心仍有计数缺口。召回后重载核心以复活版本和物种补账，避免旧出逃记录覆盖新占用。 |
| C02 | world/entity/employee | Containment | 差异 | Employee | EmployeeDutyTest | 招募、派遣和工作历练。四类工作按已结算箱格成长，五级软上限、提前离开、取消与防重放。无头世界已测双主管隔离、整甲重进、指挥互斥、奖励溢出和自定义站点复核。员工路线按门组、工作点、互锁和逆序退场静态接回，多人实际交互待验收 |
| C03 | conductor client/conductor util/conductor mixin/conductor registry/conductor | Containment | 差异 | ConductorPanel | ConductorPanelTest | K、单选技能、令牌和冷却。已测双主管同刻编入、旧令牌拒绝、技能失败恢复移动、跨维度取消与重进归属。最小及全装专用服双人名单和班次隔离有前序记录，禁止加入已编队单位或接管无主队，已登记的主管归属随档保存。已接共享仇恨、清道夫单选攻击和工作、监守者音爆与重启重挂，星陨、清道夫普攻和飞扑均支持选地，双人同目标实机和连续跟瞄待验证 |
| C04 | world/encounter world/entity/ordeal/indigo client/encounter registry/world/encounter | Containment | 差异 | Challenges | ChallengesTest | 档案、增援和考验。独立挑战读档按记录隔离损坏项，复核设施、班次、路线、增援配额和期限。两组管理员命令已接启动、停止、清除、列表、计数与深夜清扫模板。独立版从本仓挑战账本恢复线路、时钟、目标与实体归属。旧宿主事件表导入已移除。行军成员通过服务端逐只判定，直接接触原位转入战斗，轻量死亡按生命代次交付遗骸。深夜清扫已有画幅、字幕、计时、分段音轨和可跳过的预警镜头。完整镜头位移和天空着色仍由整合端提供。首名成员须绑定路线内的合法目标才算入场，交战后按共享配额增援，间隔支持旧配置的 1 至 72000 刻。 |
| C05 | world/entity/ordeal/violet conductor/violet | Containment | 差异 | Violet | IndependentWorldTest | 两个旧实体与刷怪蛋、TETH 与 HE 危险等级、果实指挥和中断、虚拟弹幕。果实使用共用冷却附件，动作占用与技能剩余刻分开检查。普攻与弹幕冷却已测实体序列化往返。已测指挥瞄准、攻击移速、强制中断、目标失效和自爆两刻窗口。动作状态、弹幕虚拟表现和完整演出入口已静态接回，缺装回退与视觉效果待验收。果实弹幕已导出模型、动画、贴图与发光遮罩。 |
| C06 | world/entity/ordeal client/entity/ordeal registry/world/entity/OrdealEntityTypes.java | Containment | 差异 | Sweeper | IndependentWorldTest | 清道夫三段近战按 6 刻前摇、14 刻后摇、10 刻续段和 20 刻冷却运行，扇形最多两名目标。三段时序待实测。保留实损回血、过量治疗转生物质、抵伤与脱战恢复。已接普通清扫与重组，飞扑已接弹道、接触抓取和落地结算。飞扑及清扫、重组的取消冷却接入剩余刻附件。两名普通清道夫在无头世界共用一具遗骸，已测复活原身份、生命与单次扣费。飞扑起跳至着地连续扫掠，窄目标、抓取和落地独立判定已测。清扫与重组已接编队和重进恢复，飞扑、清扫和重组演出入口已静态接回，抢尸与实际表现待实测 |
| H03 | world/level generator/CityDimensionGenerator.java registry/world/LcLevels.java events/CityDimensionEvents.java | Lobecorp | 留宿主 | CityDimensions | BackstreetsHostTest | 后巷维度与深宵固定入口归整合，覆盖燃料不足拒绝、往返消耗与返回点清空 |
| C07 | registry/world/item/WarpItems.java | Containment | 差异 | WarpAnchorItem | IndependentWorldTest | 普通迁跃锚、固定目的地接口与回程；已测双锚往返、双人并行、移动与换栈取消、回调重入、维度保护及旧蓄力清理。裂缝按持有者和代次保存 WorldEffects 播放句柄，取消与传送触发提前释放。缺装或无资源时回退 CutRenderer，视觉表现待验收 |
| C08 | registry/world/item/FoodItems.java world/item/animation/CannedEnkephalinAnimation.java registry/animation/CannedEnkephalinAnimationDefinitions.java | Containment | 差异 | CannedEnkephalin | ClientSmoke | 迁跃燃料、84 刻饮用、声音和手部动画，最小组合回退原版。已测饮用完成、提前终止、丢弃和创造豁免，双手外观与音画同步待验收 |
| H01 | generator registry/translation | Lobecorp | 差异 | ModGenerator | ResourceDataGenPolicyTest | 旧 DataGen 为历史来源，按仓接管生成器，逐项核对资源 |
| H02 | Lobecorp.java LobecorpClient.java integration launch client/development mixin/development mixin/debug registry/command | Lobecorp | 留宿主 | Lobecorp | - | 整合联动、调试、基准和入口。独立收容提供考验命令。光之种提供开发日志与独立调试命令，整合项目通过接口同步开关 |

## 验收顺序

1. 60–61：移交源码所有权，封闭业务仓之间的编译依赖，保留联调旧包兼容。以不检出旧仓也能单独构建为准。
2. 62–66：虚拟实体生命周期、战斗与动作、第一人称、异想体、收容数据包和 Java 扩展。每项记录缺装、失效和清理行为。
3. 67–68：渲染器和旧档分开验证。旧档只测副本；缺失 UUID、版本冲突和旧活动不得猜测恢复。
4. 69–70：专用服、两名玩家、缺装矩阵、稳定性及同负载性能对照。隐藏单人集成服不能替代多人，绘制次数不能替代帧时间。
5. 71：按引用与回归证据清理。未验收或没有明确弃用决定的旧功能不得删除。未完成项保留在表内，不用文件覆盖率表示完成度。

# E.G.O 装备迁移

## 范围

68件武器、63套189件护甲与72件正式饰品。等级仅用于数据与显示，不迁移等级伤害增减。旧项目已有实现、TODO中的明确规则、缺定义与缺依赖分别记录；源码或Data通过不表示游戏验收通过。

## 动态技能、物品操作与测试物品

本轮迁移已有及已确认的行为，不补未定义玩法或其余武器缺失资源。普通 `EgoWeaponItem` 继承 `Item`；三把原版弩使用 `EgoCrossbowItem extends CrossbowItem`。二者共享 `IEgoWeapon` 和纯数据 `EgoWeaponDefinition`，不构造未注册临时物品。失乐园算法属于 `ParadiseLostItem`，通用寻地仍由 `GroundUtil` 提供。

`ItemSkills` 用一个数据组件保存天生与常规条目，动作、效果与接法分别配置。`ItemSkillTrigger` 可组合按键手势、来源动作、阶段/时间窗、空中、潜行和视角；专属物品可覆盖触发决策和提示，不强制使用固定连招图。动态条目替换使对应旧缓存失效，无关修改不取消当前动作。

`ItemOperations` 以来源会话和有序输入处理左右键、客户端短长按、释放、重复及续报。服务端验证当前来源、窗口与实际条件，按实体 tick 推进旧动作后处理请求；每次转换完成即时效果才处理下一请求。控制当前动作与替换动作分开，拒绝替换保留旧动作；切换、移槽与换手清理原会话，冷却和独立飞行对象保留。库存选择及手持替换钩子捕获同 tick 换走再换回。

`TestItems.SUSPENDED_BELL` 注册 `lobecorp:suspended_bell_weapon`，在工具创造栏提供。悬钟作为测试物品验证逐次出招、前摇替换、中途折摆、蓄摆释放和虚拟飞锤；其数据不作为正式武器平衡依据。模型与动作在 `geckolib/.../suspended_bell`，飞锤模型在服务端动画资源中，使用原版金块纹理。原有武器资源缺口继续单列。

左下 `WeaponSkillHintsHud` 显示技能和冷却，右下显示操作/连招与悬钟当前分支。使用实际键位标签；开关位于客户端配置 `weaponHints.skills` 和 `weaponHints.combos`，默认均开启，独立控制显示，不改变服务端规则。客户端视觉与多人实际表现需单独验收。

## 以爱与恨之名

左键两段杖击的物理窗口分别在第 11–14 和第 5–12 基准刻。第一段在第 8 基准刻发射星星，第 14 基准刻进入普通后摇。第二段在第 8 基准刻发射星星，第 12–21 基准刻处于软后摇。右键使用 `staff_to_pistol` 的 48 帧/秒素材时间轴，第 29–60 帧判定物理命中，同一生物最多命中 5 次，命中间隔以 2 刻除以本次攻速倍率后向下取整，最低为 0 刻。零间隔时每个游戏刻均可命中。第 121 帧同时发射三颗星星，第 159 帧进入普通后摇，基础冷却为 10 秒。双臂姿态与星星共用出招时的瞄准俯仰，水平发射方向使用锁定的身体朝向。右键的另外两颗星星相对中心方向上下各偏转 22.5°。左右键的动画、命中窗口和发射时点共用攻速倍率。控制规则见[攻击、后摇与长按默认规则](../../standards/development/entity-contracts.md#攻击后摇与长按默认规则)。

物理命中框由服务端动画的持物骨骼驱动，尺寸为 1.2 × 1.2 × 1.2 格。星星在发射时记录伤害并随机选择一种伤害通道，持续 100 刻，固定速度为 0.6 格/刻。命中队友时穿透，每个队友仅结算一次。物理恢复 0.25 倍生命，侵蚀恢复 0.5 倍生命，精神和灵魂分别恢复 0.5 倍理智和灵魂值。命中可攻击的非队友时按记录值造成所选通道伤害并消失。

## 危险等级

业务统一通过 `util.entity.DangerLevelUtil` 查询、设置与清除，值类型仍是 `DangerLevel`：

- 物品使用 `LcDataComponents.DANGER_LEVEL`，Builder经 `withLevel` 写入。没有组件即无显式等级，不回退ZAYIN。
- 刷怪蛋优先显式物品等级，否则查询其实际实体类型声明；不重复登记女皇刷怪蛋等级。
- 实体使用 `LcAttachmentTypes.DANGER_LEVEL`，保存初始化状态及可空等级，持久化并沿用Neo附件同步；客户端不写实体等级。
- `registry.world.entity.EntityDangerLevels` 集中声明实体类型等级，目前只明确女皇WAW。通过既有实体加入世界入口初始化，已初始化的等级或显式清空不会被覆盖；未声明类型不创建等级附件。女皇不再覆盖 `Entity.get`。
- 用户已确认旧存档不回填等级；跳过 `loadedFromDisk` 的初始化，仅对新实体按已声明的类型等级初始化，已保存的附件照常读取。
- 旧项目饰品没有等级定义，因此不补饰品等级。非法等级数字转换抛出错误，不自动转换成ZAYIN。

## 注册声明

注册直接使用对应 Builder，物品不保存 Builder；需要共享的静态能力保存为纯数据定义，动态技能以物品栈组件为准。

- `EgoWeaponItem.Builder` 必须显式声明等级、伤害、攻速、需求、伤害类型，使用 `attack` 声明独立攻击定义；伤害计划、目标筛选与表现仍使用各自定义。缺项或重复核心声明在构建时报错。2026-11-14 接入的通用输入、技能与虚拟实体见[当前执行契约](../entities/virtual-entities.md)。
- `HandAttackAttributeUtil` 统一读取各手攻击属性。伤害与攻速分别采用原版实体属性当前值加对应手的附加实体属性当前值，四项附加属性默认值均为 0。武器加成按来源手装备槽应用。只有圣宣声明双手可用。双持瞄准采用两手较慢的倍率，射击动画和开火时序采用两手倍率的算术平均，各次射击独立读取来源手伤害。
- 武器使用规则只有主手与双手两种。任一手都能放置武器；主手型武器位于副手时，隐藏持物模型并暂停操作、物品 tick、装备属性和附魔。双手型武器在任一手都能生效。
- `SuitBuilder` 必须声明等级和四项抗性；具名 `Resistance` 构造原版属性，不再经原始数组传递。护甲只直接保存套装身份与部位，等级不重复保存在字段中。
- `CurioBuilder` 必须声明栏位与 `enderMask`，具名 `Bonus` 构造Curios修饰符；未声明属性不增加修饰符，说明文字可以省略。

注册仍保留原有命名Holder、物品ID与翻译归属，不改变延迟注册时机。

### 2026-11-16 类型化注册与视觉声明

以下依据当前注册、组件及渲染源码核对；按用户“不需要兼容性 不需要兼容之前的”维护现行契约，不保留旧参数格式、旧包别名或错误 ID 别名。主代码和 Bench 编译、资源处理及 Data 通过；已只读核对两套 GEO 护甲图标及普通铁护甲占位生成输出，游戏及视觉未验证。验证详情见[修改记录](../../records/changes.md#2026-11-16注册引用配置能力与客户端归属整改)。

- 饰品装备条件通过 `Supplier<? extends Item>` 与 `IArmorSuit` 引用武器和套装，避免以字符串反查。
- 两套 GEO 护甲在注册时显式声明 `ArmorVisuals.GEO`，替代套装白名单；渲染与图标生成使用同一策略。`WeaponVisuals.textureOverride` 可显式覆盖纹理，悬钟声明原版 `textures/block/gold_block.png`。
- `WeaponAttackSkill` 消费 `IWeaponAttackAnimation` 组件，由 `FixedWeaponAnimation`／`PairedWeaponAnimation` 选择动画；成对武器复用共享组件对象，不在通用技能内按具体武器集中分支。
- `EgoWeaponSkills` 的注册基名用于自身命名，前后缀拼接留在注册辅助内部；Builder 保存类型化技能引用，不为命名反向依赖武器注册。
- 动态条目按 logic 的配置能力严格解码，悬钟仅接受嵌套 timing、motion、range；参数缺省与类型错误分别处理，详见[实体技能](../entities/entity-skills.md#2026-11-14-动作逻辑与动态包装)。

## 数据与功能组件

| 组件或职责 | 当前行为 |
|---|---|
| `VirtueRequirements` | 明确区分评级和原值，支持最低、最高、包含两端的区间、离散值；同一组件负责判定与提示，具有Codec和同步编码 |
| `WeaponDamageTypes` | 明确固定、同时多类型或随机选择；每次攻击生成通道快照，不通过“大于6”等约定在运行时猜测数据含义 |
| `EquipmentPending` | 保存待实现翻译键，统一生成未完成提示；饰品独立功能组件也可追加待实现提示 |
| `MeleeAttackDefinition` | 静态配置；普通攻击由技能受控调用原版近战 |
| `SkillAttackDefinition` | 静态关联普通与特殊技能；触发缓存归物品操作 |
| `RangedAttackDefinition` | 静态射程、手别、发射与瞄准配置；计时归实体技能 |
| `NativeCrossbowAttackDefinition` | 委派原版弩的装填、弹种、附魔和发射 |
| `ProjectileShotComponent`、`HitscanShotComponent`、`ParadiseLostAttack` | 由技能调用的飞行、射线和地面尖刺算法 |
| 命中与条件组件 | 持续伤害、减速、吸血、狩猎延长、受损回复、概率增益及当日击杀奖励分别包含执行方法 |
| `ToolActionComponent` | 剑的原版挖掘规则及剑／斧动作与附魔能力；不引入铁制耐久。旧斧负挖掘速度仍标待适配 |
| `WeaponVisuals` | 仅保存资源选择和动画片段名，不持有客户端渲染器 |

武器组件位于 `world.item.component.weapon`，饰品组件位于 `world.item.component.curio`。组件是不可变功能定义，不能保存具体穿戴者的可变状态。`WeaponAttackPlan`、`EgoWeaponDamageContext` 和持续伤害来源 `DamageSourceSpec` 分别保存各自的运行结果。盔甲和武器的客户端渲染分别在 `client.item.armor` 和 `client.item.weapon`，通用物品操作在 `client.item.operation`，盔甲与饰品共享 `client.animation.LcEquipmentPose`。

`ArmorModelGenerator` 和 `WeaponModelGenerator` 分别生成 `models/item/armor/` 和 `models/item/weapon/` 下的模型。武器的手写 `_special` 基础模型也放在 `models/item/weapon/`，玩家模型导出和 DataGen 共用基础模型 ID 的构造入口。物品定义仍在 `assets/lobecorp/items/`，按物品 ID 关联模型。

### 装备资源接入

- 武器在 `EgoWeaponItems` 声明 `WeaponVisuals.iconVisuals()`、`geoVisuals()` 或 `geoIconVisuals()`。平面图标路径为 `textures/item/weapon/<物品ID>.png`；Geo 表现读取 `geckolib/models/equipment/item/weapon/<名称>.geo.json`、`geckolib/textures/equipment/item/weapon/<名称>.png` 和 `models/item/weapon/<物品ID>_special.json`。如有物品自身的 GeckoLib 动画，放入 `geckolib/animations/equipment/item/weapon/` 并声明要使用的片段。拟态使用三维模型和独立的 GUI 图标。
- 盔甲在 `EgoArmorItems` 按套装声明 `ArmorVisuals`，分别选择图标和穿戴 Geo。图标使用 `textures/item/armor/<部位物品ID>.png`，穿戴资源使用 `geckolib/models/equipment/item/armor/<套装>.geo.json` 和 `geckolib/textures/equipment/item/armor/<套装>.png`。
- 饰品图标使用 `textures/item/curio/<物品ID>.png`，在 `CurioModelGenerator` 以物品注册项声明。穿戴模型与纹理位于 `geckolib/models/curio/` 与 `geckolib/textures/curio/`，由 `CurioRenderers` 关联饰品。理解背饰保留原有服务端模型和动画。
- 上述纯表现资源均以 `src/main/resources/assets/lobecorp/` 为根。服务端使用的玩家动作、离手悬钟及理解背饰模型和动画保留在 `data/lobecorp/geckolib/`。修改物品表现声明后运行 `runData` 更新物品定义。缺少资源声明的物品使用原版黑紫模型 `minecraft:builtin/missing`。
- `/lobecorp player_model export <名称>` 输出 Blockbench `4.10 / free` 工程。公共玩家骨架按 Bedrock 原生导入规则转换，保留可编辑方块、枢轴和 UV。左右手读取第三人称物品图层，使用原版或 GeckoLib 烘焙面及贴图，挂到 `left_item` 与 `right_item`。空手和失效手位保持空节点。
- 持武器的待机、移动和双持组合集中声明在 `EgoWeaponHeldAnimations`。爱与恨星弹从发射者包围盒持武器侧的中点出发，使用锁定的身体偏航和瞄准俯仰，近战命中继续绑定物品骨骼。

## 运行状态与同步

- `WeaponUseState` 按手保存开始时间、时长、武器ID及瞄准／待发射／冷却状态。仅在开始、重置和清除时替换并由Neo同步，客户端按世界tick推算进度，不逐tick发进度包。
- 原混合的 `EgoEquipmentState` 已移除；装备联动脏状态放入 `EquipmentSynergyState`，当日奖励放入 `DailyKillState`，动画由技能运行实例持有。
- 日奖励保留原 `ego_equipment` 附件ID和 `smile_day`／`smile_kills` 字段。切换装备、取消使用、眩晕、死亡等由对应生命周期清理攻击状态。
- 饰品条件属性仅在装备变更脏刷新时处理；Da Capo在伤害结算时执行吸收，不再逐tick重设负易伤属性。卸下清理归所属组件。
- 协议版本37改用通用 `ItemOperationPayload`，携带手别、逻辑操作、阶段和会话序号；技能运行与虚拟实体状态独立同步，服务端验证来源和资格，不接受客户端伤害或蓄力数值。旧 `EgoWeaponAttackPayload` 已退役。

## 旧项目对照（2026-11-13）

68件武器的ID、远近程分类、等级、伤害、伤害类型与四德要求，63套护甲的等级与四项抗性，均与旧项目逐项一致。饰品72件，旧项目另有测试物品 `test_curios`，未迁移。

基础数据对齐与功能完成分开判断。来源只有构造器、空override或TODO的专属类，不算已存在完整实现。

## 精确未完成清单

| 武器ID | 缺口与已实现边界 |
|---|---|
| `comprehension_teth` | 专属效果尚未定义。 |
| `comprehension_he` | 专属效果尚未定义。 |
| `tough` | 发型资格判定系统尚未实现。 |
| `harmony` | 30%强化的生命消耗量尚未定义。 |
| `sanguine_desire` | 自律低于III时的增伤幅度未定义，对应4%精神代价暂不启用。 |
| `exuviae` | 25%易伤效果的幅度与持续时间尚未定义。 |
| `spore` | 25%易伤效果的幅度与持续时间尚未定义。 |
| `cobalt_scar` | 攻击叠加物理伤害的幅度与时长未定义；低血50%增伤已实现。 |
| `black_swan` | 反伤概率与比例尚未定义；二连击已实现。 |
| `moonlight` | 同房间护盾依赖设施科技，容量与时长缺失；15%三段侵蚀伤害已实现。 |
| `paradise_lost` | 白夜收容资格、特殊护盾与再生反应堆系统缺失；普通尖刺、减速与自疗已实现。 |
| `twilight` | 特殊攻击内容与间隔尚未定义；四色伤害与111要求已实现。 |
| `smile` | 特殊范围攻击尺寸、减速幅度与时长尚未定义；单目标序列与每日击杀加成已实现。 |
| `red_eyes_tachi` | 狩猎状态启动条件尚未定义。 |
| `red_eyes` | 原说明未定义增速持续时间及入战边界，撤去自补100tick增益，仅保留缺口标记。 |
| `fragments_from_somewhere` | 概率、幅度和30秒时长明确，但入战边界未定义，暂不启用入战触发。 |
| `pink` | 原方向容差与目标保持条件未完整定义；撤去自补`.995`方向准备逻辑，普通攻击与套装加成保留，准备姿态仍待定义。 |
| `in_the_name_of_love_and_hate` | 员工范围和灵魂恢复映射待确认，当前兼容的玩家恢复映射有明确提示。 |
| `sound_of_a_star` | 30%、60%的等号及员工阵营映射待确认，暂保留既有迁移判定并提示。 |
| 非动作源多段／概率攻击 | 明确的伤害段数和数值已迁移，现有多段结算为兼容适配，不能当作来源动作时序。 |
| 圣宣射线 | 10 格射程和 0.24 格锁定直径。服务端按射线选取最近的无遮挡有效目标后直接结算伤害，黑白蝶效果使用同一接触点。 |

失乐园来源范围尖刺算法已补入独立入口，未自动开放按键或绕过白夜资格。尖刺原物品常量与原实体实际命中时机存在差别，当前兼容时机也保留待确认提示。赤瞳斩味HUD的未定义状态分支未启用。

## 饰品联动

Pink增伤15%、Magic伤害+3、Green伤害+5、Noise精神上限-10与攻速+0.1、DaCapo精神吸收、Sanguine攻速+0.1已接入。工作系统联动仍待实现。理解背饰伤害定义仍缺失。

联动现由饰品功能组件执行，已删除武器中同一饰品的重复回调，避免伤害叠加两次。谐奏仅保留有定义的20%精神返还；未定义时长的攻速增益不启用。小小银河缺少回复量和间隔，撤去自补“每5秒1生命”，保留基础属性和待定义提示。

## 标签与表现接入

装备分类、护甲部位、来源工具与附魔标签由 `EquipmentItemTagGenerator` 生成；保留来源自定义工厂与普通模板的分类差别，不将未迁物品加入清单。

武器和护甲总清单直接遍历注册器，不再在生成器重复维护68／63项列表。旧剑附魔集合映射到当前有真实消费者的 `MELEE_WEAPON_ENCHANTABLE` 和 `SWEEPING_ENCHANTABLE`，其他适用附魔沿原版标签关系生效；不生成无消费者的旧 `enchantable/sword`，也不把全部E.G.O物品改成原版剑分类。

双手枪械蓄力HUD已接准星／快捷栏设置、惯用手和魔弹专用图，共迁入六张图。圣宣黑白蝶粒子按来源寿命、尺寸、数量和散布适配当前粒子API；贴图与描述分别走标准粒子图集和Data生成。魔弹法阵源方法为空，不自行制作功能。

## 资源缺口

来源模块共有13个几何文件：10个武器、2个护甲、1个失乐园尖刺。当前文件均已迁入且与来源SHA-256一致；文件存在与实际渲染接入分别核对。

- 以爱与恨之名、魔弹两套完整护甲模型与纹理已接入 `EgoArmorRenderer`／`EgoArmorRenderProvider`，胸甲、护腿、靴子按部位提交，并适配粗细手臂及 `armorPants`。此前两套文件虽已复制，`EgoArmorItem` 未提供Geo穿戴渲染，不能算资源接入完成。
- 护甲来源没有动画，两份空 `animations` JSON只用于资源格式适配，不是新增或迁移出的动作。其余61套没有对应来源几何，维持明确的原版外观占位。
- 7件已注册武器具有完整Geo与纹理。pink、paradise_lost缺对应Geo纹理，继续标记；detonating_baton是未注册的独立来源资源，不因此新增物品。
- 旧项目7份手持模型的 `display` 配置已逐项保留，补入遗漏的pink；现代special基础模型不继承通用 `item/handheld`，避免来源未声明的视角被额外套用铁剑变换。没有原始display的资源使用空基础模型，不自行编排姿态。
- 有Geo但无二维图标的割腕者，GUI直接使用已有Geo渲染，不再使用铁剑图标替代。来源存在的8个武器普通图标、1个狩猎变体及6个护甲图标保持原图；其余缺少来源图标的物品继续占位，不自动补画。

## 提示规则

物品属性提示支持所有原版装备槽组和 Curios 饰品槽。不同槽位共有且原始数值、运算方式和显示一致的属性合为一条，标题采用「在主手，副手时」或「在左背，右背时」的格式。两手同值的伤害和攻速在合并时分别显示为「攻击伤害」和「攻击速度」。覆盖同一个槽位的多份加成保留原有条目，各槽独有的条目继续显示在各自标题下。客户端配置 `mergeAttributeTooltips` 默认开启，关闭后使用 NeoForge 和 Curios 的原有提示。属性结算沿用装备系统。

等级提示通过 `DangerLevelUtil` 查询，缺失不显示；需求提示来自数据组件。旧五整数需求仅在注册迁移时转换为明确的规则，运行时不再读取Spec。未完成提示来自注册标记与饰品组件，不直接展示原始TODO拼接文本。

## 验证（2026-11-13）

框架重构阶段Java编译、Data和生成后资源处理通过。Data新清单771项，最后一轮写入4项并清理1项旧标签；日志56条WARN、0条ERROR/FATAL。

静态逐项核对：68件武器基础数据、63套护甲等级／抗性、72件饰品栏位／七项属性／末影人屏蔽均与来源一致；329件物品定义和两种语言名称无缺失。生成武器标签含68件，护甲标签含189件。IDE检查因该项目未在IDEA打开而不可用。未运行测试、游戏、旧档、多人或视觉验收，未打包或提交。

后续资源补接入阶段也通过编译、Data及生成后资源处理：Data清单仍为771项，写入1项（割腕者GUI改用Geo）；56条WARN、0条ERROR/FATAL。13个几何和核心纹理／图标共40文件与来源逐SHA-256一致，7份来源手持模型的display配置语义一致。两套护甲的粗细手臂、姿态与部位切分仅经源码接线检查，尚未进游戏视觉验收。

# 憎恶皇后（The Queen of Hatred / O-01-04）异想体设计文档

维护：2026-11-29。汇总憎恶女皇跨作品背景设定、项目实机贴图提取配色、特效翻新视觉准则与三阶段技能映射，作为特效翻新与视觉验收的统一基准。

## 一、定位与故事内核

- **编号与定位**：`O-01-04`，四位魔法少女异想体之一，自认“爱与正义的守护者”。
- **情绪机制**：坚信“必须存在邪恶，正义才有意义”。常态下以魔法少女姿态施放爱与星辉之力；当压抑、受挫或失去“恶人”目标时陷入**歇斯底里（Hysteria）**，最终彻底失控化为**憎恶巨蛇**，自己成为“恶”以维持平衡。
- **双形态特征**：
  - **一、二阶段（魔法少女常态 / 歇斯底里）**：苍白皮肤少女，浅蓝至淡紫渐变长发配粉黑爱心发卡，粉白百褶裙与胸前大粉蝴蝶结，手持带金黄光环与镂空爱心粉星的魔法杖。
  - **三阶段（憎恶巨蛇）**：暗红紫蛇躯、空洞黑眼眶、粉色下颚与胸前残留蝴蝶结，背部生出浅蓝与暗紫渐变的巨大双翼，保持 `1.0x` 原比例（不做 `Attributes.SCALE` 放大）。

## 二、项目实机提取配色表

### 1. 魔法少女常态 / 歇斯底里形态（一、二阶段）

来源：`src/main/resources/assets/lobecorp/geckolib/textures/entity/the_queen_of_hatred.png`、`src/main/resources/assets/lobecorp/geckolib/textures/entity/the_queen_of_hatred_hysterical.png`

| 用途 | 色值（Hex） | 说明 |
|---|---|---|
| 服饰冷白 / 银灰底 | `#E1E6E8`、`#CACBCC`、`#ADAEB7`、`#9694A1` | 主白裙、浅灰阴影与冷灰紫褶皱 |
| 冰蓝发色 / 羽翼高光 | `#E9FAFA`、`#BFE0EE`、`#AFC7DE` | 极浅冰青、主冰蓝与过渡雾蓝 |
| 爱之品红 / 樱粉 | `#D15E7C`、`#A4495C` | 蝴蝶结、爱心与魔杖主色及暗玫红承托 |
| 皮肤与深描边 | `#F4E2D9`、`#E2C2BC`、`#322D2A` | 肤色高光/阴影与深棕黑勾边 |

### 2. 憎恶巨蛇形态（三阶段）

来源：`src/main/resources/assets/lobecorp/geckolib/textures/entity/the_queen_of_hatred_snake.png`

| 用途 | 色值（Hex） | 说明 |
|---|---|---|
| 暗红紫蛇躯主色 | `#5E2F35`、`#823F45` | 核心深暗赤褐（占比 35.9%）与中调暗红 |
| 异化紫翼 / 侵蚀能量 | `#634F81`、`#8277AE`、`#9290BC`、`#A0A4BE` | 暗夜紫、中紫与灰紫过渡 |
| 残留冰蓝羽饰 / 鳞片高光 | `#BFE0EE`、`#AFC7DE`、`#DBF7F6` | 翼尖与鳞片冷色反差 |
| 残留爱之粉饰与空洞黑 | `#A4495C`、`#D15E7C`、`#000000` | 胸前蝴蝶结/颚部粉饰与空洞眼眶深渊底 |

### 3. 憎恶标记与刷怪蛋（UI / 特效高饱和强调色）

来源：`src/main/resources/assets/lobecorp/textures/mob_effect/hatred_mark.png`、`src/main/resources/assets/lobecorp/textures/item/the_queen_of_hatred/the_queen_of_hatred_spawn_egg.png`

| 用途 | 色值（Hex） | 说明 |
|---|---|---|
| 深渊紫黑底 | `#000000`、`#4A003E` | 标记与侵蚀底色承托 |
| 高饱和品红 / 玫红 | `#7A1D51`、`#99225A`、`#B10053`、`#CF3E82` | 爱/憎核心能量强调色 |
| 魔杖星环金点缀 | `#F2AB0A`、`#A15702` | 法阵内芯与星核微亮点缀 |

## 三、特效翻新色彩与层次规范（反发白准则）

1. **禁止大面积纯白溢出**：主层不统一使用 `ADDITIVE` 叠加；先用 `TRANSLUCENT` 深色底承托轮廓，再叠主色层，仅在最细的法阵内芯与星芒尖端使用小面积高光。
2. **立体三层结构**：按“暗底压边层 + 旋转符文/爱心主层 + 空间浮动星芒/光环层”错落叠放，避免单层平面贴图发薄。
3. **一、二阶段（爱与星辉）**：
   - 暗底压边：`#4A003E` / `#A4495C`
   - 法阵与爱心主色：`#CF3E82` / `#D15E7C` + `#BFE0EE`
   - 星核/内芯点缀：`#F2AB0A` 与 `#E9FAFA`
4. **三阶段（憎恶与侵蚀）**：
   - 暗底压边：`#000000` / `#5E2F35` / `#4A003E`
   - 侵蚀能量主色：`#634F81` / `#8277AE` + `#B10053` / `#CF3E82`
   - 边缘冷光：`#BFE0EE`（少量冰蓝反差）
5. **核心图形母题**：
   - 一、二阶段：镂空爱心、四角/五角魔法星、同心符文圆环、羽毛丝带。
   - 三阶段：空间裂隙、暗紫旋涡、锯齿裂纹、侵蚀光柱。

## 四、项目三阶段与技能特效映射

代码目录：`src/main/java/org/unitego/lobecorp/world/entity/abnormalitie/the_queen_of_hatred/`  
特效目录：`src/main/resources/assets/lobecorp/fx/the_queen_of_hatred/`  
着色器目录：`src/main/resources/assets/lobecorp/shaders/photon/the_queen_of_hatred/`

### 常态 / 歇斯底里阶段
- 施法阵：`queen_arcana_cast`
- 星弹：`queen_magic_star`
- 恶人标记：`MarkSkill`
- 魔炮 / 星束：`LaserSkill`（`queen_arcana_beam`）、`StarBeamSkill`（`queen_star_beam`）
- 星落 / 光柱：`StarfallSkill`（`queen_starfall_canopy`）、`PillarOfLightSkill`（`queen_retribution_pillar`）
- 闪现 / 击退 / 斩击：`BlinkSkill` / `TeleportSkill`（`queen_astral_step`）、`RepelSkill`（`queen_repel_nova`）、`SpinSkill` / `SweepSkill`（`queen_star_slash`）
- 基础攻击与辅助：`AttackSkill`、`RefractionSkill`、`DamageReductionSkill`、`SlownessSkill`

### 转阶段与三阶段蛇形态
- 转阶段侵蚀：`PurificationSkill` / `queen_phase_corrosion`
- 灾厄激光 / 螺旋灾厄：`CataclysmBeamSkill`（`queen_cataclysm_beam`）、`HelixBeamSkill`（`queen_helix_cataclysm`）
- 坍缩 / 冲锋：`ConvergentSkill`（`queen_convergent_collapse`）、`HatredChargeSkill` / `DashSkill`（`queen_rampage_charge`）
- 撕咬 / 甩尾 / 裂隙：`MonsterBiteSkill`（`queen_ravenous_bite`）、`TailWhipSkill`（`queen_serpent_tail_whip`）、`queen_hatred_rupture`

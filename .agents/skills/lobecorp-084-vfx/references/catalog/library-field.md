# 示例库 · 区域、召唤、状态、防护

[对照总表](README.md) · [技能入口](../../SKILL.md) · 本页 34 条

先找作用对象、区域、真实边界和结束条件。

B 沿用[原目录](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/docs/CATALOG.md)编号。G 表示同一条的重点拆解别号。所有条目看过缩略图，只有标出实现片段的条目据代码说明。模块入口用于定位，未执行网页演示。

## B009

**治疗场**  ·  治疗 / 范围 / 恢复

库内预览图 · healing-field · [示例页](https://00gamedevs.com/en/effects/healing-field/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/healing-field.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/healing-field.js)

- 十字对准圆心，小十字疏散在外围。
- **可借用**　保留一块能稳定定位的地印，治疗结算时给实际受益人短促的小回声。
- **边界**　地印内站着不保证获得回复。满值、无效对象和队友分开测。

## B010

**燃烧地面**  ·  环境 / 火焰 / 持续 / 区域

库内预览图 · burning-ground · [示例页](https://00gamedevs.com/en/effects/burning-ground/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/burning-ground.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/burning-ground.js)

- 竖焰落在稳定阵界之内，保留外缘。
- **可借用**　火焰在边界内错落抬头，低频焦边说明地面仍有危险。
- **边界**　火势熄灭后焦痕要退成背景，不能延长危险语义。

## B011

**霜冻场**  ·  预警 / 冰 / 减速 / 领域

库内预览图 · frost-field · [示例页](https://00gamedevs.com/en/effects/frost-field/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/frost-field.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/frost-field.js)

- 雪片符号与双环分工，冷色退掉仍有方向。
- **可借用**　场心留冰晶方向，外圈清楚标出半径，接地点增加硬质小反光。
- **边界**　弱化颜色测试霜冻、定身和通用减速能否被分别辨认。

## B012

**符阵壁垒**  ·  防护 / 护盾 / 范围 / 法阵

库内预览图 · magic-barrier · [示例页](https://00gamedevs.com/en/effects/magic-barrier/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/magic-barrier.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/magic-barrier.js)

- 地面方框与半球薄纹在视觉上叠出纵深。
- **可借用**　地面方框负责方向，弧面亮边随角度露出局部厚度。
- **边界**　贴墙和从内部看，避免整面发白或被误判成地面陷阱。

## B027

**阵面与悬浮构件 · G14**  ·  法阵 / 预警

预览图 · arcane-matrix · [示例页](https://00gamedevs.com/en/effects/arcane-matrix/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/arcane-matrix.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/arcane-matrix.js)

- 细方格落在地面，菱形片与少量竖点悬在上方。
- **可借用**　范围留在地面，施法状态交给浮层，平视和俯视分别核对。
- **边界**　只看层次关系，不把装饰轮廓当作伤害边界。

## B030

**缚咒**  ·  状态 / 控制 / 束缚

库内预览图 · binding-curse · [示例页](https://00gamedevs.com/en/effects/binding-curse/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/binding-curse.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/binding-curse.js)

- 交错的紫带围住空心，辨认缠绕关系。
- **可借用**　带子一前一后锁住躯干，空心保留目标形状，解除时松开一个方向。
- **边界**　控制结束立刻取消闭合暗示，松开的带子可再留片刻。

## B031

**荆棘冠**  ·  束缚 / 自然 / 生长

库内预览图 · thorn-crown · [示例页](https://00gamedevs.com/en/effects/thorn-crown/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/thorn-crown.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/thorn-crown.js)

- 穿插的曲茎与叶形尖片围出束缚中心。
- **可借用**　以主茎控制大轮廓，短刺在受力端露出。解开时回缩到各自根部。
- **边界**　角色蹲下、倒地时检查尖片是否扎出错误部位。

## B034

**流沙封印**  ·  状态 / 沙土 / 范围 / 控制

库内预览图 · quicksand-seal · [示例页](https://00gamedevs.com/en/effects/quicksand-seal/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/quicksand-seal.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/quicksand-seal.js)

- 方框固定，三块沙团集中在场内。
- **可借用**　方框锁定有效范围，内部几团沙向陷落点错时收拢。
- **边界**　边界仍在时不要让减速误读成已经脱困，结束后立即撤掉方框。

## B035

**星轨汇聚**  ·  蓄力 / 星轨 / 汇聚

库内预览图 · astral-convergence · [示例页](https://00gamedevs.com/en/effects/astral-convergence/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/astral-convergence.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/astral-convergence.js)

- 少数椭圆轨迹包住星点，主次靠线宽。
- **可借用**　在不同倾角的轨道上分配少量光点，最终以轨道半径收小提示临界。
- **边界**　旋速过快会变成一团等亮球，主方向需单独保留。

## B037

**毒池**  ·  持续 / 毒 / 区域

库内预览图 · venom-pool · [示例页](https://00gamedevs.com/en/effects/venom-pool/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/venom-pool.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/venom-pool.js)

- 低矮不规则边界内有大小气泡，不只靠变绿。
- **可借用**　地面边界稳定，局部气泡在边界内开合。中毒附着另给目标标记。
- **边界**　毒池消失后仍在掉血的对象需要状态证据，不能只留地印。

## B039

**晶面守护**  ·  防护 / 护盾 / 格挡 / 朝向

库内预览图 · prism-guard · [示例页](https://00gamedevs.com/en/effects/prism-guard/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/prism-guard.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/shields/prism-guard.js)

- 离散护片围成曲面，板间缝隙说明朝向。
- **可借用**　护片间留缝让人看出方向，入射侧短亮，背面稳定。
- **边界**　有缺口的装饰不应让玩家误以为能从缝里打进去。

## B040

**格挡碎裂 · G12**  ·  格挡 / 命中

预览图 · prism-parry · [示例页](https://00gamedevs.com/en/effects/prism-parry/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/prism-parry.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/shields/prism-parry.js)

- 相邻的整块六角面与局部细碎尖片形成对比，最亮处贴着一块受力面。
- **可借用**　护面保留大轮廓，只拆命中的那一段。
- **边界**　六边形是此例题材，拟态可换成酒红折面。

## B041

**门框与内部空间 · G13**  ·  空间 / 裂缝 / 持续

预览图 · astral-gate · [示例页](https://00gamedevs.com/en/effects/astral-gate/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/astral-gate.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/portals/astral-gate.js)

- 硬而分段的浅色外环包着暗内腔，读起来有明显里外。
- **可借用**　裂缝先有实边与负形，再讨论腔内折射。
- **边界**　不把整圈复制到狭长裂口。

## B043

**复生花**  ·  治疗 / 复活 / 召唤 / 生长

库内预览图 · revival-bloom · [示例页](https://00gamedevs.com/en/effects/revival-bloom/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/revival-bloom.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/revival-bloom.js)

- 半透明花瓣围住空心，实线透层容易过亮。
- **可借用**　在回归位置先给低亮托面，确认成功时花瓣由中心外翻，空心交给角色。
- **边界**　唤回失败只合拢。别让花瓣合成过亮面盖住重生对象。

## B047

**空间割裂**  ·  空间 / 切割 / 裂缝

库内预览图 · dimensional-rend · [示例页](https://00gamedevs.com/en/effects/dimensional-rend/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/dimensional-rend.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/dimensional-rend.js)

- 多方向直线穿插，线条同亮时主次易丢。
- **可借用**　先切出一道有明确起止的长缝，其他支口按受力位置分批裂开。
- **边界**　交点全部同亮就看不出第一刀。给一条线最高对比。

## B048

**重力暗孔**  ·  空间 / 引力 / 场域

库内预览图 · black-hole · [示例页](https://00gamedevs.com/en/effects/black-hole/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/black-hole.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/black-hole.js)

- 漆黑孔心截断白环，彩边只作强度上限。
- **可借用**　保持孔心吞掉背景的负形，只沿弯曲外缘给极窄的受光。
- **边界**　降低彩边后仍要看得出空间开口。侧看检查圆环是否悬空。

## B053

**束缚与裂核 · G15**  ·  束缚 / 蓄力 / 裂缘 / 爆发

预览图 · darkchain-detonation · [示例页](https://00gamedevs.com/en/effects/darkchain-detonation/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/darkchain-detonation.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/darkchain-detonation.js)

- 深色链条围住暗核，亮紫红只在狭小裂隙露出。
- **可借用**　先聚集暗部，再选少数受力口透亮。检查暗背景上的轮廓。
- **边界**　不把链条和能量球硬加到所有技能。

## B055

**金链降锁**  ·  束缚 / 锁定 / 群体

库内预览图 · golden-chain-rain · [示例页](https://00gamedevs.com/en/effects/golden-chain-rain/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/golden-chain-rain.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/golden-chain-rain.js)

- 多条链两端分别着陆，交点不等于锁定点。
- **可借用**　每根链保存自己的施力点和目标端，拉直时先收中间松弛段。
- **边界**　多链交叉时只在实际扣住的位置亮锁头。

## B057

**圆形预警**  ·  预警 / 范围 / 计时

库内预览图 · spell-indicator-circle · [示例页](https://00gamedevs.com/en/effects/spell-indicator-circle/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/spell-indicator-circle.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/spell-indicator-circle.js)

- 大外环中另有明暗不同的小圆，外围轮廓较清楚。
- **可借用**　危险半径先完整给出，内部环只表剩余时间。取消时开缺口退暗。
- **边界**　若真实范围会生长，必须另画当前位置，不能套用固定读条。

## B058

**扇形预警 · 边界和进度 · G20**  ·  预警 / 扇形 / 范围

预览图＋源码 · indicator.js L80-L104 · spell-indicator-sector · [示例页](https://00gamedevs.com/en/effects/spell-indicator-sector/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/spell-indicator-sector.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/indicator.js#L80-L104) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/spell-indicator-sector.js)

- 边线、半径和两侧射线控制覆盖，填充前沿另算，推进不会推走范围外沿。
- **可借用**　危险区从第一眼起给完整上限，往里加进度。斜坡另查。
- **边界**　双端填充、扩圈和实际范围扩张表达不同含义。

## B059

**矩形预警 · 确认和取消 · G21**  ·  预警 / 取消 / 生命周期

预览图＋源码 · indicator.js L142-L197 · spell-indicator-rectangle · [示例页](https://00gamedevs.com/en/effects/spell-indicator-rectangle/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/spell-indicator-rectangle.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/indicator.js#L142-L197) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/spell-indicator-rectangle.js)

- 指示器区分自动和手动进度。结束有完成和取消，状态变化时可重置。
- **可借用**　施法打断应让计时和等待态一起退，不得出现完成爆点。
- **边界**　这是控制示例，没有给出项目的权威事件。

## B060

**圣物降临**  ·  召唤 / 圣物 / 仪式

库内预览图 · sacred-relic-descent · [示例页](https://00gamedevs.com/en/effects/sacred-relic-descent/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/sacred-relic-descent.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/sacred-relic-descent.js)

- 留白围住中央倒锥，光主要集中在环外。
- **可借用**　先让倒锥的尖端对准位置，再开底环，交接时让空心容纳实体。
- **边界**　试着把核心换成门、物件或生物，保留能辨身份的外轮廓。

## B062

**治疗 · 地印与叶片 · G23**  ·  治疗 / 地印 / 持续

预览图＋源码 · support.js L161-L183 · verdant-restoration · [示例页](https://00gamedevs.com/en/effects/verdant-restoration/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/verdant-restoration.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/support.js#L161-L183) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/verdant-restoration.js)

- 固定高度的花瓣地印缓慢变化。上升叶片的旋转、宽度、消隐按各自相位求值。
- **可借用**　范围归地面，收到恢复的反馈归目标。用升起、展开表示复苏。
- **边界**　不把每一片叶子理解成一次真实治疗。

## B063

**织光护盾**  ·  防护 / 护盾 / 织物 / 持续

库内预览图 · aegis-weave · [示例页](https://00gamedevs.com/en/effects/aegis-weave/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/aegis-weave.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/shields/aegis-weave.js)

- 透明壳只在轮廓与腰环提亮，中央保留目标。
- **可借用**　护罩常驻只在边缘露薄纹，保持目标脸和手部可读。
- **边界**　目标朝向改变后，避免腰环被误读成一道横斩。

## B071

**冰盾**  ·  防护 / 冰 / 护盾 / 破碎

库内预览图 · ice-shield-study · [示例页](https://00gamedevs.com/en/effects/ice-shield-study/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/ice-shield-study.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/shields/ice-shield-study.js)

- 四周突出尖晶，内壳浅白，适合检查堆叠发白。
- **可借用**　内层低对比，外围尖晶给朝向和厚度，破盾时大裂片沿受力离开。
- **边界**　内外同时加亮很容易变白球，需看多盾同屏。

## B072

**地面结晶 · G18**  ·  元素 / 环境 / 预警 / 冲击

预览图 · ground-freeze-study · [示例页](https://00gamedevs.com/en/effects/ground-freeze-study/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/ground-freeze-study.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/ground-freeze-study.js)

- 高低差明显的晶簇刺出浅色地表，外围低雾衬托硬面。
- **可借用**　地裂隆起按大中小分组，主尖决定方向，雾只负责接地。
- **边界**　与灰地同值时会丢边，需补接触暗部。

## B073

**火焰护面**  ·  防护 / 火焰 / 护盾 / 格挡

库内预览图 · anime-flame-shield · [示例页](https://00gamedevs.com/en/effects/anime-flame-shield/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/anime-flame-shield.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/beams/anime-flame-shield.js)

- 长窄火流在一端铺成厚团，注意不要吃掉受击体。
- **可借用**　用靠近手部的硬线锚住护面，借短火舌表现冲量往边缘散开。
- **边界**　方向性护面需要清晰的背面，避免误读成全向免伤。

## B074

**逐段冰刺**  ·  元素 / 冰 / 地形 / 推进

库内预览图 · ice-pillar-skill · [示例页](https://00gamedevs.com/en/effects/ice-pillar-skill/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/ice-pillar-skill.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/ice-pillar-skill.js)

- 沿一路由矮到高排列，亮底区分覆盖带。
- **可借用**　按沿地距离逐段生长，先显裂线再抬起局部尖峰。
- **边界**　在台阶和陡坡处重定根部，别让整排穿过地表。

## B080

**暗柱爆发**  ·  爆发 / 暗影 / 光柱 / 垂直

库内预览图 · dark-pillar-burst · [示例页](https://00gamedevs.com/en/effects/dark-pillar-burst/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/dark-pillar-burst.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/dark-pillar-burst.js)

- 明亮竖边包着暗柱，横环交代柱身尺度。
- **可借用**　主体保持深色，让一侧窄高光和切开的横环给出高度和宽度。
- **边界**　夜色场景中先看背景明暗，亮边过窄会让人看不到立柱。

## B090

**暗引力核**  ·  空间 / 引力 / 蓄力

库内预览图 · dark-gravity-sphere · [示例页](https://00gamedevs.com/en/effects/dark-gravity-sphere/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/dark-gravity-sphere.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/dark-gravity-sphere.js)

- 暗球中央有短裂光，下方悬石说明受力区域。
- **可借用**　少量碎石从不同半径向核心靠拢，内裂只在临界前短亮一次。
- **边界**　每粒石子的运动应连续，不能整批闪现或退场后悬住。

## B096

**彩色引力井**  ·  空间 / 引力 / 反例

库内预览图 · rainbow-black-hole · [示例页](https://00gamedevs.com/en/effects/rainbow-black-hole/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/rainbow-black-hole.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/rainbow-black-hole.js)

- 黑色负形成立，密集彩带全亮容易干扰。
- **可借用**　保留孔心与周围亮带之间的粗细落差，给最内侧设一个非对称缺口。
- **边界**　避免彩带全开。若缩图像彩色靶标，应先撤掉大部分同心线。

## B098

**星阵爆发**  ·  法阵 / 星轨 / 蓄力

库内预览图 · stellar-explosion · [示例页](https://00gamedevs.com/en/effects/stellar-explosion/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/stellar-explosion.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/explosions/stellar-explosion.js)

- 圆阵大小不同且共轴，细竖线对准中央。
- **可借用**　沿同一轴定各层的高度，只有正在就位的一圈拥有最高亮度。
- **边界**　所有圆同时热亮会让人误判多个落点。

## B104

**受击壳 · 入射点和传播 · G22**  ·  防护 / 护盾 / 格挡 / 命中

预览图＋源码 · energyShield.js L1718-L1735 · energy-shield · [示例页](https://00gamedevs.com/en/effects/energy-shield/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/energy-shield.webp) · [实现片段](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/runtime/energyShield.js#L1718-L1735) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/shields/energy-shield.js)

- 方向和壳面单元形成夹角，中心回缩与外扩环给相反位移，随年龄分别衰减。
- **可借用**　防护被击时只亮受力侧，外扩波稍晚到远侧，破裂另起事件。
- **边界**　示例面数、着色器代价与容量不作为预算。

## B110

**时钟召唤**  ·  召唤 / 时间 / 仪式

库内预览图 · magic-clock-summon · [示例页](https://00gamedevs.com/en/effects/magic-clock-summon/) · [缩略图](https://raw.githubusercontent.com/00vchannel/00GameDevs-VFX-Library/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/assets/thumbs/magic-clock-summon.webp) · [模块入口](https://github.com/00vchannel/00GameDevs-VFX-Library/blob/43f679ec2d98a37c4ede64426d8ac6e55c3757fb/effects/area/magic-clock-summon.js)

- 硬质外圈与旋涡内腔对比，数字居于焦点。
- **可借用**　稳定外缘提供参照，刻度有一次明确停顿，内层用相对转动暗示时间变化。
- **边界**　停表、倒流和加速要有不同的结束动作，不能只换颜色。

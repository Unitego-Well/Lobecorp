# 原版组件文字特效

面向 Minecraft 26.1.2。内容生产方使用 `org.unitego.lobecorp.text.TextEffects`，绘制方仍然使用原版 `Component`、`Font` 和界面接口。无需指定特殊字体、修改语言文件或占用点击事件。

```java
import net.minecraft.network.chat.Component;
import org.unitego.lobecorp.text.TextEffect;
import org.unitego.lobecorp.text.TextEffects;

var name = TextEffects.with(Component.literal("逆卡巴拉"), TextEffect.GRADIENT, TextEffect.SHINE);
var line = Component.translatable("chat.type.text", name, Component.literal("正文"));
var quiet = TextEffects.without(Component.literal("稳定"));
var label = TextEffects.with(Component.literal("警告：").append(quiet), TextEffect.WAVE);
```

`with` 返回组件副本，不修改传入组件；参数是该片段完整的效果列表，按声明顺序应用。未声明的子片段继承父级；`without` 使用空列表阻断继承。未设置、空列表和非空列表是三种不同状态。效果不改变字形推进量或换行宽度。渐变为周期性的冷色渐变，扫光周期性向白色提亮，波浪只改变垂直位置。字体和交互事件仍属于原版样式。

样式字段 `lobecorp:effects` 存储效果标识列表；没有声明时不写字段。网络组件复用原版组件编解码。客户端和服务端建议使用相同版本；不保证未安装对端、第三方自定义字体引擎或跨版本协议兼容。`getString()` 会主动丢弃样式，调用者应保留组件或带样式的换行结果。动画按当前字形准备时刻及原版传入的位置求值；不保证跨行、复杂文字簇和跨片段的相位连续。长期缓存最终顶点的自定义绘制器需要自行刷新。

新增内建效果：在 `TextEffect` 添加稳定的小写标识，实现颜色或位移求值，保留输入透明度，并补充编码往返与时间采样测试。不要复用旧标识表示新语义。扩展涉及新几何或新的排版规则时，不应塞进颜色函数。

## 人工验收

### 世界字幕与伤害数字

`TextParticles.create(level, position, component, size)` 创建的世界字幕默认带一个字体像素的深灰紫色描边。实例可用 `setOutlineColor(0)` 关闭默认边缘，或指定另一种颜色。样式按最终文本片段补全：显式 `Outline` 优先、`TextEffects.without` 不补边，其余材质栈和原版字体均保留。混淆、波浪和扫光只刷新动态字形，不重算世界字幕位置。

伤害数字沿用类型正文色，使用同色系深色边缘。出现的前五个客户端刻只提亮正文一次；图标和描边不提亮。非近战伤害合并不会重新闪亮，正文与边缘继续使用同一淡出透明度。伤害描边配置为零时仍关闭默认边缘。

开发验收：在服务端把本页双层材质示例的 `title` 传给 `TextParticles.create`，在亮、暗背景观察字幕；再为该片段加上 `MASK` 和自选 `Outline`，应只看到遮挡块与一种边缘。客户端使用 `ScreenParticles.spawn(new ScreenTextContent(title, 0xff181820), worldAnchor, false)` 可在屏幕数字共用的文本管线上对照相同材质。检查实际伤害默认效果时，分别造成一次物理和精神伤害，对比数字出现、稳定、淡出三个阶段；切换类型图标和描边配置，再检查一次。自定义 `spawn` 示例不模拟真实伤害的出现闪亮。

### 打码、描边和材质

`TextEffects.layers` 接受原有内建效果和带参数的材质层。`with` 的签名及已有字符串格式仍兼容。`MASK` 仅替换绘制几何：每个可见字形用字宽对应的实心矩形绘制，空白字形仍为空白；不保护复制、日志、悬停正文或网络中的明文。描边宽度为一个字体像素；先替换字形，再生成边缘。原版主动请求八方向描边时，以原版边缘为准。多个描边取最后一个；可组合着色器按声明顺序计算。

### 有序着色器栈

```java
var title = TextEffects.layers(Component.literal("异常警告"),
        new TextLayer.Shader(Identifier.parse("lobecorp:amber"), 2, TextBlend.REPLACE, 1F),
        new TextLayer.Shader(Identifier.parse("lobecorp:scanline"), 2, TextBlend.SCREEN, 0.45F));
```

```mcfunction
/tellraw @s {text:"异常警告","lobecorp:effects":[{shader:"lobecorp:amber",level:2},{shader:"lobecorp:scanline",level:2,blend:"screen",strength:0.45f}]}
```

交换这两层检查顺序；将最后一层强度改为零应只剩第一层。颜色与位移仍由字形阶段处理。材质栈基于当前几何（打码时是矩形）的像素，每层读取前一层的直通 RGBA，最后只应用一次字形覆盖率和雾。正文只提交一次，不为每层重画。强度为 0 至 1，默认 1。

| `blend` | 当前层如何合成到上一层 |
|---|---|
| `normal` | 按源透明度覆盖；全透明源不改变底层。 |
| `replace`（默认） | 按强度插值全部 RGBA；满强度透明源可擦除底层。 |
| `add` | RGB 相加并限制上界。 |
| `multiply` | RGB 逐通道相乘，通常变暗。 |
| `screen` | 反色相乘再反色，柔和提亮。 |
| `overlay` | 按底色逐通道选用正片叠底或滤色型对比增强。 |

扩展使用 `TextShaderRegistry.registerLayer(id, body, maxLevel)`，例如资源 ID `example:shaders/text/pulse.glsl` 对应 `assets/example/shaders/text/pulse.glsl`。文件只写函数体，参数为 `vec4 current, vec2 uv, float time, int level`，返回直通颜色 `vec4`。例如 `return vec4(current.rgb, 0.0);` 用于检查 `normal` 与 `replace` 的透明差异。参考[琥珀色层](../../../src/main/resources/assets/lobecorp/shaders/text/amber.glsl)与[扫描线层](../../../src/main/resources/assets/lobecorp/shaders/text/scanline.glsl)。这不是后处理接口，不提供邻近像素的中间结果。

旧两参数构造器和旧组件数据仍有效。原有 `register` 注册的是独立顶点/片段程序，不能自动转换成像素函数；想参与混合时，另用相同 ID 注册 `registerLayer`。未知、缺失或编译无效的函数层被跳过，后续层接着上一个有效结果计算。没有可组合结果时尝试原有满强度替换程序，最后才退回原版几何。每个栈最多采用八个有效函数层；资源重载前每条基础管线缓存至多 256 种前缀（含无效结果），预算满后跳过未缓存变体，避免组件数据驱动无限编译。

```java
var secret = TextEffects.layers(Component.literal("机 密"), TextEffect.MASK,
        new TextLayer.Outline(0x60cfff), new TextLayer.Shader(Identifier.parse("lobecorp:scanline"), 2));
```

在客户端初始化时调用 `TextShaderRegistry.register(id, program, maxLevel)`：例如 `example:pulse` 对应 `example:core/pulse`，将顶点和片段程序放在 `assets/example/shaders/core/pulse.vsh` 和 `pulse.fsh`。等级上限为 0 至 15，包含端点。原版字形图集绑定 `Sampler0`；示例从四边形顶点号生成局部坐标，从 `Globals.GameTime` 读取时间。`LEVEL` 是声明的整数等级，`INTENSITY` 标记单通道字形，`LIT_FOG` 表示需要保留原版光照和雾。完整 GLSL 示例见 [顶点程序](../../../src/main/resources/assets/lobecorp/shaders/core/text_scanline.vsh) 和 [片段程序](../../../src/main/resources/assets/lobecorp/shaders/core/text_scanline.fsh)。组件不传程序源码。

标准界面与世界文字管线沿用原图集、深度和采样状态；非标准管线或没有任何有效材质时，回退到当前几何的原管线。打码后的当前几何是矩形，不是原字形。第三方直接绘制明文或绕过原版字形准备的实现不在保障范围内。

```mcfunction
/tellraw @s {text:"机 密","lobecorp:effects":["mask",{outline:6344703},{shader:"lobecorp:scanline",level:2}]}
/tellraw @s {text:"机 密","lobecorp:effects":["mask",{outline:6344703},{shader:"example:missing"}]}
/summon minecraft:text_display ~ ~1 ~ {text:{text:"扫描线","lobecorp:effects":[{shader:"lobecorp:scanline",level:2}]}}
```

比较两行打码文字：空格和宽度应保留，未知材质应只去掉扫描线，不能显示原字。再移除 `mask` 检查正文轮廓；重载资源包，并从不同距离和遮挡关系查看世界文字。显卡着色、边缘及视觉质量需要实机验收。

### 基础效果

在安装同版模组的开发客户端与服务端使用下列命令（需要命令权限）：

```mcfunction
/tellraw @s {translate:"chat.type.text",with:[{text:"逆卡巴拉","lobecorp:effects":["gradient","shine"]},{text:"普通正文"}]}
/give @s minecraft:paper[minecraft:custom_name={text:"波浪名称",underlined:true,"lobecorp:effects":["wave"]}]
/summon minecraft:text_display ~ ~1 ~ {text:{text:"世界文字","lobecorp:effects":["shine","wave"]}}
```

对照删除效果字段后的同一命令。检查聊天换行、语言和资源包切换、提示框宽度、世界文字遮挡、阴影和下划线；含点击或悬停事件的文本另检查波浪边缘的命中。视觉表现、描边和交互边界需在实际界面验收，编译通过不能替代这些检查。

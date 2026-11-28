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

在安装同版模组的开发客户端与服务端使用下列命令（需要命令权限）：

```mcfunction
/tellraw @s {translate:"chat.type.text",with:[{text:"逆卡巴拉","lobecorp:effects":["gradient","shine"]},{text:"普通正文"}]}
/give @s minecraft:paper[minecraft:custom_name={text:"波浪名称",underlined:true,"lobecorp:effects":["wave"]}]
/summon minecraft:text_display ~ ~1 ~ {text:{text:"世界文字","lobecorp:effects":["shine","wave"]}}
```

对照删除效果字段后的同一命令。检查聊天换行、语言和资源包切换、提示框宽度、世界文字遮挡、阴影和下划线；含点击或悬停事件的文本另检查波浪边缘的命中。视觉表现、描边和交互边界需在实际界面验收，编译通过不能替代这些检查。

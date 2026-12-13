# DataTip

[English](README.md)

DataTip 是面向 Minecraft 1.21.1 与 NeoForge 21 的 JSON 驱动物品 Tooltip
系统。资源包可以直接组合文本、物品图标、纹理、旋转方块与实体、进度条、图表、动画和嵌套布局，无需编写 Java 代码。

[构建版本](gradle.properties)

## 文档导航

- **快速开始：** [资源包结构](#资源包结构)、[原版 Tooltip 集成](#原版-tooltip-集成)和[键位](#键位)
- **JSON 参考：** [条目属性](#条目属性)、[通用修饰符](#通用修饰符)、[内置内容类型](#内置内容类型)、
  [变量与表达式](#变量与表达式)、[条件](#条件)和[颜色](#颜色)
- **工具与扩展：** [配置](#配置)、[JSON Schema](#json-schema)、[旧格式转换](#旧格式转换)、
  [生成完整示例](#生成完整示例)、[Java API](#java-api)和[完整 JSON 示例](#完整-json-示例)

## 组件主题

将以下内容保存到 `assets/example/datatip_themes/gold.json`。文件路径决定主题 ID，这里的 ID 是 `example:gold`。

```json
{
  "styles": {
    "text": {"color": "#FFD76C", "shadow": true},
    "vbox": {"gap": 4},
    "progress": {"colorFg": "#F4B443", "height": 6}
  }
}
```

在 `assets/example/datatip/star.json` 引用它。

```json
{
  "minecraft:nether_star": {
    "type": "vbox",
    "theme": "example:gold",
    "children": [
      {"type": "text", "text": "星辉"},
      {"type": "progress", "progress": 0.85},
      {"type": "text", "text": "冷却中", "color": "white"}
    ]
  }
}
```

- 可选的 `assets/datatip/datatip_themes/default.json` 为所有资源包的现代节点设置基础样式。在主题文件中用
  `"parent": "example:gold"` 继承另一个主题。
- 节点从父容器继承样式，局部主题仅覆盖当前子树。节点显式字段优先。对象逐字段合并，数组整体替换。缺失引用保留已有样式，循环中的主题只使用自身样式。
- `styles` 的键为注册的组件类型，允许第三方类型。样式使用组件已有字段。类型、子节点列表、条件和提示控制字段保留给物品配置。如需整体换框，请设置
  `tooltip`。
- 按 F3+T 重载。将[主题 Schema](datatip.theme.schema.json)映射到 `assets/*/datatip_themes/**/*.json`。

### 局部面板

在主题文件顶层设置背景、边框和内边距。只有显式引用该主题的节点绘制面板，子节点仍继承组件样式。原版 Tooltip 外框保持不变。

```json
{
  "background": {"type": "gradient", "startColor": "#F0392938", "endColor": "#F0191425"},
  "border": {"type": "solid", "color": "#D9A951", "thickness": 1},
  "padding": 4
}
```

也可以把这三个字段放到任意节点的 `panel` 对象中，或放在 `styles.text.panel` 等组件默认样式中。节点上的设置优先。纯色背景使用
`{"type":"solid","color":"#182038"}`。渐变方向为从上到下，颜色支持命名色、`#RRGGBB` 和 `#AARRGGBB`。将背景或边框的 `type` 设为
`none` 可关闭继承的效果。

边框和面板内边距都会占用布局空间。容器自身的 `padding` 另行计算。如果只需要一层留白，在其中一处设置即可。

## 整体 Tooltip 主题

要给原版物品、附魔行和其他模组的提示统一换框，在主题文件中配置 `tooltip`。将下例保存到
`assets/datatip_test/datatip_themes/starlight.json`，并在 `assets/datatip_test/textures/gui/star_frame.png` 放置自己的
16×16 PNG 纹理。

```json
{
  "tooltip": {
    "background": {"type": "gradient", "startColor": "#FA302039", "endColor": "#F6100E22"},
    "border": {
      "type": "nine_slice",
      "texture": "datatip_test:textures/gui/star_frame.png",
      "textureWidth": 16, "textureHeight": 16, "slice": 4,
      "pulseTicks": 60
    },
    "shadow": true,
    "centerTitle": true,
    "titleGap": 2,
    "separator": "#A8E7B563",
    "lineSpacing": 1
  }
}
```

有两种匹配方式。物品正文根节点的 `theme` 可以选用带 `tooltip` 的主题，嵌套节点仅改变局部样式。也可单独创建
`assets/datatip_test/datatip_theme_rules/items.json`，不需要提供物品正文。

```json
{
  "rules": [
    {"items": ["minecraft:diamond_*"], "conditions": {"enchanted": true},
     "theme": "datatip_test:starlight", "priority": 100},
    {"items": ["minecraft:golden_apple"], "theme": "datatip_test:starlight", "priority": 20}
  ]
}
```

- 根节点显式匹配优先。独立规则按 `priority` 从高到低取第一个匹配项，默认 0。同优先级按资源 ID 和文件内顺序处理。规则仅改变整体外观，不插入正文。
- `items` 满足任一选择器即可，支持完整 ID、`#minecraft:axes`、`*` 和 `?`。所有 `conditions` 必须同时满足，可用
  `{"rarity":"epic"}` 匹配物品当前稀有度。
- `background` 和 `border` 支持 `solid`、`gradient`、`nine_slice` 和 `none`。未指定的部分沿用事件颜色。色彩边框厚度
  `thickness` 为 0 到 4。使用 `pulseTicks` 调节呼吸周期，0 为关闭。
- 九宫格使用 PNG 实际宽高和四边等宽的切片，中心至少保留 1 像素。背景绘制九块，边框只绘制外围八块，边框显示宽度最多 4 个 GUI
  像素。缺少纹理时跳过该整体主题。
- 在 `tooltip` 中，背景、边框的纯色与渐变端点、分隔线及文字颜色均可使用 `"rarity"`。颜色取自当前物品栈的 NeoForge
  稀有度样式，缺少颜色时使用白色。
- `titleStyle` 控制首行标题，`bodyStyle` 控制其余普通文字行，包括其他模组添加的文字。可选字段有 `color`、`bold`、`italic` 和
  `underlined`。未指定的属性沿用原样式，文字颜色只使用 RGB。自定义组件仍由各自的渲染器绘制。
- `corners` 取九宫格 PNG 的四角叠加在边框上。指定 `texture`，默认 `textureWidth` 和 `textureHeight` 为 16，`slice` 为
  4。切片必须保留中心区域，每角最多绘制 4 × 4 个 GUI 像素。
- `centerTitle` 针对首行文字，`titleGap` 为标题下方额外间距，`separator` 为分隔线颜色，`lineSpacing`
  在正文组件之间留白，不改变单个组件内部换行。标题按渲染阶段的字体和鼠标附近可用宽度换行，位置由原版计算。
- 如果其他监听器已将背景和边框全部设为透明，DataTip 会跳过外框、阴影和分隔线，保留标题和间距设置。其他模组直接绘制外框时仍可能出现重叠。

按 F3+T 重载后，悬停金苹果或附魔钻石装备即可查看星辉边框。

## 资源包结构

DataTip 会加载以下目录及其所有子目录中的 JSON 文件：

```text
assets/<namespace>/datatip/
```

命名空间应当直接位于 `assets` 下；`datatip` 是资源重载目录。文件名和子目录可以自由组织。例如以下两个路径都正确：

```text
assets/example/datatip/items.json
assets/example/datatip/equipment/weapons.json
```

`datatip.json` 只是示例文件名，并不是固定名称。

每个文件都是一个 JSON 对象，对象的键用于选择物品：

| 选择器      | 示例                | 含义                                   |
|-------------|---------------------|----------------------------------------|
| 精确物品 ID | `minecraft:diamond` | 匹配一个物品                           |
| 物品标签    | `#minecraft:swords` | 匹配标签内的所有物品                   |
| 通配符      | `minecraft:*_sword` | `*` 匹配任意字符序列，`?` 匹配一个字符 |

标签选择器不能包含通配符。以 `_` 开头的顶层键和 `$schema` 会被当作元数据忽略。

### 最小示例

将下面的内容保存为 `assets/example/datatip/getting_started.json`：

```json
{
  "minecraft:diamond": {
    "type": "vbox",
    "gap": 2,
    "children": [
      {
        "type": "text",
        "translate": "example.tooltip.diamond",
        "color": "aqua",
        "bold": true
      },
      {
        "type": "progress",
        "progress": 0.75,
        "width": 100,
        "label": "75%",
        "labelAlign": "right"
      }
    ]
  }
}
```

翻译内容放在 DataTip JSON 外部，例如写入 `assets/example/lang/zh_cn.json`：

```json
{
  "example.tooltip.diamond": "一颗闪亮的钻石"
}
```

修改资源后可以使用 `F3 + T` 重载资源包。

## 原版 Tooltip 集成

DataTip 接入 Minecraft/NeoForge 的 Tooltip 流程，而不是替换原版 Tooltip：

- Minecraft 负责收集 Tooltip 组件、为普通文本换行、选择鼠标旁的显示位置，并绘制背景和边框。
- DataTip 使用与实际渲染相同的可用宽度准备和测量内容。
- `max_width > 0` 会传入 Tooltip 收集事件，使原版文本与 DataTip 内容共用配置宽度。
- `max_width = 0` 时先保留内容自然宽度，再由原版屏幕适配规则限制；若实际可用宽度发生变化，文本会按最终宽度重新测量和换行。
- 高度受物理屏幕视口限制，计算时包含原版背景外扩、边距和普通 Tooltip 组件占用的高度。
- 内容高于视口时保留完整语义布局，只在可见的 DataTip 区域内滚动，不会让背景无限超出屏幕。
- 未匹配整体主题时保留原版背景和边框。

方块和实体通过准备后的 DataTip 绘制命令路径直接渲染，并使用有作用域的渲染状态和物理剪裁。文本与其他 2D
节点使用同一份测量布局，因此测量、剪裁与绘制的边界一致。

### 键位

两个操作都注册在 Minecraft 控制设置的 DataTip 分类中，可以由玩家重新绑定：

| 操作              | 默认键位 | 用途                                       |
|-------------------|----------|--------------------------------------------|
| 显示详细提示      | 左 Shift | 显示带有 `"shift": true` 的节点            |
| 滚动 Tooltip 内容 | 左 Ctrl  | Tooltip 超出视口时，按住该键并滚动鼠标滚轮 |

滚动提示中的 `%s` 会替换为当前真实绑定的键名，并非写死为 Ctrl。即使多个节点被折叠，一个 Tooltip 也只显示一条合并后的 Shift
提示。切换 Shift 内容时会保留当前滚动会话，不会直接跳回顶部。

## 条目属性

物品选择器对应的对象既是根内容节点，也是该条目的定义。

| 属性            | 默认值         | 说明                                                           |
|-----------------|----------------|----------------------------------------------------------------|
| `type`          | 现代 JSON 必填 | 根内容类型                                                     |
| `prepend`       | `false`        | 默认在正文后、物品 ID 和模组来源前插入，设为 true 时紧跟物品名 |
| `shift`         | `false`        | 在“显示详细提示”键按下前，仅折叠当前节点及其子树               |
| `conditions`    | `{}`           | 当前节点必须全部通过的条件                                     |
| `showShiftHint` | `true`         | 是否为此条目显示 Shift 提示                                    |
| `shiftHint`     | 未设置         | 用完整 DataTip 节点替换合并后的 Shift 提示                     |
| `scrollHint`    | 未设置         | 用完整 DataTip 节点替换溢出时的滚动提示                        |

`shift` 和 `conditions` 都是通用修饰符，因此也可以用于任意嵌套节点，并非只能写在根节点。

自定义提示仍位于普通 DataTip 内容之后；可直接使用 `divider`、容器、`cycle_text` 等节点。需要显示真实绑定键名时，
在提示的文本节点中使用 `{"keybind": "key.datatip.show_tip"}` 或
`{"keybind": "key.datatip.scroll_tooltip"}`，不要写死 Shift/Ctrl。配置中的提示颜色只作用于自动生成的默认提示；
自定义节点自身的 `color`、格式和动画设置优先。

```json
{
  "minecraft:diamond": {
    "type": "vbox",
    "gap": 2,
    "children": [
      {
        "type": "text",
        "text": "普通内容"
      },
      {
        "type": "text",
        "text": "详细内容",
        "shift": true
      }
    ],
    "shiftHint": {
      "type": "vbox",
      "gap": 1,
      "children": [
        {
          "type": "divider",
          "color": "aqua"
        },
        {
          "type": "text",
          "translate": "tooltip.datatip.hold_shift",
          "with": [
            {
              "keybind": "key.datatip.show_tip"
            }
          ]
        }
      ]
    },
    "scrollHint": {
      "type": "vbox",
      "gap": 1,
      "children": [
        {
          "type": "divider",
          "style": "dashed",
          "color": "gray"
        },
        {
          "type": "text",
          "translate": "tooltip.datatip.scroll_hint",
          "with": [
            {
              "keybind": "key.datatip.scroll_tooltip"
            }
          ],
          "color": "yellow",
          "italic": true
        }
      ]
    }
  }
}
```

## 通用修饰符

所有内置内容类型都支持同一组通用修饰符。

| 属性                                                     | 默认值    | 说明                                                                                     |
|----------------------------------------------------------|-----------|------------------------------------------------------------------------------------------|
| `offsetX`、`offsetY`                                     | `0`       | 布局完成后的有符号 64 位 XY 位移                                                         |
| `offsetZ`                                                | `0`       | 同一父节点内的有符号 64 位图层顺序                                                       |
| `selfAlignX`                                             | `inherit` | `inherit`、`left`、`center`、`right`；`selfAlign` 是别名                                 |
| `selfAlignY`                                             | `inherit` | `inherit`、`top`、`center`、`bottom`                                                     |
| `margin`                                                 | `0`       | 同时设置四个方向的外边距                                                                 |
| `marginTop`、`marginRight`、`marginBottom`、`marginLeft` | `margin`  | 各方向的有符号 64 位外边距                                                               |
| `constraints`                                            | 无        | 可包含 `width`、`height`、`minWidth`、`minHeight`、`maxWidth`、`maxHeight`；值不得为负数 |
| `scale`                                                  | `1`       | 等比缩放简写                                                                             |
| `scaleX`、`scaleY`                                       | `scale`   | 各轴正数缩放                                                                             |
| `rotation`                                               | `0`       | 有限的旋转角度，单位为度                                                                 |
| `pivotX`、`pivotY`                                       | `0.5`     | `0` 到 `1` 的变换中心                                                                    |
| `opacity`                                                | `1`       | `0` 到 `1` 的不透明度                                                                    |
| `visible`                                                | `true`    | 为 `false` 时隐藏当前节点                                                                |
| `overflow`                                               | `none`    | `none`、`wrap`、`scale_down`（也接受 `scale-down`）或 `clip`                             |
| `shift`                                                  | `false`   | 仅在配置的详情键按下时显示当前节点                                                       |
| `conditions`                                             | `{}`      | 必须全部通过的条件                                                                       |

当内容类型自身也使用 `width` 或 `height` 时，应显式使用 `constraints` 对象：

```json
{
  "type": "text",
  "text": "可以移动和变换的文本",
  "offsetX": 8,
  "offsetY": -3,
  "offsetZ": 20,
  "selfAlignX": "center",
  "margin": 2,
  "constraints": {"minWidth": 80, "maxWidth": 160},
  "scaleX": 1.1,
  "scaleY": 1.1,
  "rotation": -4,
  "pivotX": 0.5,
  "pivotY": 0.5,
  "opacity": 0.9,
  "overflow": "wrap"
}
```

实际处理顺序是：自然尺寸测量 → 尺寸约束 → 父布局对齐 → 外边距 → 中心点/缩放/旋转 → XY 位移 → 局部 Z 顺序 → overflow
与视口剪裁。

### 通用动画

所有节点和主题的组件样式都支持 `animation`。同一次悬停中的节点共用时间轴，重新布局时保持播放进度。动画只改变绘制，周围组件保持原位。超出
Tooltip 视口的部分会被裁剪，移动或旋转时可用外边距预留空间。

- `duration` 是单程秒数，默认 0.3。`delay` 默认 0 秒，等待期间保持起始状态。
- `from` 和 `to` 分别定义起点和终点。两端独立设置，缺省偏移和旋转为 0，缩放和不透明度为 1。支持 `offsetX`、`offsetY`、`scale`、
  `scaleX`、`scaleY`、`rotation` 和 `opacity`。旋转使用角度，缩放必须大于 0。动画使用节点的 `pivotX`、`pivotY`，透明度与节点及父级相乘。
- `easing` 控制变速。可选 `linear` 匀速、`ease_in` 先慢后快、`ease_out` 先快后慢（默认）、`ease_in_out` 两端慢中间快。
- `repeat` 默认 `once`，结束后保持终点。`loop` 每次从头播放，`ping_pong` 在两端往返，完整往返需要两倍单程时间。

`animation.keyframes` 可以替代 `from` 和 `to`。至少两帧，`at` 从 0 严格递增到
1，表示单程时间的比例。每帧独立设置位移、缩放、角度与透明度，未写的属性使用默认值。每帧的 `easing` 控制到下一帧的速度，省略时沿用动画设置。

### 布局调试

`/datatip debug_layout` 切换客户端边界显示。也可指定 `bounds`、`details` 或 `off`
。绿色表示视口，青色表示容器分配的区域，黄色表示绘制命令的包围框，红色表示发生裁剪。详情模式每次只高亮一个区域。保持鼠标悬停，按住
Alt 并滚动滚轮切换。独立面板显示相对坐标、像素尺寸，以及占位序号与局部 Z 值或绘制顺序与命令名。旋转节点显示轴对齐包围框。屏幕没有足够空位时只显示高亮框。

### Z 顺序与真实重叠

`offsetZ` 是当前父节点内兄弟节点的局部绘制顺序，不是世界坐标。数值较小的先绘制，较大的后绘制；数值相同则保持 JSON
中的原始顺序。实体、方块和物品命令在自身绘制期间保留正常的三维深度，命令结束时再隔离这段深度，因此后绘制且
`offsetZ` 更高的文本和其他二维内容不会被较低层模型遮挡。子节点仍不能越过祖先命令组。

需要多个节点共用同一 XY 区域时使用 `stack`。Z 顺序只会改变真正发生重叠的内容：

```json
{
  "type": "stack",
  "padding": 2,
  "horizontalAlign": "center",
  "verticalAlign": "center",
  "children": [
    {"type": "entity", "entity": "minecraft:pig", "size": 68, "offsetZ": -10},
    {"type": "text", "text": "位于猪模型之上的文本", "color": "gold", "bold": true, "offsetZ": 10}
  ]
}
```

## 内置内容类型

| 类型         | 用途                           |
|--------------|--------------------------------|
| `text`       | 字面文本、语言映射或翻译键文本 |
| `cycle_text` | 整段文本按调色板循环变色       |
| `spacer`     | 固定或弹性间距                 |
| `divider`    | 实线、虚线或点线分隔符         |
| `item`       | 物品堆图标                     |
| `atlas`      | 来自纹理、方块或物品的平面纹理 |
| `block`      | 旋转的 3D 方块模型             |
| `entity`     | 旋转的 3D 实体模型             |
| `progress`   | 带样式的进度条                 |
| `vbox`       | 垂直子节点布局                 |
| `hbox`       | 水平子节点布局                 |
| `grid`       | 二维网格、跨行跨列和自动排布   |
| `stack`      | 共用 XY 区域的叠放布局         |
| `carousel`   | 定时切换的帧容器               |
| `switch`     | 选择首个条件成立的组件         |
| `typewriter` | 逐字显示动画                   |
| `image`      | 纹理中的 UV 区域               |
| `chart`      | 柱状图、折线图或饼图           |

### 文本与本地化

`text` 与 `cycle_text` 节点必须在 `text`、`translate` 和 `keybind` 中三选一：

```json
{"type": "text", "text": "字面文本"}
```

```json
{
  "type": "text",
  "text": {
    "zh_cn": "中文内容",
    "en_us": "English content"
  }
}
```

```json
{"type": "text", "translate": "example.tooltip.key"}
```

```json
{
  "type": "text",
  "keybind": "key.datatip.show_tip"
}
```

语言映射只读取当前客户端语言；缺少当前语言时该节点不显示，不会混入 `en_us` 或映射第一项。翻译键使用普通 Minecraft
语言文件，因此可以在不修改 DataTip JSON 的情况下新增或替换翻译。`translate` 可通过 `with` 传入字符串、字面组件、
嵌套翻译组件或键位组件：

```json
{
  "type": "text",
  "translate": "tooltip.datatip.hold_shift",
  "with": [
    {
      "keybind": "key.datatip.show_tip"
    }
  ]
}
```

DataTip JSON 字符串和 `assets/<namespace>/lang/*.json` 的翻译值都支持 `\n` 显式换行；需要显示字面 `\n` 时写成
`\\n`。现代解析器不接受旧 `trans` 属性；旧格式转换器会将其改写为 `translate`。

| 文本属性                                        | 默认值     | 说明                                                  |
|-------------------------------------------------|------------|-------------------------------------------------------|
| `color`                                         | 配置默认值 | 命名颜色或 `#RRGGBB`                                  |
| `font`                                          | 原版字体   | 字体资源位置                                          |
| `shadow`                                        | `true`     | 字体阴影                                              |
| `align`                                         | `left`     | 在文本测量宽度内使用 `left`、`center` 或 `right` 对齐 |
| `lineHeight`                                    | 配置/原版  | 行高；配置值 `0` 表示原版字体高度                     |
| `maxWidth`                                      | `0`        | 可选的节点局部换行宽度                                |
| `bold`、`italic`、`underlined`、`strikethrough` | `false`    | 文本样式                                              |

可见的 `label` 和 `title` 属性可以使用字面字符串、语言映射、带样式的语言项或 `{"translate": "key"}`
。变量会在测量前解析，所以换行尺寸与最终绘制文本保持一致。

`cycle_text` 会让整段文本使用同一种当前颜色，并按数组顺序循环，不会逐字符生成彩虹：

```json
{
  "type": "cycle_text",
  "text": "整段循环变色",
  "colors": [
    "red",
    "#FFAA00",
    "yellow",
    "green",
    "aqua",
    "light_purple"
  ],
  "cycleSeconds": 3,
  "transition": "smooth",
  "phase": 0
}
```

`colors` 至少包含一种颜色；`cycleSeconds` 是完整循环耗时，`transition` 可为平滑插值的 `smooth` 或逐项切换的
`step`，`phase` 用于调整初始相位。颜色只在绘制时计算，不会每帧重新测量文本。

### 布局容器

| 类型    | 属性                                                                                                               | 默认值                                    |
|---------|--------------------------------------------------------------------------------------------------------------------|-------------------------------------------|
| `vbox`  | `children`、`gap`、`padding`、`align`（`left/center/right`）                                                       | `gap: 0`、`padding: 0`、`align: left`     |
| `hbox`  | `children`、`gap`、`equalWidth`、`columns`、`padding`、`align`（`top/center/bottom`）                              | `gap: 0`、`padding: 0`、`align: top`      |
| `grid`  | `children`、`columns`、`columnWidths`、`gap`、`rowGap`、`columnGap`、`padding`、`horizontalAlign`、`verticalAlign` | 默认一列、左上对齐，间距为 0              |
| `stack` | `children`、`padding`、`horizontalAlign`、`verticalAlign`                                                          | `padding: 0`，两个方向分别默认 `left/top` |

开启 `equalWidth` 后，HBox 按最宽的可见子项确定列宽，换行后各列仍然对齐。较窄的子项可用 `selfAlignX` 控制列内位置。默认关闭。

使用 `columns` 限制每行最多容纳的子项数。默认值 0 表示按可用宽度自动换行。与 `equalWidth`
一起使用可形成等宽网格，空间不足时会提前换行。需要两端对齐时，在两个子项之间放置 `fillWidth` 为 true 的 `spacer`
。关闭等宽模式后，同一行的弹性项平分剩余宽度。

容器尺寸由测量后的子节点、间距、内边距、外边距、尺寸约束和变换共同决定。偏移会移动视觉结果，同时仍会进入准备后的视口边界计算。

### 条件分支

`switch` 的 `cases` 是组件数组。按声明顺序选择首个 `conditions` 成立的组件。最后一个组件可以省略条件作为兜底。无匹配时不占空间。命中之后再处理可见性和
Shift 折叠。

### 二维网格

`grid` 的所有行共享列宽。只写 `columns` 时，各列按内容宽度排布。也可以直接指定 `columnWidths`，例如
`[32, "auto", "2fr", "1fr"]`。第一列宽 32 像素，第二列适应内容，最后两列按 2 比 1 分配剩余宽度。两项都写时，列数必须一致。列数范围为
1 到 256。受视口限制时，优先压缩内容列，必要时压缩固定列。分配列宽后会重新测量超宽的子项。

直接子节点用 `row` 和 `column` 一起指定位置，从 0 开始。省略位置时按行寻找第一个容得下的空位。`rowSpan` 和 `columnSpan`
默认均为 1。显式位置优先，重叠或超过列数会报错。隐藏的节点不参与排布。行高由内容决定，跨行内容所需的额外高度由各行分担。

`rowGap` 和 `columnGap` 分别覆盖 `gap`。子项用 `selfAlignX` 和 `selfAlignY` 覆盖网格的默认对齐。弹性列分配的是单元格宽度，普通组件保留自身尺寸。绘制依然遵循
`offsetZ` 与源顺序。

网格可设置 `cellBorder` 颜色绘制 1 像素边框，合并单元格只画外沿。`cellPadding` 控制边框内侧到内容的距离。默认无边框、内边距为
0。固定列宽包含边框和内边距。

### 组件标签

`item`、`block`、`entity`、`atlas`、`image` 和 `progress` 共用 `label`。标签可以是任意组件，拥有自己的主题、条件、样式和绑定。普通文本使用
`"label": {"type": "text", "text": "钻石", "color": "aqua"}`。物品和进度条还支持 `"label": {"type": "auto"}`
，分别显示物品名称和当前百分比。`auto` 只用于标签，可用 `color` 设置颜色。

进度条下方留 2 像素再显示标签，`labelAlign` 控制对齐。其余组件默认在主体右侧留 4 像素显示标签，空间不足时换行。外层面板、缩放和偏移作用于整个组合。可用
`showLabel: false` 或 `bindings.showLabel` 隐藏标签。

旧字符串、语言映射和翻译键会转换成文本子节点。原有的 `labelColor` 和 `bindings.labelColor` 会迁移到文本的 `color` 和
`bindings.color`。转换副本写入游戏目录下的 `datatip_converted`，保留原文件。Datagen 使用 `labeled(body, label)` 或
`autoLabeled(body)`。

### 视觉节点

| 类型     | 类型专属属性与默认值                                                                                                                                                   |
|----------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `item`   | `item: minecraft:air`、`count: 1`、`size: 16`、`showCount: true`、`showDurability: true`、`showLabel: false`、可选 `label`、`labelColor: #FFFFFF`                      |
| `atlas`  | 来源优先级 `texture` → `block` → `item`；`width: 16`、`height: width`，可选 `size` 会同时覆盖宽高，可选 `label`                                                        |
| `block`  | `block: minecraft:stone`、`size: 32`、`rotationSpeed: 0.5`、`autoRotate: true`、可选 `label`                                                                           |
| `entity` | `entity: minecraft:pig`、`size: 48`、`rotationSpeed: 1.0`、`autoRotate: true`、可选 `label`                                                                            |
| `image`  | `texture: minecraft:textures/gui/icons.png`、`width: 64`、`height: 64`、`u: 0`、`v: 0`、`textureWidth: width`、`textureHeight: height`；位置和最终节点缩放使用通用变换 |

`block` 与 `entity` 会保留声明的正方形布局尺寸，并计入旋转模型的视觉边界；它们只受最终物理 Tooltip 视口剪裁，不会被无关的中间矩形截断。

### 分隔符、间距与进度条

| 类型       | 属性与默认值                                                                                                                                                                                                                                                          |
|------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `spacer`   | 默认高度 4。指定正宽度或开启 `fillWidth` 时，默认高度为 0。可显式设置 `width` 和 `height`。                                                                                                                                                                           |
| `divider`  | `color: #555555`、`thickness: 1`、`width: 0`、`marginTop: 2`、`marginBottom: 2`、`style: solid`（`solid/dashed/dotted`）、`widthMode: fill`（`fill/fixed/centered`）                                                                                                  |
| `progress` | `progress: 0`、`width: 100`、`height: 8`、`colorFg: #55FF55`、`colorBg: #333333`、可选 `colorFgLight`/`colorBgDark`、`style: gradient`（`flat/gradient/segmented/animated`）、`showLabel: false`、可选 `label`、`animated: false`、`animSpeed: 2`、`labelAlign: left` |

### 轮播与打字机

```json
{
  "type": "carousel",
  "intervalSeconds": 3,
  "transition": "slide",
  "frames": [
    {"type": "text", "text": "第一帧"},
    {"type": "item", "item": "minecraft:diamond", "size": 24}
  ]
}
```

`carousel` 默认使用 `intervalSeconds: 3` 和 `transition: fade`；过渡类型为 `none`、`fade` 和 `slide`。

`typewriter` 的 `lines` 可以是普通数组，也可以是“语言代码到数组”的对象。不同语言的单行内容还可以写成带样式对象。默认值为
`charsPerSecond: 2`、`pauseSeconds: 1`、`loop: false`、`shadow: true`、`align: left`；同时支持文本颜色、字体、行高和样式属性。

`loop: true` 在持续悬停时循环播放。每行结束后等待 `pauseSeconds` 秒，末行结束后同样等待再从首行开始。`loop: false`
播放一次后保持完整文字。

### 图表

```json
{
  "type": "chart",
  "chartType": "bar",
  "width": 140,
  "height": 70,
  "title": {"translate": "example.chart.title"},
  "showLabels": true,
  "showValues": true,
  "entries": [
    {"label": "伤害", "value": 8, "color": "red"},
    {"label": "生命", "valueExpr": "{player_health}", "color": "green"}
  ]
}
```

`chartType` 可以是 `bar`、`line` 或 `pie`。默认值：`width: 100`、`height: 60`、`titleColor: #FFFFFF`、`labelColor: #AAAAAA`、
`valueColor: #FFFFFF`、`zeroLineColor: #888888`、`showLabels: true`、`showValues: true`。条目值可以是数字、数字字符串、变量或表达式。

## 变量与表达式

可见文本和数值表达式都可以使用花括号变量，例如 `"耐久：{durability}/{max_durability}"`。

| 分组   | 变量                                                                                                                                                                                              |
|--------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 物品   | `durability`、`max_durability`、`damage`、`count`、`item_name`、`item_id`、`durability_percent`、`enchantment_count`、`is_enchanted`、`rarity`、`max_stack_size`、`is_stackable`、`is_damageable` |
| 玩家   | `player_health`、`player_max_health`、`player_hunger`、`player_experience`、`player_x`、`player_y`、`player_z`                                                                                    |
| 世界   | `game_time`、`is_day`、`is_raining`、`is_thundering`                                                                                                                                              |
| 悬停   | `hover_ticks` 从当前悬停会话首次读取时开始计时，每秒约 20 tick。会话外返回 0。                                                                                                                    |
| 格式化 | `durability_bar`、`health_bar`                                                                                                                                                                    |
| 组件   | `{component:path}` 与 `{custom_data:path}`                                                                                                                                                        |

常见组件路径包括 `custom_name`、`item_name`、`lore`、`damage`、`max_damage`、`repair_cost`、`enchantments`、`unbreakable`、
`color`、`trim` 和 `custom_data`。

表达式支持算术、比较、布尔逻辑、括号和三元运算符。例如：

```text
{=durability_percent < 20}
{=player_health / player_max_health|percent:1}
{=is_raining && count >= 16}
{=is_enchanted ? 1 : 0}
```

使用 `{=表达式}` 输出运算结果。数字后缀 `|fixed:2` 保留两位小数，`|percent:1` 将比例乘以 100 并附加百分号，`|compact:1` 使用
K、M、B、T 缩写。小数位可选 0 到 9，默认 0。单位直接写在花括号后，如 `{player_health|fixed:1} HP`。

### 动态属性

在节点的 `bindings` 中填写不带外层花括号的表达式。普通属性提供静态回退值。主题的 `styles` 也可设置绑定，节点按字段覆盖继承值，使用
`"bindings": {}` 清空继承的绑定。

| 适用范围                | 可绑定字段                                                                                                         |
|-------------------------|--------------------------------------------------------------------------------------------------------------------|
| 所有节点                | `visible`、`offsetX`、`offsetY`、`offsetZ`、`scale`、`scaleX`、`scaleY`、`rotation`、`pivotX`、`pivotY`、`opacity` |
| 所有节点的外边距        | `margin`、`marginTop`、`marginRight`、`marginBottom`、`marginLeft`                                                 |
| `text`                  | `color`、`maxWidth`、`lineHeight`、`bold`、`italic`、`underlined`、`strikethrough`、`shadow`                       |
| `typewriter`            | `color`、`lineHeight`、`bold`、`italic`、`underlined`、`strikethrough`、`shadow`                                   |
| `cycle_text`            | `maxWidth`、`lineHeight`、`bold`、`italic`、`underlined`、`strikethrough`、`shadow`、`cycleSeconds`、`phase`       |
| `progress`              | `progress`、`width`、`height`、`colorFg`、`colorBg`、`showLabel`、`animSpeed`、`labelColor`                        |
| `item`                  | `size`、`showCount`、`showDurability`、`showLabel`、`labelColor`                                                   |
| `block`、`entity`       | `size`、`rotationSpeed`、`autoRotate`、`showLabel`                                                                 |
| `image`、`atlas`        | `width`、`height`、`showLabel`                                                                                     |
| `chart`                 | `width`、`height`、`showLabels`、`showValues`、`titleColor`、`labelColor`、`valueColor`、`zeroLineColor`           |
| `spacer`                | `width`、`height`、`fillWidth`                                                                                     |
| `divider`               | `color`、`thickness`、`width`                                                                                      |
| `hbox`、`vbox`、`stack` | 均支持 `padding`，前两者还支持 `gap`，仅 `hbox` 支持 `equalWidth` 和 `columns`                                     |
| `grid`                  | `padding`、`gap`、`rowGap`、`columnGap`                                                                            |

分隔线的 `width` 在 `fixed` 和 `centered` 模式生效。图片和图集的宽高绑定只改变显示尺寸，保留原始采样区域。用
`hover_ticks < 10 ? hover_ticks / 10.0 : 1` 绑定 `opacity` 可以实现约半秒的淡入。

布尔字段使用 `count > 1` 等表达式，进度使用 `player_health / player_max_health` 等 0 到 1 的比例，颜色可写成
`player_health < 6 ? '#FF5555' : '#55FF55'`。尺寸四舍五入到像素。隐藏节点不参与布局，`offsetZ` 仅影响同级顺序。

Java 扩展组件可实现 `BindableContent`，通过 `bindingKeys()` 声明专属字段，在 `bind(BindingValues)` 中返回本次布局使用的内容。Datagen
可通过 `ModifierOptions.bindings(Map)` 写入表达式。

## 条件

`conditions` 对象内的所有属性按 AND 组合。条件可以写在根节点或任意嵌套节点上。

`and` 和 `or` 接受非空条件对象数组，分别要求全部或至少一个分支成立。`not` 对一个非空条件对象取反。组合最多嵌套 64 层。
`expression` 接受布尔表达式，如 `count >= 16 && is_enchanted`。这些写法也适用于主题规则。

| 条件                               | 可接受的值                                          |
|------------------------------------|-----------------------------------------------------|
| `dimension`                        | 维度 ID                                             |
| `biome`                            | 生物群系 ID 或 ID 数组                              |
| `holding`                          | 物品 ID 或数组；检查主手和副手                      |
| `sneaking`、`creative`、`survival` | 布尔值                                              |
| `health`                           | 数字、比较字符串或百分比字符串                      |
| `hunger`、`experience`、`level`    | 数字或比较字符串                                    |
| `time`                             | 数字，或 `day`、`night`、`noon`、`midnight`         |
| `weather`                          | `clear`、`rain`、`thunder`                          |
| `light`                            | 数字/比较字符串，或 `dark`、`dim`、`bright`、`full` |
| `altitude`                         | 数字，或使用 `>`、`>=`、`<`、`<=` 的比较字符串      |
| `enchanted`                        | 布尔值                                              |
| `damage`                           | 允许的当前物品损伤值上限                            |
| `count`                            | 允许的物品堆数量下限                                |
| `component`                        | 必须存在的组件路径                                  |
| `custom_data`                      | 必须存在的路径字符串，或必须匹配的对象              |
| `item_tag`                         | 物品标签 ID                                         |

```json
{
  "type": "text",
  "text": "仅在物品损坏、生存模式且高度低于 64 时显示",
  "conditions": {
    "survival": true,
    "damage": 100,
    "altitude": "<64"
  }
}
```

无效或未知的条件值会安全地判定为不通过，不会意外显示节点。

## 颜色

颜色支持 `#RRGGBB` 或命名值：`black`、`dark_blue`、`dark_green`、`dark_aqua`、`dark_red`、`dark_purple`、`gold`、`gray`、
`dark_gray`、`blue`、`green`、`aqua`、`red`、`light_purple`、`yellow`、`white`、`pink`、`cyan`、`magenta`、`lime`、`brown`。同时接受
`orange`、`grey`、`dark_grey`、`light_blue`、`light_green`、`light_red` 别名。

配置颜色可直接选择 16 种原版聊天颜色：`BLACK`、`DARK_BLUE`、`DARK_GREEN`、`DARK_AQUA`、`DARK_RED`、
`DARK_PURPLE`、`GOLD`、`GRAY`、`DARK_GRAY`、`BLUE`、`GREEN`、`AQUA`、`RED`、`LIGHT_PURPLE`、`YELLOW`、
`WHITE`。选择 `CUSTOM` 时使用对应的自定义颜色值；自定义值支持 `#RRGGBB`、`#AARRGGBB`、`0xAARRGGBB`
或旧的有符号十进制 ARGB。

## 配置

通用配置文件位于 `config/datatip-common.toml`。

| 选项                      | 默认值      | 说明                                                   |
|---------------------------|-------------|--------------------------------------------------------|
| `enabled`                 | `true`      | 启用 DataTip 内容                                      |
| `default_color`           | `GRAY`      | 默认文本颜色预设；可选择原版颜色或 `CUSTOM`            |
| `default_color_value`     | `#FFAAAAAA` | `default_color = CUSTOM` 时使用的自定义颜色            |
| `default_line_height`     | `0`         | 默认行高；`0` 使用原版字体高度                         |
| `max_width`               | `0`         | Tooltip 宽度覆盖值；`0` 使用自然宽度和原版屏幕适配限制 |
| `shift_hint_color`        | `CUSTOM`    | 合并后的 Shift 提示颜色预设                            |
| `shift_hint_color_value`  | `#FF888888` | `shift_hint_color = CUSTOM` 时使用的自定义颜色         |
| `scroll_hint_color`       | `CUSTOM`    | 默认滚动提示颜色预设                                   |
| `scroll_hint_color_value` | `#FF888888` | `scroll_hint_color = CUSTOM` 时使用的自定义颜色        |

`max_width` 只是宽度覆盖值，并不允许 Tooltip 超出屏幕。原版负责最终定位，整体主题可以改变背景和边框。

`shift_hint_color*` 和 `scroll_hint_color*` 只设置自动生成的默认提示。条目提供 `shiftHint` 或 `scrollHint` 后，
该节点会使用自身的 `color`、格式以及 `cycle_text` 调色板。

在条目 JSON 中设置 `"showShiftHint": false` 即可隐藏该条目的 Shift 提示，仍可按键展开内容，默认值为 `true`
。隐藏提示的条目不会提供自定义提示或影响提示位置；其他匹配条目仍可显示合并提示。
包含 Shift 折叠内容的条目中，只要有条目设置了 `prepend: true`，合并提示（包括自定义 `shiftHint`）就紧跟物品名称显示，否则放在正文末尾、物品
ID 等高级提示和可识别的模组来源行之前。嵌套节点的
Shift 折叠内容也遵循此规则。

## JSON Schema

在游戏中执行客户端指令 `/datatip export_schema`，即可将三份 Schema 导出到游戏目录（通常为 `.minecraft/`）。建议在编辑器中按以下路径映射。

```text
datatip.schema.json        → assets/*/datatip/**/*.json
datatip.theme.schema.json  → assets/*/datatip_themes/**/*.json
datatip.theme_rules.schema.json → assets/*/datatip_theme_rules/**/*.json
```

Schema 为内置内容类型、通用修饰符、条件、本地化结构和物品选择器提供补全与校验。运行时允许顶层 `$schema` 属性并会忽略它。如果将
Schema 复制到资源包根目录，`assets/<namespace>/datatip/` 下的文件可以使用正确的相对路径引用它。

仓库中的 [datatip.schema.json](datatip.schema.json) 用于开发时校验。

## 旧格式转换

加载器会识别没有 `type` 的旧对象、原始值/数组形式以及旧的嵌套 `trans` 属性。它会先转换，再把转换结果交给正常的现代解析流程。

- 转换输出会把 `trans` 规范化为 `translate`。
- `shift`、`prepend` 和 `conditions` 会保留。
- 现代 JSON 应使用 `translate`；`trans` 不是现代格式的别名。
- 转换后的文件会写入 `.minecraft/datatip_converted/<resource-namespace>/<resource-path>.json` 供检查。

例如资源 `example:equipment/weapons` 会导出为：

```text
.minecraft/datatip_converted/example/equipment/weapons.json
```

## 生成完整示例

数据生成器是完整覆盖示例的权威来源。Windows 下运行：

```powershell
.\gradlew.bat runData
```

类 Unix 系统下运行：

```bash
./gradlew runData
```

它会生成：

```text
src/generated/resources/assets/minecraft/datatip/showcase.json
src/generated/resources/assets/minecraft/datatip/all_conditions.json
```

`showcase.json` 覆盖所有内置内容类型，以及布局、本地化、动画、叠放、翻译键、Shift 折叠、通用变换、约束、overflow 和视口压力场景。
`all_conditions.json` 覆盖所有内置条件及常见值形态。

## Java API

### 注册内容类型

```java
TipContentRegistry.registerParser("my_type",(json, context) ->{
String value = context.getString(json, "value", "");
    return new

MyTipContent(value);
});
```

内置解析器由 DataTip 注册。需要解析 JSON 节点时使用 `TipContentRegistry.parse(json, context)`。普通文字和打字机共享
`TextAppearance`，可以用 `textOptions()` 和 `typewriterOptions()` 按名称设置颜色、字体、对齐、行高和文字修饰。

### 添加或清理运行时内容

```java
var row = TipContentBuilder.hboxOptions()
        .gap(4)
        .equalWidth(true)
        .build(TipContentBuilder.text("Count"), TipContentBuilder.text("{count}"));
var entry = TipContentEntry.prepended(row)
        .when(Condition.expression("count > 1"));

TipRuntimeContentRegistry.

registerItem(Items.DIAMOND, entry);
TipRuntimeContentRegistry.

registerTag(ItemTags.PLANKS, entry);
```

`hboxOptions()`、`vboxOptions()`、`stackOptions()` 和 `carouselOptions()` 都能直接调用 `build(...)`。如果已设置
`children(...)` 或 `frames(...)`，则优先使用选项中的内容。用 `apply(source)` 修改已有布局时，未指定的属性沿用原值。

这里的 `Condition` 是 `ConditionChecker.Condition`。用 `allOf`、`anyOf` 和 `not` 组合判断，多次调用 `when` 会追加条件。使用
`withShiftHint`、`withoutShiftHint` 和 `withScrollHint` 设置提示。

运行时仍支持 `register("example:my_item", entry)`。用 `registerEntries(selector, entries)` 按顺序批量注册，用
`clearNamespace("example")` 清理该目标命名空间的注册项。Datagen 中调用 `TipContentBuilder.entry(entry)` 可将同一个内置组件条目写成
JSON。自定义组件可以实现 `JsonTipContent` 并在 `toJson()` 中返回包含 `type` 的对象。旧格式兼容仅限 JSON 读取和转换输出。Java
组件统一实现 `TipContent.prepare(context)`。

### 注册变量、条件和组件读取器

```java
VariableResolver.registerVariable("my_value",stack ->"42");

        ConditionChecker.

registerCondition(
    "my_condition",
            (value, stack, player, level) ->Boolean.TRUE.

equals(value)
);

        ComponentReaderRegistry.

register("my_component",reader);
```

`TipEventManager` 提供渲染前处理、变量解析和追加文字行三个监听入口。需要由 Java 生成 JSON 时，可以使用
`com.cooobird.datatip.datagen` 下的数据生成构建器。

## 完整 JSON 示例

下面的文件可以直接保存为 `assets/example/datatip/readme_showcase.json`。它演示了多种内置内容类型，以及翻译键、通用修饰符、Stack/Z
顺序和独立 Shift 折叠：

```json
{
  "minecraft:diamond": {
    "type": "vbox",
    "gap": 3,
    "padding": 2,
    "align": "center",
    "children": [
      {
        "type": "text",
        "translate": "example.tooltip.title",
        "color": "aqua",
        "bold": true,
        "selfAlignX": "center"
      },
      {
        "type": "divider",
        "style": "dashed",
        "widthMode": "fixed",
        "width": 150,
        "color": "dark_aqua"
      },
      {
        "type": "hbox",
        "gap": 6,
        "align": "center",
        "children": [
          {
            "type": "item",
            "item": "minecraft:diamond",
            "count": 8,
            "size": 24,
            "showCount": true
          },
          {
            "type": "progress",
            "progress": 0.75,
            "width": 110,
            "height": 8,
            "style": "gradient",
            "label": "75%",
            "labelAlign": "right"
          }
        ]
      },
      {
        "type": "stack",
        "padding": 3,
        "horizontalAlign": "center",
        "verticalAlign": "center",
        "children": [
          {
            "type": "block",
            "block": "minecraft:diamond_block",
            "size": 56,
            "rotationSpeed": 0.6,
            "offsetZ": -10
          },
          {
            "type": "text",
            "translate": "example.tooltip.foreground",
            "color": "yellow",
            "bold": true,
            "shadow": true,
            "offsetX": 4,
            "offsetY": -2,
            "offsetZ": 10
          }
        ]
      },
      {
        "type": "text",
        "translate": "example.tooltip.shift_detail",
        "color": "light_purple",
        "shift": true
      }
    ]
  },
  "minecraft:carrot_on_a_stick": {
    "type": "stack",
    "padding": 4,
    "horizontalAlign": "center",
    "verticalAlign": "bottom",
    "children": [
      {
        "type": "entity",
        "entity": "minecraft:pig",
        "size": 72,
        "rotationSpeed": 1.0,
        "autoRotate": true,
        "offsetZ": -5
      },
      {
        "type": "text",
        "text": {
          "zh_cn": "文字位于完整猪模型之上",
          "en_us": "Text above the complete pig model"
        },
        "color": "gold",
        "bold": true,
        "offsetY": -4,
        "offsetZ": 5
      }
    ]
  },
  "minecraft:clock": {
    "type": "carousel",
    "intervalSeconds": 3,
    "transition": "slide",
    "frames": [
      {
        "type": "atlas",
        "item": "minecraft:clock",
        "size": 32,
        "label": {"translate": "item.minecraft.clock"}
      },
      {
        "type": "image",
        "texture": "minecraft:textures/item/clock_00.png",
        "width": 32,
        "height": 32,
        "textureWidth": 32,
        "textureHeight": 32
      },
      {
        "type": "typewriter",
        "lines": {
          "zh_cn": ["轮播第三帧", "打字机文本"],
          "en_us": ["Carousel frame three", "Typewriter text"]
        },
        "charsPerSecond": 16,
        "pauseSeconds": 1,
        "loop": true,
        "color": "white",
        "align": "center"
      }
    ]
  },
  "minecraft:slime_ball": {
    "type": "vbox",
    "gap": 3,
    "children": [
      {"type": "spacer", "height": 4},
      {
        "type": "chart",
        "chartType": "bar",
        "width": 150,
        "height": 60,
        "title": {"translate": "example.tooltip.chart"},
        "showLabels": true,
        "showValues": true,
        "entries": [
          {"label": "A", "value": 3, "color": "red"},
          {"label": "B", "value": 7, "color": "green"},
          {"label": "C", "valueExpr": "{count}", "color": "blue"}
        ]
      }
    ]
  }
}
```

示例使用的翻译键可以分别放入 `assets/example/lang/en_us.json` 和 `assets/example/lang/zh_cn.json`。数据生成器输出的
`showcase.json` 仍然是完整压力测试的权威参考。

## 许可证

DataTip 使用 GNU Lesser General Public License 3.0。详见 [LICENSE](LICENSE)。

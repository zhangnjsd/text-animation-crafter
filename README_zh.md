# Text Animation Crafter

为 Minecraft 的 `text_display` 增加数据驱动的逐字动画。动画在客户端渲染，定义随实体同步并写入 NBT，不需要修改原版展示实体源码。

当前支持：

- 逐字渐入、渐出与打字机效果
- 按字素簇分组，避免拆散 emoji 与组合附加符号
- 位移、缩放、旋转
- 周期波形运动
- 逐字生成真实物品实体，翻滚落到方块表面后平躺，不反弹
- 正序、逆序、中心、两端和固定随机顺序
- 多种缓动函数
- 循环、往返、延迟与播放速度
- 资源包预设与实体内联 JSON

## 环境

- Minecraft 26.3
- Fabric Loader 0.20.1 或更高
- Fabric API
- Java 25

## 快速开始

创建一个展示实体：

```mcfunction
/summon text_display ~ ~ ~ {text:{text:"Hello Fabric",color:"gold"},billboard:"center",see_through:true,text_opacity:255}
```

Minecraft 26.3 的展示实体文本使用文本组件 NBT，不再把 JSON 字符串直接作为组件解析。多种样式可以使用组件列表：

```mcfunction
/summon text_display ~ ~ ~ {text:[{text:"Hello ",color:"gold"},{text:"Fabric",color:"aqua"}],billboard:"center"}
```

本模组仍兼容旧格式，例如 `text:'{"text":"Hello Fabric","color":"gold"}'`。

为最近的展示实体设置内置预设：

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:"fade_up"}
```

`text_animation` 是入场动画。再设置 `text_animation_exit`，可以在入场之后播放另一种效果：

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:"pop",text_animation_exit:"physics_fall"}
```

可用预设：

| 预设 | 效果 |
| --- | --- |
| `fade_up` | 逐字渐入并向上浮入 |
| `fade_out` | 保持后逐字渐隐 |
| `typewriter` | 逐字出现，结束时整体淡出 |
| `wave` | 上下波动并轻微摆动 |
| `pop` | 逐字弹入 |
| `spiral` | 逐字缩放、旋转并波动 |
| `physics_fall` | 逐字生成真实物品实体，翻滚落到下方方块上并平躺 |
| `roll_paper` | 逐字从上沿向下展开，结束时从右向左逐字卷起 |
| `burn_light` | 闪入时伴随光晕，光从左到右扫过后熄灭，结束时亮起光晕、膨胀后渐隐 |
| `crt_power` | 整段文字从一条亮线展开，结束时收成横线，再缩成一个点 |
| `channel_flip` | 闪白切入，结束时闪白后瞬间消失 |
| `static_noise` | 抖动闪烁着渐入，如同雪花屏，结束时抖动渐隐 |
| `67` | 整段文字带着晃动倾斜并回正，随后再次倾斜并淡出 |
| `67_swing` | 整段文字在两个倾斜之间来回摇摆并淡出 |

预设 ID 默认使用 `text-animation-crafter` 命名空间，也可以写成 `profile:fade_up` 或 `text-animation-crafter:fade_up`。

循环预设使用固定循环时长，并在需要时加入首尾淡入淡出，面向短文本。`stagger` 表示首个到末个字符的总延迟，因此 40 到 60 tick 才能形成清晰的逐字间隔。文本较长时，请增大 `duration` 或减小 `stagger`，使每个字素簇都能在循环重新开始前完成动画。`physics_fall` 只播放一次，落下的字符会在地面保留 `lifetime` tick，随后使用 `fade` tick 淡出。

清除动画：

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:"",text_animation_exit:""}
```

## 实体内联定义

`text_animation` 是以 `{` 开头的 JSON 字符串时，会直接解析为动画定义。SNBT 中可以用单引号包住 JSON：

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:'{"version":1,"duration":120,"loop":true,"tracks":[{"type":"fade","duration":20,"stagger":40,"from":0,"to":1,"easing":"out_cubic"}]}'}
```

`text_animation_exit` 同样接受预设 ID 与内联 JSON。

## 入场与出场动画

`text_animation` 与 `text_animation_exit` 是两份独立的定义，播放前会合并为一条时间轴，因此入场与出场可以使用不同的效果。规则如下：

- 每条轨道都有可选字段 `role`，取值为 `enter`（别名 `in`）、`exit`（别名 `out`）或 `both`（默认）。`enter` 只在 `text_animation` 中播放，`exit` 只在 `text_animation_exit` 中播放，`both` 两者都播放。
- 入场从自身第一条 `enter` 或 `both` 轨道开始。出场在入场结束后开始，再叠加出场定义的 `delay`。
- 合并后的时间轴沿用入场定义的 `delay`、`speed` 与 `loop`。出场定义的 `speed`、`loop` 与 `ping_pong` 被忽略，合并后的时间轴不会往返播放。
- 出场叠加在入场留下的状态之上。若入场轨道结束时没有回到静止位置，例如 `translate` 到 `[0, 5, 0]`，出场期间文字会保持在那里。
- 出场总是从可见的静止文字开始：合并时间轴的入场部分在出场部分开始前结束，并且出场不会让字符重新实体化。
- 两份定义合计只允许一条 `physics_fall` 轨道，因此两份定义都含有该轨道时无法合并。它属于出场：此时字符已经可见，`materialize` 被忽略。
- 两个字段都设置时，角色与所在字段不符的轨道会被丢弃。只设置入场时，该定义的所有轨道都会播放，这正是预设能够循环的原因。只设置出场时，只播放它的 `exit` 与 `both` 轨道，因为文字已经在屏幕上，入场轨道会在出场开始的瞬间把文字重新隐藏。只设置出场时沿用出场定义自身的 `delay`、`speed`、`loop` 与 `ping_pong`。
- 若某份定义在它被使用的角色下没有任何轨道，则它的全部轨道照常播放，因此 `text_animation: physics_fall` 在设置了出场动画时仍然会下落，`text_animation_exit: wave` 仍然会波动。若希望某个角色保持静止，请自行编写定义。
- 含 `physics_fall` 轨道的合并时间轴会比最后一次释放多出 1 tick，因此循环播放时最后一个字符也会被释放。
- `wave` 没有出场效果：作为 `text_animation_exit` 时它只会波动，文字保持可见。`physics_fall` 作为 `text_animation` 时会让字符落下，并使 `text_animation_exit` 失效，因此请把它放在 `text_animation_exit`，通常配合一个入场预设。

内置预设已标注轨道角色，同一个预设既可以整体使用，也可以只取入场或出场部分：

| 预设 | 入场轨道 | 出场轨道 |
| --- | --- | --- |
| `fade_up` | 渐入并上浮 | 渐隐 |
| `fade_out` | 渐入 | 渐隐 |
| `typewriter` | 逐字出现 | 渐隐 |
| `pop` | 弹入 | 渐隐 |
| `spiral` | 渐入并缩放 | 渐隐；旋转与波动在两个角色中都播放 |
| `wave` | 波动 | 波动，文字保持可见 |
| `physics_fall` | 无；单独使用时会下落 | 逐字生成物品实体落下 |
| `roll_paper` | 从上沿向下展开 | 逐字卷起并渐隐 |
| `burn_light` | 闪入并扫光 | 光晕亮起、膨胀后渐隐 |
| `crt_power` | 从横线展开 | 收成横线再缩成点 |
| `channel_flip` | 闪白切入 | 闪白后消失 |
| `static_noise` | 抖动渐入 | 抖动渐隐 |
| `67` | 淡入，并带着晃动倾斜直至回正 | 带着晃动倾斜直至回正，然后淡出 |
| `67_swing` | 淡入 | 在两个倾斜之间摇摆并淡出；摇摆轨道在两种角色下都播放 |

只取预设的一部分时，把它的 JSON 复制为内联定义，保留需要的轨道即可。

## 命令方块测试布置

使用 1 个脉冲命令方块和 8 个连锁命令方块。所有连锁方块应朝同一方向，并设置为“始终启用”。

脉冲命令方块：

```mcfunction
/kill @e[type=text_display,tag=tac_test]
```

| 连锁方块 | 命令 |
| --- | --- |
| 1 | `/summon text_display ~ ~2 ~ {text:{text:"Fade Up",color:"gold"},billboard:"center",alignment:"center",see_through:true,text_opacity:255,background:0,default_background:0b,text_animation:"fade_up",Tags:["tac_test"]}` |
| 2 | `/summon text_display ~ ~2 ~ {text:{text:"Fade Out",color:"red"},billboard:"center",alignment:"center",see_through:true,text_opacity:255,background:0,default_background:0b,text_animation:"fade_out",Tags:["tac_test"]}` |
| 3 | `/summon text_display ~ ~2 ~ {text:{text:"Typewriter",color:"green"},billboard:"center",alignment:"center",see_through:true,text_opacity:255,background:0,default_background:0b,text_animation:"typewriter",Tags:["tac_test"]}` |
| 4 | `/summon text_display ~ ~2 ~ {text:{text:"Wave",color:"aqua"},billboard:"center",alignment:"center",see_through:true,text_opacity:255,background:0,default_background:0b,text_animation:"wave",Tags:["tac_test"]}` |
| 5 | `/summon text_display ~ ~2 ~ {text:{text:"Pop",color:"yellow"},billboard:"center",alignment:"center",see_through:true,text_opacity:255,background:0,default_background:0b,text_animation:"pop",Tags:["tac_test"]}` |
| 6 | `/summon text_display ~ ~2 ~ {text:{text:"Spiral",color:"light_purple"},billboard:"center",alignment:"center",see_through:true,text_opacity:255,background:0,default_background:0b,text_animation:"spiral",Tags:["tac_test"]}` |
| 7 | `/summon text_display ~ ~2 ~ {text:{text:"Physics Fall",color:"white"},billboard:"center",alignment:"center",see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"physics_fall",Tags:["tac_test"]}` |
| 8 | `/summon text_display ~ ~2 ~ {text:{text:"Pop Then Fall",color:"gold"},billboard:"center",alignment:"center",see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"pop",text_animation_exit:"physics_fall",Tags:["tac_test"]}` |

测试命令关闭了展示实体背景，便于判断文字移动时是否真的发生亮度变化。物理落下示例关闭 `see_through`，使下落的字符被方块遮挡。

覆盖全部功能的完整测试集见 [docs/command-block-test-sets_zh.md](docs/command-block-test-sets_zh.md)，英文版位于 [docs/command-block-test-sets.md](docs/command-block-test-sets.md)。该文件包含 12 组共 108 个连锁命令，覆盖全部预设、入场与出场组合、内联定义、每种轨道类型、缓动、字符顺序、时间控制与物理落下参数。`CommandBlockSetsTest` 会逐条校验英文版中的命令。

## 数据格式

顶层字段：

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `version` | 整数 | `1` | 当前仅支持 `1` |
| `duration` | 数字 | 必填 | 一次播放的时长，单位为 tick，20 tick 为 1 秒 |
| `delay` | 数字 | `0` | 播放前延迟，单位为 tick |
| `speed` | 数字 | `1` | 播放速度，必须大于 0 |
| `loop` | 布尔 | `false` | 是否循环 |
| `ping_pong` | 布尔 | `false` | 是否往返播放，启用后会自动循环 |
| `tracks` | 数组 | 必填 | 至少一个动画轨道 |

所有轨道共享以下字段：

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `type` | 字符串 | 必填 | `fade`、`translate`、`scale`、`rotate`、`wave`、`glow`、`physics_fall` 或 `67` |
| `start` | 数字 | `0` | 轨道开始时间，单位为 tick |
| `duration` | 数字 | 顶层时长 | 轨道持续时间 |
| `stagger` | 数字 | `0` | 第一个字符到最后一个字符的总延迟 |
| `order` | 字符串 | `forward` | 字符播放顺序 |
| `easing` | 字符串 | `linear` | 缓动函数 |
| `role` | 字符串 | `both` | `enter`（别名 `in`）、`exit`（别名 `out`）或 `both`，见[入场与出场动画](#入场与出场动画) |

`order` 可选值：

- `forward`：从左到右、从上到下
- `reverse`：从后到前
- `center`：从中间向两端
- `edges`：从两端向中间
- `random`：按字符索引生成稳定随机顺序

字符延迟按 `stagger × orderWeight` 计算。`stagger` 是整段文本首尾字符的延迟差，不是每个字符固定增加的 tick 数。

同一条入场里，位移、缩放、旋转、光晕轨道要与淡入轨道使用相同的 `stagger` 和 `order`。否则淡入会先让字符可见，而另一条轨道还停在起始值上，字符就会以缩小、偏移或环绕光晕的姿态停留一段时间。内置预设都遵守这条规则。

### 透明度

```json
{
	"type": "fade",
	"start": 0,
	"duration": 5,
	"stagger": 2,
	"from": 0,
	"to": 1
}
```

`from` 与 `to` 的取值范围为 `0` 到 `1`。多个 `fade` 轨道会相乘，实体自身的 `text_opacity` 也会参与相乘。

### 位移

```json
{
	"type": "translate",
	"from": [0, 2, 0],
	"to": [0, 0, 0],
	"duration": 5,
	"easing": "out_cubic"
}
```

三个分量分别为字体坐标系中的 X、Y、Z，其中 Y 正方向向下。多个位移轨道会相加。

### 缩放

```json
{
	"type": "scale",
	"from": 0,
	"to": 1.15,
	"duration": 5,
	"easing": "out_back"
}
```

可以使用单个数字，也可以使用 `[x, y, z]`。多个缩放轨道会相乘。

`pivot` 是缩放时保持不动的点，以字符中心为原点的字体坐标 `[x, y]`，Y 正方向向下。`[0, -5]` 约为字符上沿，配合 `"from": [1, 0.05, 1]` 时，字符会从上沿向下展开。

`scope` 可选 `glyph` 或 `text`，默认为 `glyph`。`text` 使整段文字一起缩放：每个字符都会缩放，并朝文字中心靠拢，因此 `[1, 0.06, 1]` 会将整段文字压成一条横线，`[0.01, 1, 1]` 会将文字收成一个点。

### 光晕

```json
{
	"type": "glow",
	"from": 1,
	"to": 0,
	"duration": 12,
	"radius": 0.45
}
```

`from` 与 `to` 的取值范围为 `0` 到 `1`，表示光晕强度。多个 `glow` 轨道的强度相加，上限为 `1`。`radius` 是光晕相对字符的大小，默认为 `0.3`，上限为 `2`。

光晕由字符的几层放大副本叠成，颜色与字符一致，没有阴影。它随字符的透明度一起淡出，字符不可见时不会单独留下光晕。

### 旋转

```json
{
	"type": "rotate",
	"from": [0, 0, 0],
	"to": [0, 360, 0],
	"duration": 40,
	"easing": "linear"
}
```

三个分量分别为 X、Y、Z 轴角度，单位为度。多个旋转轨道会相加。

### 波形

```json
{
	"type": "wave",
	"property": "translate",
	"start": 0,
	"duration": 40,
	"amplitude": [0, 1.5, 0],
	"frequency": 2,
	"phase": 0
}
```

`property` 可选 `translate`、`scale`、`rotate` 或 `opacity`。`frequency` 是轨道时长内的周期数，`phase` 是周期相位，范围为 0 到 1。波形只在该轨道的时间范围内生效。轨道结束时变换会直接归零，因此选择 `frequency` 和 `phase` 时需要考虑这个边界。

### 67

```json
{
	"type": "67",
	"mode": "swing",
	"start": 0,
	"duration": 36,
	"direction": [0, 1, 0],
	"axis": [1, 0],
	"anchor": [-10, 0],
	"stretch": [0.5, 0, 0],
	"from": -0.14,
	"to": 0.14,
	"frequency": 2
}
```

`67` 轨道把整段文字当作一个整体移动，就像木板绕支点摆动：每个点沿 `direction` 滑动的距离，等于它沿 `axis` 到支点的距离。默认情况下文字只倾斜不拉伸，面积保持不变。`direction` 是字体空间中的单位向量，Y 轴正方向朝下，默认 `[0, 1, 0]`。`axis` 位于文字所在平面内，默认取平面内与 `direction` 垂直的方向，不能与 `direction` 平行。`anchor` 以字体像素为单位，把支点从文字中心移开。`stretch` 让文字随倾斜一起变形：倾斜度每增加 1，文字沿自身坐标轴的伸长比例就增加对应的数值，合计为 `1 + stretch × 倾斜度`，支点保持不动。`stretch` 可以写一个数（三个轴同时变化）或三个数（X 向右、Y 向下、Z 向前），默认 `0`。倾斜度为负时文字随之缩短。展示实体的背景保持原位。`stagger` 与 `order` 不起作用，因为文字是整体移动的。

`mode` 可选 `transition` 或 `swing`：

- `transition`（默认）从倾斜度 `from` 过渡到 `to`，并遵循 `easing`。`spring` 会叠加振幅为该值的晃动，在轨道内晃动 `frequency` 次，并在过渡结束前被 `decay` 曲线（默认 `out_quad`）衰减到零。轨道结束后文字停在 `to`。
- `swing` 在轨道持续期间在倾斜度 `from` 与 `to` 之间来回摇摆，共摇摆 `frequency` 次，并从周期的 `phase` 处开始。当 `from` 与 `to` 互为相反数且 `phase` 为 `0` 时，文字在轨道两端都是端正的。`spring` 与 `decay` 不适用于摇摆。

多个 `67` 轨道按书写顺序依次叠加。

### 物理落下

```json
{
	"type": "physics_fall",
	"stagger": 10,
	"hold": 20,
	"detach": 8,
	"drop": 18,
	"lifetime": 60,
	"fade": 12,
	"initial_velocity": 0,
	"drift": [0.03, 0, 0.01],
	"spin": [10, 0, 0],
	"jitter": 1,
	"materialize": {
		"duration": 6,
		"from_scale": 0.4,
		"to_scale": 1,
		"from_opacity": 0,
		"to_opacity": 1
	}
}
```

每个字素簇依次经历四个阶段：先以文本方式实体化，再原地展示 `hold` tick，然后用 `detach` tick 松脱，最后在脱落瞬间生成真实的物品实体。重力、方块碰撞与落地全部由原版实体负责，因此字符会落在第一个碰到的方块上并平躺；原版物品实体落地时的竖直反弹已被抑制。圆形物品阴影已移除，因为扁平字符不会投出这种阴影。

物品实体会继承脱落瞬间的文本姿态，包括松脱阶段的倾斜，以及仍在播放的其他轨道留下的旋转与缩放，因此两者之间不会出现跳变。实体真正生成之前，字符仍以文本方式绘制，从而掩盖生成所需的 1 tick。字符按文字原本所在的位置逐个生成，落地保留 `lifetime` tick 后，随后使用 `fade` tick 淡出并移除。上一轮循环遗留的生成请求会被丢弃，因此循环动画不会因过期请求而缺少字符。

每个字符在脱落时都会抽到一份自己的随机推力与翻滚速度，因此同一 tick 脱落的字符不会像一块整体那样移动。`jitter` 同时缩放这两项：设为 `1` 时，字符会获得最多 0.02 格每 tick、方向随机的水平速度，以及每个轴最多 3 度每 tick 的额外翻滚；设为 `0` 时恢复为完全一致的 `drift` 与 `spin`。扰动在脱落时抽取一次，字符在整个下落过程中保持自己的运动。

字符落地时，会在其覆盖范围上沿宽度取 5 个点、沿进深取 3 个点测量下方方块。只有与字符齐平的表面才算支撑，因此方块旁边更低的台阶撑不住它；采样点若起始于相邻的更高方块内部，也算被支撑。中心悬出边缘、中心线上 5 个采样点中超过 1 个悬空、或全部采样点中不足一半被支撑的字符，会朝无支撑的一侧翻滚、滑出方块，并贴着方块落向下方表面，随后重新测量一次；被支撑住的字符留在原地，并每 10 tick 重新测量一次。

这些下落字符是客户端实体，不会保存在世界中，也不随展示实体写入存档。移除动画、更换动画或离开该区域时，它们会被丢弃。

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `hold` | 数字 | `20` | 字符开始松脱之前，以文本方式原地展示的 tick 数 |
| `detach` | 数字 | `6` | 松脱阶段的 tick 数，期间字符倾斜并下沉，随后被释放 |
| `drop` | 数字 | `0` | 下落应当耗时的 tick 数；`0` 表示原版自由落体。正值会反解初速度，让字符在该 tick 数后落到下方方块；下方没有方块时回退为自由落体 |
| `lifetime` | 整数 | `120` | 字符落地后保持的 tick 数，之后开始淡出；必须大于 0 |
| `fade` | 数字 | `0` | 落地阶段末尾的淡出 tick 数，不能超过 `lifetime` |
| `initial_velocity` | 数字 | `0` | 初始竖直速度，单位为方块每 tick；正值会先向上运动。`drop` 反解下落时该值被忽略 |
| `drift` | `[x, y, z]` | `[0, 0, 0]` | 初始水平速度，单位为方块每 tick；Y 会叠加到竖直速度上 |
| `spin` | `[x, y, z]` | `[0, 0, 0]` | 下落时的翻滚速度，单位为度每 tick；字符躺平前逐渐衰减 |
| `jitter` | 数字 | `1` | 字符脱落时抽取的随机扰动强度；`0` 关闭，数值越大散得越开 |
| `materialize` | 对象 | 见下文 | 实体化的时间、缩放与透明度 |

`materialize` 默认从缩放 `0.2`、透明度 `0` 过渡到缩放 `1`、透明度 `1`，最长 10 tick，且不会超过 `hold + detach`。字段包括 `duration`、`from_scale`、`to_scale`、`from_opacity` 和 `to_opacity`。轨道 `duration` 默认为 `stagger + hold + detach`。旧的 `gravity`、`height`、`ground` 键仍可书写但会被忽略，下落已由物品实体接管。

### 缓动函数

支持以下标识符：

`linear`, `step`, `in_sine`, `out_sine`, `in_out_sine`, `in_quad`, `out_quad`, `in_out_quad`, `in_cubic`, `out_cubic`, `in_out_cubic`, `in_quart`, `out_quart`, `in_out_quart`, `in_expo`, `out_expo`, `in_out_expo`, `in_back`, `out_back`, `in_out_back`, `in_bounce`, `out_bounce`, `in_out_bounce`, `in_elastic`, `out_elastic`, `in_out_elastic`

## 资源包预设

将 JSON 文件放入：

```text
assets/<namespace>/text_animation/<path>.json
```

例如：

```text
assets/example/text_animation/title_reveal.json
```

然后设置：

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:"example:title_reveal"}
```

资源重载后预设会自动更新。单个预设解析失败只记录错误，不影响其他预设。

## 渲染说明

- 动画使用客户端游戏时间，暂停游戏时动画也会暂停。
- 数据变化会重新开始播放。资源预设首次变为可用时也会开始播放。
- 无 `text_animation`、空字符串、预设缺失或 JSON 无效时，展示实体按原版方式渲染。
- 保留原版字体样式、对齐、行宽、背景、阴影和穿透设置。<!-- no-ai-slop:ignore -->
- 含混淆字体的行会整行回退到原版渲染，避免随机字形宽度导致布局跳动。
- 动画不改变实体碰撞箱，也不会让服务端参与逐帧计算。

## 开发

```bash
./gradlew build
./gradlew test
```

测试覆盖 JSON 解析、时间轴、字符顺序、循环、往返、轨道组合、波形、物理落下、预设校验、循环边界和全部缓动函数的端点。

## 许可

本项目采用 CC0-1.0 许可。

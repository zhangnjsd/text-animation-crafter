# Text Animation Crafter

为 Minecraft 的 `text_display` 增加数据驱动的逐字动画。动画在客户端渲染，定义随实体同步并写入 NBT，不需要修改原版展示实体源码。

当前支持：

- 逐字渐入、渐出与打字机效果
- 按字素簇分组，避免拆散 emoji 与组合附加符号
- 位移、缩放、旋转
- 周期波形运动
- 逐字实体化与重力下落，落地后不反弹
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

可用预设：

| 预设 | 效果 |
| --- | --- |
| `fade_up` | 逐字渐入并向上浮入 |
| `fade_out` | 保持后逐字渐隐 |
| `typewriter` | 逐字出现，结束时整体淡出 |
| `wave` | 上下波动并轻微摆动 |
| `pop` | 逐字弹入 |
| `spiral` | 逐字缩放、旋转并波动 |
| `physics_fall` | 逐字实体化后受重力落下，带旋转且落地不反弹 |

预设 ID 默认使用 `text-animation-crafter` 命名空间，也可以写成 `profile:fade_up` 或 `text-animation-crafter:fade_up`。

内置预设使用固定循环时长，并在需要时加入首尾淡入淡出，面向短文本。`stagger` 表示首个到末个字符的总延迟，因此 40 到 60 tick 才能形成清晰的逐字间隔。文本较长时，请增大 `duration` 或减小 `stagger`，让每个字素簇都能在循环重新开始前完成动画。

清除动画：

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:""}
```

## 实体内联定义

`text_animation` 是以 `{` 开头的 JSON 字符串时，会直接解析为动画定义。SNBT 中可以用单引号包住 JSON：

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:'{"version":1,"duration":120,"loop":true,"tracks":[{"type":"fade","duration":20,"stagger":40,"from":0,"to":1,"easing":"out_cubic"}]}'}
```

## 命令方块测试布置

使用 1 个脉冲命令方块和 7 个连锁命令方块。所有连锁方块应朝同一方向，并设置为“始终启用”。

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
| 7 | `/summon text_display ~ ~2 ~ {text:{text:"Physics Fall",color:"white"},billboard:"center",alignment:"center",see_through:true,text_opacity:255,background:0,default_background:0b,text_animation:"physics_fall",Tags:["tac_test"]}` |

测试命令关闭了展示实体背景，便于判断文字移动时是否真的发生亮度变化。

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
| `type` | 字符串 | 必填 | `fade`、`translate`、`scale`、`rotate`、`wave` 或 `physics_fall` |
| `start` | 数字 | `0` | 轨道开始时间，单位为 tick |
| `duration` | 数字 | 顶层时长 | 轨道持续时间 |
| `stagger` | 数字 | `0` | 第一个字符到最后一个字符的总延迟 |
| `order` | 字符串 | `forward` | 字符播放顺序 |
| `easing` | 字符串 | `linear` | 缓动函数 |

`order` 可选值：

- `forward`：从左到右、从上到下
- `reverse`：从后到前
- `center`：从中间向两端
- `edges`：从两端向中间
- `random`：按字符索引生成稳定随机顺序

字符延迟按 `stagger × orderWeight` 计算。`stagger` 是整段文本首尾字符的延迟差，不是每个字符固定增加的 tick 数。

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

三个分量分别为字体坐标系中的 X、Y、Z。多个位移轨道会相加。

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

### 物理落下

```json
{
	"type": "physics_fall",
	"duration": 80,
	"stagger": 30,
	"gravity": 0.055,
	"initial_velocity": 0,
	"height": 18,
	"drift": [0.22, 0, 0.08],
	"spin": [4, 7, 12],
	"ground": 0,
	"materialize": {
		"duration": 12,
		"from_scale": 0.15,
		"to_scale": 1,
		"from_opacity": 0,
		"to_opacity": 1
	}
}
```

字符先在 `height` 高度实体化，然后受重力落向 `ground`。下落过程中保持水平漂移和旋转；碰到地面后位置与旋转立即停止，不反弹。

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `gravity` | 数字 | `0.08` | 向下的加速度，单位为字体单位每 tick 平方，必须大于 0 |
| `initial_velocity` | 数字 | `0` | 初始向下速度，单位为字体单位每 tick；负值会先向上运动 |
| `height` | 数字 | `18` | 相对 `ground` 的起始 Y 偏移 |
| `drift` | `[x, y, z]` | `[0, 0, 0]` | X、Z 为水平速度；Y 会叠加到初始垂直速度上 |
| `spin` | `[x, y, z]` | `[0, 0, 0]` | 旋转速度，单位为度每 tick |
| `ground` | 数字 | `0` | 字符停止时所在的 Y 偏移 |
| `materialize` | 对象 | 见下文 | 实体化的时间、缩放与透明度 |

`materialize` 默认用 10 tick 从缩放 `0.2`、透明度 `0` 过渡到缩放 `1`、透明度 `1`。字段包括 `duration`、`from_scale`、`to_scale`、`from_opacity` 和 `to_opacity`。轨道 `duration` 应足够覆盖实体化与下落过程。

### 缓动函数

支持以下标识符：

`linear`、`step`、`in_sine`、`out_sine`、`in_out_sine`、`in_quad`、`out_quad`、`in_out_quad`、`in_cubic`、`out_cubic`、`in_out_cubic`、`in_quart`、`out_quart`、`in_out_quart`、`in_expo`、`out_expo`、`in_out_expo`、`in_back`、`out_back`、`in_out_back`、`in_bounce`、`out_bounce`、`in_out_bounce`、`in_elastic`、`out_elastic`、`in_out_elastic`。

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
- 保留原版字体样式、对齐、行宽、背景、阴影和穿透设置。
- 含混淆字体的行会整行回退到原版渲染，避免随机字形宽度导致布局跳动。
- 动画不改变实体碰撞箱，也不会让服务端参与逐帧计算。

## 开发

```bash
./gradlew build
./gradlew test
```

测试覆盖 JSON 解析、时间轴、字符顺序、循环、往返、轨道组合、波形、物理落下、预设校验、循环边界和全部缓动函数的端点。

## 许可

CC0-1.0。

# Text Animation Crafter

English | [简体中文](./README_CN.md)

Adds data-driven, per-character animations to Minecraft's `text_display` entities. Animations are rendered on the client, with definitions synchronized with and saved to the entity's NBT. No changes to the vanilla display entity source are required.

Currently supported:

- Per-character fade-in, fade-out, and typewriter effects
- Grapheme-cluster grouping keeps emoji and combining marks together
- Translation, scaling, and rotation
- Periodic wave motion
- Per-character materialization into thin 3D glyphs that fall, land on block surfaces, and lie flat without bouncing
- Forward, reverse, center-out, edges-in, and fixed random ordering
- Multiple easing functions
- Looping, ping-pong playback, delay, and playback speed
- Resource pack presets and inline JSON on entities

## Requirements

- Minecraft 26.3
- Fabric Loader 0.20.1 or later
- Fabric API
- Java 25

## Quick Start

Create a display entity:

```mcfunction
/summon text_display ~ ~ ~ {text:{text:"Hello Fabric",color:"gold"},billboard:"center",see_through:true,text_opacity:255}
```

Minecraft 26.3 stores display text as a text-component NBT value, not as a JSON string. For multiple styles, use a component list:

```mcfunction
/summon text_display ~ ~ ~ {text:[{text:"Hello ",color:"gold"},{text:"Fabric",color:"aqua"}],billboard:"center"}
```

Legacy JSON strings such as `text:'{"text":"Hello Fabric","color":"gold"}'` are still accepted by this mod for compatibility.

Set a built-in preset on the nearest display entity:

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:"fade_up"}
```

Available presets:

| Preset | Effect |
| --- | --- |
| `fade_up` | Fades in character by character while floating upward |
| `fade_out` | Holds, then fades out character by character |
| `typewriter` | Reveals characters one by one, then fades out the whole text |
| `wave` | Moves up and down with a slight sway |
| `pop` | Pops in character by character |
| `spiral` | Scales, rotates, and waves each character |
| `physics_fall` | Drops each character as a real item entity that tumbles, lands on the block below, and lies flat |

Preset IDs use the `text-animation-crafter` namespace by default. You can also write them as `profile:fade_up` or `text-animation-crafter:fade_up`.

Looping built-in presets use fixed loop lengths, include boundary fades where needed, and are tuned for short text. Their `stagger` values use the total first-to-last delay, so 40 to 60 ticks produces clearly separated characters. For longer text, increase `duration` or reduce `stagger` so every grapheme cluster can finish its animation before the loop restarts. `physics_fall` plays once and leaves the dropped characters on the ground for `lifetime` ticks, then fades them out over `fade` ticks.

Clear the animation:

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:""}
```

## Inline Entity Definitions

If `text_animation` is a JSON string beginning with `{`, it is parsed directly as an animation definition. In SNBT, you can enclose the JSON in single quotes:

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:'{"version":1,"duration":120,"loop":true,"tracks":[{"type":"fade","duration":20,"stagger":40,"from":0,"to":1,"easing":"out_cubic"}]}'}
```

## Command Block Test Setup

Use one pulse command block followed by seven chain command blocks. All chain blocks should face the same direction and be set to **Always Active**.

Pulse command block:

```mcfunction
/kill @e[type=text_display,tag=tac_test]
```

| Chain block | Command |
| --- | --- |
| 1 | `/summon text_display ~ ~2 ~ {text:{text:"Fade Up",color:"gold"},billboard:"center",alignment:"center",see_through:true,text_opacity:255,background:0,default_background:0b,text_animation:"fade_up",Tags:["tac_test"]}` |
| 2 | `/summon text_display ~ ~2 ~ {text:{text:"Fade Out",color:"red"},billboard:"center",alignment:"center",see_through:true,text_opacity:255,background:0,default_background:0b,text_animation:"fade_out",Tags:["tac_test"]}` |
| 3 | `/summon text_display ~ ~2 ~ {text:{text:"Typewriter",color:"green"},billboard:"center",alignment:"center",see_through:true,text_opacity:255,background:0,default_background:0b,text_animation:"typewriter",Tags:["tac_test"]}` |
| 4 | `/summon text_display ~ ~2 ~ {text:{text:"Wave",color:"aqua"},billboard:"center",alignment:"center",see_through:true,text_opacity:255,background:0,default_background:0b,text_animation:"wave",Tags:["tac_test"]}` |
| 5 | `/summon text_display ~ ~2 ~ {text:{text:"Pop",color:"yellow"},billboard:"center",alignment:"center",see_through:true,text_opacity:255,background:0,default_background:0b,text_animation:"pop",Tags:["tac_test"]}` |
| 6 | `/summon text_display ~ ~2 ~ {text:{text:"Spiral",color:"light_purple"},billboard:"center",alignment:"center",see_through:true,text_opacity:255,background:0,default_background:0b,text_animation:"spiral",Tags:["tac_test"]}` |
| 7 | `/summon text_display ~ ~2 ~ {text:{text:"Physics Fall",color:"white"},billboard:"center",alignment:"center",see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"physics_fall",Tags:["tac_test"]}` |

The test commands disable display backgrounds so brightness changes caused by moving text over a background are easier to spot. The physics-fall example disables `see_through` so blocks occlude the falling characters.

## Data Format

Top-level fields:

| Field | Type | Default | Description |
| --- | --- | --- | --- |
| `version` | Integer | `1` | Only `1` is currently supported |
| `duration` | Number | Required | Duration of one playback, in ticks (20 ticks = 1 second) |
| `delay` | Number | `0` | Delay before playback, in ticks |
| `speed` | Number | `1` | Playback speed; must be greater than 0 |
| `loop` | Boolean | `false` | Whether to loop |
| `ping_pong` | Boolean | `false` | Whether to play back and forth; enables looping automatically |
| `tracks` | Array | Required | At least one animation track |

All tracks share these fields:

| Field | Type | Default | Description |
| --- | --- | --- | --- |
| `type` | String | Required | `fade`, `translate`, `scale`, `rotate`, `wave`, or `physics_fall` |
| `start` | Number | `0` | Track start time, in ticks |
| `duration` | Number | Top-level duration | Track duration |
| `stagger` | Number | `0` | Total delay from the first character to the last |
| `order` | String | `forward` | Character playback order |
| `easing` | String | `linear` | Easing function |

Available `order` values:

- `forward`: left to right, then top to bottom
- `reverse`: last to first
- `center`: center outward
- `edges`: edges inward
- `random`: stable random ordering generated from character indices

Character delay is calculated as `stagger × orderWeight`. `stagger` is the delay difference between the first and last characters in the text, not the number of ticks added for each character.

### Opacity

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

The values of `from` and `to` range from `0` to `1`. Multiple `fade` tracks are multiplied together, as is the entity's own `text_opacity`.

### Translation

```json
{
	"type": "translate",
	"from": [0, 2, 0],
	"to": [0, 0, 0],
	"duration": 5,
	"easing": "out_cubic"
}
```

The three components are X, Y, and Z in font coordinates, where positive Y points downward. Multiple translation tracks are added together.

### Scaling

```json
{
	"type": "scale",
	"from": 0,
	"to": 1.15,
	"duration": 5,
	"easing": "out_back"
}
```

You can use a single number or `[x, y, z]`. Multiple scaling tracks are multiplied together.

### Rotation

```json
{
	"type": "rotate",
	"from": [0, 0, 0],
	"to": [0, 360, 0],
	"duration": 40,
	"easing": "linear"
}
```

The three components are angles in degrees around the X, Y, and Z axes. Multiple rotation tracks are added together.

### Wave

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

`property` can be `translate`, `scale`, `rotate`, or `opacity`. `frequency` is the number of cycles over the track duration; `phase` is the cycle phase, in the range from 0 to 1. The wave is active only within the track's time range. The transform is cut back to zero at the track boundary, so choose `frequency` and `phase` with that boundary in mind.

### Physics Fall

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
	"materialize": {
		"duration": 6,
		"from_scale": 0.4,
		"to_scale": 1,
		"from_opacity": 0,
		"to_opacity": 1
	}
}
```

Every grapheme cluster goes through four phases: it materializes as text, stays in place for `hold` ticks, comes loose over `detach` ticks, and is then released as a real item entity. Gravity, block collision, and landing come from vanilla, so a glyph settles flat on the first block it hits; the vertical bounce of vanilla item entities is suppressed. The round item shadow is removed, because a flat glyph does not cast one.

The item entity keeps the pose the text had at the moment of release, including the tilt of the detach phase, so there is no jump between the two. The glyph is drawn as text until the entity really exists, which hides the one tick the spawn takes. Glyphs spawn one by one from the positions the text occupies and are removed after `lifetime` ticks on the ground, followed by a `fade` of the same length in ticks.

When a glyph comes to rest, the blocks under its footprint are measured with five samples across its width and three across its depth. Only a surface level with the glyph counts as support, so a lower step beside the block does not hold it up, and a sample that starts inside a taller neighbouring block counts as held. A glyph tips when its centre hangs over an edge, when more than one of the five samples along its centre line hangs over, or when fewer than half of all samples are supported. Such a glyph rolls towards the unsupported side, slides off the block, and drops beside it to the surface below, where it is measured again. Glyphs that are held stay where they landed and are measured again every ten ticks.

Because the falling characters are client-side entities, they do not persist in the world and are not saved with the display. Removing the animation, changing it, or leaving the area discards them.

| Field | Type | Default | Description |
| --- | --- | --- | --- |
| `hold` | Number | `20` | Ticks the glyph stays in place as text before it starts to come loose |
| `detach` | Number | `6` | Ticks of the detach phase, during which the glyph tilts and sags before it is released |
| `drop` | Number | `0` | Ticks the fall should take; `0` uses vanilla free fall. A positive value solves the initial speed so the glyph lands on the block below after that many ticks, and falls back to free fall when there is no block underneath |
| `lifetime` | Integer | `120` | Ticks a glyph stays on the ground before it starts to fade; must be greater than 0 |
| `fade` | Number | `0` | Ticks of the fade out at the end of the time on the ground; must not exceed `lifetime` |
| `initial_velocity` | Number | `0` | Initial vertical speed in blocks per tick; positive values push the glyph upward first. Ignored when `drop` solves the fall |
| `drift` | `[x, y, z]` | `[0, 0, 0]` | Initial horizontal velocity in blocks per tick; Y is added to the vertical velocity |
| `spin` | `[x, y, z]` | `[0, 0, 0]` | Tumble speed in degrees per tick while falling; fades out as the glyph settles flat |
| `materialize` | Object | See below | Materialization timing, scale, and opacity |

`materialize` defaults to a fade from scale `0.2` and opacity `0` to scale `1` and opacity `1`, at most 10 ticks long and never longer than `hold + detach`. Its fields are `duration`, `from_scale`, `to_scale`, `from_opacity`, and `to_opacity`. The track `duration` defaults to `stagger + hold + detach`. The legacy `gravity`, `height`, and `ground` keys are still accepted and ignored, because the item entity now owns the fall.


### Easing Functions

The following identifiers are supported:

`linear`, `step`, `in_sine`, `out_sine`, `in_out_sine`, `in_quad`, `out_quad`, `in_out_quad`, `in_cubic`, `out_cubic`, `in_out_cubic`, `in_quart`, `out_quart`, `in_out_quart`, `in_expo`, `out_expo`, `in_out_expo`, `in_back`, `out_back`, `in_out_back`, `in_bounce`, `out_bounce`, `in_out_bounce`, `in_elastic`, `out_elastic`, `in_out_elastic`.

## Resource Pack Presets

Place JSON files in:

```text
assets/<namespace>/text_animation/<path>.json
```

For example:

```text
assets/example/text_animation/title_reveal.json
```

Then set the preset:

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:"example:title_reveal"}
```

Presets are automatically updated when resources are reloaded. A parsing failure in one preset is logged and does not affect other presets.

## Rendering Notes

- Animations use client game time and pause when the game is paused.
- Changes to the data restart playback. Playback also starts when a resource preset first becomes available.
- If `text_animation` is absent or empty, the preset is missing, or the JSON is invalid, the display entity renders as it does in vanilla.
- Vanilla font styling, alignment, line width, background, shadow, and see-through settings are preserved.
- Lines containing obfuscated text fall back to vanilla rendering for the entire line, preventing layout jitter caused by randomly changing glyph widths.
- Animations do not change the entity's bounding box, and the server is not involved in per-frame calculations.

## Development

```bash
./gradlew build
./gradlew test
```

Tests cover JSON parsing, timelines, character ordering, looping, ping-pong playback, track composition, waves, physics fall, preset validation, loop boundaries, and the endpoints of all easing functions.

## License

CC0-1.0.

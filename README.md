# Text Animation Crafter

English | [简体中文](./README_CN.md)

Adds data-driven, per-character animations to Minecraft's `text_display` entities. Animations are rendered on the client, with definitions synchronized with and saved to the entity's NBT. No changes to the vanilla display entity source are required.

Currently supported:

- Per-character fade-in, fade-out, and typewriter effects
- Grapheme-cluster grouping keeps emoji and combining marks together
- Translation, scaling, and rotation
- Periodic wave motion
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
/summon text_display ~ ~ ~ {text:'{"text":"Hello Fabric","color":"gold"}',billboard:"center",see_through:true,text_opacity:255}
```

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

Preset IDs use the `text-animation-crafter` namespace by default. You can also write them as `profile:fade_up` or `text-animation-crafter:fade_up`.

Built-in presets use fixed loop lengths and are tuned for short text. For longer text, increase `duration` or reduce `stagger` so every grapheme cluster can finish its animation before the loop restarts.

Clear the animation:

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:""}
```

## Inline Entity Definitions

If `text_animation` is a JSON string beginning with `{`, it is parsed directly as an animation definition. In SNBT, you can enclose the JSON in single quotes:

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:'{"version":1,"duration":40,"loop":true,"tracks":[{"type":"fade","duration":5,"stagger":10,"from":0,"to":1,"easing":"out_cubic"}]}'}
```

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
| `type` | String | Required | `fade`, `translate`, `scale`, `rotate`, or `wave` |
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

The three components are X, Y, and Z in font coordinates. Multiple translation tracks are added together.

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

Tests cover JSON parsing, timelines, character ordering, looping, ping-pong playback, track composition, waves, and the endpoints of all easing functions.

## License

CC0-1.0.

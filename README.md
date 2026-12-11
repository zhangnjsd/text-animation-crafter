# Text Animation Crafter

English | [简体中文](./README_zh.md)<!-- no-ai-slop:ignore -->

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

- Minecraft 26.3 or newer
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

`text_animation` is the entrance. Set `text_animation_exit` as well to play a different effect afterwards:

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:"pop",text_animation_exit:"physics_fall"}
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
| `roll_paper` | Unrolls each character downwards from its top edge, then rolls them up from the right |
| `burn_light` | Flashes in with a halo that sweeps from left to right, then flares up, swells, and fades out |
| `crt_power` | Opens the whole text from a bright horizontal line, then collapses it into a line and a dot |
| `channel_flip` | Cuts in with a flash, then flashes and cuts out |
| `static_noise` | Flickers in like static, then jitters and fades out |
| `67` | Leans the whole text with a wobble that settles upright, then leans it again and fades out |
| `67_swing` | Rocks the whole text between two leans and fades out |

Preset IDs use the `text-animation-crafter` namespace by default. You can also write them as `profile:fade_up` or `text-animation-crafter:fade_up`.

Looping built-in presets use fixed loop lengths, include boundary fades where needed, and are tuned for short text. Their `stagger` values use the total first-to-last delay, so 40 to 60 ticks produces clearly separated characters. For longer text, increase `duration` or reduce `stagger` so every grapheme cluster can finish its animation before the loop restarts. `physics_fall` plays once and leaves the dropped characters on the ground for `lifetime` ticks, then fades them out over `fade` ticks.

Clear the animation:

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:"",text_animation_exit:""}
```

## Inline Entity Definitions

If `text_animation` is a JSON string beginning with `{`, it is parsed directly as an animation definition. In SNBT, you can enclose the JSON in single quotes:

```mcfunction
/data merge entity @e[type=text_display,limit=1,sort=nearest] {text_animation:'{"version":1,"duration":120,"loop":true,"tracks":[{"type":"fade","duration":20,"stagger":40,"from":0,"to":1,"easing":"out_cubic"}]}'}
```

`text_animation_exit` accepts the same preset IDs and inline JSON.

## Entrance and Exit Animations

`text_animation` and `text_animation_exit` are two independent definitions that are merged into one timeline, so the entrance and the exit can use different effects. The rules:

- Every track has an optional `role` field: `enter` (alias `in`), `exit` (alias `out`), or `both` (default). A track with role `enter` plays only in `text_animation`, a track with role `exit` plays only in `text_animation_exit`, and a track with role `both` plays in both.
- The entrance starts with its first `enter` or `both` track. The exit starts when the entrance has finished, plus the `delay` of the exit definition.
- The merged timeline takes `delay`, `speed`, and `loop` from the entrance. The `speed`, `loop`, and `ping_pong` of the exit definition are ignored, and a merged timeline never plays back and forth.
- The exit plays on top of the state the entrance left behind. An entrance track that ends away from the resting position, such as a `translate` to `[0, 5, 0]`, keeps the text there while the exit runs.
- The exit always starts from the visible resting text: the entrance part of a merged timeline ends before the exit part begins, and an exit never materializes the glyphs again.
- Only one `physics_fall` track may exist across both definitions, so two definitions that both contain one cannot be combined. The track belongs to the exit, where the glyphs are already visible, so its `materialize` is ignored there.
- When both fields are set, a track whose role does not match its field is dropped. An entrance on its own plays every track of its definition, which is what makes a preset loop. An exit on its own plays only its `exit` and `both` tracks, because the text is already on screen and entrance tracks would hide it again at the moment the exit begins. An exit on its own uses its own `delay`, `speed`, `loop`, and `ping_pong`.
- A definition that has no track for the role it is used in plays all of its tracks anyway, so `text_animation: physics_fall` still drops the characters even when an exit is set, and `text_animation_exit: wave` still waves. Write your own definition when you want a role to stay silent instead.
- A merged timeline that contains a `physics_fall` track runs one tick longer than the last release, so a looping timeline still releases its last character.
- `wave` has no exit effect: as `text_animation_exit` it waves and leaves the text visible. `physics_fall` as `text_animation` drops the characters and makes `text_animation_exit` inert, so put it in `text_animation_exit`, usually behind an entrance preset.

Built-in presets label their tracks, so the same preset can serve as an entrance, as an exit, or as a whole loop:

| Preset | Entrance tracks | Exit tracks |
| --- | --- | --- |
| `fade_up` | Fade in and float up | Fade out |
| `fade_out` | Fade in | Fade out |
| `typewriter` | Reveal one by one | Fade out |
| `pop` | Pop in | Fade out |
| `spiral` | Fade in and scale | Fade out; rotate and wave play in both roles |
| `wave` | Wave | Wave, and the text stays visible |
| `physics_fall` | None; used alone it drops the characters | Drop each character as an item entity |
| `roll_paper` | Unroll from the top edge | Roll up and fade out |
| `burn_light` | Flash in and sweep | Flare up, swell, and fade out |
| `crt_power` | Open from a line | Collapse into a line and a dot |
| `channel_flip` | Cut in with a flash | Flash and cut out |
| `static_noise` | Flicker in | Jitter and fade out |
| `67` | Fade in and lean with a wobble that settles upright | Lean with a wobble that settles upright, then fade out |
| `67_swing` | Fade in | Rock between two leans and fade out; the swing plays in both roles |

To use only part of a preset, copy its JSON into an inline definition and keep the tracks you want.

## Command Block Test Setup

Use one pulse command block followed by eight chain command blocks. All chain blocks should face the same direction and be set to **Always Active**.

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
| 8 | `/summon text_display ~ ~2 ~ {text:{text:"Pop Then Fall",color:"gold"},billboard:"center",alignment:"center",see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"pop",text_animation_exit:"physics_fall",Tags:["tac_test"]}` |

The test commands disable display backgrounds so brightness changes caused by moving text over a background are easier to spot. The physics-fall example disables `see_through` so blocks occlude the falling characters.

For a full set that covers every feature, including all presets, entrance and exit pairs, inline definitions, every track type, easing, order, timing option and physics-fall parameter, see [docs/command-block-test-sets.md](docs/command-block-test-sets.md), with a Chinese version at [docs/command-block-test-sets_zh.md](docs/command-block-test-sets_zh.md). That file holds twelve sets of 108 chain commands, and `CommandBlockSetsTest` checks every command in it.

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
| `type` | String | Required | `fade`, `translate`, `scale`, `rotate`, `wave`, `glow`, `physics_fall`, or `67` |
| `start` | Number | `0` | Track start time, in ticks |
| `duration` | Number | Top-level duration | Track duration |
| `stagger` | Number | `0` | Total delay from the first character to the last |
| `order` | String | `forward` | Character playback order |
| `easing` | String | `linear` | Easing function |
| `role` | String | `both` | `enter` (alias `in`), `exit` (alias `out`), or `both`; see [Entrance and Exit Animations](#entrance-and-exit-animations) |

Available `order` values:

- `forward`: left to right, then top to bottom
- `reverse`: last to first
- `center`: center outward
- `edges`: edges inward
- `random`: stable random ordering generated from character indices

Character delay is calculated as `stagger × orderWeight`. `stagger` is the delay difference between the first and last characters in the text, not the number of ticks added for each character.

Inside one entrance, translate, scale, rotate, and glow tracks must use the same `stagger` and `order` as the fade-in track. Otherwise the fade-in makes a character visible while another track still sits at its start value, and the character lingers in a shrunken, shifted, or glowing pose. Every built-in preset follows this rule.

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

`pivot` is the point that stays in place while scaling, in font coordinates relative to the center of the character, as `[x, y]`, where positive Y points downward. `[0, -5]` is about the top edge of a character, so with `"from": [1, 0.05, 1]` the character unrolls downwards from that edge.

`scope` is `glyph` or `text`, and defaults to `glyph`. With `text`, the whole text scales together: every character is scaled and moves towards the center of the text, so `[1, 0.06, 1]` squashes the text into a horizontal line and `[0.01, 1, 1]` shrinks it into a dot.

### Glow

```json
{
	"type": "glow",
	"from": 1,
	"to": 0,
	"duration": 12,
	"radius": 0.45
}
```

The values of `from` and `to` range from `0` to `1` and set the strength of the halo. The strengths of multiple `glow` tracks are added together, up to `1`. `radius` is the size of the halo relative to the character; it defaults to `0.3` and cannot exceed `2`.

The halo is a stack of enlarged copies of the character in the same color, without a shadow. It fades with the opacity of the character and never lingers on its own once the character is invisible.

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

A `67` track moves the whole text as one body, the way a plank rocks on a pivot: every point slides along `direction` by its distance from the pivot along `axis`. By default the text leans instead of stretching and keeps its area. `direction` is a unit vector in font space, where positive Y points downward, and defaults to `[0, 1, 0]`. `axis` lies in the plane of the text and defaults to the in-plane direction that lies across `direction`; it must not be parallel to `direction`. `anchor` moves the pivot away from the centre of the text, in font pixels. `stretch` makes the text deform with the lean: for every unit of lean the text stretches along its own axes by that much, by `1 + stretch × lean` in total, and the pivot stays in place. `stretch` takes a single number for all three axes or one number per axis (X right, Y down, Z forward) and defaults to `0`. A negative lean shortens the text. The background of the display stays where it is. `stagger` and `order` have no effect, because the text moves as a whole.

`mode` is `transition` or `swing`:

- A transition, the default, goes from the lean `from` to the lean `to` and follows `easing`. `spring` adds a wobble of that amplitude which runs `frequency` times and is reduced to nothing by the `decay` curve (default `out_quad`) before the transition ends. After the track the text stays at `to`.
- A swing rocks between the leans `from` and `to` for as long as the track lasts, `frequency` times in total, and starts `phase` of a cycle in. With opposite `from` and `to` and a `phase` of `0`, the text is upright at both ends of the track. `spring` and `decay` do not apply.

Several `67` tracks are applied in the order they are listed.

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

Every grapheme cluster goes through four phases: it materializes as text, stays in place for `hold` ticks, comes loose over `detach` ticks, and is then released as a real item entity. Gravity, block collision, and landing come from vanilla, so a glyph settles flat on the first block it hits; the vertical bounce of vanilla item entities is suppressed. The round item shadow is removed, because a flat glyph does not cast one.

The item entity keeps the pose the text had at the moment of release, including the tilt of the detach phase and the rotation and scale of any other track that is still playing, so there is no jump between the two. The glyph is drawn as text until the entity really exists, which hides the one tick the spawn takes. Glyphs spawn one by one from the positions the text occupies and are removed after `lifetime` ticks on the ground, followed by a `fade` of the same length in ticks. A spawn request from an earlier loop of the timeline is dropped, so a looping animation never loses a character to a stale request.

On release every glyph draws its own random push and tumble rate, so glyphs that leave the text in the same tick do not travel as one rigid block. `jitter` scales both: at `1` a glyph gets up to 0.02 blocks per tick of horizontal speed in a random direction and up to 3 degrees per tick of extra tumble per axis, and `0` restores the identical motion of the shared `drift` and `spin`. The disturbance is drawn once per release, so a glyph keeps its own motion for the whole fall.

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
| `jitter` | Number | `1` | Strength of the random disturbance drawn per glyph on release; `0` turns it off, larger values widen the scatter |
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

# Command Block Test Sets

English | [简体中文](./command-block-test-sets_zh.md)<!-- no-ai-slop:ignore -->

This file provides ready-to-paste chain command block test sets for every feature of text-animation-crafter. Each set consists of one impulse block and a number of chain blocks; entities within a set share their own tag, so sets never interfere with each other. Field meanings are documented in [README.md](../README.md).

## Layout

1. Impulse block: type Impulse, condition Unconditional, trigger Needs Redstone. Put a button on its side; one press runs the set once.
2. Chain blocks: type Chain, condition Unconditional, trigger Always Active. Their arrows point the same way as the impulse block, lined up in a row.
3. Paste the commands from the table below one by one. `~ ~2 ~` in a command spawns the entity 2 blocks above that command block.
4. The impulse command at the start of each set clears only that set's text display entities; the item entities spawned by `physics_fall` disappear on their own when `lifetime` ends.

To trigger a set once right after placing it, set the impulse block to Always Active; it then runs again only when the chunk is reloaded. The backticks in the tables are for formatting only, so do not paste them.

## Overview

| Set | Tag | Chain blocks | Coverage |
| --- | --- | --- | --- |
| A | `tac_a` | 14 | All fourteen built-in presets in `text_animation`
| B | `tac_b` | 14 | All fourteen built-in presets in `text_animation_exit`
| C | `tac_c` | 14 | Entrance and exit presets combined in pairs
| D | `tac_d` | 5 | Custom definitions, the `role` field and the single-field rules |
| E | `tac_e` | 10 | One command for each of the eight track types, plus `pivot` and `scope`
| F | `tac_f` | 5 | `property`, `amplitude`, `frequency`, `phase` |
| G | `tac_g` | 26 | All 26 easing curves |
| H | `tac_h` | 5 | The five values of `order` |
| I | `tac_i` | 6 | `loop`, `ping_pong`, `delay`, `speed` |
| J | `tac_j` | 10 | `hold`, `detach`, `drop`, `lifetime`, `fade`, `jitter`, `drift`, `spin`, `initial_velocity`, `materialize`, `order` |
| K | `tac_k` | 5 | Legacy JSON text, multiple lines, obfuscated text, font styles, grapheme clusters |
| L | `tac_l` | 6 | `see_through`, `background`, `default_background`, `shadow`, `text_opacity`, `alignment`, `line_width`, `billboard` |
| M | `tac_m` | 10 | `mode`, `direction`, `axis`, `anchor`, `stretch`, `from`, `to`, `spring`, `decay`, `frequency`, `phase` of the `67` track

13 sets, 130 chain blocks in total.

## A Entrance presets

Each entity loops every track of the preset. `physics_fall` plays once: the characters stay on the ground for `lifetime` ticks after landing, then fade out.

Impulse block:

```mcfunction
/kill @e[type=text_display,tag=tac_a]
```

| # | Chain command |
| --- | --- |
| 1 | `/summon text_display ~ ~2 ~ {text:{text:"Fade Up",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"fade_up",Tags:["tac_a"]}` |
| 2 | `/summon text_display ~ ~2 ~ {text:{text:"Fade Out",color:"red"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"fade_out",Tags:["tac_a"]}` |
| 3 | `/summon text_display ~ ~2 ~ {text:{text:"Typewriter",color:"green"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"typewriter",Tags:["tac_a"]}` |
| 4 | `/summon text_display ~ ~2 ~ {text:{text:"Wave",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"wave",Tags:["tac_a"]}` |
| 5 | `/summon text_display ~ ~2 ~ {text:{text:"Pop",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"pop",Tags:["tac_a"]}` |
| 6 | `/summon text_display ~ ~2 ~ {text:{text:"Spiral",color:"light_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"spiral",Tags:["tac_a"]}` |
| 7 | `/summon text_display ~ ~2 ~ {text:{text:"Physics Fall",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"physics_fall",Tags:["tac_a"]}` |
| 8 | `/summon text_display ~ ~2 ~ {text:{text:"Roll Paper",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"roll_paper",Tags:["tac_a"]}` |
| 9 | `/summon text_display ~ ~2 ~ {text:{text:"Burn Light",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"burn_light",Tags:["tac_a"]}` |
| 10 | `/summon text_display ~ ~2 ~ {text:{text:"CRT Power",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"crt_power",Tags:["tac_a"]}` |
| 11 | `/summon text_display ~ ~2 ~ {text:{text:"Channel Flip",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"channel_flip",Tags:["tac_a"]}` |
| 12 | `/summon text_display ~ ~2 ~ {text:{text:"Static Noise",color:"gray"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"static_noise",Tags:["tac_a"]}` |
| 13 | `/summon text_display ~ ~2 ~ {text:{text:"67",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"67",Tags:["tac_a"]}` |
| 14 | `/summon text_display ~ ~2 ~ {text:{text:"67 Swing",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"67_swing",Tags:["tac_a"]}` |

## B Exit presets

The text is already visible and at rest when the entity is created, so only the `exit` and `both` tracks of each preset play, and the exit never materializes the characters a second time.

Impulse block:

```mcfunction
/kill @e[type=text_display,tag=tac_b]
```

| # | Chain command | Expected |
| --- | --- | --- |
| 1 | `/summon text_display ~ ~2 ~ {text:{text:"Fade Up",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation_exit:"fade_up",Tags:["tac_b"]}` | Fades out character by character; the entrance tracks are dropped |
| 2 | `/summon text_display ~ ~2 ~ {text:{text:"Fade Out",color:"red"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation_exit:"fade_out",Tags:["tac_b"]}` | Fades out character by character |
| 3 | `/summon text_display ~ ~2 ~ {text:{text:"Typewriter",color:"green"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation_exit:"typewriter",Tags:["tac_b"]}` | Fades out as a whole; the character-by-character reveal belongs to the entrance and is dropped |
| 4 | `/summon text_display ~ ~2 ~ {text:{text:"Wave",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation_exit:"wave",Tags:["tac_b"]}` | Waves only; the text stays visible |
| 5 | `/summon text_display ~ ~2 ~ {text:{text:"Pop",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation_exit:"pop",Tags:["tac_b"]}` | Fades out character by character; scaling belongs to the entrance and is dropped |
| 6 | `/summon text_display ~ ~2 ~ {text:{text:"Spiral",color:"light_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation_exit:"spiral",Tags:["tac_b"]}` | Rotates and waves, then fades out character by character |
| 7 | `/summon text_display ~ ~2 ~ {text:{text:"Physics Fall",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation_exit:"physics_fall",Tags:["tac_b"]}` | Characters come loose one by one from the resting text and become item entities |
| 8 | `/summon text_display ~ ~2 ~ {text:{text:"Roll Paper",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation_exit:"roll_paper",Tags:["tac_b"]}` | Rolls up character by character from the right, then fades |
| 9 | `/summon text_display ~ ~2 ~ {text:{text:"Burn Light",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation_exit:"burn_light",Tags:["tac_b"]}` | A halo flares up and the text swells, then fades out character by character |
| 10 | `/summon text_display ~ ~2 ~ {text:{text:"CRT Power",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation_exit:"crt_power",Tags:["tac_b"]}` | Collapses into a horizontal line, shrinks to a dot and fades |
| 11 | `/summon text_display ~ ~2 ~ {text:{text:"Channel Flip",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation_exit:"channel_flip",Tags:["tac_b"]}` | Flashes and cuts out |
| 12 | `/summon text_display ~ ~2 ~ {text:{text:"Static Noise",color:"gray"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation_exit:"static_noise",Tags:["tac_b"]}` | Jitters and flickers while fading out |
| 13 | `/summon text_display ~ ~2 ~ {text:{text:"67",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation_exit:"67",Tags:["tac_b"]}` | Leans with a wobble that dies out, then fades out as a whole |
| 14 | `/summon text_display ~ ~2 ~ {text:{text:"67 Swing",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation_exit:"67_swing",Tags:["tac_b"]}` | Rocks between two leans while fading out as a whole |

## C Entrance and exit pairs

The entrance part plays first and the exit part starts when the entrance has finished; the text stays visible at the handover.

Impulse block:

```mcfunction
/kill @e[type=text_display,tag=tac_c]
```

| # | Chain command | Expected |
| --- | --- | --- |
| 1 | `/summon text_display ~ ~2 ~ {text:{text:"Pop Then Fall",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"pop",text_animation_exit:"physics_fall",Tags:["tac_c"]}` | Pops in, then characters come loose one by one as item entities |
| 2 | `/summon text_display ~ ~2 ~ {text:{text:"Up Then Out",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"fade_up",text_animation_exit:"fade_out",Tags:["tac_c"]}` | Floats up and fades in, then fades out character by character |
| 3 | `/summon text_display ~ ~2 ~ {text:{text:"Type Then Spiral",color:"green"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"typewriter",text_animation_exit:"spiral",Tags:["tac_c"]}` | Reveals character by character, then rotates and fades out |
| 4 | `/summon text_display ~ ~2 ~ {text:{text:"Spiral Then Wave",color:"light_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"spiral",text_animation_exit:"wave",Tags:["tac_c"]}` | Spirals in, then waves; the text stays visible |
| 5 | `/summon text_display ~ ~2 ~ {text:{text:"In Then Type",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"fade_out",text_animation_exit:"typewriter",Tags:["tac_c"]}` | Fades in, then fades out as a whole; the typewriter track belongs to the entrance and is dropped |
| 6 | `/summon text_display ~ ~2 ~ {text:{text:"Wave Then Pop",color:"red"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"wave",text_animation_exit:"pop",Tags:["tac_c"]}` | Waves, then fades out character by character; the scale track belongs to the entrance and is dropped |
| 7 | `/summon text_display ~ ~2 ~ {text:{text:"Up Then Fall",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"fade_up",text_animation_exit:"physics_fall",Tags:["tac_c"]}` | Floats up and fades in, then characters come loose one by one as item entities |
| 8 | `/summon text_display ~ ~2 ~ {text:{text:"Paper Then CRT",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"roll_paper",text_animation_exit:"crt_power",Tags:["tac_c"]}` | Unrolls character by character, then collapses into a line and a dot |
| 9 | `/summon text_display ~ ~2 ~ {text:{text:"Burn Then Flip",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"burn_light",text_animation_exit:"channel_flip",Tags:["tac_c"]}` | Flashes in with a sweep of light, then flashes and cuts out |
| 10 | `/summon text_display ~ ~2 ~ {text:{text:"Noise Then Paper",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"static_noise",text_animation_exit:"roll_paper",Tags:["tac_c"]}` | Flickers in like static, then rolls up character by character from the right |
| 11 | `/summon text_display ~ ~2 ~ {text:{text:"CRT Then Burn",color:"red"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"crt_power",text_animation_exit:"burn_light",Tags:["tac_c"]}` | Opens from a bright line, then flares up and fades out |
| 12 | `/summon text_display ~ ~2 ~ {text:{text:"Flip Then Noise",color:"light_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"channel_flip",text_animation_exit:"static_noise",Tags:["tac_c"]}` | Cuts in with a flash, then jitters and fades out like static |
| 13 | `/summon text_display ~ ~2 ~ {text:{text:"Lean Then Swing",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"67",text_animation_exit:"67_swing",Tags:["tac_c"]}` | Leans with a wobble that dies out, then rocks between two leans and fades out |
| 14 | `/summon text_display ~ ~2 ~ {text:{text:"Swing Then Fall",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"67_swing",text_animation_exit:"physics_fall",Tags:["tac_c"]}` | Rocks between two leans, then characters come loose one by one as item entities |

## D Inline JSON

Inline JSON starts with `{` and is written inside single quotes; single quotes cannot appear inside it. Field meanings are in the track field tables of the README.

Impulse block:

```mcfunction
/kill @e[type=text_display,tag=tac_d]
```

| # | Chain command | Expected |
| --- | --- | --- |
| 1 | `/summon text_display ~ ~2 ~ {text:{text:"Inline In",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"fade","duration":20,"stagger":40,"from":0,"to":1,"easing":"out_cubic"},{"type":"translate","duration":20,"stagger":40,"from":[0,4,0],"to":[0,0,0],"easing":"out_cubic"},{"type":"scale","duration":20,"stagger":40,"from":0.5,"to":1,"easing":"out_back"}]}',Tags:["tac_d"]}` | Entrance only: fades in, floats up and scales up character by character |
| 2 | `/summon text_display ~ ~2 ~ {text:{text:"Inline Out",color:"red"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation_exit:'{"version":1,"duration":60,"tracks":[{"type":"fade","start":10,"duration":20,"stagger":30,"from":1,"to":0,"easing":"in_quad"},{"type":"scale","start":10,"duration":20,"stagger":30,"from":1,"to":0.4,"easing":"in_quad"}]}',Tags:["tac_d"]}` | Exit only: characters shrink and fade out one by one |
| 3 | `/summon text_display ~ ~2 ~ {text:{text:"Inline Both",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":50,"tracks":[{"type":"fade","duration":20,"stagger":30,"from":0,"to":1},{"type":"translate","duration":20,"stagger":30,"from":[0,-4,0],"to":[0,0,0]}]}',text_animation_exit:'{"version":1,"duration":50,"tracks":[{"type":"fade","start":10,"duration":20,"stagger":30,"from":1,"to":0},{"type":"rotate","start":10,"duration":20,"stagger":30,"from":[0,0,0],"to":[0,0,90]}]}',Tags:["tac_d"]}` | The entrance floats up and fades in; the exit rotates and fades out |
| 4 | `/summon text_display ~ ~2 ~ {text:{text:"Roles Both",color:"green"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":120,"loop":true,"tracks":[{"type":"fade","role":"both","duration":20,"stagger":40,"from":0,"to":1},{"type":"translate","role":"both","duration":20,"stagger":40,"from":[0,3,0],"to":[0,0,0]},{"type":"fade","role":"exit","start":80,"duration":20,"stagger":40,"from":1,"to":0}]}',Tags:["tac_d"]}` | One definition with `both` and `exit` tracks; all of them play and loop when it is set in the entrance field |
| 5 | `/summon text_display ~ ~2 ~ {text:{text:"Roles Split",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"tracks":[{"type":"fade","role":"enter","duration":20,"stagger":30,"from":0,"to":1},{"type":"translate","role":"enter","duration":20,"stagger":30,"from":[0,3,0],"to":[0,0,0]},{"type":"fade","role":"exit","start":20,"duration":20,"stagger":30,"from":1,"to":0}]}',text_animation_exit:'{"version":1,"duration":60,"tracks":[{"type":"fade","role":"enter","duration":20,"stagger":30,"from":0,"to":1},{"type":"translate","role":"enter","duration":20,"stagger":30,"from":[0,3,0],"to":[0,0,0]},{"type":"fade","role":"exit","start":20,"duration":20,"stagger":30,"from":1,"to":0}]}',Tags:["tac_d"]}` | The same definition in both fields: the entrance field plays only `enter`, the exit field plays only `exit` |

## E Track types

Each command contains a single track, so it can be observed on its own. With `physics_fall` in the entrance field, the exit field is inert.

Impulse block:

```mcfunction
/kill @e[type=text_display,tag=tac_e]
```

| # | Chain command | Expected |
| --- | --- | --- |
| 1 | `/summon text_display ~ ~2 ~ {text:{text:"Fade",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"fade","duration":30,"from":0,"to":1,"easing":"in_out_sine"}]}',Tags:["tac_e"]}` | Opacity goes from 0 to 1 |
| 2 | `/summon text_display ~ ~2 ~ {text:{text:"Translate",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":30,"from":[-6,0,0],"to":[0,0,0],"easing":"out_cubic"}]}',Tags:["tac_e"]}` | Moves in from 6 font units to the left |
| 3 | `/summon text_display ~ ~2 ~ {text:{text:"Scale",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"scale","duration":30,"from":0.2,"to":1,"easing":"out_back"}]}',Tags:["tac_e"]}` | Scales up from 0.2 to 1 with overshoot |
| 4 | `/summon text_display ~ ~2 ~ {text:{text:"Rotate",color:"light_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"rotate","duration":30,"from":[0,0,-180],"to":[0,0,0],"easing":"out_cubic"}]}',Tags:["tac_e"]}` | Rotates around the Z axis from -180 degrees back to 0 |
| 5 | `/summon text_display ~ ~2 ~ {text:{text:"Wave",color:"green"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"wave","duration":60,"property":"translate","amplitude":[0,2,0],"frequency":1,"phase":0}]}',Tags:["tac_e"]}` | Waves up and down |
| 6 | `/summon text_display ~ ~2 ~ {text:{text:"Glow",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"glow","duration":30,"from":1,"to":0,"radius":0.45}]}',Tags:["tac_e"]}` | A halo around the text fades from full strength to none |
| 7 | `/summon text_display ~ ~2 ~ {text:{text:"Pivot",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"scale","duration":30,"from":[1,0.05,1],"to":[1,1,1],"pivot":[0,-5],"easing":"out_back"}]}',Tags:["tac_e"]}` | Unrolls downwards from the top edge of each character |
| 8 | `/summon text_display ~ ~2 ~ {text:{text:"Scope",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"scale","duration":30,"from":[1,0.06,1],"to":[1,1,1],"scope":"text","easing":"out_expo"}]}',Tags:["tac_e"]}` | The whole text opens from a thin horizontal line |
| 9 | `/summon text_display ~ ~2 ~ {text:{text:"Physics",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"physics_fall","duration":80,"stagger":10,"hold":20,"detach":8,"drop":18,"lifetime":60,"fade":12}]}',Tags:["tac_e"]}` | Characters come loose one by one as item entities |
| 10 | `/summon text_display ~ ~2 ~ {text:{text:"67",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"67","duration":60,"mode":"swing","from":-0.3,"to":0.3}]}',Tags:["tac_e"]}` | The whole text leans as one body and rocks between two leans |

## F Wave properties and phase

A wave track is active only within its own time range; with a phase of 0 at both ends, the displacement is continuous from start to end.

Impulse block:

```mcfunction
/kill @e[type=text_display,tag=tac_f]
```

| # | Chain command | Expected |
| --- | --- | --- |
| 1 | `/summon text_display ~ ~2 ~ {text:{text:"Wave Y",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"wave","duration":60,"property":"translate","amplitude":[0,2,0],"frequency":1,"phase":0}]}',Tags:["tac_f"]}` | Waves up and down by 2 font units |
| 2 | `/summon text_display ~ ~2 ~ {text:{text:"Wave Scale",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"wave","duration":60,"property":"scale","amplitude":0.4,"frequency":1,"phase":0}]}',Tags:["tac_f"]}` | Scale swings between 0.6 and 1.4 |
| 3 | `/summon text_display ~ ~2 ~ {text:{text:"Wave Rotate",color:"light_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"wave","duration":60,"property":"rotate","amplitude":[0,0,15],"frequency":1,"phase":0}]}',Tags:["tac_f"]}` | Swings 15 degrees left and right around the Z axis |
| 4 | `/summon text_display ~ ~2 ~ {text:{text:"Wave Opacity",color:"green"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"wave","duration":60,"property":"opacity","amplitude":0.5,"frequency":1,"phase":0}]}',Tags:["tac_f"]}` | Opacity breathes between 0.5 and 1 |
| 5 | `/summon text_display ~ ~2 ~ {text:{text:"Wave Fast",color:"red"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"wave","duration":60,"property":"translate","amplitude":[2,0,0],"frequency":2,"phase":0.5}]}',Tags:["tac_f"]}` | Waves sideways, twice per cycle and offset by half a cycle |

## G Easing

Each command makes the text fall back into place from 4 font units above; the curve is set by `easing`. Colors group the easing families: sine aqua, quad green, cubic yellow, quart gold, expo red, back light purple, bounce blue, elastic dark purple.

Impulse block:

```mcfunction
/kill @e[type=text_display,tag=tac_g]
```

| # | Chain command |
| --- | --- |
| 1 | `/summon text_display ~ ~2 ~ {text:{text:"linear",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"linear"}]}',Tags:["tac_g"]}` |
| 2 | `/summon text_display ~ ~2 ~ {text:{text:"step",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"step"}]}',Tags:["tac_g"]}` |
| 3 | `/summon text_display ~ ~2 ~ {text:{text:"in_sine",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_sine"}]}',Tags:["tac_g"]}` |
| 4 | `/summon text_display ~ ~2 ~ {text:{text:"out_sine",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"out_sine"}]}',Tags:["tac_g"]}` |
| 5 | `/summon text_display ~ ~2 ~ {text:{text:"in_out_sine",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_out_sine"}]}',Tags:["tac_g"]}` |
| 6 | `/summon text_display ~ ~2 ~ {text:{text:"in_quad",color:"green"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_quad"}]}',Tags:["tac_g"]}` |
| 7 | `/summon text_display ~ ~2 ~ {text:{text:"out_quad",color:"green"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"out_quad"}]}',Tags:["tac_g"]}` |
| 8 | `/summon text_display ~ ~2 ~ {text:{text:"in_out_quad",color:"green"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_out_quad"}]}',Tags:["tac_g"]}` |
| 9 | `/summon text_display ~ ~2 ~ {text:{text:"in_cubic",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_cubic"}]}',Tags:["tac_g"]}` |
| 10 | `/summon text_display ~ ~2 ~ {text:{text:"out_cubic",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"out_cubic"}]}',Tags:["tac_g"]}` |
| 11 | `/summon text_display ~ ~2 ~ {text:{text:"in_out_cubic",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_out_cubic"}]}',Tags:["tac_g"]}` |
| 12 | `/summon text_display ~ ~2 ~ {text:{text:"in_quart",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_quart"}]}',Tags:["tac_g"]}` |
| 13 | `/summon text_display ~ ~2 ~ {text:{text:"out_quart",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"out_quart"}]}',Tags:["tac_g"]}` |
| 14 | `/summon text_display ~ ~2 ~ {text:{text:"in_out_quart",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_out_quart"}]}',Tags:["tac_g"]}` |
| 15 | `/summon text_display ~ ~2 ~ {text:{text:"in_expo",color:"red"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_expo"}]}',Tags:["tac_g"]}` |
| 16 | `/summon text_display ~ ~2 ~ {text:{text:"out_expo",color:"red"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"out_expo"}]}',Tags:["tac_g"]}` |
| 17 | `/summon text_display ~ ~2 ~ {text:{text:"in_out_expo",color:"red"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_out_expo"}]}',Tags:["tac_g"]}` |
| 18 | `/summon text_display ~ ~2 ~ {text:{text:"in_back",color:"light_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_back"}]}',Tags:["tac_g"]}` |
| 19 | `/summon text_display ~ ~2 ~ {text:{text:"out_back",color:"light_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"out_back"}]}',Tags:["tac_g"]}` |
| 20 | `/summon text_display ~ ~2 ~ {text:{text:"in_out_back",color:"light_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_out_back"}]}',Tags:["tac_g"]}` |
| 21 | `/summon text_display ~ ~2 ~ {text:{text:"in_bounce",color:"blue"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_bounce"}]}',Tags:["tac_g"]}` |
| 22 | `/summon text_display ~ ~2 ~ {text:{text:"out_bounce",color:"blue"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"out_bounce"}]}',Tags:["tac_g"]}` |
| 23 | `/summon text_display ~ ~2 ~ {text:{text:"in_out_bounce",color:"blue"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_out_bounce"}]}',Tags:["tac_g"]}` |
| 24 | `/summon text_display ~ ~2 ~ {text:{text:"in_elastic",color:"dark_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_elastic"}]}',Tags:["tac_g"]}` |
| 25 | `/summon text_display ~ ~2 ~ {text:{text:"out_elastic",color:"dark_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"out_elastic"}]}',Tags:["tac_g"]}` |
| 26 | `/summon text_display ~ ~2 ~ {text:{text:"in_out_elastic",color:"dark_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"translate","duration":40,"from":[0,4,0],"to":[0,0,0],"easing":"in_out_elastic"}]}',Tags:["tac_g"]}` |

## H Character order

`stagger` is the total delay from the first to the last character, and `order` decides where each character sits within that delay.

Impulse block:

```mcfunction
/kill @e[type=text_display,tag=tac_h]
```

| # | Chain command | Expected |
| --- | --- | --- |
| 1 | `/summon text_display ~ ~2 ~ {text:{text:"ABCDEFGH",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":80,"loop":true,"tracks":[{"type":"fade","duration":20,"stagger":40,"order":"forward","from":0,"to":1},{"type":"translate","duration":20,"stagger":40,"order":"forward","from":[0,3,0],"to":[0,0,0]}]}',Tags:["tac_h"]}` | Appears from left to right |
| 2 | `/summon text_display ~ ~2 ~ {text:{text:"ABCDEFGH",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":80,"loop":true,"tracks":[{"type":"fade","duration":20,"stagger":40,"order":"reverse","from":0,"to":1},{"type":"translate","duration":20,"stagger":40,"order":"reverse","from":[0,3,0],"to":[0,0,0]}]}',Tags:["tac_h"]}` | Appears from right to left |
| 3 | `/summon text_display ~ ~2 ~ {text:{text:"ABCDEFGH",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":80,"loop":true,"tracks":[{"type":"fade","duration":20,"stagger":40,"order":"center","from":0,"to":1},{"type":"translate","duration":20,"stagger":40,"order":"center","from":[0,3,0],"to":[0,0,0]}]}',Tags:["tac_h"]}` | Expands from the centre outwards |
| 4 | `/summon text_display ~ ~2 ~ {text:{text:"ABCDEFGH",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":80,"loop":true,"tracks":[{"type":"fade","duration":20,"stagger":40,"order":"edges","from":0,"to":1},{"type":"translate","duration":20,"stagger":40,"order":"edges","from":[0,3,0],"to":[0,0,0]}]}',Tags:["tac_h"]}` | Converges from the edges inwards |
| 5 | `/summon text_display ~ ~2 ~ {text:{text:"ABCDEFGH",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":80,"loop":true,"tracks":[{"type":"fade","duration":20,"stagger":40,"order":"random","from":0,"to":1},{"type":"translate","duration":20,"stagger":40,"order":"random","from":[0,3,0],"to":[0,0,0]}]}',Tags:["tac_h"]}` | Appears in a fixed pseudo-random order |

## I Timing

The merged timeline takes `delay`, `speed` and `loop` from the entrance definition; when only an exit is set, it uses the exit definition itself.

Impulse block:

```mcfunction
/kill @e[type=text_display,tag=tac_i]
```

| # | Chain command | Expected |
| --- | --- | --- |
| 1 | `/summon text_display ~ ~2 ~ {text:{text:"Loop",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"fade","duration":30,"from":0,"to":1}]}',Tags:["tac_i"]}` | Replays every 60 ticks |
| 2 | `/summon text_display ~ ~2 ~ {text:{text:"Once",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"tracks":[{"type":"fade","duration":30,"from":0,"to":1}]}',Tags:["tac_i"]}` | Plays once and stays visible |
| 3 | `/summon text_display ~ ~2 ~ {text:{text:"Ping Pong",color:"green"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":40,"ping_pong":true,"tracks":[{"type":"fade","duration":40,"from":0,"to":1}]}',Tags:["tac_i"]}` | Fades in, then returns along the same path, playing back and forth |
| 4 | `/summon text_display ~ ~2 ~ {text:{text:"Delay",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"delay":40,"tracks":[{"type":"fade","duration":30,"from":0,"to":1}]}',Tags:["tac_i"]}` | Starts 2 seconds after the entity is created |
| 5 | `/summon text_display ~ ~2 ~ {text:{text:"Half Speed",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"speed":0.5,"tracks":[{"type":"fade","duration":30,"from":0,"to":1}]}',Tags:["tac_i"]}` | Plays at half speed |
| 6 | `/summon text_display ~ ~2 ~ {text:{text:"Double Speed",color:"red"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"speed":2,"tracks":[{"type":"fade","duration":30,"from":0,"to":1}]}',Tags:["tac_i"]}` | Plays at double speed |

## J Physics fall parameters

All of them are set in the entrance field, so the parameters can be observed on their own. The landing spot is decided by the block below, and nothing bounces after landing; a `drop` of 0 uses vanilla free fall.

Impulse block:

```mcfunction
/kill @e[type=text_display,tag=tac_j]
```

| # | Chain command | Expected |
| --- | --- | --- |
| 1 | `/summon text_display ~ ~2 ~ {text:{text:"Defaults",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":80,"tracks":[{"type":"physics_fall"}]}',Tags:["tac_j"]}` | `stagger` is 0, so all characters come loose at once |
| 2 | `/summon text_display ~ ~2 ~ {text:{text:"Long Hold",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":120,"tracks":[{"type":"physics_fall","stagger":10,"hold":40,"detach":12}]}',Tags:["tac_j"]}` | Holds for 40 ticks, then comes loose over 12 ticks |
| 3 | `/summon text_display ~ ~2 ~ {text:{text:"Drop 30",color:"green"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":120,"tracks":[{"type":"physics_fall","stagger":10,"hold":20,"detach":8,"drop":30}]}',Tags:["tac_j"]}` | Lands on the block below after 30 ticks |
| 4 | `/summon text_display ~ ~2 ~ {text:{text:"Short Rest",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":120,"tracks":[{"type":"physics_fall","stagger":10,"lifetime":40,"fade":20}]}',Tags:["tac_j"]}` | Starts to fade 40 ticks after landing and is gone after 20 more ticks |
| 5 | `/summon text_display ~ ~2 ~ {text:{text:"No Jitter",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":120,"tracks":[{"type":"physics_fall","stagger":10,"jitter":0}]}',Tags:["tac_j"]}` | No random disturbance; the trajectories are identical |
| 6 | `/summon text_display ~ ~2 ~ {text:{text:"Jitter 3",color:"red"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":120,"tracks":[{"type":"physics_fall","stagger":10,"jitter":3}]}',Tags:["tac_j"]}` | Strong random disturbance |
| 7 | `/summon text_display ~ ~2 ~ {text:{text:"Drift Spin",color:"light_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":120,"tracks":[{"type":"physics_fall","stagger":10,"drift":[0.15,0,0.05],"spin":[0,20,0]}]}',Tags:["tac_j"]}` | Drifts to one side and spins around the Y axis |
| 8 | `/summon text_display ~ ~2 ~ {text:{text:"Velocity",color:"blue"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":120,"tracks":[{"type":"physics_fall","stagger":10,"initial_velocity":0.3}]}',Tags:["tac_j"]}` | Has an initial downward velocity |
| 9 | `/summon text_display ~ ~2 ~ {text:{text:"Materialize",color:"dark_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":120,"tracks":[{"type":"physics_fall","stagger":10,"hold":30,"detach":10,"materialize":{"duration":10,"from_scale":0.1,"from_opacity":0,"to_scale":1,"to_opacity":1}}]}',Tags:["tac_j"]}` | Characters materialize from small to large over 10 ticks |
| 10 | `/summon text_display ~ ~2 ~ {text:{text:"Random Order",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":140,"tracks":[{"type":"physics_fall","stagger":20,"order":"random","hold":20,"detach":8}]}',Tags:["tac_j"]}` | Characters come loose one by one in a fixed pseudo-random order |

## K Text content and styling

Text in 26.3 uses component NBT; legacy JSON strings are supported by this mod. Grapheme clusters (emoji sequences, combining marks, flags) are never split.

Impulse block:

```mcfunction
/kill @e[type=text_display,tag=tac_k]
```

| # | Chain command | Expected |
| --- | --- | --- |
| 1 | `/summon text_display ~ ~2 ~ {text:'{"text":"Legacy JSON","color":"gold"}',billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"fade_up",Tags:["tac_k"]}` | Legacy JSON string text, parsed by this mod for compatibility |
| 2 | `/summon text_display ~ ~2 ~ {text:{text:"Line One\nLine Two",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,line_width:120,text_animation:"typewriter",Tags:["tac_k"]}` | Multi-line text, revealed character by character |
| 3 | `/summon text_display ~ ~2 ~ {text:{text:"Obfuscated",color:"green",obfuscated:true},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"fade_up",Tags:["tac_k"]}` | The obfuscated line falls back to vanilla rendering; no per-character animation |
| 4 | `/summon text_display ~ ~2 ~ {text:{text:"Styled",color:"yellow",bold:true,italic:true,underlined:true,strikethrough:true},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"fade_up",Tags:["tac_k"]}` | Bold, italic, underlined and strikethrough transform with the character |
| 5 | `/summon text_display ~ ~2 ~ {text:{text:"👨‍👩‍👧 é 🇨🇳",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"physics_fall",Tags:["tac_k"]}` | The emoji sequence, the combining mark and the flag each come loose as one animation unit |

## L Display options

These options match the vanilla display entity and confirm that the mod does not break vanilla behaviour.

Impulse block:

```mcfunction
/kill @e[type=text_display,tag=tac_l]
```

| # | Chain command | Expected |
| --- | --- | --- |
| 1 | `/summon text_display ~ ~2 ~ {text:{text:"See Through",color:"white"},billboard:center,alignment:center,see_through:true,text_opacity:255,default_background:1b,text_animation:"physics_fall",Tags:["tac_l"]}` | See-through display with the default background |
| 2 | `/summon text_display ~ ~2 ~ {text:{text:"Solid",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"physics_fall",Tags:["tac_l"]}` | Control group: not see-through, no background |
| 3 | `/summon text_display ~ ~2 ~ {text:{text:"No Shadow",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,shadow:false,text_animation:"fade_up",Tags:["tac_l"]}` | Text shadow disabled |
| 4 | `/summon text_display ~ ~2 ~ {text:{text:"Half Opacity",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:128,background:0,default_background:0b,text_animation:"fade_up",Tags:["tac_l"]}` | Base text opacity halved |
| 5 | `/summon text_display ~ ~2 ~ {text:{text:"A line long enough to wrap around the display width",color:"green"},billboard:center,alignment:left,see_through:false,text_opacity:255,background:0,default_background:0b,line_width:120,text_animation:"typewriter",Tags:["tac_l"]}` | Left-aligned and wrapped at the line width |
| 6 | `/summon text_display ~ ~2 ~ {text:{text:"Fixed",color:"light_purple"},billboard:fixed,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:"physics_fall",Tags:["tac_l"]}` | Landing and lying flat when the display does not face the camera |

## M 67 parameters

A `67` track moves the whole text as one body: every point slides along `direction` by its distance from the pivot along `axis`. The anchor moves the pivot away from the centre of the text, in font pixels. A transition goes from `from` to `to` and can add a spring wobble; a swing rocks between `from` and `to` for as long as the track lasts.

Impulse block:

```mcfunction
/kill @e[type=text_display,tag=tac_m]
```

| # | Chain command | Expected |
| --- | --- | --- |
| 1 | `/summon text_display ~ ~2 ~ {text:{text:"Centre",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"67","duration":60,"mode":"swing","from":-0.2,"to":0.2}]}',Tags:["tac_m"]}` | The text rocks around its centre, the right side going down and up |
| 2 | `/summon text_display ~ ~2 ~ {text:{text:"Left Pivot",color:"aqua"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"67","duration":60,"mode":"swing","from":-0.2,"to":0.2,"anchor":[-20,0]}]}',Tags:["tac_m"]}` | The pivot sits at the left edge, so the whole text swings on that edge |
| 3 | `/summon text_display ~ ~2 ~ {text:{text:"Sideways",color:"yellow"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"67","duration":60,"mode":"swing","from":-0.3,"to":0.3,"direction":[1,0,0]}]}',Tags:["tac_m"]}` | The text slants sideways: its top leans right, then left |
| 4 | `/summon text_display ~ ~2 ~ {text:{text:"Forward",color:"light_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"67","duration":60,"mode":"swing","from":-0.3,"to":0.3,"direction":[0,0,1]}]}',Tags:["tac_m"]}` | The text leans out of its own plane, its right side coming forward and going back |
| 5 | `/summon text_display ~ ~2 ~ {text:{text:"Axis",color:"green"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"67","duration":60,"mode":"swing","from":-0.3,"to":0.3,"direction":[1,0,0],"axis":[0,1]}]}',Tags:["tac_m"]}` | The axis points the other way: the bottom leans right while the top leans left |
| 6 | `/summon text_display ~ ~2 ~ {text:{text:"Transition",color:"red"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":30,"ping_pong":true,"tracks":[{"type":"67","duration":30,"mode":"transition","from":0,"to":0.4,"easing":"in_out_sine"}]}',Tags:["tac_m"]}` | The right side sinks to a lean of 0.4, then comes back |
| 7 | `/summon text_display ~ ~2 ~ {text:{text:"Spring",color:"white"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"67","duration":30,"spring":0.5,"decay":"linear","frequency":2}]}',Tags:["tac_m"]}` | The text wobbles twice like a sprung board and settles upright |
| 8 | `/summon text_display ~ ~2 ~ {text:{text:"Fast Phase",color:"dark_purple"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"67","duration":60,"mode":"swing","from":-0.2,"to":0.2,"frequency":2,"phase":0.25}]}',Tags:["tac_m"]}` | Two swings per cycle, starting at the far lean |
| 9 | `/summon text_display ~ ~2 ~ {text:{text:"Stretch",color:"gold"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"67","duration":60,"mode":"swing","from":-0.2,"to":0.2,"stretch":[0.5,0,0]}]}',Tags:["tac_m"]}` | The text widens and narrows with the lean while the pivot stays in place |
| 10 | `/summon text_display ~ ~2 ~ {text:{text:"Uniform Stretch",color:"blue"},billboard:center,alignment:center,see_through:false,text_opacity:255,background:0,default_background:0b,text_animation:'{"version":1,"duration":60,"loop":true,"tracks":[{"type":"67","duration":60,"mode":"swing","from":-0.2,"to":0.2,"stretch":0.5}]}',Tags:["tac_m"]}` | The text grows and shrinks on all three axes with the lean |

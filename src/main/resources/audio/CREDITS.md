# Audio credits

All music and sound effects, except the boss warning siren (see "Made for this game" below),
are by **Juhani Junkala** (published on OpenGameArt as
SubspaceAudio) and released under **CC0** (public domain): they may be used, changed and shared
without asking or crediting. We credit him anyway.

- Music: *5 Chiptunes (Action)*, https://opengameart.org/content/5-chiptunes-action
  (zip `5 Action Chiptunes By Juhani Junkala.zip`, files `Juhani Junkala [Retro Game Music Pack] *.wav`).
- Sound effects: *512 Sound Effects (8-bit style)*,
  https://opengameart.org/content/512-sound-effects-8-bit-style
  (zip `The Essential Retro Video Game Sound Effects Collection [512 sounds].zip`).

## Music (`music/`)

| File | Plays | Source track |
| --- | --- | --- |
| `menu-theme.wav` | Main menu | `Title Screen.wav` |
| `arena-theme.wav` | Arena (quieter behind the pause menu) | `Level 1.wav` |
| `death-theme.wav` | Death screen, from the moment the wizard falls | `Ending.wav` |

Each track was mixed down to mono and resampled from 44.1 kHz to 22.05 kHz 16-bit (macOS
`afconvert`, best quality), which keeps all three at 5.5 MB instead of 23 MB. The tracks loop
seamlessly: the resampler was fed a copy of each track's end before its start and of its start
after its end, so the loop point resamples as if the track were continuous, and the last 10 ms
ramp into the first sample. `Ending.wav` ends with one stray silent sample, which was dropped so
it does not click when it loops. The pack's other tracks (`Level 2`, `Level 3`) are unused.

## Sound effects (`sfx/`)

Copied unchanged (44.1 kHz mono 16-bit WAV at -6 dB peak), renamed for the moment they play.

| File | Plays when | Source file in the pack |
| --- | --- | --- |
| `spell-fireball-cast.wav` | Fireball is cast | `Weapons/Grenade Whistles/sfx_wpn_missilelaunch.wav` |
| `spell-fireball-impact.wav` | A fireball hits | `Explosions/Short/sfx_exp_short_hard8.wav` |
| `spell-crystal-cast.wav` | Crystal Burst is cast; also any spell without its own sound | `General Sounds/High Pitched Sounds/sfx_sounds_high4.wav` |
| `spell-crystal-shatter.wav` | A crystal core hits and shatters | `General Sounds/Impacts/sfx_sounds_impact12.wav` |
| `spell-crystal-shard-impact.wav` | A crystal shard hits; also any projectile without its own sound | `General Sounds/Simple Damage Sounds/sfx_damage_hit4.wav` |
| `spell-lightning-cast.wav` | Chain Lightning is cast | `Explosions/Clusters/sfx_exp_cluster4.wav` |
| `spell-meteor-cast.wav` | Meteor Shower is cast | `Weapons/Grenade Whistles/sfx_wpn_grenadewhistle1.wav` |
| `spell-meteor-impact.wav` | Each meteor of a shower strikes the ground | `Explosions/Shortest/sfx_exp_shortest_hard5.wav` |
| `spell-fizzle.wav` | A cast is refused, or a drawing is not recognized as a spell | `Weapons/Out of Ammo/sfx_wpn_noammo3.wav` |
| `enemy-hurt.wav` | A mob survives a hit | `General Sounds/Simple Damage Sounds/sfx_damage_hit2.wav` |
| `slime-defeated.wav` | A slime is defeated; also any mob without its own sound | `Death Screams/Alien/sfx_deathscream_alien6.wav` |
| `orc-defeated.wav` | An armored orc is defeated | `Death Screams/Human/sfx_deathscream_human11.wav` |
| `skeleton-archer-defeated.wav` | A skeleton archer is defeated | `Death Screams/Robot/sfx_deathscream_robot1.wav` |
| `werebear-defeated.wav` | The werebear boss is defeated | `Death Screams/Alien/sfx_deathscream_alien1.wav` |
| `orc-axe-strike.wav` | An orc's axe lands | `Weapons/Melee/sfx_wpn_sword1.wav` |
| `skeleton-archer-arrow.wav` | An archer's arrow flies | `Weapons/Lasers/sfx_wpn_laser8.wav` |
| `werebear-claw.wav` | The werebear's swipe lands, and each claw of its lunge combo | `Weapons/Melee/sfx_wpn_sword3.wav` |
| `werebear-slam.wav` | The werebear slams the ground and sends its shockwave | `Weapons/Cannon/sfx_wpn_cannon4.wav` |
| `werebear-leap-landing.wav` | The werebear lands from its leap | `Explosions/Short/sfx_exp_short_soft1.wav` |
| `werebear-roar.wav` | The werebear roars as it enrages at half health | `Death Screams/Human/sfx_deathscream_human5.wav` |
| `player-hurt.wav` | The wizard loses health | `General Sounds/Negative Sounds/sfx_sounds_damage2.wav` |
| `player-defeated.wav` | The wizard falls | `General Sounds/Negative Sounds/sfx_sounds_negative1.wav` |
| `shield-raise.wav` | The wizard's shield goes up | `General Sounds/Interactions/sfx_sounds_interaction14.wav` |
| `shield-block.wav` | The shield absorbs an attack and breaks | `General Sounds/Impacts/sfx_sounds_impact8.wav` |
| `player-healed.wav` | Clearing a wave heals the wizard | `General Sounds/Positive Sounds/sfx_sounds_powerup15.wav` |
| `wave-started.wav` | A new wave starts | `Movement/Portals and Transitions/sfx_movement_portal5.wav` |
| `menu-start.wav` | The arena appears (Play or Resume) | `General Sounds/Menu Sounds/sfx_menu_select2.wav` |
| `menu-pause.wav` | The pause menu appears | `General Sounds/Pause Sounds/sfx_sounds_pause3_in.wav` |

## Made for this game

| File | Plays when | How it was made |
| --- | --- | --- |
| `boss-warning.wav` | A wave starts with a boss in it (in place of `wave-started.wav`), while the WARNING banner shows | Synthesized for Spellbound: four rising square-wave wails (330 Hz up to 740 Hz over 0.3 s each, 0.08 s apart) over a square bass at 82.4 Hz, 4 ms fades against clicks, 1.52 s in all |

`boss-warning.wav` is ours, released under CC0 like the rest. It uses the pack's format (44.1 kHz
mono 16-bit PCM WAV, normalized to -6 dB peak) so it sits at the same loudness.

To swap a sound, copy another file from the pack over the one above (same name), or point its
cue at a new file in `app/AudioFeature.java`. Keep new files as PCM WAV: Java Sound plays it
without extra libraries, while MP3 or OGG would need a decoder library.

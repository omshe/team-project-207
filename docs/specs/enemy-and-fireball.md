# Spellbound: Enemy, Spell & Map Spec

2026-11-16 · Jordan Lin

## Overview

This document began as Jordan Lin's November 16 enemy/fireball/map milestone proposal.
The current spell contract below extends the existing **Prepare a Spell** and **Cast a Spell**
goals (README Use Cases 3 and 4). Fireball, Crystal Burst, Chain Lightning and Meteor Shower
are available effects of Cast a Spell. No per-spell user story or use case is added.

| Owner | Responsibility |
| --- | --- |
| Aayaan | Enemies, mob waves, navigation, health/damage integration and combat balance |
| Omer | Drawing, recognition and spell casting/effects |
| Seran | Map loading, world integration and camera |
| Jordan | Player systems, health UI and screens |

The dated enemy updates and original map checkpoint are retained as historical context,
including their original verification evidence. They are not claims about a current test
run. Use the [README](../../README.md) for the current combined game and the spell section
below for current casting behavior. Older one-enemy/no-health and one-screen assumptions
do not override the later implementation.

## How new features plug in

Player movement, mob waves and casting have separate use-case boundaries and view models.
The map loads through its own use case at startup. `GameLoop` schedules controllers; it
does not implement recognition, collision or damage policy.

This diagram shows runtime flow. Output boundaries are owned by the use-case layer and
implemented by outer presenters; the arrows do not represent outward source dependencies.

```mermaid
flowchart TB
    Drawing["view: mouse drag / release"] --> Prepare["capture + worker recognition through use-case ports"]
    Prepare --> Queue["cast controller: immutable ID / world-aim queue"]
    Dev["view: development left-click / E / F"] --> Queue
    Loop["GameLoop: player, then mobs, then casting"] --> Queue
    Queue --> Dispatch["void casting input boundary / dispatcher"]
    Dispatch --> Handlers["registered projectile / Chain / Meteor handlers"]
    Queue --> Updates["projectile update, then Meteor update"]
    Handlers --> Output["use-case output ports implemented by cast presenter"]
    Updates --> Output
    Output --> State["immutable display state + separate retained event queues"]
    State --> Panel["view: projectile / path / meteor layers"]
```

Source dependencies point inward: `app` wires concrete collaborators, `view` uses
`interface_adapter`, adapters use `use_case` boundaries, and use cases depend on entities
and their own ports. The shared DAO implements narrow use-case data-access interfaces.
Neither entities nor interactors depend on image, Swing, presenter or DAO implementations.

## Aayaan: first enemy

The following dated notes preserve Aayaan's implementation history. Later dates supersede
earlier proposals; current spell targeting/damage is specified in Omer's section below.

> **Update (2026-11-30, Aayaan): pathfinding.** Wall following could not get mobs out of the
> dungeon's rooms and corridors. Chasing is now a `ChaseStrategy`. The game uses
> `FlowFieldChase`: with a clear line to the player a mob chases exactly as before; otherwise it
> follows a `NavigationGrid`, a breadth-first distance map from the player over the tile cells
> where a mob of its size fits (one search per mob size), stepping diagonally only past two
> open cells. The search starts from the cells within half a tile of the player from which a mob
> can walk straight into contact, so a route never ends behind a wall corner (#43). It is redone
> whenever the player's move changes that set of cells, even within one tile (#44). A mob blocked by another mob aims one
> cell further along the route to step round it. We chose a flow field over A* because one
> search serves every mob, however many there are. In a 10-seed probe of wave 6 (8 mobs) and a
> still player, 71 of 80 mobs got within 3 tiles (melee) or shooting range (archers) in 30 s, up
> from 58; the rest were queued behind archers holding a corridor. A new test checks that a
> lone slime reaches the player from 132 spots across the dungeon.

> **Update (2026-11-30, Aayaan): spawning in the dungeon.** With the 3072 x 2048 dungeon and
> the player-centred camera (#34), edge spawns landed about 1,400 px away and most mobs never
> reached the player. Waves now spawn 1 to 5 tiles outside the 960 x 640 view centred on the
> player (`NearPlayerSpawnPositionStrategy`), falling back to the old edge spots when the map fits
> on one screen (`FirstAvailableSpawnPositionStrategy`). In a 10-seed probe, wave-1 slimes now
> spawn 385 to 811 px away and 23 of 30 reach a still player within 60 s (previously about 1 in
> 3). Mobs trapped behind room walls were left for grid pathfinding (see the pathfinding note).

> **Update (2026-12-03, Aayaan): werebear rework after playtesting.** The first version was
> lopsided: too strong up close (360-degree swipes and an unbroken chain of moves) and harmless
> at range (it only walked at 1.46 px per tick against the player's 4, and the slam fired on its
> timer from anywhere, so it usually hit nothing).
>
> - **Aimed claws:** swipe and combo blows hit a `StrikeZone`, a 28 px strip running 40 px
>   past the boss's edge on the side nearest the aim, centred across on the aim point (kept
>   within the boss's extent). The aim is locked when the blow starts and the strip is shaded on
>   the ground, so a sidestep or getting behind the boss dodges it. Too close but off to one
>   side, the boss sidesteps to line up instead of swiping.
> - **Combo:** after the first claw it locks on the player's position and dashes in a straight
>   line there at 3x speed (was a 2x chase that followed the player), from up to 4 tiles (was 3).
> - **Slam:** now sends a ground-bound 40 px shockwave (`GroundWave`) at 5 px per tick for up to
>   10 tiles, 4 damage; walls and water stop it. It is only started when the player is beyond
>   swipe reach and the wave would reach them along clear ground (`CombatContext.hasGroundPath`),
>   so it no longer whiffs. Cooldown 5 s calm, 3.5 s enraged (was 6 s and 4 s).
> - **Leap** (new): for a player 5 to 10 tiles away, every 6 s (4 s enraged). It marks a landing
>   spot beside the player (padded 16 px), crouches 0.2 s, flies over anything for 0.6 s along a
>   48 px arc, and deals 2 if the player is still there. It plays the walk sheet, since the pack
>   has no jump.
> - **Lockout:** 0.5 s (0.3 s enraged) after every move before another may start.
> - **Shove:** `ShovingBehavior` wraps the boss; a touching player is knocked back with no damage.
> - **Health:** 20, plus 5 per return (was 25 + 10).
>
> **Follow-up (2026-12-03, Aayaan): review fixes and boss bar.** An independent review found
> three edge cases, now fixed: a shockwave could hurt the player through a wall corner within a
> single step (a ground-bound missile now has to reach the player without crossing a wall or
> water); another mob could walk onto the leap's landing spot mid-flight (the spot is now
> claimed until touchdown and counts as occupied for spacing); and the combo dash could slide
> along a wall and curve back (it now charges in a straight line and stops when blocked). The
> boss bar's per-point segments were uneven (20 health into 224 px on a 4 px grid), so it now
> shows quarter notches and a pale stretch of lost health after each hit; the boss gets no
> small bar over its head.
>
> The straight dash then turned out to be stopped dead by the boss's own mobs, which crowd the
> player: on the real map, 64 of 70 measured dashes were cut short, most without moving at all.
> The dash now barges through other mobs (`CombatContext.getGroundSpace()`, which checks only
> the world and walkable ground); in the same measurement only 2 of 24 dashes failed to move,
> both against a wall. After playtesting, the user preferred the dash sliding along walls
> ("wall dashing was pretty cool"), so the review's no-slide fix was reverted and the dash
> slides along walls again, still heading for its locked point.
>
> **Follow-up (2026-12-05, Aayaan): second review fixes.** A later independent review of the
> merged boss found more edge cases, now fixed:
>
> - A shockwave stepping diagonally past a wall tile's corner could still slip through, since
>   only the ends of each step were checked. Ground paths (a ground-bound missile's flight and
>   `hasGroundPath`) now check the whole rectangle the box sweeps through on each piece of the
>   step, so a box may stop a few pixels early beside a corner but never crosses one.
> - A missile with only part of a step of range left could hit a player beyond its range.
>   `EnemyProjectile.getNextStepReach()` gives the share of the next step it can still fly,
>   and only contact within that share counts.
> - The boss shoved a touching player every tick, so a player pinned against the world's edge
>   (or a wall), whom the push could not separate from it, stayed stunned for good. It now
>   shoves once per contact: `Enemy` records whether it touched the player on its latest turn.
> - Squaring up to a close player off to one side returned even when a wall blocked the
>   sidestep, which froze the boss in place (600 ticks in the review's case). It now chases
>   instead, which can route around the wall.
> - `CombatContext` carried three boss-only capabilities, which every ordinary mob's test
>   double had to stub. They moved to `BossCombatContext`, and `EnemyBehavior<C>` names the
>   narrowest context a behaviour needs; the interactor gives every mob the full one.
> - `WaveRoster` promised that every chosen kind is in `getKinds()`, but a returning boss is a
>   tougher copy. The contract now matches kinds by type ID, as the interactor already did.

> **Update (2026-12-03, Aayaan): werebear boss and hit feedback.**
>
> - **Flinch:** `Enemy.takeDamage` now marks a surviving enemy as hurt and restarts a hurt
>   timer, which the interactor advances each tick. Each mob's sprite plays its pack Hurt sheet
>   (four frames with a built-in red flash) once from that hit, unless an attack is playing, so
>   wind-ups stay readable. The flinch is only visual: it does not interrupt movement or
>   attacks, because the game was already too easy to kite.
> - **Boss waves:** `BossWaveRoster` wraps the normal roster. Every fifth wave is built exactly
>   as usual, then its first slime (or its last mob, if it rolled none) becomes the werebear.
>   The boss has 20 health, plus 5 per earlier boss wave (lowered from 25 + 10 after playtesting), and clearing its wave heals 3 (the
>   wave records its heal as it starts, so the interactor stays stateless).
> - **Size:** the werebear's idle and walk art spans 21 x 19 sheet pixels. Drawn at exactly 3x,
>   its hitbox is 63 x 57, which still fits the dungeon's 2-tile corridors: route cells are
>   tile-aligned, so any box up to 64 px routes like the orc. In a 12-spot probe (3 mobs each,
>   40 s, still player), werebear-sized mobs got within 2 tiles 32/36 times, the same as
>   orc-sized ones.
> - **Moves** (`TimedMove` Strategy, picked by `BossBehavior`, timed to the art at 6 ticks per
>   frame): slam (Attack03, spikes on frame 5, 4 damage within 2 tiles) whenever its own
>   cooldown is over, wherever the player is, the first one coming a whole cooldown after the
>   boss appears; swipe (Attack01, claw on frame 5, 3 damage within 40 px); lunge combo
>   (Attack02, blows on frames 4 and 9, 2 damage each, chasing at twice its speed in between),
>   started from up to 3 tiles away. Swipe and combo share one cooldown.
> - **Enraged:** at half health (and not mid-move) it plays a roar (its Hurt sheet), speeds up
>   by 30% for good and switches from the calm pace (2 s attacks, 6 s slams) to the enraged one
>   (1.2 s and 4 s). It is drawn tinted red, and its health panel's fill turns orange and its portrait red.

> **Update (2026-12-02, Aayaan): later waves are faster.** Playtesting showed the player
> (4 px per tick, at least 2.2x any mob) could kite whole waves in circles. Every wave after the
> first now multiplies each kind's base speed by `1 + min((n - 1) * 0.0375, 0.30)`: +3.75% per
> wave, capped at +30% from wave 9 (slime 2.34, archer 1.95, orc 1.56; tuned 2026-12-05 from
> +3% and wave 11). `MobWaveSettings` holds the
> gain and cap and the interactor applies them when it builds a wave. Ramping speed was chosen
> over a flat speed change (5-10% barely closes a 2.2x gap and makes wave 1 harsher) and over
> slowing the player (feels sluggish, and the player is another teammate's code).

> **Update (2026-11-30, Aayaan): orc, skeleton archer and mixed waves.**
>
> - **Slimes** are 10% slower: 1.8 px per tick instead of 2.
> - **Mob kinds:** each kind is an `EnemyKind` (type ID, size, speed, health) with an
>   `EnemyBehavior` (Strategy). A new mob is a new behaviour class plus a kind, with no edits to
>   the interactor. The view picks each mob's `EnemySprite` by type ID.
> - **Armored orc (brute):** 50 x 42, speed 1.2, 5 health. Within one tile (32 px) it stops and
>   winds up its axe; the blow lands 24 ticks into the 42-tick swing, for 3 damage, only if the
>   player is still within reach. It can start a new swing every 120 ticks.
> - **Skeleton archer (ranger):** 42 x 46, speed 1.5, 3 health. It approaches beyond 5 tiles,
>   backs away inside 3 tiles, and otherwise holds. Within 5 tiles it draws its bow; 36 ticks into
>   the 54-tick shot it fires a 2-damage arrow (speed 5, 10 x 10) at the player's centre at that
>   moment. It can start a new shot every 150 ticks. Arrows are `EnemyProjectile`s held by the
>   wave; they hit the player (with knockback) or vanish at the world's edge.
> - **Waves:** `ScriptedWaveRoster` makes wave 1 all slimes, wave 2 slimes plus one archer,
>   wave 3 one orc, one archer and slimes, and from wave 4 on rolls each mob: archer 35%, orc
>   25%, slime otherwise. Both chances grow 2.5 points per wave (`MobOdds`) up to 50% and 40%,
>   reached from wave 10 (tuned 2026-12-05 from 2 points and wave 12), so difficulty keeps
>   rising while at least 10% of mobs stay slimes.
>   Wave sizes still grow 3, 4, 5, ... up to 10.
> - **Wave-clear healing:** each wave after the first starts by healing the player 1
>   (`MobWaveSettings.getHealPerWave`, capped at max health by `Player.heal`). The amount
>   actually restored travels to the view as "+1 HP", shown beside the health bar.

> **Update (2026-11-30, Aayaan): health, damage and knockback.** Replaces the one-hit demo below.
>
> - **Health:** the player starts with 10 health (`Player.takeDamage`, `isAlive`); each slime
>   has 1 (`Enemy` health, defeated at 0).
> - **Slime attacks:** after the chase, each living slime that touches the player and whose
>   own 60-tick cooldown has run out deals 1 damage (`MobCombatSettings`).
> - **Knockback:** a hit pushes the player 32 px straight away from that slime over 12 ticks.
>   Meanwhile the player cannot steer and plays the wizard's hurt animation.
> - **Spell damage (Omer's code, changed with his OK):** `ProjectileDefinition` gained a damage
>   and a blast size. Fireball deals 1 to the slime hit and to every other living slime
>   overlapping a 96 px (3 x 3 tile) square around the impact. The Crystal Burst core deals 3,
>   and each shard 1, to the slime hit only. Shards fly through the enemy the core hit
>   (`Projectile.ignoreEnemy`), so one cast never strikes the same enemy twice. A defeated
>   player cannot cast.
> - **Defeat:** at 0 health the player and the wave freeze, and `DefeatPlaceholder` draws a
>   temporary "You died" overlay until Jordan's death screen replaces it.
> - **HUD:** health reaches the view through `GameState` (player) and `EnemyDisplayData`
>   (each slime). `PlayerHealthHud` and `EnemyHealthBar` draw Jordan's health-bar art.

> **Update (2026-11-23, Aayaan): terrain, no stacking, one-hit defeat.**
>
> - **Terrain:** slimes only stand on walkable tiles (dirt). The enemy data access object
>   checks every tile under a slime's hitbox with Seran's `TileMap.isWalkable`. Spawn spots on
>   water are skipped.
> - **No stacking:** living slimes keep at least 2 px apart. When the straight step is blocked,
>   by water or by another slime, a slime follows the obstacle's edge along the world axes
>   (turning at its corners) and leaves it only once heading straight can't lead back into the
>   same corner. That is a local rule rather than A\*, so a route can be a little longer than the
>   shortest one, and a dead end could still trap a slime. A test checks that, on `level1.txt`, a
>   lone slime from every spawn spot reaches every reachable player spot. A\* over the map grid
>   stays a later option.
> - **Growing waves:** wave n has 3 + (n - 1) slimes, capped at 10.
> - **Random outskirts spawns:** `RandomEdgeSpawnPositionStrategy` proposes random spots 16 to
>   80 px in from a random edge (longer edges picked more often) and at least 192 px from the
>   player; the interactor keeps only walkable, spaced-apart ones. The fixed
>   `EdgeSpawnPositionStrategy` stays for repeatable tests.
> - **One-hit defeat (demo):** `UpdateProjectilesInteractor` (Omer's, changed with his OK) calls
>   `Enemy.defeat()` on the first living enemy a fireball reaches. The defeated slime stops,
>   plays the pack's 4-frame death animation (32 ticks) and is then removed by Generate Mob
>   Waves; the next wave starts once every slime has gone. Defeated slimes are not targets and
>   do not block.
> - **Hitboxes:** the 56 x 34 hitbox is exactly the area the idle and walk art covers (a test
>   checks this pixel by pixel). F3 outlines the living slimes' hitboxes in game. The player's
>   48 x 48 box doesn't match the wizard art; that is tracked in issue #17 for Jordan.

> **Update (2026-11-20, Aayaan): scope changed from one enemy to mob waves.** The course
> needs each member to own a use case, so this became its own **Generate Mob Waves** use case
> (`use_case/generate_mob_waves`, README Use Case 2) instead of extra steps inside
> `UpdateGameInteractor`. What changed from the proposal below:
>
> - **Waves, not one enemy.** A wave of 3 slimes appears on the player's *first movement*
>   (not at startup), near the left, right and top edges. *(Changed 2026-12-03: the first wave
>   now arrives on the arena's first update, without waiting for a movement, since waiting felt
>   janky once the game had a menu.)* Only one wave is active at a time;
>   the next wave starts once every enemy in the current one has been removed.
> - **Removal seam for combat:** `EnemyWave.removeEnemy(enemy)`. Touching the player does not
>   kill an enemy. (Since 2026-11-23, fireballs defeat enemies; see the update above.)
> - **Tick order:** `GameLoop` calls the player's controller, then `EnemyWaveController`, then
>   repaints. A spell step can slot in between without touching either use case.
> - **Shared pieces delivered:** `entity/Hitbox` (axis-aligned boxes; edges and corners count
>   as touching) and `view/SpriteSheet` (loads a classpath PNG strip and cuts frames).
> - **Enemy display data** lives in its own `EnemyWaveViewModel`, not in `GameState`, so the
>   player and mob presenters never overwrite each other.
> - **Sprite:** the Tiny RPG pack's slime (`src/main/resources/sprites/enemy/slime/`), 6-frame
>   idle and walk strips of 100 x 100 frames; drawn at exactly 2x, so the hitbox is 56 x 34.
> - **Open questions answered:** no blocking terrain yet, so a straight-line chase is enough
>   (revisit if water blocks movement); art comes from the asset pack; speed is 2 px per tick
>   and enemies stop exactly at touching.
>
> The original proposal is kept below for history.

### Original enemy proposal (historical)

The remainder of this enemy proposal predates the dated updates above. It is retained as
design rationale, not current acceptance criteria or a request to change enemy systems.

One enemy appears, walks toward the player using an animated sprite, and stops when it reaches them. It has no HP, does no damage and cannot die yet.

**Behaviour (proposed)**

- Spawns once at game start, at a fixed point near a screen edge, so it is easy to test.
- Moves toward the player every tick at 2 px per tick. That is half the player's 4 px, so the player can always outrun it.
- Stops when its hitbox touches the player's hitbox, and starts chasing again when the player moves away.
- Faces the direction it is moving (sprite flips left/right) and plays an idle animation while stopped.

**Pathfinding**

The enemy starts with straight-line chase. Seran has confirmed that enemies should respect
water, so the enemy feature will need to use the terrain's walkability and navigate around
water, for example with A\* over the map grid. The map provides that information; enemy
movement and pathfinding remain Aayaan's work.

**Sprites**

- A walk animation and an idle animation, as PNG sprite sheets in `src/main/resources/sprites/enemy/`.
- Images are loaded and drawn only in the `view` layer. The `Enemy` entity knows nothing about images. It only exposes state the view needs: position, facing direction, and whether it is moving.
- The view picks the animation frame from that state plus a tick counter. For example, it could change frames every 8 ticks, which is about 7.5 frames per second.

**Where the code goes**

| Layer | Change |
| --- | --- |
| `entity` | New `Enemy` with position, size, speed, `moveToward(player)` and an overlap check |
| `use_case/update_game` | `UpdateGameInteractor` moves the enemy after the player each tick. `UpdateGameOutputData` gains the enemy's state |
| `interface_adapter/game` | `GameState` gains an enemy snapshot. `GamePresenter` fills it |
| `view` | `GamePanel` draws the enemy sprite. A small sprite-sheet loader is shared with Omer |
| `app` | `Main` creates the enemy (or a `GameWorld` that holds it) |

**Done when**

- [ ] The enemy spawns, walks to the player and stops on contact
- [ ] Walk and idle animations play, facing the right way
- [ ] Diagonal movement is not faster than straight movement
- [ ] A unit test drives `UpdateGameInteractor` with a fake presenter and checks that the enemy gets closer each tick and stops at contact

## Omer: Prepare and Cast a Spell

Drawing capture, local recognition, queued casting, projectile simulation, Chain Lightning
and Meteor Shower are connected in the current source. Recognition and casting remain
separate responsibilities under README Use Cases 3 and 4.

### Development input

Normal play uses drawing. Launching with `-Dspellbound.developmentCasting=true` replaces
drawing input with development controls: left-click Fireball, fresh E press Crystal Burst,
and fresh F press Chain Lightning. All capture the pointer through the displayed camera and
queue one fixed world aim. E/F repeat presses do not cast until release; an inaccessible,
missing or out-of-surface pointer consumes the press without a request. If a key was held
when focus was lost, release it after returning before pressing again. Focus return does
not cast or remove legitimate queued requests. `Main.installDevelopmentSpellInputs` assigns
no Meteor shortcut. Its star glyph casts Meteor Shower in normal drawing mode.

### Drawing and recognition integration

[Prepare a Spell capture](drawing-capture.md) collects one continuous left-button drag.
Release inside the arena submits it once. Each new drag starts a separate drawing; Left
Shift has no submission/grouping role and multiple drags do not combine into one cast.
The immutable drawing's bounds centre is converted to world coordinates using the last
painted viewport at release. Camera/player movement during recognition cannot change it.
Camera movement alone does not cancel a drag.

Escape during a drag cancels only; a fresh idle Escape pauses. Leaving the surface, focus
loss, deactivation, surface removal, resize or display-scale changes cancel an unfinished
drag. Clicks/tiny drags below the six-logical-pixel capture span clear quietly. Nonfinite
input or exceeding the 50,000-point limit clears the gesture and reports failure. Full or
closed delivery queues show retry feedback without submitting or overwriting another drawing.

One worker processes admitted immutable drawings in FIFO order. Clean source rendering and
CNN preprocessing are distinct: local ONNX inference uses the frozen `vector-64-v1` contract
from original vectors. It recognizes eight stable labels; the current combined registry
makes four available:

| Glyph | Recognition/cast ID | Effect name | Availability |
| --- | --- | --- | --- |
| Circle | `fireball` | Fireball | Current checkout |
| Diamond | `crystal_burst` | Crystal Burst | Current checkout |
| Zigzag | `chain_lightning` | Chain Lightning | Current checkout |
| Existing star / pentagram | `starburst` | Meteor Shower | Current checkout |

Meteor Shower replaces the original Starburst effect, retaining the trained star label
and glyph. There is no second selectable Starburst alongside it. An accepted `starburst`
prediction now queues Meteor Shower without changing the model label.
`RecognitionInteractor` compares the accepted ID with the dispatcher's available-ID set.
`RecognitionPresenter` returns on Swing's thread and queues exactly one accepted cast with
the original aim. Uncertainty or the Fireball completeness gate requests a redraw; an
unavailable label produces named feedback; model failure reports retry feedback. These
outcomes queue no cast. There is no persistent ready spell, second aiming click or expiry
timer between preparation and casting. Closed-session results are discarded.

### Shared casting contract and failure behavior

`CastSpellInputData` contains a stable spell ID and captured world aim. One thread-safe
`CastSpellController` queue accepts recognition and development requests. On a game tick,
`CastSpellDispatcher` selects the registered void `CastSpellInputBoundary`; handlers send
one success or failure through `CastSpellOutputBoundary`. `CastSpellConfiguration` derives
recognition availability from that same combined registry, including non-projectile effects.

Unknown IDs, nonfinite aim or a defeated player produce feedback without starting an effect.
Fireball/Crystal additionally require a finite, nonzero direction from the player's current
centre; coincident aim fails. Chain permits finite coincident aim but must find a first
eligible enemy. Meteor accepts any finite centre, including empty space or the player's
position; it does not clamp or recenter the circle at world boundaries. No new mana or
cooldown gate is implemented here.

All damage uses the existing numeric `Enemy.takeDamage(int)` API. Defeated enemies are not
targets; enemies reaching 0 health follow the existing defeat/death-animation lifecycle.
Removing them and starting later waves remain Generate Mob Waves responsibilities.

### Fireball and Crystal Burst projectile behavior

1. Launch one projectile from the player's current centre and derive normalized velocity
   from the fixed world aim. Velocity remains constant through and beyond the aim point.
2. Use swept hitbox contact to select the earliest living eligible enemy before world exit.
   Equal contact times keep enemy-list order. Remove the projectile and emit one impact event.
3. Fireball applies 1 damage to the direct target and every other living enemy whose hitbox
   strictly overlaps its 96 × 96 square blast centred on the collision. The direct target is
   guaranteed; other targets are deduplicated by identity, and selection precedes damage.
4. Crystal's core applies 3 damage and creates three shards in a forward fan at −25°, 0° and
   +25°. Each shard applies 1 on its own first eligible contact. Shards ignore the core's
   target; each is independent and does not split. This guarantees no core-plus-shard hit
   on the same enemy, not a general ban on different shards hitting a surviving enemy.
5. Children are published immediately and first move on the next tick. Projectiles crossing
   the world boundary disappear without an impact. They cross water and walls without using
   terrain walkability as a projectile blocker. Missed enemies do not cause steering.

Initial speed/hitbox settings in `Main`: Fireball 8 world px/tick with a 24 × 16 hitbox,
Crystal core 8 with 16 × 16, shards 10 with 8 × 8. Damage and dimensions are configuration,
not promises that every future spell shares these values. Core and shard retain spell ID
`crystal_burst` and distinct projectile types. See [Crystal Burst](crystal-burst.md).

### Chain Lightning

Chain Lightning uses the zigzag glyph and stable ID `chain_lightning`. The selected Gold
Snap visual draws angular gold-white bolts, amber glow and cosmetic splinters.

`ChainLightningCastInteractor` takes the living-enemy list and selects the candidate
nearest the captured aim, within both aim tolerance and caster-to-target reach, whose
centre is visible in a straight line from the caster's centre. A hidden candidate near
the aim is skipped for a visible one. Each next target is the nearest unvisited living
enemy within jump range and visible from the previous target's centre. Distances use
hitbox centres; ties keep source order, and identity tracking prevents repeats.

The interactor owns `LineOfSightDataAccessInterface`. `TerrainLineOfSightDataAccessObject`
implements it through `TileMap.isLineWalkable`, using the same terrain walkability as
mobs. Every crossed tile must be open; a line through a corner also needs both side tiles
open. Thus walls and water can block the first strike or any later jump. Fireball,
Crystal Burst and Meteor Shower still pass over terrain.

Current defaults in `Main` are up to **three distinct enemies**, 320-world-pixel initial
reach, 128-pixel aim tolerance, 192-pixel jump range and 2 damage each (10, 4 and 6 tiles
respectively on the 32-pixel map). These are configurable combat values. No candidate in
range reports the existing no-enemy-near-aim failure. If every nearby candidate is hidden,
feedback says "Walls or water block the lightning." Both failures produce no damage/path.
A hidden next candidate is skipped for the nearest visible one in jump range; if none
remains, the shorter chain succeeds.

The whole chain and its world coordinates are captured before applying numeric damage
once per target on the game-loop thread. There is no projectile flight or later collision.
The immutable path starts at the caster centre and includes the captured target centres;
later movement cannot move or retarget it. `SpellPathLayer` drains path events and retains
cosmetic playback. Gold Snap shows all segments together, with eight poses at two
projectile-animation ticks per pose under normal painting. Slow paints may lengthen the
fade, never delay or repeat damage. The terrain checks are Aayaan's contribution to this
casting path.

### Meteor Shower

Meteor Shower displays that name with the unchanged `starburst` ID and existing star glyph.
The accepted medium-v3 pattern uses a fixed captured-world-aim circle of **240 world pixels
radius**, with **24 staggered landings**. Independent falling visuals lead to scheduled
ground impacts; they are not Fireball/Crystal simulated projectiles and cannot hit in flight.

The `Main` wiring supplies validated immutable `MeteorShowerSettings`: radius 240,
local splash 96 × 96 world pixels, initial damage 1 and lifetime 360 ticks (6 seconds at 60 Hz).
The splash is an independent setting initially matching Fireball's 3 × 3 tile footprint;
future Fireball tuning does not automatically change it.

Only one shower falls at a time. While a shower is active, another Meteor cast is refused
with "A meteor shower is already falling." and changes nothing; a cast succeeds again once
the active shower expires at age 360.

`referenceLandings()` stores the approved offsets, including intentionally repeated
positions. Current landing ages, in simulation ticks at 60 Hz, are:

```text
60, 72, 73, 87, 88, 100, 104, 114, 127, 140, 154, 167,
181, 183, 194, 199, 208, 215, 221, 234, 248, 261, 275, 288
```

The first update publishes age zero, then age advances once per update. The first impact
is at 1 second and the last at 4.8 seconds; the shower expires at age 360. Descents last
43.2 ticks (about 0.72 seconds) from an offset of (−150, −265) relative to the landing.
Four retained impact poses have nominal holds of 7, 7, 8 and 7 ticks (about 0.48 seconds),
putting the final normal-rate flash near 5.28 seconds. Slow/missed paints may extend a
flash: each consumed event starts at pose zero and advances at most one pose per paint.
Authoritative hits still occur at the scheduled simulation ages and never wait for paint.

At each due landing, `UpdateMeteorShowersInteractor` takes fresh living-enemy targets.
Eligibility requires strict hitbox overlap with the landing's square splash **and** the
overall circle; exact tangency is excluded using the existing hitbox tolerance. This is a
hitbox-overlap rule, not an enemy-centre-inside rule. Identity deduplication permits one hit
per enemy per landing while keeping different enemies at the same position distinct.
Selection completes before damage for that landing. Surviving targets may be hit again
by other landings; late entrants may be hit, and targets that leave the area are excluded.
A target wholly outside the overall circle is protected even when a square crosses its edge.

Empty casts and missed landings retain the full visual schedule. A landing point outside
world bounds applies no damage and still emits its impact visual. Walls do not intercept
descents, shift the centre or alter terrain. Standing in the circle, descents and fading
flashes apply no damage; only due ground landings do. Multiple casts retain independent
centres, ages and schedules. No health, enemy movement, world or camera redesign is needed.

### Animation and presentation

The current checkout supplies projectile snapshots/impacts, Chain paths, Meteor shower
snapshots and independent Meteor impact events.

Views own image loading, frame selection, rotation and cosmetic playback. Fireball's
seven-frame sheet loops zero-based frames 0–3 at five ticks per flight frame and plays
frames 4–6 once on contact. Crystal uses the selected Obsidian Lance strips. Meteor loads
two transparent four-frame 128-pixel strips with fixed origins, drawing flight at 128 and
impact at 160 pixels; those visual sizes do not define collision geometry.

`CastSpellPresenter` converts immutable output values into immutable adapter state.
`CastSpellViewModel` retains separate projectile-impact, Chain-path and Meteor-impact
queues, plus independent projectile and Meteor snapshots/ticks;
`MeteorShowerLayer` consumes that queue and owns cosmetic playback. Each has one rendering consumer that retains events until
cosmetic playback finishes, so a slower renderer does not lose events. Feedback updates,
projectile snapshots/tick and Meteor snapshots/tick preserve one another's state and queues.
Chain cosmetics use the projectile animation tick; Meteor has an independent animation
tick and per-cast simulation ages. Renderers read display values, never live entities.

### Responsibilities

| Layer | Responsibility |
| --- | --- |
| `entity` | Spell identity, projectile fixed velocity/hitbox, immutable Chain/Meteor settings, per-cast Meteor centre/age/schedule state, existing enemy numeric health |
| `use_case/prepare_spell` | Capture lifecycle, immutable submission/aim, recognition routing and use-case-owned input/output/admission ports |
| `use_case/cast_spell` | Dispatcher, launch/target validation, terrain-gated Chain selection/damage, projectile simulation and scheduled Meteor impacts; narrow data ports and immutable output |
| `data_access` | Shared session player/wave/projectile/shower storage, bounded drawing delivery, terrain line-of-sight adapter and local ONNX recognition adapter |
| `interface_adapter` | Drawing/cast controllers, presenters, immutable display state and independent retained event queues |
| `view` | Swing controls, camera-transformed drawing, sprite/path/meteor playback and feedback |
| `app` | One combined registry, recognition availability, concrete dependency wiring and controller scheduling |

### Threading and clock ownership

Swing owns input/capture and drawing presentation. A bounded queue transfers immutable
drawings to one background worker; recognition returns through its presenter on Swing's
thread and queues accepted casts. Neither drawing nor inference blocks the simulation.

`GameLoop` schedules player movement, then enemy waves, then the casting controller, then
repaint. The casting controller drains cast requests, updates projectiles, then updates
Meteor showers. All target selection, numeric damage, projectile mutation and shower
scheduling happen on that game-loop thread through use-case boundaries.

The projectile updater owns its tick (also used for Chain cosmetics). The Meteor updater
owns a separate tick, and each `MeteorShower` owns its age/next landing; its insertion and
update ports are separate. Meteor's tick continues while the player is alive even if its
active list is empty, allowing retained flashes to finish. Pause skips updates with no
catch-up. Player defeat freezes simulation ages, damage and both animation ticks. Painting
at a frozen tick cannot advance an existing playback pose or apply another hit.

### Behavior to verify when changing casting

These are maintenance criteria, not a report of a test run performed for this document.

- A drawing accepted for an available ID queues one cast at the captured aim; rejected,
  unavailable, cancelled and failed drawings queue none.
- Projectile direction stays fixed; swept contact catches crossed enemies; world exit has
  no impact. Fireball splash and Crystal's core-target exclusion retain their own rules.
- Chain chooses at most three distinct living targets with clear terrain lines, applies
  numeric damage immediately and publishes one fixed cosmetic path.
- A hidden first or next candidate is skipped for a visible one in range. No first
  candidate reports range failure; all nearby candidates hidden report the wall/water
  failure. No visible next candidate ends a valid shorter chain.
- Meteor preserves the 240-radius/24-landing schedule, resolves fresh targets per landing,
  permits survivor/late-entry hits, protects wholly outside targets and animates misses.
  Only one shower falls at a time; a second cast is refused until the first expires.
- Descending/standing/fading Meteor visuals cause no damage. Pause/defeat freeze clocks.
- Mixed spell feedback, snapshots, event queues and rendering retain independent state.
- Balance changes use the existing configuration and health API; teammate ownership remains
  unchanged. No additional use case is needed for another registered spell effect.

### Source references

- [Drawing wiring and mode selection](../../src/main/java/app/DrawingFeature.java)
- [Combined registration and defaults](../../src/main/java/app/Main.java)
- [Casting configuration](../../src/main/java/app/CastSpellConfiguration.java)
- [Dispatcher](../../src/main/java/use_case/cast_spell/CastSpellDispatcher.java)
- [Chain handler](../../src/main/java/use_case/cast_spell/ChainLightningCastInteractor.java)
- [Terrain line-of-sight port](../../src/main/java/use_case/cast_spell/LineOfSightDataAccessInterface.java)
- [Terrain line-of-sight adapter](../../src/main/java/data_access/TerrainLineOfSightDataAccessObject.java)
- [Tile line traversal](../../src/main/java/entity/TileMap.java)
- [Meteor settings and reference schedule](../../src/main/java/entity/MeteorShowerSettings.java)
- [Meteor cast handler](../../src/main/java/use_case/cast_spell/CastMeteorShowerInteractor.java)
- [Meteor updater](../../src/main/java/use_case/cast_spell/UpdateMeteorShowersInteractor.java)
- [Presentation state and event queues](../../src/main/java/interface_adapter/cast_spell/CastSpellViewModel.java)

## Seran: tile map

> **Historical map MVP checkpoint (November 2026).** The following original map scope,
> evidence and acceptance steps are preserved for Seran. They describe `level1.txt` and
> the original one-screen terrain, not the current dungeon/camera or today's test results.
> The current dungeon and shared camera transform are documented in the README. To repeat
> the original-map steps, select that map in application wiring; the old left-click Fireball
> check additionally requires development casting mode. Normal left-button input draws.

The world becomes a grid of 32 px tiles read from a text file where each number is one tile type: 0 = water, 1 = dirt. The 960 × 640 window holds exactly 30 × 20 tiles, so a screen-sized map is a file of 20 lines with 30 numbers each. The map loads once at startup. It is not part of the per-tick path.

**Map file format**

- One file per map in `src/main/resources/maps/`, for example `level1.txt`.
- One line per row of tiles, with numbers separated by spaces. Spaces leave room for tile ids above 9 later.
- Lines starting with `#` are comments, and blank lines are skipped, so the file can carry notes.

Example: an 8 × 5 corner of a map with a lake on the right.

```
# 0 = water, 1 = dirt
1 1 1 1 1 0 0 0
1 1 1 1 0 0 0 0
1 1 1 1 1 0 0 0
1 1 1 1 1 1 0 0
1 1 1 1 1 1 1 1
```

**Tile design: keep images out of the tile**

An `image()` method on the tile class would mean the `entity` layer imports AWT image classes, which breaks the dependency rule. It would also stop tests from creating a map without the image files present. Instead, the entity says *what* a tile is, and the view decides *how it looks*:

```java
// entity/TileType.java
public interface TileType {
    int getId();
    boolean isWalkable();
}
```

`WaterTileType` implements ID 0 with walking blocked, and `DirtTileType` implements ID 1 with walking allowed. Implementations must be immutable so a grid can safely share terrain objects.

`TileTypeRegistry` receives a list of terrain objects and builds an ID lookup. Its `fromId(id)` returns the registered object or throws an error for an unknown ID; construction rejects duplicate IDs and null entries. Adding another terrain implementation does not require changing the registry or `TileMap`.

`MapBuilder` constructs the registry with one water object and one dirt object and passes it to the file reader. The map shares those two objects across all 600 cells. If a tile later needs its own state, such as a door that opens, a `Tile` class can wrap a `TileType` plus that state.

**Where the code goes**

| Layer | Change |
| --- | --- |
| `entity` | `TileType` interface, `WaterTileType`, `DirtTileType`, and `TileTypeRegistry`. `TileMap` holds a `TileType[][]` grid (rows × columns) and the tile size, with `getTile(col, row)`, `tileAtPixel(x, y)`, `isWalkable(x, y)` and width and height in pixels |
| `use_case/load_map` | `LoadMapInputBoundary.execute` accepts immutable `LoadMapInputData` and returns `void`. `LoadMapInteractor` calls `MapDataAccessInterface.load(mapName)`, converts the map to immutable `LoadMapOutputData` (tile IDs and tile size), and calls `LoadMapOutputBoundary` for success or failure |
| `data_access` | `FileMapDataAccessObject` implements `MapDataAccessInterface`. It reads a UTF-8 classpath resource under `maps/` and parses it into a `TileMap` using the supplied terrain registry and tile size |
| `interface_adapter/map` | `MapController` builds the request. `MapPresenter` updates immutable `MapState` in `MapViewModel` and fires a property-change notification. State contains IDs, dimensions and error text; it has no entity or image references |
| `view` | `TileSprites` implements `TileImageSource`; `MapRenderer` caches the complete image from `MapState`. `MapLayer` draws the image and error banner in `GamePanel`, behind and above the player respectively. `GameWindow` displays startup errors |
| `app` | `Main` supplies map and image configuration to `MapBuilder`, which wires and runs map loading and prepares a `MapLayer`. Startup opens the game and starts the loop only if preparation succeeds |

**Parsing rules**

- Every row must have the same number of tiles.
- An unknown number stops loading with an error that names the line and column.
- A missing or empty file is an error too, so a mistake shows up at startup instead of as a blank screen.
- Non-integer IDs and IDs outside the Java integer range are rejected. Error locations use the original file's one-based line number and one-based tile column, including when comments or blank lines precede the error.
- Loading failures use `MapLoadingException`, owned by `use_case/load_map`; file APIs stay in `data_access`. The interactor catches these failures and calls `prepareFailView`; no loading exception escapes to the controller.

**Load-map design and current checkpoint**

The player goal is Enter the World (README Use Case 5). The terrain map is an entity; the map
name, terrain IDs and tile size are values. Loading is the interactor's responsibility,
reading and parsing belong to the data-access object, and formatting and publishing display
state belong to the presenter. The controller only packages the request.

The main scenario follows `MapController` -> `LoadMapInputBoundary` / `LoadMapInteractor` ->
`MapDataAccessInterface` -> `TileMap` -> `LoadMapOutputBoundary` -> `MapPresenter` ->
`MapViewModel`. Output data and state copy their arrays to keep published snapshots immutable.
Views read only the map view model, never the entity or use-case output data.

README extension 2a (missing name) goes directly from the interactor to the failure output.
Extensions 2b (unavailable/unreadable) and 2c (empty/malformed) arrive as `MapLoadingException`
and follow the same failure output. The presenter keeps any previous map and publishes an
error message; a successful retry replaces the map and clears the error. Tests cover these
paths with in-memory data access and a recording output boundary, plus presenter state and
notifications. No Swing or real files are needed to test the interactor.

**Drawing**

The map doesn't change between ticks, so don't copy it into `GameState` every tick.
The combined step 5 supplies `maps/level1.txt` and two 32 × 32 PNG resources under `tiles/`:
solid green `dirt.png` and solid blue `water.png`. The map has an open dirt centre and two
water areas, with dirt around the edges.

`TileSprites` in `view` loads an injected ID-to-resource-path mapping once and checks that
every image has the expected tile dimensions. It reports missing, unreadable or incorrectly
sized images with their resource paths. It implements `TileImageSource`, a view-only image
lookup interface (not a use-case boundary). `MapRenderer` receives that interface through
its constructor and renders `MapState` into one cached `BufferedImage`, using the state's
pixel dimensions. Neither helper imports entities or use cases, and neither decides terrain
walkability. Adding an image mapping does not require a type switch in the renderer.

On the main path, the renderer reads IDs from the state and looks up each image. Repeated
renders reuse the cache until the tile IDs or tile size change. Empty state has no image;
loading errors remain available as display text. An unsupported image ID produces a rendering
error and preserves the last complete image, never a partially drawn replacement. Image
resource and initial rendering errors are reported during startup. Later loading/rendering
errors appear in the panel's error banner. Only `app` chooses the concrete resource mappings
and connects the helpers.

**Startup and panel integration (original step 7)**

`Main` delegates map wiring to `MapBuilder`, which constructs the terrain registry, map
view model, presenter, interactor and controller, then loads `level1.txt` once through the
controller. It loads the image resources and prepares the cached map before the game loop
starts. A failed map load or image preparation reports one error through an injected callback
and returns no layer. `Main` supplies the startup dialog callback and returns without opening
a playable window or starting the loop on failure. Tests supply a recording callback.

`MapLayer` in `view` reads `MapViewModel` and uses the injected renderer to draw the background
and wrapped error text. `GamePanel` draws terrain, enemies, the animated wizard and
projectiles in that order, followed by any map error banner. It registers a repaint listener while displayed and removes it when
detached. Repaint requests can arrive on any thread; rendering stays on Swing's
event thread. Reading the current state when painting also handles a map loaded before
the panel's listener was registered. The existing game-loop and movement rules stay unchanged.

The shipped map produces a 960 × 640 image. A smaller map keeps its own pixel dimensions;
the renderer does not stretch it to the window. `GamePanel` draws this image once
per frame behind the player. All image work stays in `view`.

Tests verify the real arena's dimensions and terrain, the exact solid colours and sizes of
the PNGs, rendering positions, cache reuse and replacement, and image-resource/rendering
failures. A production integration test connects the real resource loader through the use-case
and presentation flow to the renderer, without a window. It checks that a failed subsequent
map load keeps the same rendered image and that a successful retry clears the error.
Startup tests cover missing/blank names, unavailable/empty/malformed maps, image-loading
failures and missing terrain-image mappings. Panel tests cover initial and later map states,
draw order, error banners, cache reuse and listener cleanup. Movement integration tests drive
the existing keyboard/controller/interactor/presenter flow and paint the animated wizard
over the map. A mouse-casting integration test runs the combined game loop and verifies
that a fireball moves and renders across water.
Seran confirmed the running-game display and keyboard-focus checks during final verification.

**Confirmed collision and artwork scope**

- Player-water collision is deferred; this map checkpoint does not change player movement.
  (Since done in Use Case 1: water and the dungeon's walls now stop the wizard, so the
  "Walk across water" step below no longer applies.)
- Enemies should respect water. `TileMap.isWalkable` supplies the terrain rule, and the enemy
  feature must consume it through an appropriate inner-layer dependency, not through the view.
  (Done 2026-11-23 through `GenerateMobWavesDataAccessInterface.isWalkable`.)
- Fireballs cross water; terrain walkability must not be used to block their flight.
- Dirt is a solid green square and water is a solid blue square. Detailed artwork and camera
  behaviour are deferred.

**Done when**

- [x] `level1.txt` (30 × 20) loads, and dirt and water sprites draw behind the player
- [x] Editing a number in the file changes the map on the next run, with no code change
- [x] A bad file (uneven rows or an unknown number) stops with a clear error that names the line
- [x] Unit tests parse a small map string into a `TileMap` and check `tileAtPixel` and `isWalkable`
- [x] The production arena and both placeholder PNGs load and render correctly without a window
- [x] Cached rendering reuses unchanged terrain and preserves the last complete image on failure

### Final verification (original step 8)

Completed November 20, 2026. This is the final checkpoint after combining the original
resource and rendering steps; it is renumbered step 7. The map MVP meets its acceptance
criteria. This checkpoint changes documentation and adds a panel preview; no production
Java, movement rules, build configuration or terrain resources needed changes.

| Check | Evidence |
| --- | --- |
| Automated regression suite | `mvn -q test`: 121 tests, zero failures, errors or skipped tests |
| Clean Architecture and Java compatibility | All six `AGENTS.md` dependency checks produced no matches; all production sources compiled with `javac --release 11` |
| Production arena | Startup preparation and panel tests verify the 30 × 20 grid, 32 × 32 tiles, 960 × 640 background and player drawn above it; Seran confirmed the live green arena, two blue water areas and white player |
| Editing only terrain data | Fresh JVMs loaded temporary copies of `level1.txt` through the real `MapBuilder` and painted `GamePanel`; changing the first terrain ID from `1` to `0` changed the top-left tile from green to blue without changing Java code |
| Invalid terrain data | Fresh-process checks rejected ID `9` at line 3, column 1 and a short row at line 4, column 30; startup returned no layer and reported one clear error. The committed map was not modified |
| Resource lookup | The fresh-process checks ran outside the project directory, confirming that lookup uses classpath resources |
| Other failure paths | Tests cover absent/blank map names, missing/unreadable/empty/malformed maps, missing/corrupt/incorrectly sized images, missing image mappings, and preserving the last complete image on a later failure |
| Drawing and updates | Tests cover paint order, original map dimensions, cache reuse, error banners, recovery and repaint-listener cleanup. The production panel's offscreen preview was visually inspected |
| Keyboard and movement | Seran confirmed movement without first clicking the game, both WASD and arrow keys, stopping on release, and crossing water. Automated movement tests also pass |

The desktop automation tool could launch but could not access the Java window. Live display
and keyboard observations above therefore come from Seran's manual check; the automated
panel preview is not presented as a screenshot of the running window. No architecture rules
were bent, and no new dependencies were added.

**Repeat the acceptance check**

1. Run `mvn -q test`, then `mvn compile exec:java -Dexec.mainClass=app.Main`.
2. Confirm the green arena, two blue water areas and animated wizard. Use WASD and all four arrow
   keys before clicking the panel; release the keys to stop. Walk across water. Left-click
   toward a water area and confirm that fireballs travel across it.
3. Close the game. In `src/main/resources/maps/level1.txt`, change the first terrain ID on
   line 3 from `1` to `0`, keeping 30 entries per row. Run the same compile/start command;
   the top-left 32 × 32 tile should now be blue.
4. Close the game, undo that edit, then temporarily use ID `9` or remove one entry from a
   row. Recompile and start: an error dialog should name the problem's line and column,
   and a playable game should not open.
5. Restore the original resource, recompile and start again. The original arena should return.

**Ideas for later**

- More tile types: 2 = stone wall, 3 = grass, 4 = sand
- Spawn markers in the file (for example 8 = player start, 9 = enemy spawn) that draw as dirt
- Maps bigger than the screen, with a camera that follows the player
- Randomly generated maps that write the same number format, so the loader doesn't change
- Shoreline edge tiles where dirt meets water (autotiling)

## Shared pieces and coordination

The implemented use cases share the existing player, enemy wave, terrain and session
storage through inner-layer ports. Separate player, enemy and casting view models avoid
one presenter overwriting another's snapshots. No combined `GameWorld` entity is required
by the current casting contract.

| Shared piece | Existing responsibility | Integration rule |
| --- | --- | --- |
| `entity/Hitbox` | Aayaan's shared domain geometry | Reuse swept contact, strict overlap and tolerance rules |
| `view/SpriteSheet` | Shared sprite loader delivered with enemy work | Images and animation stay in the view |
| Numeric health, damage, enemy defeat/removal | Aayaan's combat integration; Jordan's player/UI work | Spell handlers call the existing numeric API; wave lifecycle remains in Generate Mob Waves |
| Map walkability and world/camera integration | Seran | Enemy navigation and Chain line-of-sight use terrain; spell visuals use the existing transform |
| Drawing, recognition and effect scheduling | Omer | One combined casting registry/queue with immutable boundary data |

**Current tick order**, scheduled by `GameLoop` through controllers:

1. Read movement keys and update the player.
2. Update mob waves, movement and attacks.
3. Drain queued casts through the shared dispatcher.
4. Update projectile movement/contacts, then resolve scheduled Meteor impacts.
5. Request repaint; each layer reads its own immutable display state and retained events.

**Conventions to keep**

- World coordinates are pixels, origin at top-left, y increasing downward. Positions use
  doubles; presenters/views handle display formatting.
- The last painted viewport converts drawing/cursor coordinates to world aim once.
  Painting subtracts the current camera origin; fixed captured paths/landings do not move
  with the player. HUD and drawing ink stay in screen coordinates.
- Use-case input/output/data-access interfaces belong to the use-case layer. Dependencies
  point inward; output travels through interfaces implemented by outer presenters.
- `SplashTargetSelector` shares living square-overlap
  selection between projectile splash and Meteor. Fireball's direct-target guarantee, Crystal's ignored core target, and
  Meteor's overall-circle/world-bound checks remain with their respective callers.

## Out of scope

The spell update does not redesign enemies, player movement, health UI, maps or camera.
Future mana/cooldown gates, status effects, upgrades, chests and sound remain separate work.
Initial numeric damage, Chain ranges and Meteor splash/timing are configurable; later
balance changes remain with the combat owner and do not imply a new health system.

### Original milestone exclusions (historical)

The November 16 proposal excluded the following. Several have since been implemented;
this list records original scope rather than current restrictions:

- HP, damage and death, for both the player and enemies
- Waves, more than one enemy, and different enemy types
- Spells other than the fireball, plus mana and cooldowns
- Upgrades, chests and sound
- Maps bigger than one screen, a scrolling camera, and tile types beyond water and dirt

## Resolved decisions and remaining tuning

The earlier recognition/casting questions are settled by the current implementation:

- **Recognizer:** a local ONNX CNN, with frozen vector preprocessing and rejection policy,
  replaces the earlier circle-check/$1 alternatives.
- **Submission and aim:** one left-button drag submits on release, using its bounds centre
  and the displayed camera. Left Shift/multiple-stroke grouping and a second aiming click
  are not the current controls.
- **Readiness:** an accepted available ID immediately queues one cast; there is no stored
  ready Fireball or readiness-expiry timer.
- **Use-case split:** Prepare a Spell owns capture/recognition; Cast a Spell owns supported
  effects, through the shared dispatcher. Player updates and Generate Mob Waves remain
  separate goals. Per-spell registration does not introduce duplicate user stories.
- **Shared world:** the current ports share existing entities and dimensions without a
  new `GameWorld`. Shared `Hitbox` and `SpriteSheet` helpers are already present.
- **Enemy/map integration:** enemy art, movement, wave spawning and navigation are documented
  in Aayaan's dated updates and the README. The original map uses 32-pixel tiles and
  whitespace-separated IDs. Water blocks enemies and Chain Lightning; projectiles and meteors cross it. Original
  solid-colour artwork and deferred camera scope belong to the historical map checkpoint,
  not a proposal to remove the dungeon/camera.

Future balance can tune the current named settings with the responsible teammates. Those
choices do not reopen settled recognition, input, aim or architecture decisions.

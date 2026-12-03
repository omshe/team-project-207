# SpellBook: Enemy, Spell & Map Spec

2026-11-16 · Jordan Lin

## Overview

This milestone adds the first enemy (Aayaan), the first spell, a fireball (Omer), and a tile map loaded from a text file (Seran), on top of the core loop that already moves the player with WASD. Everything below is a starting proposal: numbers and designs marked *proposed* are defaults to confirm or change when we talk them through (see Open questions).

| Owner | Feature | Branch (proposed) | Done when |
| --- | --- | --- | --- |
| Aayaan | Enemy that chases the player | `feat/enemy` | An animated enemy walks to the player and stops on contact |
| Omer | Fireball spell | `feat/fireball-spell` | The development shortcut launches an animated fireball toward the pointer |
| Seran | Tile map from a text file | `feat/tile-map` | The game draws a dirt-and-water map read from a file of tile numbers |

All three features build on `feature/core-loop` (the movable player), which is open as PR #2 and not on `main` yet. Branch from it, or wait until it merges. Commits follow Conventional Commits, and each feature goes in by pull request with one teammate reviewing.

## How new features plug in

No feature needs a new architecture. The enemy and the fireball add to the same once-per-tick path the player already uses, so work through it in the order shown. The map is the exception: it loads once at startup through a new `data_access` package, and the tick path then reads it. Lines starting with `+` are new this milestone (proposed).

```mermaid
flowchart LR
    Input["<b>KeyboardInput</b><br/>view<br/>WASD held flags<br/>+ MouseInput (Omer)"]
    Loop["<b>GameLoop</b><br/>app<br/>60 ticks/s, polls input<br/>+ passes strokes, clicks"]
    Controller["<b>GameController</b><br/>interface adapter<br/>keys to UpdateGameInputData<br/>+ stroke and aim point"]
    Interactor["<b>UpdateGameInteractor</b><br/>use case<br/>moves and clamps player<br/>+ enemy chase (Aayaan)<br/>+ fireball flight (Omer)"]
    Entities["<b>Entities</b><br/>entity<br/>Player<br/>+ Enemy (Aayaan)<br/>+ Fireball (Omer)"]
    Presenter["<b>GamePresenter</b><br/>interface adapter<br/>OutputData to GameState<br/>+ enemy, fireball data"]
    ViewModel["<b>GameViewModel</b><br/>interface adapter<br/>holds latest GameState<br/>+ enemy, fireball lists"]
    Panel["<b>GamePanel</b><br/>view<br/>draws the player box<br/>+ enemy and fire sprites"]

    Input --> Loop --> Controller --> Interactor
    Interactor --> Entities
    Interactor --> Presenter --> ViewModel --> Panel
    Loop -. "repaint() every tick" .-> Panel
```

Key presses and mouse strokes are only recorded by the `view` layer. `GameLoop` reads them 60 times a second and calls the controller. The interactor applies the game rules to the entities, and the presenter turns the result into a `GameState` that `GamePanel` draws. Imports only point inward (`view` → `interface_adapter` → `use_case` → `entity`). The use case reaches the presenter only through the `UpdateGameOutputBoundary` interface.

## Aayaan: first enemy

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
> first now multiplies each kind's base speed by `1 + min((n - 1) * 0.03, 0.30)`: +3% per wave,
> capped at +30% from wave 11 (slime 2.34, archer 1.95, orc 1.56). `MobWaveSettings` holds the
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
>   25%, slime otherwise. Both chances grow 2 points per wave (`MobOdds`) up to 50% and 40%,
>   reached from wave 12, so difficulty keeps rising while at least 10% of mobs stay slimes.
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
>   (each slime). `PlayerHealthHud` and `EnemyHealthBar` draw Jordan's health-bar art to the
>   layout in `docs/ui/health-bars/README.md`.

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

## Omer: first spell (fireball)

Cast a Spell is implemented independently of Prepare a Spell.

The projectile entity, launch use case, and shared in-memory storage are
implemented and unit tested. Simulation, input integration, and rendering
are the next implementation steps.

### Development input

Launch with the VM option `-Dspellbook.developmentCasting=true` to enable the temporary
left-click Fireball shortcut. Each click supplies the spell ID and a fixed world reference point.
The default drawing session reserves primary mouse input for strokes.

### Drawing and recognition integration

[Prepare a Spell capture](drawing-capture.md) collects one stroke per left-button drag.
Releasing the button submits a deliberate stroke and fixes its bounding-box centre in the world.
Local recognition supplies an accepted, registered spell ID and its fixed aim to Cast a
Spell. A rejection produces zero cast requests.

### Projectile behavior

1. Launch from the player's current centre.
2. Calculate the initial direction using the supplied world reference point.
3. Maintain constant velocity, including after passing through that point.
4. On the first enemy contact, remove the projectile and emit one impact event
   containing the spell identity and collision position.
5. On world exit, remove the projectile without an impact event.

Enemy movement leaves the projectile's velocity fixed.
Since 2026-11-30 the contacted enemy loses the projectile's damage instead of being defeated
outright, and a Fireball also damages every living enemy in its 96 px blast (see Aayaan's
2026-11-30 update).

### Animation

The view owns image loading, frame selection, rotation, and animation timing.

The supplied fireball sheet contains seven visible frames in a 700 × 100 image.
Store the prepared resource under src/main/resources/sprites/spells/fireball/.

Proposed playback for visual verification:
- Loop frames 1–4 throughout flight.
- Play frames 5–7 once on enemy impact, ending with the circular frame.
- Start with five game ticks per frame and adjust after viewing it in-game.
- Remove the impact visual after its final frame has been displayed.

### Responsibilities

| Layer | Responsibility |
| --- | --- |
| entity | Projectile position, fixed velocity, and hitbox |
| use_case/cast_spell | Launch validation, movement, collision, expiration, and impact output |
| data_access | Shared player, enemy wave, and projectile storage |
| interface_adapter/cast_spell | Controllers, presenters, and immutable display state |
| view | Temporary input, flight animation, and impact playback |
| app | Dependency wiring and controller scheduling |

### Threading

Mouse events arrive on Swing's thread, but the game loop runs on its own thread. A finished stroke is a list of points, so it can't be shared through a `volatile` boolean the way WASD keys are. Hand it over through a thread-safe queue such as `ConcurrentLinkedQueue`, so a stroke is never read while it is still being built and never lost between ticks.

The completed-stroke handoff applies when Prepare a Spell is implemented.

For Cast a Spell, mouse input queues an immutable request containing the
spell ID and captured world aim point. The game loop processes each request
once through the casting controller. Projectile creation, movement, collision
checks, and removal happen on the game-loop thread. The view reads display
snapshots and renders flight and impact animations.

When Prepare a Spell is implemented, drawing recognition runs in a background worker.
Successful recognition supplies a casting request through the same queue.

### Acceptance checklist

- [ ] One valid request launches one projectile.
- [ ] Movement speed is consistent in every direction.
- [ ] Flight continues beyond the original aim point.
- [ ] Collision detection catches enemies crossed between tick positions.
- [ ] Enemy contact produces exactly one impact event and defeats exactly one enemy (changed
  from "preserves the enemy" on 2026-11-23).
- [ ] World exit produces no impact event.
- [ ] Flight animation loops and impact animation plays once.
- [ ] Multiple projectiles and impact animations can coexist.
- [ ] Player movement and enemy pursuit continue working.
- [ ] Tests cover launch, simulation, expiration, and presentation.

## Seran: tile map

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

The enemy and the fireball both edit the same five files: `UpdateGameInteractor`, `UpdateGameOutputData`, `GameState`, `GamePresenter` and `GamePanel`. Agreeing on these shared pieces first avoids painful merge conflicts.

| Shared piece | Proposed owner | Why it is shared |
| --- | --- | --- |
| Hitbox overlap check (axis-aligned boxes) in `entity` | Aayaan | The enemy stops on contact, and the fireball disappears on hitting the enemy |
| Sprite-sheet loader in `view` (load PNG, cut frames, pick frame by tick) | Aayaan | Enemy and fireball are both animated |
| `GameState` shape: lists of enemy and fireball snapshots | Both, agreed up front | Both add fields to it and to `UpdateGameOutputData` |
| Order of steps inside one tick | Both, agreed up front | The fireball's hit check needs the enemy's position for that tick |
| Tile size (32 px) and `TileMap.isWalkable` | Seran | Player movement and the enemy's pathfinding both ask the map which tiles block them |

**Proposed tick order** inside `UpdateGameInteractor.execute`:

1. Move and clamp the player
2. Handle a finished stroke (ready a spell) and a click (launch a fireball)
3. Move the enemy toward the player, stopping on contact
4. Move fireballs and remove any that hit the enemy or left the screen
5. Send everything to the presenter

**Conventions to keep**

- Coordinates are pixels with the origin at the top-left, and y grows downward.
- Entities store positions as `double`. Only the presenter rounds to `int`.
- Entities never import Swing. The use case talks to the presenter only through `UpdateGameOutputBoundary`.

## Out of scope

These wait for a later milestone, so none of the three features should build them now:

- HP, damage and death, for both the player and enemies
- Waves, more than one enemy, and different enemy types
- Spells other than the fireball, plus mana and cooldowns
- Upgrades, chests and sound
- Maps bigger than one screen, a scrolling camera, and tile types beyond water and dirt

## Open questions

Settle these with Aayaan, Omer and Seran before coding starts, then tick each one off and update the sections above.

**For Aayaan**

- [x] Terrain decision: enemies should respect water. Integrating movement/pathfinding remains part of the enemy feature.
- [ ] Where does the sprite art come from (made ourselves or a free asset pack), and what size are the frames?
- [ ] Is 2 px per tick the right enemy speed, and should it stop on touching or a few pixels before?

**For Omer**

- [ ] Simple circle check or the $1 Unistroke Recognizer?
- [ ] Does aiming fire on a separate click, or on the release of a second drag?
- [ ] Does a ready fireball expire after a few seconds if not used?
- [ ] A new `cast_spell` use case, or fold everything into `update_game`?

**For Seran**

- [x] Use 32 × 32 px tiles.
- [x] Player collision is deferred; the map is only drawn for now.
- [x] Fireballs fly over water.
- [x] Use one solid-colour 32 × 32 PNG per terrain type: green dirt and blue water. Artwork comes later.
- [x] Use whitespace-separated numbers so IDs can contain more than one digit.

**For both**

- [ ] Does each person need their own use case for the course rubric? If yes, how do we split `update_game`?
- [ ] Should `Player`, `Enemy` and the fireballs move into a single `GameWorld` entity now, or later?
- [ ] Who writes the shared hitbox check and sprite loader, and by when?

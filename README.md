# Team Project

Please keep this up-to-date with information about your project throughout the term.

The readme should include information such as:
- a summary of what your application is all about
- a list of the user stories, along with who is responsible for each one
- information about the API(s) that your project uses
- screenshots or animations demonstrating current functionality

By keeping this README up-to-date,
your team will find it easier to prepare for the final presentation
at the end of the term.

# Project Name
Spellbound

## Team Information

### Team Members
- Aayaan Singal

- Omer Sheaffer

- Jordan Lin

- Seran Naventhan


## Project Description
A wave based game where the user can draw patterns to cast spells onto waves of enemies. Throughout the game, the user can get upgrades and get more spells through chests, to fight more difficult enemies until all the waves are defeated, or the user loses all their life.

### Domain

Game, RPG, Single Player, Offline, RogueLike

---

## Drawing recognition and training - Omer Sheaffer

Drawn spell recognition runs locally in Java using a small CNN trained in
PyTorch and exported to ONNX. Omer Sheaffer's contribution includes dataset
preparation, corrected rotation augmentation, training/evaluation and connecting
the model to the game's drawing/casting system.

See [training background and Java integration](docs/recognition-training.md) for
the architecture, data/process summary, results, limitations and links to the
Java use case, ONNX adapter, presenter and parity tests. The architecture and
training source are included as supporting material; private samples are excluded.

The [research report](docs/training-report.pdf) records the dataset investigation,
rotation correction and fuller historical results.

---

## User Stories

### User Story 1
As a player, I want to be able have a character that can move, interact and get stronger so that I’m able to fight enemies

#### Current terrain-walking MVP — Jordan Lin
As a player, I want walls, water and other blocked ground to stop my wizard so that the dungeon's layout shapes where I can go.

### User Story 2
As a player, I want to be able to fight mobs (monsters) as well as traverse and explore the world so that they can progress in our game

#### Hit feedback — Aayaan Singal
As a player, I want to see a mob flinch when my spell hurts it, so that I can tell my hits
landed.

#### Boss fights — Aayaan Singal
As a player, I want a tougher boss to join the waves every so often, so that the run has
milestone fights that test what I have learned.

### User Story 3
As a player, I want to be able use spells by drawing them so that I can fight enemies conveniently

### User Story 4
As a player, I want to be able to explore the map so I can fight new enemies, and get more rewards

#### Current map MVP — Seran Naventhan
As a player, I want to enter a world with visible dirt and water terrain so that I can see the arena where I will play.

#### Dungeon exploration — Seran Naventhan

As a player, I want to explore a larger dungeon while my wizard stays centred on screen
so that I can see the surrounding terrain and enemies as I move.

### User Story 5
As a user, I want to be able to log in so that I can save my data across multiple devices

### User Story 6
As a player, I want to save a run card showing my stats and a snapshot of the dungeon after each run so I can keep it or share it with friends.

### User Story 7
As a player, I want to start a run from a title screen when I am ready, so that the game does not drop me into a fight the moment it opens.

### User Story 8
As a player, I want to quit the game from the title screen, so that I can leave without hunting for the window's close button.

### User Story 9
As a player, I want to pause in the middle of a run, so that I can step away without the slimes reaching me.

### User Story 10
As a player, I want to resume a paused run exactly where I left it, so that pausing never costs me progress.

### Save progress on exit — Seran Naventhan

As a player, I want my unfinished run saved when I exit so that I can return to it later.

### Continue an unfinished run — Seran Naventhan

As a player, I want to continue my saved run with its wave, health, elapsed gameplay time and
enemies defeated so that I can keep playing after reopening the game.

### User Story 11 — Aayaan Singal
As a player, I want to raise a shield that blocks the attacks I am facing, so that I can survive
a dangerous hit by choosing when to defend instead of casting.

### User Story 12
As a player, I want to see how my run went when my wizard falls, so that I know how well I did before I save a card or leave.

### User Story 13
As a player, I want music that fits where I am (the title screen, the fight, and my wizard's death), so that each part of the game has its own mood.

### User Story 14
As a player, I want each spell, mob attack, hit and defeat to make its own sound, so that I can tell what happened in a fight without watching every corner of the screen.

### User Story 15 — Jordan Lin
As a player, I want to try again straight from the death screen, so that I can start a new run
the moment I fall without quitting and reopening the game.

### User Story 16 — Jordan Lin
As a new player, I want to see how to cast each spell and how to block before I start a run, so
that I know what to draw and which key to hold before the first wave reaches me.

---

## Use Cases

### Use Case 1
Name: Move the Player

Primary actor: Player

Owner: Jordan Lin

Preconditions:
- The player is in an active game, and the arena has loaded.
- The wizard is standing on walkable ground (dirt or dungeon floor) inside the arena.

Trigger: The player holds one or more movement keys: W or Up, A or Left, S or Down, D or Right.

Success Outcome: The wizard moves in the held direction at a constant speed (no faster
diagonally than straight) and never stands on ground that blocks walking (walls or water) or
outside the arena.

Main success scenario:
1. The player holds a movement key.
2. The game works out the direction of travel from the held keys.
3. The game moves the wizard one step in that direction. A sideways step turns it to face that way.
4. The player sees the wizard walk to its new position.

Extensions:
- 2a. No movement key is held, or only opposite keys that cancel out (left and right together).
  1. The wizard stays where it is and is shown standing still.
- 2b. A mob has just hit the player (Use Case 2, step 9).
  1. The wizard is pushed a short distance straight away from that mob and cannot steer
     until the push ends (a fifth of a second).
  2. The wizard shows a hurt animation while being pushed, then movement keys work again.
  3. Blocked ground and the arena's edge stop the push as in 3a, and slide it as in 3b;
     the wizard still cannot steer until the push ends.
- 2c. The player has been defeated (health 0).
  1. The wizard no longer moves.
- 3a. Blocked ground lies less than one step away in the direction of travel.
  1. The wizard walks until its feet reach the edge of the blocked ground and stops there;
     its feet touch it but do not overlap it, while its head and body may be drawn over a
     wall. Pressing towards it again does not move the wizard.
  2. The wizard still turns to face the direction pressed and is shown walking.
- 3b. The player moves diagonally and only one of the two directions is blocked.
  1. The wizard slides along the blocked edge in the open direction.
- 3c. The arena's edge lies less than one step away in the direction of travel.
  1. The wizard stops at the edge, as in 3a.

Blocked terrain is water in the original arena, and the walls, the void around them and
the water in the dungeon. Furniture and clutter (barrels, crates, vases, gold) does not
block: the wizard walks over it. Mobs and spells are not part of this use case:
mobs route around blocked terrain through Generate Mob Waves, and fireballs fly over it.

#### Dungeon camera extension

Success outcome: The player explores the dungeon with the wizard centred in a 960 × 640
view. Terrain, enemies and spells move across the view together; health, wave information
and drawing ink keep their positions on the screen.

Extensions:

- 4a. The player approaches the map boundary: the wizard remains centred and the area beyond
  the map appears black. The player remains inside the world.
- 4b. Movement is blocked: the view follows only the movement that actually occurred.
- 4c. The player is knocked back: the view follows the player's new position while keeping
  the wizard centred.
- 4d. An enemy or spell leaves the view: it continues its normal behaviour and can reappear
  if it returns before being defeated or removed.

### Use Case 2
Name: Generate Mob Waves

Primary Actor: Player

Preconditions:
- The player is in an active game.
- No wave of mobs is currently active.

Trigger: The player enters the arena at the start of a run. (Every later wave is triggered by the previous wave being defeated.)

Success outcome: A wave of mobs appears inside the world, away from the player, and hunts the player over walkable ground, finding its way around walls, water and each other. Slimes chase and hit by touching, orcs chase and swing an axe from one tile away, and skeleton archers keep their distance and shoot arrows. Every fifth wave also brings a werebear boss with a move for every distance, each one marked or wound up so it can be dodged, and an enraged second phase. Every hit hurts the player and knocks them back. Mobs lose health when spells hit them, flinching when they survive the hit; defeated mobs play a death animation and disappear. Once that wave is defeated, the next wave appears.

Main Success Scenario:
1. The player enters the arena. The first wave is due straight away, whether or not the player moves.
2. The game places a wave of mobs at random spots just outside the player's view (one to five tiles past the edge of the screen, all around the player), on walkable ground, with a small gap between mobs, so they arrive from off-screen wherever the player is in the dungeon. On a map small enough to fit on one screen, they instead spawn near the world's edges, never right beside the player. Wave 1 is all slimes; in wave 2 one slime is a skeleton archer; wave 3 has one armored orc, one archer and slimes; from wave 4 on, each mob is an archer 35% of the time, an orc 25% of the time, and otherwise a slime, and both chances grow by 2.5 percentage points every wave until archers reach 50% and orcs 40% (from wave 10), so later waves keep getting harder while at least 1 in 10 mobs stays a slime. Every fifth wave (5, 10, 15, ...) is a boss wave: it is made exactly like any other wave, except that one of its slimes is replaced by a werebear boss (if the wave rolled no slimes, one other mob is replaced instead). The boss has 20 health in wave 5 and 5 more in each later boss wave.
3. The game shows the current wave number under the player's health bar. As each wave starts, its heading ("Wave 3") fades in across the upper middle of the screen and fades out about two seconds later. A boss wave is announced instead by a warning: a dark band edged with scrolling yellow-and-black hazard stripes opens across the screen, "WARNING" flashes between two warning signs with "The Werebear approaches" under it, the screen's edges pulse red and a siren sounds; after about three seconds the band closes. During a boss wave, the boss's health appears in a wide bar at the bottom centre of the screen until the boss is defeated, with the boss's portrait in a round frame at its left end, its name above it, and its health as "current / max" above the right end. The bar fills up as the boss arrives, is marked in quarters, shakes when the boss is hit, and shows each hit's lost health pale for a moment before it drains away. Once the boss is enraged, the bar turns orange, its trim glows red, its portrait is tinted red and an "Enraged" tag appears beside its name. The boss gets no small health bar over its head.
4. Every update, each living mob takes its turn, no faster diagonally than straight, staying on walkable ground and never stepping onto another mob. Slimes and orcs move toward the player's current position: straight at them when nothing is in the way, otherwise along the shortest walkable route around walls and water, worked out one tile at a time. An archer walks toward a player more than 5 tiles away, backs away from one closer than 3 tiles, and holds its ground in between.
5. A slime that reaches the player stops right beside them, without overlapping them.
6. When the player moves away, the mob starts moving again.
7. When a spell hurts a mob without defeating it, the mob flinches: it plays its short hurt animation, which flashes red, while it carries on moving (a mob in the middle of an attack keeps showing that attack instead). Its health bar appears above it.
   When a mob's health reaches 0 (spells damage mobs, Use Case 4), it is defeated: it stops, plays its death animation once and then disappears. While dying it no longer chases, attacks, blocks other mobs or can be hit.
8. When every mob in the wave has been defeated and has disappeared, the game places the next wave, which has one more mob than the last (up to 10 mobs), and the wave number goes up by one. Every mob in the new wave moves 3.75% faster than its kind's normal speed for each wave since the first, up to 30% faster (from wave 9), so outrunning the mobs gets harder as the run goes on. As a reward for clearing the wave, the player regains 1 health (3 after a boss wave), never above their maximum, a green "+1 HP" (or "+3 HP") briefly appears beside the health bar, and a green healing effect (crosses rising from a ring at their feet) plays once on the wizard.
9. A living mob attacks when its attack is ready, and each mob keeps its own wait between attacks. Every hit makes the player lose health and knocks them back a short distance straight away from the blow (Use Case 1, extension 2b).
   - A slime that is touching the player hits for 1, at most once a second.
   - An orc with the player within one tile stops and winds up an axe swing (about 0.4 s); the blow lands for 3 only if the player is still within one tile. It can start a new swing every 2 seconds.
   - An archer with the player within 5 tiles stops and draws its bow (about 0.6 s), then shoots an arrow straight at where the player is at that moment. The arrow flies in a straight line and hits for 2 if it reaches the player; it disappears on a hit or at the edge of the world. It can start a new shot every 2.5 seconds. A raised shield facing the arrow takes it instead (Use Case 11).
   - The werebear boss chases like an orc and picks a move to suit the player's distance. Every claw blow is aimed at where the player is when it starts and hits a narrow strip (about the width of the player) running 1.25 tiles out from the boss toward that spot; the strip is shaded red on the ground until the blow lands, so the player can step sideways out of it or get behind the boss.
     - **Swipe**, with the player within about 1.25 tiles and lined up with it: it raises a paw (0.5 s) and the claw hits for 3 if the player is still in the shaded strip. A player that close but off to one side is not swiped; the boss sidesteps to line up first, or, if a wall blocks the sidestep, walks around to them.
     - **Lunge combo**, with the player 1.25 to 4 tiles away: a first claw in place (2 damage), then it fixes on where the player is and dashes in a straight line toward that spot at three times its speed (about 3 tiles, stopping if it touches the player), then claws again (2 damage). The dash does not turn to follow, so stepping sideways makes it charge past. It barges straight through the boss's own mobs, which crowd the player and would otherwise block almost every dash, and slides along any wall or water in its way.
     - **Ground slam**, on its own cooldown, with the player beyond swipe reach: it raises both fists (0.5 s), then sends a shockwave of bursting spikes along the ground straight at where the player is. The wave travels 5 px per tick (a little faster than the player), up to 10 tiles, and hits for 4 if it reaches the player. It is only used when the wave would get there (the player within 10 tiles along clear ground), never into a wall. It first slams 5 seconds after appearing, then at most every 5 seconds.
     - **Leap**, on its own cooldown, with the player 5 to 10 tiles away: it picks a landing spot just beside where the player is (or the nearest free spot short of it) and shades it red, crouches (0.2 s), jumps over anything in between (0.6 s, drawn rising and falling over its shadow) and lands, hitting for 2 if the player is still in the shaded area. It may leap as soon as it appears, then at most every 6 seconds.
     The swipe and the combo share one wait of 2 seconds. After any move ends, the boss pauses for 0.5 seconds before it can start another, so it never chains one move straight into the next. A raised shield facing the boss takes any one of its blows, or its shockwave (Use Case 11).

Extensions:
- 2a. There is not enough free space in the world to place the whole wave.
  1. No mobs appear (the game never places part of a wave).
  2. The game tells the player the wave could not start.
  3. The game tries again on the next update, and the player can keep moving meanwhile.
- 4a. A wall or unwalkable ground such as water is between the mob and the player.
  1. The mob follows the shortest route through gaps wide enough for its size, tile by tile, and heads straight for the player again as soon as nothing is in the way.
- 4b. Another mob is in the way.
  1. The mob steps around it where there is room, keeping a gap of at least 2 pixels from other living mobs; in a narrow corridor it waits behind it.
- 4c. The player stands where no route leads.
  1. The mobs head straight for the player, get as close as walkable ground allows and wait there or keep walking along the edge.
- 5a. The player walks into a mob that is already beside them.
  1. The mob stays where it is; it does not push the player or move through them.
- 5b. The player touches the werebear boss (walks into it, or it walks or lands into them).
  1. The boss's bulk shoves the player straight away from it, the same distance as a hit's knockback, without any damage. It shoves once each time they come into contact, so a player pinned against a wall or the edge of the world, whom the shove cannot move away, can still walk out. While it is in the air mid-leap it shoves no one.
- 8a. At least one mob in the wave is still alive, or still playing its death animation.
  1. No new wave appears.
- 8b. The player is already at full health when the next wave starts.
  1. No health is added and no "+HP" appears.
- 9a. The mob's attack is not ready yet (it attacked recently).
  1. It does not attack yet; it keeps moving as in step 4 and attacks once its wait is over.
- 9c. The player steps out of an orc's reach during its wind-up, or out of an arrow's path.
  1. The blow misses, or the arrow flies past and disappears at the edge of the world; the player loses no health.
- 9d. The archer is cornered (water or the world's edge behind it) while the player is too close.
  1. It backs away along whichever direction is open, or stays put and keeps shooting.
- 9e. The boss's health drops to half or below while it is not attacking.
  1. It stops and roars (its hurt animation) once, then stays tinted red for the rest of the fight: it moves 30% faster, its swipe and combo wait drops to 1.2 seconds, its slam comes at most every 3.5 seconds, its leap every 4 seconds, and its pause after each move drops to 0.3 seconds.
- 9f. The player steps out of a shaded strip or landing spot before the blow lands, gets behind the boss, or steps out of a shockwave's path.
  1. The blow misses or the wave passes by; the player loses no health.
- 9g. A wall or water lies between the boss and the player, or the player is more than 10 tiles away, when the slam is ready.
  1. It does not slam; it keeps chasing (or leaps) and slams once the wave would reach the player. A wave already travelling stops when it reaches a wall or water, or after 10 tiles.
- 9b. The attack brings the player's health to 0 (the player is defeated).
  1. The game stops: the player, the mobs and the wave stay where they are, no new wave appears and spells can no longer be cast.
  2. The death screen opens over the frozen arena with the run's results (Use Case 12).

Current numbers: the player starts with 10 health and moves 4 px per tick. The speeds below are
for wave 1; each later wave adds 3.75% of them, up to +30% from wave 9 (a slime then moves 2.34).

| Mob | Health | Speed (px per tick) | Attack |
| --- | --- | --- | --- |
| Slime | 1 | 1.8 | touch, 1 damage, once a second |
| Armored orc (brute) | 5 | 1.2 | axe swing from up to one tile away, 3 damage, every 2 s |
| Skeleton archer (ranger) | 3 | 1.5 | arrow from up to 5 tiles away, 2 damage, every 2.5 s |
| Werebear (boss, every 5th wave) | 20, +5 per later boss | 1.3 (1.69 enraged) | aimed swipe 3; straight-dash combo 2 + 2 (up to 4 tiles); shockwave slam 4 (up to 10 tiles, every 5 s); leap 2 (5 to 10 tiles, every 6 s); 0.5 s pause after each move; touching it shoves you |

Press F3 to outline every living mob's hitbox, to check that collisions match what is drawn.

Planned:
- More kinds of mob (waves already grow by one mob each, mix in tougher mobs and get faster).

### Use Case 3

Name: Prepare a Spell

Primary actor: Player

Preconditions: The player is in an active game and can interact with the arena.

Trigger: The player starts a drawing.

Success outcome: The game recognizes a registered spell and requests one cast toward the
location captured from the drawing while the arena stays responsive.

Main success scenario:
1. The player presses the left mouse button inside the arena and traces a spell.
2. The game shows the stroke as wand ink while the player can continue moving.
3. The player releases the left mouse button.
4. The game submits that stroke once, fixes its world aim at the centre of its bounds
   using the displayed camera, and lets the visible ink fade. No message confirms the
   submission.
5. The game recognizes the spell. If available, it queues one cast toward the fixed aim.
   The spell's own effect and sound confirm the cast; no message appears.
   Current castable glyphs are a circle (Fireball), diamond (Crystal Burst), zigzag
   (Chain Lightning), and star (Meteor Shower).

Each drag is one submission. Left Shift does not group strokes or submit drawings;
separate drags do not combine into one spell.

Extensions:

- 2a. The player cancels, switches away, loses focus or the drawing surface, resizes the
  surface, changes display scale, or leaves it while tracing.
  The game clears the ink. The next press inside the arena starts a fresh drawing.
- 2b. The drawing input becomes invalid or the drawing exceeds the capture limit.
  The game clears the ink, shows feedback and submits nothing.
- 3a. A click or tiny drag clears quietly, with no submission or redraw prompt.
- 4a. The game cannot accept or deliver the drawing. It reports failure and allows a new attempt.

Every extension of step 5 fizzles the drawing where it was drawn: the fading ink shakes,
flashes red and crumbles into ash, smoke and embers, "FIZZLE!" pops up over it with the
reason underneath, and a fizzle sound plays. No spell is cast, and play continues.

- 5a. Recognition is uncertain or the drawing fails the Fireball completeness check.
  The reason is "Unknown rune", prompting the player to redraw.
- 5b. The spell is recognized but unavailable. The reason names it: "Frost Lock is not
  learned yet".
- 5c. Local recognition fails. The reason is "Recognition failed. Try again".

### Use Case 4

Name: Cast a Spell

Primary actor: Player

Preconditions: A game is active, and the player has finished a spell drawing.

Trigger: The game recognizes the drawing as a spell (Prepare a Spell, Use Case 3).

Success outcome: Fireball, Crystal Burst, Chain Lightning or Meteor Shower appears at
the intended place or travels toward it. Enemies hit by the spell lose health. No message
confirms the cast: the spell itself does.

Main success scenario:

1. The game checks that the player can cast the chosen spell at the intended location.
2. The spell begins:
   - **Fireball:** a fireball flies straight from the wizard toward the aim point.
   - **Crystal Burst:** a crystal flies straight from the wizard toward the aim point.
   - **Chain Lightning:** lightning instantly strikes the living enemy nearest the aim
     point, within 4 tiles of it and 10 tiles of the wizard, that can be reached along a
     straight line clear of walls and water. It jumps to the nearest enemy not yet hit
     within 6 tiles of the last one, again along a clear straight line, up to 3 enemies.
   - **Meteor Shower:** 24 meteors land over about five seconds within 7.5 tiles of the
     aim point. The shower stays centred on that location.
3. Enemies take damage when the spell hits:
   - Fireball bursts on the first living enemy it reaches. That enemy and other living
     enemies overlapping the surrounding 3 × 3 tile square each lose 1 health.
   - Crystal Burst removes 3 health from the first enemy hit and releases three shards in
     a forward fan. Each shard flies straight, passes through the enemy hit by the crystal,
     and removes 1 health from the next living enemy it reaches. Shards do not split again.
   - Each enemy struck by Chain Lightning immediately loses 2 health, once per cast.
   - Each meteor landing removes 1 health from living enemies overlapping both its small
     3 × 3 tile area and the shower's circle. Later landings can hit a surviving enemy again.
4. An enemy whose health reaches 0 is defeated (Use Case 2, step 7). The spell's flight,
   bolts, falling meteors and impact flashes show what happened. Standing inside the
   Meteor circle, falling trails and fading flashes cause no extra damage.

Extensions:

Each refusal below appears as a short message on a small stone plaque near the bottom of
the screen, above the boss bar, which fades out after two seconds (sooner if a cast is
accepted), and the refusal sound plays.

- 1a. The game cannot use the spell or aim point: it shows feedback and no spell starts.
- 1b. The player has been defeated: the game shows feedback and no spell starts.
- 1c. Fireball or Crystal Burst is aimed exactly at the wizard's centre: the game asks
  for a different aim point and nothing launches. Meteor Shower can be centred on the
  wizard; Chain Lightning can still strike a nearby enemy.
- 1d. A Meteor Shower is still falling when the player casts another: the game says
  "A meteor shower is already falling." and nothing changes. Meteor Shower can be cast
  again once the falling shower ends.
- 1e. The player's shield is up (Use Case 11): the game asks them to lower it, and no spell
  starts.
- 2a. No living enemy is close enough to the Chain Lightning aim point and within the
  wizard's reach: the game shows feedback and nothing is struck.
- 2b. Walls or water hide every enemy near the lightning aim: the game says
  "Walls or water block the lightning." Nothing is struck.
- 2c. Walls or water hide a possible next lightning target: the bolt skips it for the
  nearest reachable enemy within 6 tiles, or ends early if no such enemy remains.
- 2d. The player, pointer, camera or an enemy moves after casting: the spell does not
  change its aim. Projectiles keep flying straight, the lightning path stays fixed, and
  the Meteor circle stays at the original location.
- 2e. A Meteor Shower is aimed at empty space, or every landing misses: the full shower
  still plays. A landing beyond the world's edge is visible but does not damage enemies.
- 3a. Several enemies are reached at the same time: one is chosen as the direct hit.
  Fireball can still damage others within its burst area.
- 3b. An enemy survives a hit: it keeps fighting with less health.
- 3c. An enemy moves out of a projectile's path: it misses and continues straight. A
  projectile passing the aim point keeps flying; one leaving the world disappears
  without an impact. Fireball, Crystal Burst and Meteor Shower pass over walls and water.
- 3d. An enemy enters the Meteor area later: a later landing can hit it. An enemy wholly
  outside the circle is protected even if a landing's small area extends past the edge.

Status effects, mana and cooldown gates remain future work. See
[the spell specification](docs/specs/enemy-and-fireball.md#omer-prepare-and-cast-a-spell)
for technical targeting, timing and presentation details.

### Use Case 5
Name: Enter the world

Primary Actor: Player

Owner of the current map MVP: Seran Naventhan

Preconditions: The game is available to start, and the player is not in an active run.

Trigger: The player starts a game.

Success Outcome: The player sees the complete dirt-and-water arena at its original tile size.

Main Success Scenario:
1. The player starts a game.
2. The game obtains the terrain for the starting arena.
3. The player sees the complete arena, ready for play.

Extensions:
- 2a. No arena is identified: the player sees an explanation that an arena is required. No new arena is shown.
- 2b. The arena is unavailable or cannot be read: the player sees a loading error. No new arena is shown.
- 2c. The arena is empty or contains invalid terrain: the player sees an error explaining the problem,
  including its location when available. No partial arena is shown.
- 3a. The arena cannot be displayed: the player sees an explanation, and any previous complete
  arena stays visible. A partially drawn replacement is not shown.

On any failure, an already displayed arena remains unchanged. A later successful attempt replaces
it and clears the error.

Implementation status: the loading flow, production map, placeholder tile images and cached
renderer are connected to startup and the game panel. Startup failures show an error dialog
without opening a playable game; later map errors appear above the last complete background.
Automated tests cover the startup builder, panel drawing and existing movement controls.
Final verification is complete; the live display and keyboard checks were confirmed by Seran.
Enemy spawning, player collision and camera behaviour are outside this map MVP (player
collision with walls and water is now part of Use Case 1).

#### Dungeon arena variant

The player starts on walkable floor near the centre of the dungeon. The wizard is centred in
a 960 × 640 window, with the surrounding dungeon visible at its original tile size.

Main success scenario:

1. The player starts a game.
2. The game loads the dungeon and checks that the wizard fits on the designated starting tiles.
3. The player sees the surrounding dungeon, with the wizard centred on screen and ready to move.

The existing loading and display failure outcomes also apply to the dungeon.

Additional extension:

- 2d. If the starting position extends outside the dungeon or overlaps blocked terrain,
  the player sees a starting-position error before the run begins.


### Use Case 6
Name: Save Run Card

Primary Actor: Player

Supporting actor: DevMiniTools rendering service

Preconditions: The player's run has ended and the death screen is open (Use Case 12). The run's final statistics are fixed.

Trigger: The player clicks on “Save Run Card”

Success Outcome: A 1200 × 630 PNG run card containing the dungeon background and final run statistics is saved to the player’s chosen location.

Main Success Scenario:
1. The game opens a file save dialogue and suggests `dungeon-run.png`.
2. The player chooses a destination and confirms the save.
3. The game shows that the card is being generated and asks DevMiniTools to render it, waiting while the image is prepared. The card includes the dungeon background (the arena where the wizard fell), a gradient overlay, the score, enemies defeated, time survived, and waves cleared.
4. The game receives the finished PNG and saves it to the chosen destination.
5. The game displays a preview and confirms where the card was saved.

Not yet decided by the team: whether the card shows a display name or a username. Until then the card has no name.

Extensions:

1a — The player clicks “Save Run Card” again while a card is being generated or saved.

1. Nothing new happens; the game finishes the save already in progress.

2a — The player cancels the save dialogue.

1. The player returns to the results screen.
2. The game makes no request to DevMiniTools and creates no file.
3. The player can select “Save Run Card” again.

2b — A file already exists at the chosen destination.

1. The game asks whether the player wants to replace it.
2. If the player declines, they can choose another destination or cancel.

3a — DevMiniTools fails to return a usable image (it cannot be reached, is busy, reports that the render failed or no longer exists, takes more than two minutes in total or more than 30 seconds to finish sending any one answer, or sends back something that is not a 1200 × 630 PNG an image viewer can open).

1. The game reports that the card could not be generated, and Save Run Card can be chosen again.
2. The game retains the same background and final statistics so the player can retry.
3. No file is saved, a file already at the destination is left as it was, and nothing from the failed attempt is kept for the next save.
4. If the image was still being prepared or downloaded when time ran out, retrying continues that same render instead of starting another.

4a — The game cannot save the PNG.

1. The game reports that the card could not be saved.
2. The player can choose another destination using the image already generated. The game does not ask DevMiniTools again.

3b — The arena could not be captured.

1. The game uses a bundled dungeon image as the background instead, and the scenario continues at step 3.

### Use Case 7
Name: Start a run

Primary actor: Player

Preconditions: The game is open and shows the main menu (the SpellBound title, the wizard and
the New Run, Continue, Tutorial and Exit choices).

Trigger: The player chooses New Run.

Success outcome: The main menu disappears and the player sees the arena with the wizard ready
to move. Nothing in the arena has moved while the menu was showing.

Main success scenario:
1. The player chooses New Run.
2. The game hides the main menu and shows the arena.
3. The game starts running, and the player's keys now move the wizard.

Extensions:
- 1a. The player chooses Exit instead: see Use Case 8. No run starts.
- 1b. The player chooses Tutorial instead: see Use Case 14. No run starts.
- 2a. Unfinished saved data exists: the game asks whether to replace it. If the player
  confirms, a fresh run starts and the previous unfinished save is removed. If the player
  cancels, nothing starts and the saved data remains unchanged.
- 2b. Existing progress cannot be checked or removed, or a fresh run cannot be prepared:
  the player sees an error and stays on the menu. Failed preparation preserves saved progress.

The death screen's Retry (Use Case 13) starts a fresh run without coming back to this menu.
Planned: a way back to this menu from the death screen.

### Use Case 8
Name: Quit the game

Primary actor: Player

Preconditions: The game is open and shows the main menu, the pause menu or the death screen.

Trigger: The player chooses Exit on the main menu, or Quit on the pause menu or the death
screen.

Success outcome: The game window closes and the program ends.

Main success scenario:
1. The player chooses Exit (or Quit).
2. The game closes its window and ends.

Extensions:
- 2a. An unfinished run is active: the game follows
  [Save progress on exit](#save-progress-on-exit) before closing.
- 2b. The run has ended in defeat: its old unfinished save is removed before closing.
  If removal fails, the game remains open, reports the error, and allows retry.
- 2c. No run has started: the game closes without changing saved progress.

### Use Case 9
Name: Pause the game

Primary actor: Player

Preconditions: A run is in progress and the arena is showing.

Trigger: The player presses Escape.

Success outcome: Everything in the arena stops where it is (the wizard, slimes, spells and
animations), and a pause menu with Resume and Quit appears over the dimmed arena.

Main success scenario:
1. The player presses Escape.
2. The game stops advancing: nothing in the arena moves or animates.
3. The game dims the arena and shows the pause menu with Resume and Quit.

Extensions:
- 1a. The player is drawing a spell when they press Escape. Escape cancels the drawing, as in
  Use Case 3, and the game does not pause.
- 1b. The player was holding a movement key: the key counts as released, so the wizard does not
  keep walking after resuming.

### Use Case 10
Name: Resume the game

Primary actor: Player

Preconditions: The game is paused and shows the pause menu.

Trigger: The player chooses Resume or presses Escape.

Success outcome: The pause menu disappears and the run continues exactly where it stopped.

Main success scenario:
1. The player chooses Resume (or presses Escape).
2. The game hides the pause menu and shows the arena.
3. The game continues from the moment it paused, at normal speed, without catching up on the
   time spent paused.

Extensions:
- 1a. The player chooses Quit instead: see Use Case 8.

### Save progress on exit

Name: Save progress on exit

Primary actor: Player

Preconditions: An unfinished run is active or paused, and the player is alive.

Trigger: The player requests to exit the game.

Success outcome: The game closes with the current wave, health, elapsed gameplay time and
enemies defeated saved for continuation.

Main success scenario:

1. The player requests to exit.
2. Gameplay stops, and the current wave, health, elapsed gameplay time and enemies defeated
   remain fixed.
3. The game saves that progress, replacing the previous unfinished save.
4. The game closes.

Extensions:

- 3a. Progress cannot be saved: the player sees an error and can retry. The game remains open,
  the run remains stopped, and any previous valid save is unchanged.
- 3b. The player requests to exit again while saving: the same save remains in progress.
  The game closes only after it succeeds.

### Continue an unfinished run

Name: Continue an unfinished run

Primary actor: Player

Preconditions: The game is open, no run is active, and unfinished progress is available.

Trigger: The player chooses to continue the unfinished run.

Success outcome: The saved wave restarts with the saved player health, elapsed gameplay
time and enemies defeated, at the normal player starting position.

Main success scenario:

1. The player chooses to continue.
2. The game checks that the saved progress is valid and can be restored.
3. The player returns to the normal starting position with the saved health and elapsed time.
4. The saved wave starts from the beginning with its normal difficulty and enemy count,
   including a boss when that wave requires one. Enemies start at full health in fresh positions.
5. Gameplay continues, and active playtime and enemies defeated add to the saved totals.

Extensions:

- 2a. Saved progress is missing: the player is told that no unfinished run is available.
  No run starts, and the player can start a new run.
- 2b. Saved progress is invalid, unreadable, or incompatible: the player sees a loading error.
  No run starts, and the saved progress remains unchanged.
- 3a. The starting position is unavailable: the player sees a loading error. No run starts,
  and the saved progress remains unchanged.
- 4a. The full wave cannot be placed: the player sees that the wave could not start. No partial
  wave appears, the wave number stays unchanged, and spawning retries during gameplay.

### Unfinished-run save behaviour

- One unfinished run is stored in `saves/progress.json` in the project directory. Quit and the
  window close button both save progress before exiting.
- Continue is available when valid unfinished progress exists. A missing save is normal;
  an unreadable or invalid save produces an error and is not overwritten automatically.
- Exiting from the main menu without starting a run leaves any existing save unchanged.
- Starting a new run asks for confirmation before replacing unfinished progress. Cancelling
  leaves the saved run unchanged and starts nothing.
- Quitting during wave 7 and continuing later restarts wave 7 with the health, time and
  enemies defeated saved at exit. Enemies already defeated on wave 7 stay counted, as the time
  already spent on it does, so the death screen and run card show the whole run. Player position, enemy damage, projectiles, queued casts, knockback, and temporary
  combat effects do not carry over. Continuing preserves the identity of the unfinished run.
- Loading grants no extra healing, rewards, or wave advancement. A wave transition preserves
  the wave number and health together; its healing is neither lost nor awarded twice.
- Elapsed gameplay time counts actual time spent playing. Pauses, menus, saving, time after
  defeat, and time while the application is closed do not count. Time already spent on the
  restarted wave remains in the saved total.
- A defeated run is not eligible for Continue. Its unfinished save is removed automatically
  when defeat occurs. A removal error is shown beside the defeat display with a retry option;
  exiting also retries removal and closes only after success. Ordinary pause and Resume preserve
  the current enemies and combat state without restarting the wave.
- The title menu shows Continue with the saved wave, health and playtime underneath, faded
  when there is nothing to continue. After a save fails to load, the error shows in red under
  Continue and a Check save again choice appears. Replacing a saved run is confirmed in a box
  over the menu whose Cancel answer starts highlighted (Escape also cancels).
  The exit view offers Retry save and exit after failure. Completed-run history and top-five
  rankings are separate from unfinished-run saving.

Acceptance coverage and remaining integration checks are recorded in
[Save and continue verification](docs/specs/save-and-continue.md).

### Use Case 11
Name: Raise a Shield

Primary actor: Player

Preconditions: The player is in a run and has not been defeated.

Trigger: The player holds Space.

Success outcome: While Space is held, a shield shows on the side the wizard faces. An attack
that reaches the player from that side, whether a mob's blow or a missile such as an archer's
arrow, is absorbed: the player loses no health but is still pushed back. Absorbing an attack
breaks the shield for 5 seconds.

Main success scenario:
1. The player holds Space.
2. The shield appears on the side the wizard faces and stays up for as long as Space is held.
   The wizard can still move at normal speed, and turns to face left or right by walking that
   way.
3. A mob's blow or missile reaches the player from the side the wizard faces. It lands on the
   shield in a white flash. The player loses no health and is pushed back as by any hit, but
   does not flinch with the red hurt flash, so a block is easy to tell from a hit.
4. The shield breaks: it disappears and cannot be raised for 5 seconds. A shield icon under the
   health bar shows it recharging.
5. After 5 seconds the shield is ready again. If Space is still held, it comes straight back up.
6. The player releases Space and the shield goes down.

Extensions:
- 1a. The shield is still recharging: nothing appears until it is ready (step 5).
- 1b. The player has been defeated: the shield stays down.
- 2a. The player tries to cast a spell while the shield is up: feedback asks them to lower it,
  and no spell is cast (Use Case 4, extension 1e).
- 2b. The game is paused: the shield, and its recharge, wait until the game resumes. If the
  game window stops receiving keys, Space counts as released.
- 3a. An attack reaches the player from behind, or straight from above or below: the shield
  does not stop it. The player is hurt as usual, and the shield stays up.
- 3b. Two attacks reach the player at the same moment: the shield absorbs one and breaks, and
  the other hits as usual.
- 3c. A mob attacks again while the shield is broken: the attack hits as usual.

### Use Case 12
Name: End a run

Primary actor: Player

Preconditions: A run is in progress and the arena is showing.

Trigger: The wizard's health drops to 0.

Success outcome: The arena freezes and the death screen fades in over it, showing the run's
final score, enemies defeated, time survived and waves cleared, with Retry, Save Run Card and
Quit.

Main success scenario:
1. An enemy's hit takes the wizard's last health.
2. The game stops the run: nothing in the arena moves any more.
3. The game fixes the run's results: enemies defeated (each one counted once, including any
   still fading out), waves cleared (waves whose enemies were all defeated), and time survived
   (active play time, the same total an unfinished save keeps: the main menu, pauses and time
   while the game was closed never count).
4. The game works out the score: 10 points for each enemy defeated plus 100 for each wave
   cleared.
5. The frozen arena fades into a dark dungeon hall. The wizard falls, "You Died" drops in,
   and the results land one by one on a stone tablet, the score last.
6. Retry, Save Run Card and Quit appear, with Retry highlighted.

Extensions:
- 1a. The wizard falls before the first wave starts: the results show 0 enemies, 0 waves
  cleared and a score of 0.
- 1b. The run was continued from an unfinished save: the results cover the whole run, so the
  enemies defeated, waves cleared and time from before the save all count.
- 5a. The player clicks or presses Enter during the opening: it skips to its end and the
  choices appear at once. Nothing is chosen.
- 6a. The player chooses Save Run Card: see Use Case 6.
- 6b. The player chooses Quit: see Use Case 8. The defeated run's unfinished save is removed.
- 6c. The player chooses Retry: see Use Case 13.
- 6d. The player presses Escape: nothing happens; a finished run cannot be paused.
- 6e. The player presses Space (or is still holding it to raise the shield when the wizard
  falls): nothing is chosen. Only Enter or a click picks a choice.

### Use Case 13
Name: Retry a run

Primary actor: Player

Preconditions: The player's run has ended and the death screen shows its choices (Use Case 12).

Trigger: The player chooses Retry.

Success outcome: The death screen closes and a brand-new run starts in a fresh arena: the
wizard has full health, the first wave is on its way, and no enemies defeated or time survived
carry over. The defeated run's unfinished save is gone, so Continue never offers it.

Main success scenario:
1. The player chooses Retry.
2. The death screen says a fresh run is being prepared, and its choices wait.
3. The game prepares a fresh run.
4. The game removes the defeated run's unfinished save, if one is still there (for example,
   because removing it right after the defeat failed).
5. The game puts the fresh run in place of the defeated one and shows its arena. The player's
   keys now move the wizard, and if this run ends too, its death screen shows only its own
   results.

Extensions:
- 1a. A run card is being generated or saved: Retry waits until the save finishes, so its
  outcome is still seen. Quit stays available.
- 1b. The run has not actually ended: the game reports that only a finished run can be
  retried and changes nothing.
- 3a. A fresh run cannot be prepared: the death screen stays and says why. The defeated run
  and its save are unchanged; the player can choose Retry again or Quit.
- 4a. The old save cannot be removed: the death screen stays and says why. No fresh run
  replaces the defeated one; the player can choose Retry again or Quit.
- 5a. The fresh run cannot be put in place: the death screen stays and says why. The old save
  is already gone; the player can choose Retry again or Quit.

### Use Case 14
Name: Read the tutorial

Primary actor: Player

Preconditions: The game shows the main menu (Use Case 7).

Trigger: The player chooses Tutorial.

Success outcome: The player sees how to cast every spell and how to block, then comes back to
the main menu with the same choices and saved run as before. No run has started.

Main success scenario:
1. The player chooses Tutorial.
2. The game replaces the main menu with the tutorial. The menu music keeps playing.
3. The first step tells the player to draw a spell where they want it to fire. For each spell
   the player can cast (Fireball, Crystal Burst, Chain Lightning and Meteor Shower) it shows
   the shape to draw, next to the wizard casting that spell at slimes. Each spell plays its own flight and
   impact, over and over.
4. The second step tells the player to hold Space to block. It shows the wizard's raised
   shield absorbing a skeleton archer's arrow in a white flash and breaking, then coming back.
5. The player chooses Back.
6. The game shows the main menu again, with Tutorial still highlighted.

Extensions:
- 1a. The menu is checking, loading or replacing saved progress, or asking whether to replace
  a saved run: Tutorial cannot be picked until that finishes, like the other choices.
- 5a. The player presses Escape: the game shows the main menu, as for Back.

---

## Minimal Viable Product (MVP)

| Team Member | MVP Use Case |

|-------------|--------------|

| Jordan Lin | Move the Player |

| Seran Naventhan | Generate the World |

| Seran Naventhan | Save Run Card |

| Aayaan Singal  | Generate Mob Waves |

| Omer Sheaffer | Cast a Spell |

| Omer Sheaffer | Prepare a Spell |

| Aayaan Singal | Raise a Shield |

Current milestone ownership is recorded in `docs/specs/enemy-and-fireball.md`: Seran owns the
tile-map portion of Enter the World. The table above records the earlier project allocation.

---

## Entities

### Entity 1: Player
Represents the person-controlled character.

*Implemented:* `entity/Player` has position, size, speed, facing, health (10 in the game),
`takeDamage`, `isAlive`, `knockBack`/`isStunned` for being pushed by a hit, and
`move(dx, dy, terrain)`, which stops its feet (`getFeetHitbox`, 32 x 16 in the game) at
walls, water and the map edge while mobs still hit its whole box. Unlocked spells
and `castSpell` below are still planned; casting lives in the Cast a Spell use case.

Instance variables:
- int health — current health.
- Position position — current location in the world.
- List<Spell> unlockedSpells — spells the player can cast.

Relevant methods:
- move(Position destination) — changes the player’s position.
- castSpell(Spell spell, Position position) — Release a spell towards the given position
- takeDamage(int amount) — reduces the player’s health.
- isAlive() — returns whether the player has health remaining.

### Entity 2: Spell
Represents a spell and the drawing pattern used to activate it.

*Implemented:* `Spell` defines `getId()` and `getName()`. Fireball, Crystal Burst and
Chain Lightning provide their identities and display names. Meteor Shower uses the stable
recognition ID `starburst`. `ProjectileDefinition`
supplies damage and blast size for Fireball and Crystal projectiles; `ChainLightningSettings`
supplies Chain's numeric damage and targeting limits. `MeteorShowerSettings`
supplies Meteor's damage, area and schedule. Casting uses the
existing enemy damage API. The fields and methods below remain conceptual; `applyEffect`
for status effects is **planned**.

Instance variables:
- String name — spell’s name.
- int damage — damage dealt to affected enemies.

Relevant methods:
- cast(Position location, World world) — activates the spell at the specified location.
- applyEffect(Enemy enemy) — applies the spell’s damage or other effects to an enemy.

### Entity 3: Enemy
Represents an enemy spawned during a wave.

*Implemented for the MVP:* `entity/Enemy` (position, hitbox size, speed in pixels per tick,
a chase that stops at first contact and sidesteps around anything its `MovementSpace` forbids,
health with `takeDamage` (defeated at 0), a type ID such as `slime`, an attack cooldown, a timed
attack swing (`startAttack`/`advanceAttack`), `retreatFrom` for keeping distance, and a one-way
`defeat()` with a timer), `entity/EnemyProjectile` (a mob's arrow or shockwave), `entity/EnemyWave` (wave
number, living and defeated enemies, arrows in flight) and `entity/Hitbox` (pure rectangle
geometry with the contact, overlap and separation rules). Each enemy type's damage, range and
movement come from its `EnemyKind` and `EnemyBehavior` in the Generate Mob Waves use case
(slime, armored orc and skeleton archer so far).

Instance variables:
- String enemyId — unique identifier for the enemy.
- String enemyType — enemy category, such as basic, fast, or boss.
- int health — current health.
- int attackDamage — damage dealt by an attack.
- double movementSpeed — speed at which the enemy moves.
- double attackRange — maximum distance at which the enemy can attack.
- Position position — current location in the world.
Relevant methods:
- moveToward(Position target, double deltaTime) — moves toward a target based on elapsed time.
- canAttack(Player player) — checks whether the player is within attack range.
- attack(Player player) — damages the player.
- takeDamage(int amount) — reduces the enemy’s health.
- isAlive() — returns whether the enemy has health remaining.

Entity 4: World
Represents the game map and manages enemies, spell placement, and wave progression.

Instance variables:
- double width — map width.
- double height — map height.
- Player player — player currently in the world.
- List<Enemy> activeEnemies — enemies currently on the map.
- List<Position> spawnLocations — possible enemy spawn locations.
- int currentWave — current wave number.
- boolean encounterStarted — whether the first wave has started (it is due as soon as the player enters the arena).

Relevant methods:
- isWaveComplete() — checks whether the current wave’s completion condition has been met.
- getEnemiesInRange(Position location, double radius) — finds enemies affected by a spell.
- isWithinBounds(Position location) — checks whether a location is inside the map.

Position is a custom class describing their x and y coordinate.
(Add additional entities as needed.)

---


API ideas:
https://goqr.me/api/doc/create-qr-code/ (share good run score as qr code)
https://wiki.openstreetmap.org/wiki/Overpass_API? (gen new random world each game using irl places and mapping irl structures to in-game obstacles)
https://tool.pagee.io.vn/api-docs (DevMiniTools HTML-to-image: share dungeon run png. We give it a snapshot of the dungeon + the run stats as text + a color gradient to overlay above the snapshot and below the text. It formats it as a single png image and returns it. We first planned PageShot; see API Usage)

## API Usage

**API Name:** DevMiniTools HTML-to-Image API

**Documentation**: [DevMiniTools API docs](https://tool.pagee.io.vn/api-docs) and [HTML to PNG guide](https://tool.pagee.io.vn/guides/html-to-png-api)

**How it is used in the program**:
From the death screen the player can save a shareable PNG image summarizing their dungeon run. The program captures a snapshot of the arena and builds an HTML/CSS page containing the snapshot (embedded as a base64 JPEG), a colour gradient overlay, and text showing the score, enemies defeated, waves cleared and time survived. Rendering takes three requests:

1. `POST /api/html-to-image` with the page as JSON (`html`, `type` png, `width` 1200, `height` 630). The service queues a render job and answers with the job's ID and `status_url`.
2. `GET` the `status_url` every 1.5 seconds while the job is `processing`, until it is `completed`. The completed status gives a `download_url`.
3. `GET` the `download_url` once. The answer is the 1200 × 630 PNG. The link expires after about an hour, so the game keeps the image, not the link.

No account or API key is needed. The service publishes no quota or uptime promise, so the game treats it as best effort: the whole render must finish within two minutes, and if the service is busy, slow, unreachable or the job fails, the game says so and the player can try again. The game saves the PNG where the player chose and shows a preview.

We used PageShot (`POST https://pageshot.site/v1/html`) until 5 December 2026, when it answered HTTP 503 `SERVER_BUSY` with all of its render slots taken.


**API Name**: goQR.me QR Code API

**Documentation**: https://goqr.me/api/doc/create-qr-code/

**How it is used in the program**:
After completing a run, the player can generate a QR code to share their results. The program sends a short text summary containing the player’s username, final score, and number of waves survived to the API. The API returns a QR code image, which the game displays and allows the player to save to clipboard. Other people can scan the code to read the run statistics.

---

## Design Diagrams

### UML Class Diagram

- Generate Mob Waves: [`docs/diagrams/generate-mob-waves.puml`](docs/diagrams/generate-mob-waves.puml)
  (first diagram; arrows are source-code dependencies and all point inward).

### Sequence Diagrams

- Generate Mob Waves, one tick: same file, second diagram (arrows are runtime calls).

---

## How to Run

Requires JDK 11+ (17 recommended).

- IntelliJ: open the project and run `app.Main`.
- Maven: `mvn compile exec:java -Dexec.mainClass=app.Main`. Maven supplies the ONNX Runtime and Gson classpath.

The game opens on the title screen. Choose **New Run** to enter the arena, **Continue** to pick
up a saved run, **Tutorial** to see how to cast each spell and how to block, or **Exit** to close
the game: click a choice, or move the fireball cursor with the arrow keys (or W and S) and press
Enter or Space. On the tutorial, choose **Back** (or press Escape) to return. During a run, press **Escape** to pause: choose **Resume** (or press
Escape again) to carry on, or **Quit** to close the game.

Move the wizard with WASD or the arrow keys through the dungeon.
Wave 1 starts as soon as you enter the arena: three slimes appear near the edges and chase you, stopping
when they reach you. They find their way around walls and water, and around each other instead of stacking.
Walls and water block the wizard, who slides along them when moving diagonally; a blow
that knocks you back cannot push you into them either. Barrels, crates, vases and other
clutter do not block anyone: you and the mobs walk straight over them.
Press and drag the **left mouse button** inside the arena to draw. Release it to submit
one spell. Each new drag starts a fresh drawing; Left Shift does not group multiple strokes.
Clicks and tiny drags clear quietly. Press **Escape** during a drag to cancel it; press a
fresh Escape while idle to pause. Leaving the surface, losing focus, resizing or changing
display scale cancels an unfinished drag. Camera movement alone does not cancel it.

Draw a circle for **Fireball**, a diamond for **Crystal Burst**, a zigzag for **Chain
Lightning**, or a star for **Meteor Shower**. Meteor uses the existing star glyph; there
is no separate Starburst spell. The local recognizer supports eight shapes, and these
four spells are available to cast. Recognition automatically starts one cast aimed at
the centre of the drawing, using the view shown when you released the button. That aim
stays fixed while you move. A drawing that casts nothing fizzles out where you drew it,
with "FIZZLE!" and the reason (an unknown rune, a spell you have not learned yet, or a
recognition failure); a refused cast shows why for two seconds near the bottom of the screen.

To test spells directly, launch with `-Dspellbound.developmentCasting=true`
(IntelliJ Run Configuration → VM options). This selects development input in place of drawing:

| Control | Cast |
| --- | --- |
| Left-click | Fireball toward the clicked location |
| Fresh E press | Crystal Burst toward the current cursor |
| Fresh F press | Chain Lightning toward the current cursor |

Meteor Shower has no development key. Draw its star glyph in normal drawing mode.
E and F ignore held-key repeats, and an unavailable or out-of-surface pointer
does not cast. If either key was held at focus loss, release it after returning before
pressing again. Pointer aim is converted through the displayed camera once before queuing.

Fireball and Crystal Burst fly across terrain in straight lines. Fireball deals 1 damage
to its direct target and other living enemies overlapping its 96 × 96 impact square.
Crystal's core deals 3, then splits into three 1-damage shards that pass through the core's
target. Chain Lightning instantly hits up to three distinct living enemies for 2 each and
shows angular gold-white bolts with an amber glow (Gold Snap). Every lightning segment
needs a straight line clear of walls and water; blocked enemies are skipped for visible
ones. Fireball, Crystal Burst and Meteor Shower pass over terrain. Meteor fixes a circle
extending 7.5 tiles from the aim and schedules 24 landings over about five seconds, initially
dealing 1 health per enemy hit by a landing. Survivors and late entrants can be hit later;
wholly outside targets are protected. Empty landings still animate. Falling trails and
fading flashes deal no damage. Defeated enemies play their death animation and disappear.

You start with 10 health. A slime touching you hits for 1, at most once a second per slime,
knocking you back one tile while the wizard plays its hurt animation. At 0 health the game
stops and the death screen shows your results, where you can retry, save a run card or quit
(Enter or a click picks a choice; Space never does, so a held shield key cannot). Your health is the
red bar in the top-left wooden panel: one segment per point of health, with the exact value
(such as `7 / 10`) written on it. A mob that has been hurt but is still alive shows a small
segmented bar above it; mobs at full health show none, so today's 1-health slimes never do.

When a whole wave is gone, the next one appears with one more mob (3, 4, 5, ... up to 10), at
random spots just off-screen around you. Wave 2 brings a skeleton archer, which keeps its
distance and shoots dodgeable arrows (2 damage); wave 3 adds an armored orc, a slow 5-health
brute whose telegraphed axe swing hits for 3 from one tile away (step back during the wind-up to
dodge it). From wave 4 on, each mob is an archer 35% of the time and an orc 25% of the time,
and those chances grow every wave up to 50% and 40%, so the game keeps getting harder. Every
wave is also 3.75% faster than the one before, up to 30% faster than wave 1 from wave 9 on.
Each time a new wave starts you regain 1 health (never above 10), shown by a green "+1 HP"
beside your health bar, and the wave's number fades in across the screen.
Every fifth wave, one slime is replaced by a werebear boss (a 63 x 57 body, drawn 1.35 times
as wide so it towers over the wizard; 20 health, 5 more each time it returns). A flashing
hazard-striped WARNING and a siren announce it, and its health bar runs along the bottom of
the screen. Up close it swipes for 3;
a little further out it claws and dashes straight at you for a second claw (2 + 2). The red
strip on the ground shows where a claw will land: step sideways out of it. From range it
slams a shockwave along the ground at you (4; sidestep it or put a wall between you) and leaps
to beside you (2; leave the red landing spot). Walking into it shoves you back. At half health
it roars, turns red and gets faster and more aggressive. Clearing its wave heals 3.
A mob that survives a spell flinches with a red flash, so you can see the hit landed.
Hold **Space** to raise a shield on the side you face (walk left or right to turn). It blocks
the next arrow or blow coming at that side (you are still pushed back, but lose no health), then
breaks for 5 seconds; the icon under your health bar shows it recharging. You cannot cast while
it is up.
Press F3 to show or hide the mobs' hitboxes.

### Tests, coverage and style

- `mvn test` runs the JUnit 5 tests in `src/test/java` and writes a JaCoCo line-coverage report
  to `target/site/jacoco/index.html`.
- `mvn checkstyle:check` checks style against the course's shared Google rules
  (`checkstyle/google_checks.xml`). It reports without failing the build; see
  `checkstyle/checkstyle-suppressions.xml` for the two rules that clash with AGENTS.md
  (underscore package names and 4-space indentation).
- For environments without a desktop display, use `mvn -Djava.awt.headless=true test`.

### Architecture (core loop)

- `entity/Player`: position, size, speed, facing direction and whether it is moving (no Swing).
  `move(dx, dy, terrain)` steps along x and then y, each limited by the terrain, so the player
  slides along blocked edges. A knockback slide is limited the same way. Only the feet box
  at the bottom of the player collides with terrain; `Main` sets it to 32 x 16.
- `entity/TileMap.limitHorizontalMove` / `limitVerticalMove`: how far a hitbox may travel along
  one axis before it would overlap non-walkable terrain or leave the map (it stops flush,
  touching but not overlapping). Tiles the hitbox already overlaps are not checked, so a mover
  placed on blocked ground can walk off it.
- `use_case/update_game`: one tick of game rules (`UpdateGameInteractor`) with input/output
  boundaries. It reads the arena each tick through `UpdateGameDataAccessInterface`
  (`getCurrentMap`), moves the player over it, then keeps the player inside the world.
- `data_access/InMemoryUpdateGameDataAccessObject` implements that interface by holding one
  `TileMap`. `Main` gives it the same cached map that is drawn and that the enemies use.
- `interface_adapter/game`: `GameController` (key state -> request), `GamePresenter` + `GameViewModel` (result -> what to draw, including which `PlayerAnimation` to play and for how many ticks).
- `view`: `GameWindow` (JFrame), `GamePanel` (draws), `KeyboardInput` (records held keys), `PlayerSprite` + `SpriteAnimation` (draw the wizard's idle/walk animations from `src/main/resources/sprites/wizard`, flipped when facing left).
- `app`: `GameLoop` (60 ticks/s thread: input -> player update -> mob-wave update -> queued casts and projectile update -> repaint) and `Main` (builds and wires everything).

### Architecture (Unfinished-run progress, Seran)

- `entity/RunProgress`: immutable run identity, wave to restart, remaining health, active
  playtime in milliseconds, and enemies defeated so far. Wave numbers start at one; health,
  elapsed time and enemies defeated cannot be negative.
- `use_case/save_run`: validates a consistent current-run snapshot and saves it through a
  storage interface. Missing or defeated runs, health above the configured maximum, and storage
  failures produce failure outputs. Saving replaces one unfinished run and preserves its identity.
- `use_case/load_run`: reads saved progress and publishes validated continuation values.
  Missing progress produces an unavailable output. Defeated runs, health above the configured
  maximum, and loading failures produce failure outputs. Loading does not modify the save.
- Each use case owns its input/output boundaries, immutable request/result data, and storage
  interface. `SaveRunProgressAccessInterface` supplies current progress separately from storage.
- `interface_adapter/save_run` and `interface_adapter/load_run`: controllers submit requests;
  presenters publish immutable state through view models with property-change notifications.
  Loading displays active time as `h:mm:ss`. Missing or failed loads clear Continue availability
  and previously displayed progress. A failed save clears the previous success state.
- `data_access/FileRunProgressDataAccessObject`: implements both storage interfaces using
  UTF-8 JSON at `saves/progress.json` beneath the supplied project directory. Saves write and
  flush a temporary sibling file before atomically replacing the previous save. Failed writes
  preserve the previous save; locations without atomic replacement support report a failure.
  Missing saves return no progress without creating files. Invalid saves remain unchanged.
- The JSON format requires `version` (currently `2`), `runId`, `waveNumber`, `health`,
  `elapsedMillis`, and `enemiesDefeated`. Version `1` saves, written before enemies defeated
  were kept, have no `enemiesDefeated` and still load with none. Numeric fields use whole
  decimal integers. Missing, repeated, unknown, or incorrectly typed fields, out-of-range
  values, and unsupported versions are rejected.
  Generated saves and temporary files in `saves/` are excluded from Git.
- `entity/RunTimer`: accumulates actual active time from monotonic timestamps, preserving
  submillisecond fractions between samples. Pause/resume excludes stopped intervals; defeat
  permanently freezes the total. Continued runs retain previously accumulated milliseconds.
- `use_case/shared/RunTimingInteractor` and `interface_adapter/run/RunTimingController`:
  supporting timing notifications for the run lifecycle. `GameLoop` sends resume, pause, and
  completed-tick notifications. Pause waits for the current tick to finish before returning.
  `use_case/save_run/CurrentRunProgress` captures the shared player, wave, identity, and timer;
  unused menu state produces no snapshot, and a run awaiting its first spawn saves wave one.
- `use_case/load_run/ContinueRunInteractor`: validates saved progress, then requests a fresh
  session through `RunRestorationInterface` before reporting success. Availability inspection
  still uses `LoadRunInteractor` without preparing gameplay. Preparation failures leave the
  current run unchanged.
- `app/RunConfiguration` assembles each run's movement, waves, casting, display state, and timing
  around the same player and wave. `Main.createRestoredSession` uses the normal spawn and saved
  health; `RunRestoration` stages complete replacements. Each replacement owns fresh cast queues
  and projectile storage, so callbacks targeting an old controller cannot cast into the new run.
- `entity/EnemyWave` retains the saved number and enemies defeated while a restart awaits
  spawning, and counts the waves before the saved one as cleared. The existing
  wave interactor uses that number for the roster, size, and speed, retries incomplete spawns,
  and awards healing only after clearing a wave. Restoration itself grants no healing.
- `use_case/start_run/NewRunInteractor` checks for any existing saved data, including invalid
  data, and requests confirmation before replacement. It prepares a fresh session before
  removing the old save and activating the new session. Preparation, presence, removal, and
  activation failures are presented without reporting a successful start.
- `use_case/load_run/ActivateContinuedRunInteractor` activates the prepared session before
  reporting continuation success. Both startup paths reject replacing an already active run.
- `use_case/save_run/ExitRunInteractor` freezes gameplay and input, then saves a living run or
  removes a defeated run's old save. Menu-only exits do not change storage. Failures keep the
  application open; retries use the same frozen snapshot. A successful exit is reported once.
- `use_case/save_run/DefeatCleanupInteractor` removes unfinished progress after the timing
  interactor reports defeat once. Cleanup feedback is separate from the game's defeat display.
  The file adapter checks presence without parsing and removes only the unfinished-save path.
- `use_case/shared` owns the session activation, freezing, defeat notification, and removal
  boundaries. Concrete file and Swing operations stay in the outer layers.
- `interface_adapter/run` contains the persistence menu controller, presenters, display state,
  and serial task dispatcher. Repeated menu clicks are ignored while work is pending; exit
  requests are coalesced and queued, and defeat notifications are retained. Presenters dispatch
  all persistence-related display updates to Swing's event thread through an injected executor.
- `app/RunApplication` wires the existing menu and pause controls to these use cases and uses one
  background worker for storage. Its project directory defaults to the working directory;
  window integration tests supply temporary directories for isolated saves.
  `RunWorkspace` stages and installs complete sessions on Swing,
  freezes them between ticks, and follows screen changes to pause or resume the active loop.
  `RunSurface` owns each arena's input, drawing worker, loop, meteor rendering layer, and
  shield display. It binds Space and its focus-loss listener to that run's shield input.
  `RunConfiguration` connects the shield controller and cast guard to the session's same
  shield through `Main.createShieldData`, for both new and continued runs. The loop updates
  shield input before enemies and records active time after combat; pauses freeze both.
  `Main.createEnemyWaveLayer` supplies the boss portrait and arrow/shockwave sprites to every
  new or continued arena. Late recognition input is
  ignored after freezing for exit; resources are released when the window actually closes.
- `view/RunMenuPanel` adds the saved-run controls to the title menu: Continue (with the saved
  run's details), Check save again (shown only when `LoadRunState.isFailed()`, that is, a save
  exists but could not be loaded) and the replace-saved-run prompt. `RunExitPanel` and
  `RunCleanupPanel` provide placeholder save-retry and cleanup-retry controls. `GameWindow` intercepts close requests;
  `ScreenDeck` disposes the window only after success, without submitting another save.

### Architecture (Screens: Start, Pause, Resume and Quit, Jordan)

The window shows one screen at a time. It opens on the main menu. The game loop runs only while
the arena is the active screen, so nothing moves behind the menu or the pause menu.

- `use_case/pause_game` and `use_case/resume_game` expose input and output boundaries for
  pausing and resuming. The basic `StartRunInteractor` and `QuitGameInteractor` publish screen
  transitions; the running application routes New Run and Quit through persistence-aware startup
  and exit boundaries described above.
- `interface_adapter/screen`: `Screen` (the screens the window can show: `MAIN_MENU`,
  `TUTORIAL`, `GAME`, `PAUSED`, `PERSISTENCE` and `GAME_OVER`) and `ScreenViewModel` (the active screen, plus a
  close request, with property-change notifications). `ScreenDeck` switches screens on Swing's
  thread even when the game loop changes the active screen.
- `interface_adapter/main_menu`: `MainMenuController` (New Run -> Start a Run, Tutorial -> Read
  the Tutorial, Exit -> Quit the Game; see [Tutorial](#architecture-tutorial-jordan)),
  `StartRunPresenter` (makes `GAME` active) and `QuitGamePresenter` (asks for the window
  to close).
- `interface_adapter/pause`: `PauseMenuController` (Escape -> Pause, Resume -> Resume, Quit ->
  the same Quit the Game use case), `PauseGamePresenter` (makes `PAUSED` active) and
  `ResumeGamePresenter` (makes `GAME` active).
- `view`: `ScreenDeck` (a layered panel: full screens are `CardLayout` cards, and an overlay
  screen such as `PAUSED` is drawn on top of its base screen; it gives the active screen focus and
  disposes the window after an approved close), `MainMenuPanel` (the title screen; see
  [Title screen](#architecture-title-screen-jordan)), `PausePanel` (dims the frozen arena and
  letters Paused in the title screen's gold over Resume and Quit, drawn as the title and death
  screens' `TitleMenuItem` choices with the fireball cursor; Resume is highlighted each time it
  opens, Enter or a click picks but Space does not, and Escape resumes) and `PauseKey` (binds plain
  Escape to pause after the drawing listener has had a chance to consume it).
  `PlayerSprite.wizard(scale)` draws the same wizard at any scale. `KeyboardInput.focus()` releases
  held keys when the arena loses focus, so the wizard does not keep walking after a pause.
- `app`: `GameLoop.pause()` / `resume()` stop and restart ticks without catching up on paused
  time. `RunApplication` wires the screens and their use cases; `RunWorkspace` starts, pauses,
  and resumes the active run's loop as the screen changes.

### Architecture (Title screen, Jordan)

![The title screen: the SpellBound title over a torch-lit dungeon hall](docs/images/title-screen.png)

The title screen is drawn entirely in `view` from the game's own art and two bundled pixel
fonts. It shows the same use cases as before (Start a run, Continue an unfinished run, Quit the
game); only their presentation changed, so no use case or adapter rules moved.

- `MainMenuPanel` is the Swing screen: it owns the choices, keyboard focus, the optional prompt
  and a 60 fps animation timer, and centres a 960 x 640 `TitleScene`. Its own choices are New
  Run, Tutorial and Exit; others (Continue, Check save again) are added between New Run and
  Tutorial with `addChoice`; one question box with `addPrompt`.
- `TitleScene` paints the layers back to front: `TitleBackdrop` (a 15 x 10 hall laid out from
  `tiles/dungeon` IDs, drawn at 2x and dimmed), `TitleLighting` (flickering torch pools and
  flames, a violet glow behind the title, a shade behind the choices and a vignette),
  `FogBank` (two drifting mist strips), the idle wizard with `HealEffectSprite` looping over
  them (its `drawAt` lines the heal up with a wizard of any scale), `TitleFigure` (idle slime
  and skeleton archer), `EmberDrift` (rising sparks) and `TitleLettering` (the title, tagline
  and controls hint).
- `TitleMenuItem` is a text-only `JButton` (Space or Enter picks it, or Enter only after
  `pickWithEnterOnly`); `MenuSelection` keeps one choice highlighted, moves it with the arrow
  keys or W/S and follows the mouse; `MenuCursor` is the fireball beside the highlighted
  choice; `MenuPrompt` is the question box in a `StoneFrame`.
- `TitleLettering` takes a `Palette`, so the death screen reuses it in blood red, and
  `FogBank.crimson()` is its red mist (see
  [Death screen and Retry](#architecture-death-screen-and-retry-jordan)).
- `GameFonts` loads Jacquard 24 (title) and Silkscreen (menus) from `src/main/resources/fonts/`;
  `PixelText` draws them unsmoothed with pixel outlines and wraps lines. Both fonts are under
  the SIL Open Font License 1.1; see `fonts/CREDITS.md`.

### Architecture (End a Run and Save Run Card, Jordan)

When the wizard's health reaches 0 the run ends and the death screen opens over the frozen
arena with the results. From there the player can save a shareable PNG run card rendered by the
DevMiniTools HTML-to-image API (Use Cases 6 and 12, Issue #6).

- `entity/Run`: once ended, keeps its `RunSummary`; it ends at most once. `entity/RunSummary`:
  immutable final results (enemies defeated, waves cleared, time survived) and the score rule,
  10 per enemy plus 100 per cleared wave. `EnemyWave.getEnemiesDefeated()` counts each defeated
  enemy once (fading or removed, plus any defeated before a continued run was saved), and
  `getWavesCleared()` counts a wave once all its enemies are defeated.
- `use_case/end_run`: `EndRunInteractor` runs every tick. On the first tick the player has
  fallen it builds the `RunSummary`, ends the `Run`, and presents `EndRunOutputData` once. Time
  survived is the run's `RunTimer` total, the same active play time an unfinished save keeps,
  so pauses and menus never count and a continued run includes its saved time.
- `use_case/save_run_card`: `SaveRunCardInteractor` reads the finished run through
  `SaveRunCardDataAccessInterface`, renders it through `RunCardRenderer` and saves it through
  `RunCardWriter` (both ports throw `RunCardException`). It renders a run's card once and
  reuses it for later saves (so a disk failure never needs a second render), ignores a request
  made while another is running, and reports each failure through `prepareFailView`. A failed
  render keeps nothing and writes nothing.
- `interface_adapter/game_over`: `EndRunController` (ticked by `GameLoop`), `EndRunPresenter`
  (formats the results into `RunResultsViewModel`, then makes `GAME_OVER` active),
  `GameOverController` (Retry, Save Run Card and Quit), and `SaveRunCardPresenter` (status
  line, busy flag and preview in `RunCardViewModel`).
- `data_access`: `InMemoryRunDataAccessObject` (one run, its player, enemy wave and timer),
  `DevMiniToolsRunCardRenderer` (builds the card page with `RunCardHtml`, posts it as JSON to
  `https://tool.pagee.io.vn/api/html-to-image` with Java's `HttpClient`, checks the returned
  job's status until it is completed, then downloads the PNG; each request must deliver its
  whole answer, body included, within the per-request timeout and the time left before the
  deadline, or it is cancelled; it follows status and download addresses only on the service's
  own origin, never submits twice in one render, goes back to the same job when a retry follows
  a render that ran out of time, and only accepts HTTP 200 `image/png` that `RunCardPng`
  confirms is a whole 1200 x 630 PNG whose image data decodes), `RunCardPng` (walks the chunks
  and their CRCs, checks the header against the PNG standard, and inflates the image data with
  `java.util.zip` to check its checksum and that every row is there with a valid filter type),
  `RenderJobLimits` (per-request timeout, overall deadline, poll interval and poll limit) and
  `LocalRunCardFileWriter` (writes to a temporary file beside the destination, then moves it
  into place). Only the renderer knows about jobs, polling and JSON: the use case still asks
  `RunCardRenderer` for one finished PNG.
- `view`: `GameOverPanel` (the death screen; see
  [Death screen and Retry](#architecture-death-screen-and-retry-jordan); saves run on a
  background thread with Save and Retry disabled), `SwingRunCardDestinationChooser` (save
  dialog suggesting `dungeon-run.png`, adds
  `.png`, confirms replacing a file), and `ArenaSnapshot` (captures the arena as a JPEG once per
  run card, falling back to `src/main/resources/run_card/fallback-background.jpg`).
  `ScreenDeck` replaces an overlay registered again for the same screen.
- `app`: `GameOverFeature` builds each run's End a Run and Save Run Card over that run's data
  (`RunConfiguration.getRunData()`), so a card only ever shows the run it belongs to; the
  death screen's Quit runs the same exit as the pause menu. `RunSurface` gives its loop the
  run's `EndRunController` and `RunWorkspace` shows the run's death screen over its arena.
  `GameLoop` ticks run timing, then `EndRunController`, after the casting update. The runs share
  DevMiniTools (10 s connect, 30 s per request including its body, 120 s per render, checking
  every 1.5 s at most 60 times, no redirects) and one daemon worker thread, which does all the
  waiting so Swing never blocks and two saves never overlap.

Not done yet: a player name on the card (the team has not chosen display name or username),
a way back to the main menu after a run, using a triple-kill highlight as the background, and
the health bar on the frozen arena (and so on the card's background), which still shows the
health from before the final blow because it only updates at the start of a tick.

### Architecture (Death screen and Retry, Jordan)

![The death screen: "You Died" over a dark hall, the results tablet, and Retry, Save Run Card and Quit](docs/images/game-over-screen.png)

The death screen is drawn in `view` like the title screen, from the game's own sprites and the
same two fonts; its result icons are drawn from code, so no outside assets were added. Retry
(Use Case 13) is a use case of its own: it starts a whole new run rather than resetting the
fallen one, because each run already owns its player, wave, timer and results.

- `use_case/retry_run`: `RetryRunInteractor` asks `RetryRunSessionInterface` whether the
  active run has ended, prepares a fresh run, removes the defeated run's unfinished save
  through the shared `SavedRunRemovalInterface`, then swaps the fresh run in. Each failure
  (`RunSessionException` or `RunStorageException`) goes to `prepareFailView` and stops there,
  so a living run is never thrown away and the defeated run stays until its save is gone.
  Like Exit and Defeat cleanup it needs no input data and reports no output data.
- `interface_adapter/game_over`: `GameOverController.retry()` calls Retry's input boundary,
  which the app routes through `RunMenuController.retryRun()` onto the serial `RunTaskQueue`,
  so Retry never overlaps saving, loading or exiting and repeated clicks are dropped while it
  runs. `RetryRunPresenter` writes `RetryRunState` (working, message, error) to
  `RetryRunViewModel` on Swing's thread; on success it clears any cleanup warning left in
  `RunMenuViewModel` (the retry removed that save) and makes `GAME` active.
- `app`: `RunWorkspace` implements `RetryRunSessionInterface`. It checks whether the active
  run is over on Swing's thread, prepares the fresh run the way New Run does, and swaps the
  arenas, then closes the ended run (`RunSurface.close()` stops its loop and input and
  releases its death screen). The ended run's death screen stays registered until `GAME` is
  active; only then is the fresh run's registered, so its empty results never flash.
  `RunApplication` wires Retry, and `GameOverFeature` gives every run's death screen one shared
  `GameOverScene` drawn with the title screen's wizard sprite.
- `view`:
  - `GameOverPanel` centres the 960 x 640 scene and fades it in over the frozen arena (0.6 s),
    then shows the results and the Retry, Save Run Card and Quit choices 2.25 s after the
    screen opens; a click or Enter skips the opening. The choices are `TitleMenuItem`s with the
    title screen's `MenuSelection` and `MenuCursor`, set to `pickWithEnterOnly` because the
    player may still be holding Space for the shield as the wizard falls. Every choice waits
    while a fresh run is prepared; Retry and Save wait while a card is saved. The status line
    shows the newest card or retry message. `release()` stops it following the shared retry
    state once its run is closed.
  - `GameOverScene` paints back to front: `TitleBackdrop` (the same hall), `DeathLighting` (a
    red wash, ember pools and guttering torch stubs with smoke, a glow behind the title that
    beats like a slowing heart and then stops, a cold light on the fallen wizard, and a red
    vignette), `FogBank.crimson()`, the idle skeleton archer and slime (`TitleFigure`),
    `FallenWizard` (the death animation once, then a pale ghost rising from the body every
    7 s), `AshFall` (falling ash and embers) and `TitleLettering` in a blood-red `Palette`
    ("You Died").
  - `ResultsTablet` is the stone tablet: each result lands in turn beside its `ResultIcons`
    icon (skull, hourglass, banner and crown, each a `PixelIcon` built from rows of pixels),
    and the saved card's preview appears beside it. `StoneFrame` is the frame it shares with
    `MenuPrompt`.

### Architecture (Tutorial, Jordan)

![The tutorial: each spell's shape beside the wizard casting it, and Space to block](docs/images/tutorial-screen.png)

Read the Tutorial (Use Case 14) is a use case of its own, shaped like Pause and Resume: opening
and closing the tutorial change no game state, so each interactor only asks its presenter to
switch screens. The tutorial's content is fixed text and art, so it lives in `view` like the
title screen's lettering, and no view model carries it.

- `use_case/read_tutorial`: `OpenTutorialInteractor` and `CloseTutorialInteractor`, each with
  its own input and output boundary (no input or output data).
- `interface_adapter/tutorial`: `OpenTutorialPresenter` (makes `TUTORIAL` active),
  `CloseTutorialPresenter` (makes `MAIN_MENU` active again) and `TutorialController` (Back and
  Escape -> close). `MainMenuController.tutorial()` opens it.
- `view`:
  - `MainMenuPanel` shows Tutorial just above Exit, and disables it with its other choices while
    saved progress is busy.
  - `TutorialPanel` is the Swing screen: the Back choice (a `TitleMenuItem` set to
    `pickWithEnterOnly`, so trying out Space does not leave), Escape, and a 60 fps timer that
    restarts the demos each time the screen opens. It centres a 960 x 640 `TutorialScene`.
  - `TutorialScene` paints the title screen's hall, the heading, and two numbered steps: four
    `SpellCard`s under "Draw your spell where you want it to fire", and a `ShieldDemo` under
    "Hold Space to block".
  - `SpellCard` shows a spell's name, its shape traced in wand ink (`SpellGlyph`, sharing
    `DrawingLayer`'s ink colours), and a stage where `CastingWizard` plays one of the wizard's
    attack sheets (`Motion.THRUST` or `Motion.RAISE`) every three seconds. The cards take turns,
    30 ticks apart. What follows the cast comes from a `SpellDemo`, so a new spell is shown by
    adding a demo: `ProjectileDemo` (Fireball, and the crystal of `CrystalBurstDemo`, which then
    fans out three shards), `ChainLightningDemo` and `MeteorShowerDemo`. Each one draws with the
    arena's own sprite (`FireballSprite`, `CrystalSprite`, `GoldSnapRenderer`,
    `MeteorShowerSprite`) at slimes (`DemoSlime`) that flinch when hit.
  - `ShieldDemo` shows a held Space key, the wizard's raised shield drawn as `ShieldLayer` draws
    it, and a skeleton archer whose arrow lands in a white flash. The block breaks the shield,
    which comes back after one second (the arena's is 5 seconds).
  - `AnchoredFigure` lines frames from any of a character's sheets up on one body centre and
    feet row, so the wizard and the archer never jump between animations; `DemoStage` passes a
    card's ground and staff tip to its demo.
- `app`: `RunApplication` wires both use cases and registers `TutorialPanel` as the `TUTORIAL`
  screen. `AudioFeature` gives `TUTORIAL` the menu theme and loads each music file once, so the
  theme carries on from the menu without restarting.

### Architecture (Prepare a Spell)

- `use_case/prepare_spell`: one stroke per mouse drag/release (no Shift grouping), minimum
  capture span, immutable originals, fixed world aim,
  and input, output and admission boundaries.
- `interface_adapter/drawing`: translates input, presents drawing state, and adapts original
  geometry to the clean image renderer.
- `view`: Swing input, toned-down wand ink, and the separate grayscale renderer.
- `data_access` and `app`: bounded in-memory delivery, a single worker, mutually exclusive
  play/development input and a reusable native CPU session.
- The delivery worker warms preprocessing and native inference during startup while the main
  menu is open. Warm-up never queues a cast or publishes feedback. Early drawings wait in the
  existing FIFO until preparation finishes; if preparation fails, real submissions retain lazy
  initialization and normal failure feedback. Session cleanup runs on that same worker.
- `RecognitionInteractor` handles accepted, rejected, unavailable and failed results.
  `RecognitionPresenter` queues one cast at the original aim, or, for any other outcome,
  marks the drawing as fizzled with its reason ("Unknown rune", "Frost Lock is not learned
  yet", "Recognition failed. Try again") in `DrawingViewModel`.
  `RecognitionSoundPresenter` wraps it and announces the fizzle sound for every outcome but a
  cast. `DrawingLayer` plays the fizzle over the fading ink (it shakes, flashes red and turns
  to ash, with smoke, embers and "FIZZLE!" over the reason, kept on screen near an edge), and
  shows other messages, such as a rejected capture, on a `FeedbackToast`.
  `data_access/recognition` implements the frozen model, raster and rejection contracts.

See the [capture specification](docs/specs/drawing-capture.md) for the source image and
recognition handoff contracts.

### Architecture (Cast a Spell, Omer)

`CastSpellConfiguration` wires one `CastSpellDispatcher` and one `CastSpellController` queue.
The dispatcher registers `fireball` and `crystal_burst` with the projectile caster,
`chain_lightning` with the instant chain handler, and `starburst` with the scheduled Meteor
Shower handler. The combined available-ID set feeds recognition, so availability follows
the four handlers rather than the model's eight labels or projectile definitions alone.

Drawing recognition and development controls queue the same immutable spell ID/world-aim
request. On the game-loop thread the controller drains requests, invokes the void casting
input boundary, updates projectiles, then updates Meteor showers. Each handler reports one
cast success or failure through the use-case-owned output boundary. `Main` wires the shared
player, enemy wave, terrain and session DAO through narrow use-case data-access ports.
Dependencies point inward; the view reads adapter display values, and no entity or
interactor imports Swing.

Damage uses `Enemy.takeDamage(int)` and the existing health/defeat rules. Aayaan retains
enemy combat and balance ownership; Jordan owns player/health UI; Seran owns world/camera
integration. Spell effects do not add a separate health, movement or terrain system.

`CastSpellPresenter` publishes immutable display snapshots and feedback in `CastSpellViewModel`.
An accepted cast publishes no message (the spell's effect confirms it) and clears any earlier
refusal. A refusal is stamped with the animation tick it arrived on, and `ProjectileLayer`
shows it on a `FeedbackToast` (a stone plaque above the boss bar) that fades out two seconds
later.
Projectile impacts, Chain paths and Meteor impacts each have a separate retained queue and
one rendering consumer. Shower snapshots and their simulation/animation clock preserve
existing feedback, projectile state and queued events. The projectile simulation tick also
drives Chain's cosmetic playback; each Meteor cast has its own age. Pausing skips updates
without catching up, and player defeat freezes simulation progress. Renderers apply no damage.

Current registration and tunable values live in `Main.createCastConfiguration` and
`Main.createProjectileConfiguration`. See [the feature spec](docs/specs/enemy-and-fireball.md#omer-prepare-and-cast-a-spell)
for targeting, timing and availability details.

### Architecture (Crystal Burst, Omer)

`Spell` still supplies identity. `ProjectileDefinition` supplies per-type speed and dimensions;
`Projectile` retains fixed velocity. Core and shards share spell ID `crystal_burst`, with types
`crystal_core` and `crystal_shard`. `ShardFan` calculates relative directions without targets.

`ProjectileImpactBehavior` is a Strategy owned by `use_case.cast_spell`. The terminal strategy
returns no children; the shatter strategy returns three spawn descriptions. The update interactor
consumes the core, applies numeric damage, retains one impact and adds children after iterating the
original snapshot. Newborns are displayed immediately and first move on the next tick.

The presenter propagates both IDs and actual velocity into immutable display values.
`ProjectileLayer` selects a registered `ProjectileSprite` by type. `CrystalSprite` renders both
approved Obsidian Lance strips with fixed frame origins. `Main.createProjectileConfiguration`
builds the production registrations; `ProjectileConfiguration` validates that all registered
types, including shards, have impact behaviors and sprites before the loop starts. Registry
keys come from definitions and tuning values use named constants. The integration tests
use that same factory. Missing registrations produce a startup error; the simulation keeps
a documented defensive exception for unknown runtime types. Legacy constructors remain
available. No entity imports a use case or graphics class. See [the feature spec](docs/specs/crystal-burst.md)
and [the diagrams](docs/diagrams/crystal-burst.puml).

Development left-click, E and F all use the shared casting queue described above.
`CrystalCastInput` and `ChainLightningCastInput` capture the cursor once per fresh key press
and are registered as key and focus listeners; focus return itself never casts.

### Architecture (Chain Lightning, Omer)

<a id="architecture-chain-lightning-walls-aayaan"></a>

`ChainLightningCastInteractor` selects living targets by centre distance. The first is
nearest the captured aim within aim tolerance and caster reach **and** visible from the
player's centre. Each jump chooses the nearest unvisited living enemy within jump range
and visible from the last target. Hidden candidates are skipped; equal distances keep
source enemy order, and identity tracking prevents repeats.

Aayaan's terrain-blocking work uses the interactor-owned `LineOfSightDataAccessInterface`.
`TerrainLineOfSightDataAccessObject` answers it through the arena's `TileMap.isLineWalkable`:
every tile crossed by the straight line must be walkable, and a line through a tile corner
needs both adjacent side tiles open. This applies from player to first target and from
each target to the next. No nearby target reports the existing range failure; nearby
targets all hidden by terrain report "Walls or water block the lightning." A blocked next
candidate is skipped for a visible one in range, or the chain ends early. Fireball,
Crystal Burst and Meteor Shower retain their terrain-crossing behavior.

The handler captures the whole world path before applying damage once per selected enemy.
There is no projectile flight or later collision for this spell. The presenter publishes
one immutable `SpellPathOutputData` as adapter path values. `SpellPathLayer` retains the
event; `GoldSnapRenderer` draws the selected angular gold-white bolts, amber glow and
cosmetic splinters. All segments appear together, and later movement does not retarget
them. Playback uses eight poses at two projectile-animation ticks per pose under normal
painting; slow paints can extend the fade without changing damage.

Current configurable defaults are **three targets**, 320-world-pixel initial reach,
128-pixel aim tolerance, 192-pixel jump range and 2 damage per target. With 32-pixel tiles,
these are 10 tiles of initial reach, 4 tiles around the aim and 6 tiles per jump.

### Architecture (Meteor Shower, Omer)

The Meteor handler, updater and presentation extend the shared casting foundation.

`MeteorShowerSpell` displays Meteor Shower with stable ID `starburst`, preserving the star
glyph and model label mapping. `CastMeteorShowerInteractor` stores one fixed world centre
and immutable `MeteorShowerSettings`. `UpdateMeteorShowersInteractor` resolves the schedule
on the game-loop thread through narrow insertion/update and enemy-targeting ports on the
shared DAO. Each cast owns an independent age and next-landing index; meteor descents do
not enter the Fireball/Crystal projectile list. Only one shower falls at a time:
`CastMeteorShowerInteractor` asks `CastMeteorShowerDataAccessInterface.hasActiveMeteorShower()`
and refuses another cast with "A meteor shower is already falling." until the active shower
expires.

The medium-v3 pattern contains 24 staggered landings in a 240-world-pixel-radius circle.
Each due landing takes fresh living-enemy targets with strict overlap of its 96 × 96 splash
square and the overall circle, then applies 1 damage once per selected enemy. Later landings
may hit survivors again. The centre is not clamped or moved at world boundaries; out-of-world
landings have visuals without hits. Walls do not intercept descents or alter terrain.
The current reference schedule runs from tick 60 to 288 and the cast expires at tick 360.

The presenter supplies immutable shower snapshots and landing events. `MeteorShowerLayer`
owns a separate retained impact queue consumer, and `MeteorShowerSprite` draws fixed-world
descents and flashes through the existing camera transform. Descent lasts about 0.72 seconds;
the four impact poses occupy about 0.48 seconds under normal painting. Delayed paints can
extend the cosmetic flash without postponing or repeating a hit. The meteor clock continues
while the player is alive even if no showers remain, so retained flashes can finish; it does
not replace the projectile/Chain clock. Standing in the circle, descending trails and fading
flashes never apply damage. Numeric balance remains configurable in application wiring.

### Architecture (Raise a Shield, Aayaan)

`Shield` (entity) owns the rules: it is up only while held and not broken, it absorbs only an
attack coming at the side its holder faces, absorbing breaks it for 5 seconds (300 ticks),
and a held shield comes back up once the break runs out.
`RaiseShieldInteractor` (`use_case/raise_shield`) updates it each tick from whether Space is
held, keeps a defeated player's shield down, and presents its state. The mob waves get the same
`Shield` through `GenerateMobWavesDataAccessInterface.getShield()`: every blow and missile that
reaches the player passes through one hit method in `GenerateMobWavesInteractor`, which asks the
shield to absorb it before taking health. A missile's side comes from its flight, and a blow's
from where the attacker stands. A blow that lands calls `Player.takeHit` (health lost plus a
push, during which `isHurt()` plays the red hurt animation); a blocked one is only a harmless
`Player.knockBack` push, so the wizard is pushed back without the hurt flash. Casting with the
shield up is a Cast a Spell rule, so it lives in `use_case/cast_spell`: `ShieldCastGuard`
(Decorator) wraps each spell's cast handler behind `CastSpellInputBoundary` and refuses the cast
while `ShieldStatusDataAccessInterface`, an interface that package owns, reports the shield up.
The spells' own interactors are unchanged, and neither use case imports the other.
`InMemoryShieldDataAccessObject` (data access) implements both `RaiseShieldDataAccessInterface`
and `ShieldStatusDataAccessInterface` over the one `Shield` the mob waves also use. `ShieldController`, `ShieldPresenter` and
`ShieldViewModel` (`interface_adapter/shield`) carry the state to `ShieldLayer` (view), which
draws the Knight Templar's shield on the wizard (at 4 screen pixels per art pixel, a third larger than the wizard's 3), the
absorb flash and the recharge icon; `ShieldKey` records Space. `GameLoop` ticks the shield after the player moves and before the
mobs act, so a shield raised this tick already blocks this tick's attacks.

### Architecture (Load Map, Seran)

Loads the terrain once at startup and prepares a cached map image, separately from the per-tick use cases.
The map MVP is implemented and verified, including startup and game-panel integration.

- `entity/TileType`: interface for immutable terrain types. `WaterTileType` has ID 0 and blocks walking; `DirtTileType` has ID 1 and permits walking.
- `entity/BasicTileType`: stores a dungeon tile's ID and whether it permits walking.
- `entity/TileTypeRegistry`: resolves IDs through registered terrain objects and rejects duplicate or unknown IDs.
- `entity/TileMap`: an immutable grid of terrain objects, pixel-coordinate lookup and walkability (no Swing or file access).
- `use_case/load_map`: `LoadMapInputBoundary` and immutable `LoadMapInputData` accept a map name. `LoadMapInteractor` loads through `MapDataAccessInterface`, then sends an immutable `LoadMapOutputData` snapshot of tile IDs and tile size through `LoadMapOutputBoundary`. Invalid names and `MapLoadingException` failures go through the fail output; the input boundary returns `void`.
- `data_access/FileMapDataAccessObject`: loads UTF-8 resources from `maps/`, resolves IDs through the supplied terrain registry, and validates the tile grid.
- `data_access/CachingMapDataAccessObject`: a decorator over any `MapDataAccessInterface` that remembers each successfully loaded map by name, so a map file is read once per startup and every caller gets the same `TileMap`. Failed loads are not remembered.
- `interface_adapter/map`: `MapController` wraps the map name; `MapPresenter` converts success or failure into immutable `MapState`. `MapViewModel` stores that state and fires a `state` property-change notification. The map state contains IDs, dimensions and error text, with no entities, images or file APIs. A failed load preserves the previous map; success clears the error.
- `view/TileImageSource`: the view-only contract for looking up already loaded images by terrain ID. This is a rendering helper interface, not a use-case boundary.
- `view/TileSprites`: loads an injected mapping of IDs to classpath image resources once and checks their dimensions. Missing, unreadable or incorrectly sized images produce an `IOException` with the resource path; `MapBuilder` reports it through the startup error callback.
- `view/MapRenderer`: depends on `TileImageSource` and reads only `MapState`. It builds a cached image at the map's pixel dimensions, rebuilds when the grid or tile size changes, and preserves the last complete image if rendering fails. Loading/rendering error text is available through `getErrorMessage()`.
- `view/MapLayer`: reads `MapViewModel`, draws the cached background at the top-left, and wraps error text into a banner. `GamePanel` receives the map, enemy-wave and projectile layers plus the player sprite. It draws terrain, enemies, the wizard, projectiles and then any map error. It subscribes to map changes while displayed and removes its listener when detached.
- `view/GameWindow.showStartupError`: displays a failure dialog before a playable window is opened.
- `app/MapTiles`: registers the original arena and dungeon terrain and selects one PNG per distinct ID in the loaded map.
- `app/MapBuilder`: connects the map source, loading use case, presenter and renderer. It prepares the tile images before returning a drawable layer and reports startup errors through the supplied callback.
- `app/Main` shares the loaded terrain between the display and gameplay. It validates the wizard's
  full starting hitbox before opening the window and starting the game loop.

The map flow is separate from per-tick player updates. Interactor tests use in-memory data
access; an integration test connects the real file reader, controller, interactor, presenter
and renderer using the shipped resources. Startup wiring lives in `app`, and `GamePanel`
draws the cached image through `MapLayer`. Property-change listeners only request repainting,
which is safe from another thread; Swing paints and uses the renderer on its event thread.
The first paint reads the current state, including when loading finished before subscription.
Cached tile and map images are shared within the view and must be treated as read-only.

#### Map resource format

The file reader loads names such as `level1.txt` from `maps/` on the classpath, so it does not
depend on the current working directory. Bundled maps live in `src/main/resources/maps/`
and small test maps live in `src/test/resources/maps/`.

Each non-comment line is one row of integer tile IDs, separated by whitespace. ID `0` is water
and `1` is dirt. Dungeon IDs 100–244 permit walking and IDs 500–832 block it, except
the furniture and clutter IDs in `app/MapTiles.WALKABLE_CLUTTER`, which permit walking.
Blank lines and lines whose first non-whitespace
character is `#` are skipped. Every tile row must have the same number of columns. The tile size
is supplied when constructing the reader; the production arena uses 32-pixel tiles.

Missing, empty, unreadable, or malformed maps produce `MapLoadingException`. Format errors
identify the map name, original file line, and tile column, counted from one. Columns count
tile entries, not characters. `LoadMapInteractor` catches loading failures and sends their
explanation to the presenter, which adds "Unable to load map:" to the view-model error text.
Startup displays that error in a dialog and does not start the loop. If a future reload fails
after startup, the panel displays the error above the previously rendered map.

#### Map resources and rendering

`level1.txt` has 30 columns and 20 rows, producing a 960 × 640 map at a tile size of 32.
The centre and outer edges are dirt, with two water areas elsewhere. The placeholder sprites
are `src/main/resources/tiles/dirt.png` (solid green, `#00FF00`) and
`src/main/resources/tiles/water.png` (solid blue, `#0000FF`), both opaque 32 × 32 PNGs.
`dungeon1.txt` uses the tile images at `/tiles/dungeon/<ID>.png`. Both maps load through the
same builder. `Main.STARTING_MAP` selects the map at startup.

The renderer reads the IDs supplied by the map view model and places each image in its tile
cell. It uses the map's dimensions rather than fitting the map to the window. Repainting the
same state reuses the cached image; error-only changes also reuse it. The helpers do not know
about player movement, enemy behaviour, fireballs or a camera.

To edit the map, change the numbers in `level1.txt` and rebuild resources before the next run
(for example, with `mvn compile`).
The terrain data marks water as non-walkable: it blocks the player (see Use Case 1), and the
enemies use it (through `TileMap.isWalkable`) to stay on dirt. Fireballs should cross water.

#### Map verification

See the [map acceptance checks](docs/specs/enemy-and-fireball.md#final-verification-original-step-8)
for the evidence and steps to repeat the checks.

The image below shows the original map MVP before wizard animation was merged. It uses
the shipped map and tile images, with a placeholder player at its starting position.

![Map MVP: green dirt, two blue water areas and the white player](docs/images/map-mvp.png)

### Architecture (Dungeon camera, Seran)

`interface_adapter/camera/CameraViewport` describes one frame using the rounded player
position from `GameState` and the viewport dimensions in logical pixels. Its origin is the
world position at the top-left of the window. Drawing subtracts this origin and aiming adds
it back. The original 960 × 640 arena uses a fixed view. When the selected map is larger
than the window, the panel follows the wizard in both directions.

`maps/dungeon1.txt` is 126 × 84 tiles at 32 × 32 pixels, giving a 4032 × 2688 world in the
960 × 640 window. IDs 100–244 are walkable and 500–832 are blocked (except furniture and
clutter, which is walkable), with images at
`tiles/dungeon/<ID>.png`. The wizard's top-left corner starts at tile (59, 46), world pixel
(1888, 1472). Movement, knockback, wave spawning and projectile travel use the loaded map's
pixel dimensions. The original arena uses its centred spawn when selected.

The dungeon includes tile 500 padding: 15 columns on each side and 10 rows at the top and
bottom. This covers half the 960 × 640 viewport beyond each original dungeon edge.
One camera snapshot follows the same player display state used to draw the frame:

```text
cameraX = playerCentreX - viewportWidth / 2
cameraY = playerCentreY - viewportHeight / 2
screenX = worldX - cameraX
screenY = worldY - cameraY
worldX = screenX + cameraX
worldY = screenY + cameraY
```

Terrain, enemies, enemy health bars, arrows, hitbox outlines, spells and effects follow the
camera. Player health, wave information, healing popups, drawing ink, messages and overlays
stay fixed on screen. The panel reuses the cached terrain image as the camera moves.
Offscreen objects keep updating, colliding and expiring.

Drawing submission converts the gesture's centre to a world aim using the last painted frame.
That aim stays fixed during recognition and later movement. Camera movement alone does not
cancel drawing. Development spell controls likewise convert the captured cursor position
once before queuing a cast.

Seran owns map integration, camera and culling. Jordan owns player collision, hitbox and UI;
Aayaan owns valid enemy spawning and navigation; Omer owns drawing, recognition and casting.
Player terrain collision (Use Case 1) stops the wizard at walls and water, including
during knockback.
Dungeon waves grow from three enemies to ten and use the existing walkable-edge spawn rules.

### Architecture (Generate Mob Waves, Aayaan)

Runs every tick right after the player moves, as its own use case.

- `entity`: `Enemy` (chases a target, stops at first contact, follows an obstacle's edge
  when the straight step is blocked, `moveToward` for stepping along a planned route, has health and an attack cooldown, is defeated at 0
  health; it also counts ticks since it was last hurt, carries the name of the attack it is
  playing, keeps named cooldowns such as the boss's slam, can be enraged once, which speeds
  it up for good, and for aimed moves locks an aim point, marks a danger zone, and flies through
  the air with a lift height for jumps, claiming its landing spot so other mobs keep off it), `EnemyProjectile` (a mob's missile: type ID, damage,
  range, and whether it is ground-bound so walls stop it, as a shockwave is), `Player` (health, `takeDamage`, `isAlive`, and `knockBack`, which pushes it over a
  few ticks while it cannot steer), `MovementSpace` (the interface `Enemy` asks "may I step here?"; the use case
  implements it), `EnemyWave` (wave number, living and defeated enemies, `removeEnemy`, and the
  heal clearing the current wave earns),
  `Hitbox` (rectangle geometry: touching, overlapping and separation).
- `use_case/generate_mob_waves`: the `ChaseStrategy` interface (Strategy: which way a chasing
  mob goes) with `FlowFieldChase` (used by the game: straight at the player when the line is
  clear, otherwise along a `NavigationGrid`, a breadth-first distance map from the player over
  tile cells where a mob of that size fits, kept per mob size; `StraightApproach` is the shared
  "can it walk straight into contact?" check) and `DirectChase` (straight at
  the player, used by the older constructors and tests), and `StandableArea` (the map-only
  "could a mob stand here?" rule the interactor gives it);
  `GenerateMobWavesInteractor` (removes defeated enemies once
  their death animation has had time to play, starts a wave when due, placing a whole wave or
  none, and moves the living enemies under the movement rules: inside the world, on walkable
  ground, at least the spacing away from each other, then lets each touching mob whose
  cooldown has run out hit and knock back the player; once the player is defeated it freezes
  the wave) with its input/output boundaries and data,
  the `GenerateMobWavesDataAccessInterface` (player, wave, and whether an area is walkable),
  `MobWaveSettings` (first wave size, growth per wave, size, speed, spacing, defeat duration,
  health regained per new wave, with `Player.heal` capping it at the maximum, and the per-wave
  speed gain and its cap, which the interactor applies to each kind's base speed at spawn),
  `MobCombatSettings` (single-kind health, contact damage, cooldown and knockback, used by the
  older constructors), and the mob kinds: `EnemyKind` (type ID, size, speed, health, behaviour,
  whether it is a boss, the heal clearing its wave earns; `withMaxHealth` for a tougher copy),
  the `EnemyBehavior` interface (Strategy) with `ContactBehavior` (slime), `ReachSwingBehavior`
  (orc: telegraphed, dodgeable swing), `RangedBehavior` (archer: keep distance, shoot
  `ArrowShot` arrows), `BossBehavior` (werebear: picks a shockwave slam or a leap at range, a
  swipe up close or a lunge combo in between, by the gaps in `BossRanges`; pauses after every
  move; squares up to a close player off to one side, or chases when the sidestep is blocked;
  enrages once under its `EnrageRule`, switching from the calm to the enraged `BossPace`) and
  `ShovingBehavior` (Decorator: makes a mob's body solid, shoving the player without damage
  whenever a contact begins, which it records on the `Enemy`), the `TimedMove` interface
  (Strategy: one named, timed boss move) with `StrikeMove` (one aimed blow: swipe),
  `LungeComboMove` (two aimed blows with a straight dash between), `SlamWaveMove` (sends a
  `GroundWave` shockwave), `LeapMove` (jumps to a marked landing spot) and `RoarMove` (stands
  still, hits nothing), `StrikeZone` (the narrow strip an aimed blow hits), `CombatContext`
  (what any behaviour may see and do on its turn: the player, movement rules, chase, hit, fire
  a missile) and `BossCombatContext` (what only a boss adds: movement that ignores the other
  mobs, shove, and whether a straight path along the ground is clear; `EnemyBehavior` names
  the narrowest of the two it needs, so ordinary mobs never see the boss's extras), the
  `WaveRoster` interface (Strategy) with `ScriptedWaveRoster` (the wave 1-3 script, then random
  rolls whose odds come from `MobOdds`: 35% archer and 25% orc, each growing 2.5 points per wave up
  to 50% and 40%, with an injected `Random`), `BossWaveRoster` (Decorator: every fifth wave of
  another roster, one slime, or the last mob if there are none, becomes the boss, with 5 more
  health each time it returns) and `SingleKindRoster`, `Knockback`, and
  `EnemyProjectileOutputData` and the `SpawnPositionStrategy` interface with these
  implementations: `NearPlayerSpawnPositionStrategy` (used by the game: random spots 1 to 5 tiles
  outside the 960 x 640 view centred on the player), `RandomEdgeSpawnPositionStrategy` (random
  spots 16 to 80 px in from the world's edge and at least 192 px from the player; the game's
  fallback when the whole map fits on screen), `FirstAvailableSpawnPositionStrategy` (tries
  strategies in order of preference) and `EdgeSpawnPositionStrategy` (fixed spots, used by tests
  for repeatable layouts).
- `data_access`: `InMemoryEnemyWaveDataAccessObject` holds the shared player and the wave, and
  checks walkability against the loaded `TileMap` (every tile under the area must be walkable).
- `interface_adapter/enemy_wave`: `EnemyWaveController` (keys -> direction),
  `EnemyWavePresenter` (result -> rounded, immutable `EnemyWaveState`, with each mob's attack,
  hurt and rage values, its lift and danger zone, each missile's type, a
  `BossBarDisplayData` for the first living boss, and a `WaveBannerDisplayData`: the wave's
  heading, the ticks since it started and, for a boss wave, the warning line "The Werebear
  approaches"; a wave starts when the presented wave number goes up, so a continued run
  announces its wave too), `EnemyWaveViewModel`.
- `view`: `EnemyWaveLayer` (draws danger zones as red patches on the ground, mobs by type ID,
  their missiles by type through the `MissileSprite` interface (`ArrowSprite`,
  `ShockwaveSprite`: bursting spikes cut from the werebear's slam), health bars and the
  optional hitbox outlines inside `GamePanel`; its `paintHud` draws the wave badge, the boss
  bar and the wave announcement over everything else: `WaveBanner` fades the wave's heading
  in and out over 2 seconds, and `BossWarningBanner` replaces it on a boss wave with 3 seconds
  of hazard stripes, a flashing "WARNING" between pixel-art warning signs, and a red pulse
  along the screen's edges), `HitboxOverlayKey` (F3 toggles the
  outlines), `EnemySprite` (chooses death, attack (one sheet per named move where a mob has
  several), hurt (a one-time, red-flashing flinch after surviving a hit), walk or idle frames,
  tints an enraged mob red, raises a jumping mob over its shadow, fits the art to the hitbox
  (or to a set multiple of it: the werebear is drawn 1.35 times its body's width, since a wider
  body would not fit the dungeon's 2-tile passages), mirrors it; `SlimeSprite` is the
  slime's), `BossHealthBar` (the boss's health in a wide, gold-trimmed bar at the bottom
  centre, drawn on a 2 px pixel grid: the boss's portrait in a round medallion over its left
  end, its name above, `current / max` above the right end, quarter notches instead of one
  segment per point of health, a charge-up as the boss arrives, a shake on each hit and a pale
  stretch showing the lost health before it drains; orange fill, glowing red trim, a
  red-tinted portrait and an "Enraged" tag once enraged), `ArrowSprite` (draws an arrow turned to its
  flight), `HealEffectSprite` (plays the priest heal effect on the wizard for 0.6 s after a
  wave-clear heal, timed from the wave state's ticks since the heal), `SpriteSheet` (loads a
  classpath PNG strip). Art: `src/main/resources/sprites/` (see `CREDITS.md` there).
- Combat hook (Cast a Spell): each `ProjectileDefinition` has a damage and a blast size.
  `UpdateProjectilesInteractor` calls `Enemy.takeDamage` on the first living enemy a projectile
  reaches and, for a blast, on every other living enemy overlapping the blast square, each
  once. `CastSpellInteractor` refuses to cast for a defeated player. Removing defeated enemies
  and starting the next wave stay in Generate Mob Waves.
- Player side (Move the Player): `UpdateGameInteractor` reports health and whether the player is
  being knocked back; `GamePresenter` turns that into `GameState` health values,
  `isPlayerDefeated()` and the `HURT` animation; `PlayerSprite` plays the wizard's hurt sheet;
  `GamePanel` draws `PlayerHealthHud` (the wooden panel and red bar in the top-left). Once the
  player is defeated, End a Run shows `GameOverPanel` over the arena.
  `EnemyDisplayData` carries each mob's health, and `EnemyWaveLayer` draws an `EnemyHealthBar`
  above each damaged, living mob and the wave badge under the HUD, beside the shield icon. The presenter turns
  the health regained for clearing a wave into "+1 HP" text, which `EnemyWaveLayer` shows beside
  the health bar, rising and fading over 1.5 seconds. The player's bar is split
  into one segment per point of health and shows its health as `current / max`.
  Both bars load Jordan's art from `src/main/resources/ui/hud/` (through `HudImage`).
  `RunSurface` creates the player's HUD; `Main.createEnemyWaveLayer` supplies the enemy and
  boss bars for each arena.

Tunable defaults (in `Main`): 3 mobs in wave 1 and one more in each later wave up to 10, random
outskirts spawns, hitboxes that match each mob's idle and walk art at exactly 2x (slime 56 x 34,
orc 50 x 42, archer 42 x 46), speeds of 1.8 (slime), 1.2 (orc) and 1.5 (archer) px per tick
against the player's 4, attack timings tied to the art (`MixedWaveIntegrationTest` checks
that the orc's 42-tick swing and the archer's 54-tick shot match their sheets), at least 2 px
between mobs, a defeated slime stays for its 32-tick death animation, 10 player health, 1 slime
health, 1 damage per slime hit at most every 60 ticks, a 32 px knockback over 12 ticks,
Fireball 1 damage in a 96 px blast, Crystal Burst core 3 and shards 1. The enemies use the same
loaded `TileMap` that is drawn: `Main` reads the starting map once through a
`CachingMapDataAccessObject`, and `MapBuilder` and the enemy terrain checks share it.

### Architecture (Music and sound effects, Jordan)

User Stories 13 and 14. Sound presents the results of existing use cases (Start a Run, Cast a
Spell, Generate Mob Waves, Raise a Shield, the player's tick), the way sprites do, so it adds no
use case, interactor or game rule. Each sound presenter wraps the presenter that draws a result: it passes
every result on unchanged, then announces the moments worth hearing on a `SoundViewModel`, and
two view classes play them.

- `interface_adapter/sound`: `SoundEvent` (spell cast, refused or fizzled, projectile impact,
  meteor impact, mob hurt, defeated or attacking, wave started, boss approaching, player
  healed, hurt or defeated, shield raised or blocked) and `SoundCue` (an event plus the spell, projectile type or mob type it is
  about, and optionally a detail such as which attack: `ENEMY_ATTACK(werebear/slam)`);
  `SoundViewModel` (announces each cue to its listeners); `CastSoundPresenter`,
  `ImpactSoundPresenter`, `MeteorSoundPresenter`, `WaveSoundPresenter`, `ShieldSoundPresenter`,
  `PlayerSoundPresenter` and `RecognitionSoundPresenter` (wrap the cast, projectile, meteor
  shower, mob-wave, shield, player and spell-recognition presenters). The wave presenter sounds
  the boss warning instead of the wave start when a new wave brings a boss, a mob's hurt or
  defeat on the one tick its timer is first presented (1), and an attack on the ticks listed for it: the orc's axe landing, the
  archer's arrow flying, and the werebear's swipe, both claws of its combo, its slam, its leap
  landing and its roar. It sounds each at most once per kind of mob per tick, and nothing while
  the wave stands frozen after the player's defeat. The meteor presenter sounds one impact on
  each tick a meteor lands. The shield presenter sounds the shield going up, and a block when a
  new break starts (the shield breaks exactly when it absorbs a hit). The player presenter
  sounds a hurt when health drops, or the defeat when it reaches 0.
- `view`: `SoundEffect` and `MusicTrack` (what each player needs from a sound), `AudioClip` (a
  classpath WAV in a Java Sound `Clip`; loading it returns empty when the computer has no audio
  output, so the game runs silently, and fails at startup if the file is missing),
  `SoundEffectPlayer` (cue -> sound, falling back from the detail to the subject's sound and
  then to the event's general sound, plus a sound when the arena or the pause menu appears) and
  `MusicPlayer` (the menu theme on the main menu, the arena theme in the arena and quieter behind
  the pause menu, and the death theme on the death screen, quieter while the run is left;
  returning to the playing track only changes its volume, so pausing keeps the music's place).
- `app`: `AudioFeature` is the sound sheet (which file plays for each cue and screen, and on
  which ticks of each attack, from `Main`'s timings). `Main` calls `AudioFeature.load()` before
  the window opens (a missing sound file is reported like any other startup error);
  `RunApplication` owns the one `SoundViewModel`, calls `connect` to start the players, and
  starts the music once the window shows. `RunConfiguration` wraps each run's presenters with
  the sound presenters, so every new or continued run starts with fresh ones, and
  `RunSurface` hands the run's `SoundViewModel` to `DrawingFeature`, which wraps the
  recognition presenter. Applications and
  runs built by tests stay silent.
- Files: `src/main/resources/audio/music` and `audio/sfx`, CC0 chiptunes and 8-bit effects by
  Juhani Junkala, plus the boss-warning siren, synthesized for this game (sources and
  processing in `audio/CREDITS.md`). They are WAV because Java Sound
  plays PCM WAV without extra libraries; MP3 or OGG would need a decoder dependency, and MP3
  pads its start and end with silence, which breaks seamless loops. The music is stored as
  22.05 kHz mono, 5.5 MB for all three tracks.
- To change a sound, replace its file in `audio/sfx` (same name) or point its cue at another
  file in `AudioFeature.soundEffectFiles()`. A new spell, projectile or mob uses its event's
  general sound until it gets its own; `AudioFeatureTest` fails if a current one has none
  (it reads the spells from the game's cast registry), or if a werebear move has none.

---

## Notes

[Any additional project information.]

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
SpellBook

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

## User Stories

### User Story 1
As a player, I want to be able have a character that can move, interact and get stronger so that I’m able to fight enemies

### User Story 2
As a player, I want to be able to fight mobs (monsters) as well as traverse and explore the world so that they can progress in our game

#### Hit feedback — Aayaan Singal
As a player, I want to see a mob flinch when my spell hurts it, so that I can tell my hits
landed.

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

As a player, I want to continue my saved run with its wave, health, and elapsed gameplay time
so that I can keep playing after reopening the game.

---

## Use Cases

### Use Case 1
Name: Move the Player

Primary actor: User

Preconditions:
The user is in the game loop, and not the login screen
The player is alive (hp is not less than or equal to 0)
Where the user is walking into is not a wall, or a blocked square

Trigger: The user presses the movement keys, which is w to move up, a to move left, s to move down, and d to move right

Success Outcome: The player moves to the tile corresponding to the key they pressed

Main success scenario:

1. The user presses one of the movement keys.
2. The system checks that the tile they are moving to is an allowed tile to move to.
3. The player’s coordinate is updated.
4. The player sprite is updated and displayed to the user.

Extensions:
2a: The tile they are moving to is a wall
The system recognizes that its a wall
The player stays in place
2b: A mob has just hit the player (Use Case 2, step 9)
The player is pushed a short distance straight away from that mob and cannot steer until the push ends (a fifth of a second)
The player shows a hurt animation while being pushed, then movement keys work again
2c: The player has been defeated (health 0)
The player no longer moves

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

Success outcome: A wave of mobs appears inside the world, away from the player, and hunts the player over walkable ground, finding its way around walls, water and each other. Slimes chase and hit by touching, orcs chase and swing an axe from one tile away, and skeleton archers keep their distance and shoot arrows. Every hit hurts the player and knocks them back. Mobs lose health when spells hit them, flinching when they survive the hit; defeated mobs play a death animation and disappear. Once that wave is defeated, the next wave appears.

Main Success Scenario:
1. The player enters the arena. The first wave is due straight away, whether or not the player moves.
2. The game places a wave of mobs at random spots just outside the player's view (one to five tiles past the edge of the screen, all around the player), on walkable ground, with a small gap between mobs, so they arrive from off-screen wherever the player is in the dungeon. On a map small enough to fit on one screen, they instead spawn near the world's edges, never right beside the player. Wave 1 is all slimes; in wave 2 one slime is a skeleton archer; wave 3 has one armored orc, one archer and slimes; from wave 4 on, each mob is an archer 35% of the time, an orc 25% of the time, and otherwise a slime, and both chances grow by 2 percentage points every wave until archers reach 50% and orcs 40% (from wave 12), so later waves keep getting harder while at least 1 in 10 mobs stays a slime.
3. The game shows the current wave number.
4. Every update, each living mob takes its turn, no faster diagonally than straight, staying on walkable ground and never stepping onto another mob. Slimes and orcs move toward the player's current position: straight at them when nothing is in the way, otherwise along the shortest walkable route around walls and water, worked out one tile at a time. An archer walks toward a player more than 5 tiles away, backs away from one closer than 3 tiles, and holds its ground in between.
5. A slime that reaches the player stops right beside them, without overlapping them.
6. When the player moves away, the mob starts moving again.
7. When a spell hurts a mob without defeating it, the mob flinches: it plays its short hurt animation, which flashes red, while it carries on moving (a mob in the middle of an attack keeps showing that attack instead). Its health bar appears above it.
   When a mob's health reaches 0 (spells damage mobs, Use Case 4), it is defeated: it stops, plays its death animation once and then disappears. While dying it no longer chases, attacks, blocks other mobs or can be hit.
8. When every mob in the wave has been defeated and has disappeared, the game places the next wave, which has one more mob than the last (up to 10 mobs), and the wave number goes up by one. Every mob in the new wave moves 3% faster than its kind's normal speed for each wave since the first, up to 30% faster (from wave 11), so outrunning the mobs gets harder as the run goes on. As a reward for clearing the wave, the player regains 1 health, never above their maximum, a green "+1 HP" briefly appears beside the health bar, and a green healing effect (crosses rising from a ring at their feet) plays once on the wizard.
9. A living mob attacks when its attack is ready, and each mob keeps its own wait between attacks. Every hit makes the player lose health and knocks them back a short distance straight away from the blow (Use Case 1, extension 2b).
   - A slime that is touching the player hits for 1, at most once a second.
   - An orc with the player within one tile stops and winds up an axe swing (about 0.4 s); the blow lands for 3 only if the player is still within one tile. It can start a new swing every 2 seconds.
   - An archer with the player within 5 tiles stops and draws its bow (about 0.6 s), then shoots an arrow straight at where the player is at that moment. The arrow flies in a straight line and hits for 2 if it reaches the player; it disappears on a hit or at the edge of the world. It can start a new shot every 2.5 seconds.

Extensions:
- 2a. There is not enough free space in the world to place the whole wave.
  1. No mobs appear (the game never places part of a wave).
  2. The game tells the player the wave could not start.
  3. The game tries again on the next update, and the player can keep moving meanwhile.
- 4a. A wall or unwalkable ground such as water is between the mob and the player.
  1. The mob follows the shortest route through gaps wide enough for its size, tile by tile, and heads straight for the player again as soon as nothing is in the way.
- 4b. Another mob is in the way.
  1. The mob steps around it where there is room, keeping a gap of at least 2 pixels from other living mobs; in a narrow corridor it waits behind it.
- 4c. The player stands where no route leads, such as on water (the player can currently cross water).
  1. The mobs head straight for the player, get as close as walkable ground allows and wait there or keep walking along the edge.
- 5a. The player walks into a mob that is already beside them.
  1. The mob stays where it is; it does not push the player or move through them.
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
- 9b. The attack brings the player's health to 0 (the player is defeated).
  1. The game stops: the player, the mobs and the wave stay where they are, no new wave appears and spells can no longer be cast.
  2. A temporary "You died" screen covers the game. (The real death screen, with a restart, is planned.)

Current numbers: the player starts with 10 health and moves 4 px per tick. The speeds below are
for wave 1; each later wave adds 3% of them, up to +30% from wave 11 (a slime then moves 2.34).

| Mob | Health | Speed (px per tick) | Attack |
| --- | --- | --- | --- |
| Slime | 1 | 1.8 | touch, 1 damage, once a second |
| Armored orc (brute) | 5 | 1.2 | axe swing from up to one tile away, 3 damage, every 2 s |
| Skeleton archer (ranger) | 3 | 1.5 | arrow from up to 5 tiles away, 2 damage, every 2.5 s |

Press F3 to outline every living mob's hitbox, to check that collisions match what is drawn.

Planned:
- More kinds of mob (waves already grow by one mob each, mix in tougher mobs and get faster).
- The real death screen, from which the player can restart the game.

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
   using the displayed camera, and confirms submission as the visible ink fades.
5. The game recognizes the spell. If available, it queues one cast toward the fixed aim.

Extensions:
- 2a. The player cancels, switches away, loses the drawing surface, or leaves it while tracing.
  The game clears the ink. The next press inside the arena starts a fresh drawing.
- 2b. The drawing input becomes invalid or the drawing exceeds the capture limit.
  The game clears the ink, shows feedback and submits nothing.
- 3a. A click or tiny drag clears quietly, with no submission or redraw prompt.
- 4a. The game cannot accept or deliver the drawing. It reports failure and allows a new attempt.

- 5a. Recognition is uncertain or the drawing fails the Fireball completeness check.
  The game prompts the player to redraw.
- 5b. The spell is recognized but unavailable. The game names it and explains its status.
- 5c. Local recognition fails. The game shows retry feedback and play continues.

### Use Case 4

Name: Cast a Spell

Primary actor: Player

Preconditions: An active game has received a supported spell and a captured world aim point.

Trigger: A cast request arrives. In development casting mode, a left click requests Fireball, and a fresh E-key press requests Crystal Burst toward the current mouse cursor.

Main success scenario:
1. The game validates the spell and aim point.
2. One projectile launches from the player's current centre and keeps its initial direction.
3. The first living enemy contacted loses the spell's damage in health, and a visual impact plays once. Fireball is a blast: every other living enemy overlapping the 3 x 3 tile square around the impact loses the same damage. An enemy at 0 health is defeated (Use Case 2, step 7).
4. For Crystal Burst, that impact also releases three shards in a forward fan.
5. Each shard follows its own straight line until its first living-enemy hit or world exit. Shards fly through the enemy the core hit, so one cast never strikes the same enemy twice.
6. Shards never split again. World exit removes any projectile without an impact effect.

Extensions:
- 1a. The spell is unknown or the aim is invalid/coincident: feedback appears and nothing launches.
- 1b. The player has been defeated: feedback appears and nothing launches.
- 2a. The player, mouse or an enemy moves: existing projectiles keep their velocities.
- 2b. A projectile passes the aim point: it continues travelling.
- 3a. Several contacts tie: only the first enemy in stable order is hit.
- 3b. The enemy survives the damage: it keeps fighting with less health.
- 5a. An enemy moves out of a shard's path: the shard misses and continues without steering.

Damage: Fireball deals 1 to everything in its blast. The Crystal Burst core deals 3 to the enemy
it hits, and each shard deals 1 to a different enemy (shards pass through the one the core hit,
so a Crystal Burst deals 3 to a single target). Status effects remain future work.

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
Enemy spawning, player collision and camera behaviour are outside this map MVP.

#### Dungeon arena variant

The player starts on walkable floor beside the central brazier. The wizard is centred in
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

Preconditions: The player has finished a dungeon run. The game has captured the dungeon snapshot and logged the final run stats.

Trigger: The player clicks on “Save Run Card”

Success Outcome: A PNG run card containing the dungeon background and final run statistics is saved to the player’s chosen location.

Main Success Scenario:
1. The game opens a file save dialogue and suggests `dungeon-run.png`.
2. The player chooses a destination and confirms the save.
3. The game shows that the card is being generated and requests a finished image from PageShot. The card includes the dungeon background, a gradient overlay, the player’s display name/username, score, enemies defeated, time survived, and waves survived.
4. The game receives the finished PNG and saves it to the chosen destination.
5. The game displays a preview and confirms where the card was saved.

Extensions:

2a — The player cancels the save dialogue.

1. The player returns to the results screen.
2. The game makes no request to PageShot and creates no file.
3. The player can select “Save Run Card” again.

2b — A file already exists at the chosen destination.

1. The game asks whether the player wants to replace it.
2. If the player declines, they can choose another destination or cancel.

3a — PageShot fails to return a usable image.

1. The game reports that the card could not be generated.
2. The game retains the same background and final statistics so the player can retry.
3. No file is saved.

4a — The game cannot save the PNG.

1. The game reports that the card could not be saved.
2. The player can choose another destination using the image already generated.

### Use Case 7
Name: Start a run

Primary actor: Player

Preconditions: The game is open and shows the main menu (the SpellBound title, the wizard and
the Play and Exit choices).

Trigger: The player chooses Play.

Success outcome: The main menu disappears and the player sees the arena with the wizard ready
to move. Nothing in the arena has moved while the menu was showing.

Main success scenario:
1. The player chooses Play.
2. The game hides the main menu and shows the arena.
3. The game starts running, and the player's keys now move the wizard.

Extensions:
- 1a. The player chooses Exit instead: see Use Case 8. No run starts.
- 2a. Unfinished saved data exists: the game asks whether to replace it. If the player
  confirms, a fresh run starts and the previous unfinished save is removed. If the player
  cancels, nothing starts and the saved data remains unchanged.
- 2b. Existing progress cannot be checked or removed, or a fresh run cannot be prepared:
  the player sees an error and stays on the menu. Failed preparation preserves saved progress.

Planned: once a run can end, a game-over screen will offer a way back to this menu.

### Use Case 8
Name: Quit the game

Primary actor: Player

Preconditions: The game is open and shows the main menu or the pause menu.

Trigger: The player chooses Exit on the main menu, or Quit on the pause menu.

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

Success outcome: The game closes with the current wave, health, and elapsed gameplay time
saved for continuation.

Main success scenario:

1. The player requests to exit.
2. Gameplay stops, and the current wave, health, and elapsed gameplay time remain fixed.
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

Success outcome: The saved wave restarts with the saved player health and elapsed gameplay
time, at the normal player starting position.

Main success scenario:

1. The player chooses to continue.
2. The game checks that the saved progress is valid and can be restored.
3. The player returns to the normal starting position with the saved health and elapsed time.
4. The saved wave starts from the beginning with its normal difficulty and enemy count,
   including a boss when that wave requires one. Enemies start at full health in fresh positions.
5. Gameplay continues, and active playtime adds to the saved total.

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
- Quitting during wave 7 and continuing later restarts wave 7 with the health and time saved
  at exit. Player position, enemy damage, projectiles, queued casts, knockback, and temporary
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
- Placeholder controls show saved wave, health, and playtime, Continue, and Check save again.
  The exit view offers Retry save and exit after failure. Completed-run history and top-five
  rankings are separate from unfinished-run saving.

Acceptance coverage and remaining integration checks are recorded in
[Save and continue verification](docs/specs/save-and-continue.md).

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

Current milestone ownership is recorded in `docs/specs/enemy-and-fireball.md`: Seran owns the
tile-map portion of Enter the World. The table above records the earlier project allocation.

---

## Entities

### Entity 1: Player
Represents the person-controlled character.

*Implemented:* `entity/Player` has position, size, speed, facing, health (10 in the game),
`takeDamage`, `isAlive`, and `knockBack`/`isStunned` for being pushed by a hit. Unlocked spells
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

*Implemented for the MVP:* Spell defines getId() and getName(), and FireballSpell/CrystalBurstSpell provide their identifiers and display names. Damage is implemented per projectile type: each `ProjectileDefinition` has a damage and a blast size (Fireball 1 in a 96 px blast, Crystal Burst core 3, shards 1). applyEffect(Enemy) for status effects remains **planned**.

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
`defeat()` with a timer), `entity/EnemyProjectile` (a mob's arrow), `entity/EnemyWave` (wave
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
https://pageshot.site/docs (share dungeon run png. We give it a snapshot of the dungeon + the run stats as text + a color gradient to overlay above the snapshot and below the text. It formats it as a single png image and returns it)

## API Usage

**API Name:** PageShot API

**Documentation**: [PageShot API documentation](https://pageshot.site/docs)

**How it is used in the program**:
The player can generate a shareable PNG image summarizing their dungeon run. The program captures a snapshot of the dungeon and builds an HTML/CSS template containing the snapshot, a colour gradient overlay, and text showing the player’s username, score, and waves survived. It sends this template to PageShot’s /v1/html endpoint, which renders the layout into a single PNG image. The game then displays the image and allows the player to save it for sharing.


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

The game opens on the main menu. Click **Play** (or press Space) to enter the arena, or
**Exit** to close the game. During a run, press **Escape** to pause: choose **Resume** (or press
Escape again) to carry on, or **Quit** to close the game.

Move the wizard with WASD or the arrow keys over the green dirt and blue water map.
Wave 1 starts as soon as you enter the arena: three slimes appear near the edges and chase you, stopping
when they reach you. They find their way around walls and water, and around each other instead of stacking.
Player-water collision is deferred, so the player can cross water.
Press and drag the **left mouse button** inside the arena to draw. Release it to submit
one spell. Each new drag starts a fresh drawing. Clicks and tiny drags clear quietly.
Press **Escape** during a drag to cancel it. Press Escape while idle to pause.

Draw a circle for Fireball or a diamond for Crystal Burst. When the local model
recognizes an available spell, the wizard casts it toward the centre of the drawing
as captured at submission. The model recognizes eight spell IDs. If a recognized
spell is unavailable, the game names it. If the drawing is rejected, the game asks
you to redraw.

To test spells directly, launch with `-Dspellbook.developmentCasting=true`
(IntelliJ Run Configuration → VM options). In development casting mode, **left-click**
to cast Fireball toward the pointer, or press **E** to cast Crystal Burst toward the
current cursor on the game surface. Crystal Burst splits into three shards on contact.
Both spells cross water. Slimes have 1 health: a Fireball defeats the slime it hits and every
slime within a 3 x 3 tile square around the impact; the Crystal Burst core deals 3 damage and
each shard 1. A defeated slime plays its death animation and disappears.

You start with 10 health. A slime touching you hits for 1, at most once a second per slime,
knocking you back one tile while the wizard plays its hurt animation. At 0 health the game
stops and a temporary "You died" screen appears; close the window to quit. Your health is the
red bar in the top-left wooden panel: one segment per point of health, with the exact value
(such as `7 / 10`) written on it. A mob that has been hurt but is still alive shows a small
segmented bar above it; mobs at full health show none, so today's 1-health slimes never do
(layout: `docs/ui/health-bars/README.md`).

When a whole wave is gone, the next one appears with one more mob (3, 4, 5, ... up to 10), at
random spots just off-screen around you. Wave 2 brings a skeleton archer, which keeps its
distance and shoots dodgeable arrows (2 damage); wave 3 adds an armored orc, a slow 5-health
brute whose telegraphed axe swing hits for 3 from one tile away (step back during the wind-up to
dodge it). From wave 4 on, each mob is an archer 35% of the time and an orc 25% of the time,
and those chances grow every wave up to 50% and 40%, so the game keeps getting harder. Every
wave is also 3% faster than the one before, up to 30% faster than wave 1 from wave 11 on.
Each time a new wave starts you regain 1 health (never above 10), shown by a green "+1 HP"
beside your health bar.
A mob that survives a spell flinches with a red flash, so you can see the hit landed.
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
- `use_case/update_game`: one tick of game rules (`UpdateGameInteractor`) with input/output boundaries.
- `interface_adapter/game`: `GameController` (key state -> request), `GamePresenter` + `GameViewModel` (result -> what to draw, including which `PlayerAnimation` to play and for how many ticks).
- `view`: `GameWindow` (JFrame), `GamePanel` (draws), `KeyboardInput` (records held keys), `PlayerSprite` + `SpriteAnimation` (draw the wizard's idle/walk animations from `src/main/resources/sprites/wizard`, flipped when facing left).
- `app`: `GameLoop` (60 ticks/s thread: input -> player update -> mob-wave update -> queued casts and projectile update -> repaint) and `Main` (builds and wires everything).

### Architecture (Unfinished-run progress, Seran)

- `entity/RunProgress`: immutable run identity, wave to restart, remaining health, and active
  playtime in milliseconds. Wave numbers start at one; health and elapsed time cannot be negative.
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
- The JSON format requires `version` (currently `1`), `runId`, `waveNumber`, `health`, and
  `elapsedMillis`. Numeric fields use whole decimal integers. Missing, repeated, unknown, or
  incorrectly typed fields, out-of-range values, and unsupported versions are rejected.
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
- `entity/EnemyWave` retains the saved number while a restart awaits spawning. The existing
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
  `RunSurface` owns each arena's input, drawing worker, and loop. Late recognition input is
  ignored after freezing for exit; resources are released when the window actually closes.
- `view/RunMenuPanel`, `RunExitPanel`, and `RunCleanupPanel` provide placeholder continuation,
  replacement, save-retry, and cleanup-retry controls. `GameWindow` intercepts close requests;
  `ScreenDeck` disposes the window only after success, without submitting another save.

### Architecture (Screens: Start, Pause, Resume and Quit, Jordan)

The window shows one screen at a time. It opens on the main menu. The game loop runs only while
the arena is the active screen, so nothing moves behind the menu or the pause menu.

- `use_case/pause_game` and `use_case/resume_game` expose input and output boundaries for
  pausing and resuming. The basic `StartRunInteractor` and `QuitGameInteractor` publish screen
  transitions; the running application routes Play and Quit through persistence-aware startup
  and exit boundaries described above.
- `interface_adapter/screen`: `Screen` (the screens the window can show: `MAIN_MENU`, `GAME`,
  `PAUSED`, `PERSISTENCE`; a game-over screen gets added here) and `ScreenViewModel` (the active screen, plus a
  close request, with property-change notifications).
- `interface_adapter/main_menu`: `MainMenuController` (Play -> Start a Run, Exit -> Quit the
  Game), `StartRunPresenter` (makes `GAME` active) and `QuitGamePresenter` (asks for the window
  to close).
- `interface_adapter/pause`: `PauseMenuController` (Escape -> Pause, Resume -> Resume, Quit ->
  the same Quit the Game use case), `PauseGamePresenter` (makes `PAUSED` active) and
  `ResumeGamePresenter` (makes `GAME` active).
- `view`: `ScreenDeck` (a layered panel: full screens are `CardLayout` cards, and an overlay
  screen such as `PAUSED` is drawn on top of its base screen; it gives the active screen focus and
  disposes the window after an approved close), `MainMenuPanel` (the SpellBound title,
  the idle wizard at 6x, Play and Exit), `PausePanel` (dims the frozen arena; Paused title, Resume
  and Quit; Escape resumes), `PauseKey` (binds plain Escape to pause after the drawing listener has
  had a chance to consume it) and `MenuButton` (the shared menu button style).
  `PlayerSprite.wizard(scale)` draws the same wizard at any scale. `KeyboardInput.focus()` releases
  held keys when the arena loses focus, so the wizard does not keep walking after a pause.
- `app`: `GameLoop.pause()` / `resume()` stop and restart ticks without catching up on paused
  time. `RunApplication` wires the screens and their use cases; `RunWorkspace` starts, pauses,
  and resumes the active run's loop as the screen changes.

### Architecture (Prepare a Spell)

- `use_case/prepare_spell`: one stroke per drag, minimum capture span, immutable originals, fixed aim,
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
  `RecognitionPresenter` delivers feedback or queues one cast at the original aim.
  `data_access/recognition` implements the frozen model, raster and rejection contracts.

See the [capture specification](docs/specs/drawing-capture.md) for the source image and
recognition handoff contracts.
### Architecture (Crystal Burst, Omer)

`Spell` still supplies identity. `ProjectileDefinition` supplies per-type speed and dimensions;
`Projectile` retains fixed velocity. Core and shards share spell ID `crystal_burst`, with types
`crystal_core` and `crystal_shard`. `ShardFan` calculates relative directions without targets.

`ProjectileImpactBehavior` is a Strategy owned by `use_case.cast_spell`. The terminal strategy
returns no children; the shatter strategy returns three spawn descriptions. The update interactor
consumes the core, defeats the enemy, retains one impact and adds children after iterating the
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

In development casting mode (`-Dspellbook.developmentCasting=true`), a left click
requests Fireball and a fresh E press requests Crystal Burst. Both controls use
the same casting queue. Crystal Burst takes its aim from the cursor position on
the game surface at the moment E is pressed.

`CrystalCastInput` lives in `view` and is registered as a key and focus listener. It samples
the pointer once per E press, ignoring repeat presses until E is released. A missing,
inaccessible or out-of-surface pointer consumes the press without casting. Gameplay aim
validation still happens in the interactor, so a coincident aim shows the existing failure.
If E was held when focus was lost, release E once after returning to the game before pressing
it again; focus return itself never casts. Existing queued legitimate requests remain queued.
Movement keys and the F3 overlay binding are unchanged.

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
and `1` is dirt. Dungeon IDs 100–233 permit walking and IDs 500–756 block it.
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
`dungeon1.txt` uses 391 tile images at `/tiles/dungeon/<ID>.png`. Both maps load through the
same builder. `Main.STARTING_MAP` selects the map at startup.

The renderer reads the IDs supplied by the map view model and places each image in its tile
cell. It uses the map's dimensions rather than fitting the map to the window. Repainting the
same state reuses the cached image; error-only changes also reuse it. The helpers do not know
about player movement, enemy behaviour, fireballs or a camera.

To edit the map, change the numbers in `level1.txt` and rebuild resources before the next run
(for example, with `mvn compile`). Player terrain collision is a separate feature.
The terrain data marks water as non-walkable; the enemies use it (through `TileMap.isWalkable`)
to stay on dirt. Fireballs should cross water.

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

`maps/dungeon1.txt` is 96 × 64 tiles at 32 × 32 pixels, giving a 3072 × 2048 world in the
960 × 640 window. IDs 100–233 are walkable and 500–756 are blocked, with images at
`tiles/dungeon/<ID>.png`. The wizard's top-left corner starts at tile (44, 36), world pixel
(1408, 1152). Movement, knockback, wave spawning and projectile travel use the loaded map's
pixel dimensions. The original arena uses its centred spawn when selected.

The camera can extend beyond the map; uncovered space is black. The dungeon has no added
padding. One camera snapshot follows the same player display state used to draw the frame:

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
Player terrain collision remains a separate dependency, including during knockback.
Dungeon waves grow from three enemies to ten and use the existing walkable-edge spawn rules.

### Architecture (Generate Mob Waves, Aayaan)

Runs every tick right after the player moves, as its own use case.

- `entity`: `Enemy` (chases a target, stops at first contact, follows an obstacle's edge
  when the straight step is blocked, `moveToward` for stepping along a planned route, has health and an attack cooldown, is defeated at 0
  health; it also counts ticks since it was last hurt), `Player` (health, `takeDamage`, `isAlive`, and `knockBack`, which pushes it over a
  few ticks while it cannot steer), `MovementSpace` (the interface `Enemy` asks "may I step here?"; the use case
  implements it), `EnemyWave` (wave number, living and defeated enemies, `removeEnemy`),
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
  older constructors), and the mob kinds: `EnemyKind` (type ID, size, speed, health, behaviour),
  the `EnemyBehavior` interface (Strategy) with `ContactBehavior` (slime), `ReachSwingBehavior`
  (orc: telegraphed, dodgeable swing) and `RangedBehavior` (archer: keep distance, shoot
  `ArrowShot` arrows), `CombatContext` (what a behaviour may see and do on its turn), the
  `WaveRoster` interface (Strategy) with `ScriptedWaveRoster` (the wave 1-3 script, then random
  rolls whose odds come from `MobOdds`: 35% archer and 25% orc, each growing 2 points per wave up
  to 50% and 40%, with an injected `Random`) and `SingleKindRoster`, `Knockback`, and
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
  `EnemyWavePresenter` (result -> rounded, immutable `EnemyWaveState`, with each mob's hurt
  values), `EnemyWaveViewModel`.
- `view`: `EnemyWaveLayer` (draws mobs by type ID, their arrows, health bars, the wave heading
  and the optional hitbox outlines inside `GamePanel`), `HitboxOverlayKey` (F3 toggles the
  outlines), `EnemySprite` (chooses death, attack, hurt (a one-time, red-flashing flinch
  after surviving a hit), walk or idle frames, fits the art to the hitbox, mirrors it; `SlimeSprite` is the slime's), `ArrowSprite` (draws an arrow turned to its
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
  `GamePanel` draws `PlayerHealthHud` (the wooden panel and red bar in the top-left) and
  `DefeatPlaceholder` (a temporary "You died" overlay) once the player is defeated.
  `EnemyDisplayData` carries each mob's health, and `EnemyWaveLayer` draws an `EnemyHealthBar`
  above each damaged, living mob and moves the wave heading under the HUD. The presenter turns
  the health regained for clearing a wave into "+1 HP" text, which `EnemyWaveLayer` shows beside
  the health bar, rising and fading over 1.5 seconds. Both bars are split
  into one segment per point of health, and the player's shows its health as `current / max`.
  Both bars load Jordan's art from `src/main/resources/ui/hud/` (through `HudImage`) and follow
  the layout in `docs/ui/health-bars/README.md`. `Main` creates the HUD and the health bar and
  passes them in; the view classes never create their own collaborators.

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

---

## Notes

[Any additional project information.]

# Spellbound

Spellbound is a single-player dungeon survival game built with Java and Swing for CSC207. Draw runes with the mouse to cast spells, block attacks with a shield, and survive increasingly difficult waves. Every fifth wave brings a werebear boss. You can continue an unfinished run after reopening the game and export a PNG run card after defeat.

**Team** — Aayaan Singal, Jordan Lin, Omer Sheaffer, and Seran Naventhan.

![Spellbound's in-game tutorial showing the spell runes](docs/images/tutorial-screen.png)

## Run and play

Use JDK 11 or later (17 recommended) and Maven. Launch the game with Maven from the repository root.

```sh
mvn compile exec:java -Dexec.mainClass=app.Main
```

In IntelliJ IDEA, open the project as a Maven project and run `app.Main`.

- Choose **New Run** to enter the dungeon or **Tutorial** to see how each spell and the shield work. **Continue** resumes a saved run.
- Move with **WASD** or the **arrow keys**. Hold **Space** to raise your shield. Press **Esc** to pause or resume.
- Draw one rune per drag with the **left mouse button**. Release to cast toward the centre of the drawing. Press **Esc** during a drag to cancel it.
- After defeat, choose **Retry**, **Save Run Card**, or **Quit**. Run-card export needs an internet connection. Gameplay and rune recognition run locally.

| Draw | Spell |
| --- | --- |
| Circle | Fireball |
| Diamond | Crystal Burst |
| Zigzag | Chain Lightning |
| Star | Meteor Shower |

## MVP user stories and leads

| Lead | User story | Use cases |
| --- | --- | --- |
| Jordan Lin | As a player, I want to steer my wizard around obstacles so I can dodge enemies and their attacks. | [Move the player](#move-the-player) |
| Seran Naventhan | As a player, I want to start a run in an explorable dungeon so I can navigate its rooms and corridors. | [Enter the world](#enter-the-world) |
| Aayaan Singal | As a player, I want tougher enemies and periodic bosses so each wave challenges me to survive longer. | [Generate mob waves](#generate-mob-waves) |
| Omer Sheaffer | As a player, I want to cast spells by drawing runes so I can aim attacks while moving through the dungeon. | [Prepare a spell](#prepare-a-spell), [Cast a spell](#cast-a-spell) |
| Aayaan Singal | As a player, I want to block attacks from the direction I face so I can survive a hit I cannot dodge. | [Raise a shield](#raise-a-shield) |
| Seran Naventhan | As a player, I want to keep my unfinished progress so I can continue after closing the game. | [Save progress on exit](#save-progress-on-exit), [Continue an unfinished run](#continue-an-unfinished-run) |
| Jordan Lin | As a player, I want to see my results and save a run card so I can remember how far I got and share it. | [End a run](#end-a-run), [Save a run card](#save-a-run-card) |

## Use cases

The player is the primary actor in each use case. DevMiniTools is a supporting actor for **Save a run card**.

### Move the player

**Precondition** — The wizard is alive in an active run.  
**Trigger** — The player holds a movement key.  
**Success outcome** — The wizard moves in the requested direction through walkable terrain.

1. The player chooses a direction.
2. The wizard moves through open ground and stays centred as the view follows.

**2a.** Walls, water, and the map edge stop movement in the blocked direction. The wizard can slide along an open edge.  
**2b.** A hit briefly pushes the wizard back before steering returns.

### Enter the world

**Precondition** — The title screen is open and no run is active.  
**Trigger** — The player chooses **New Run**.  
**Success outcome** — The wizard appears on walkable ground in a dungeon ready to explore.

1. The player starts a new run and confirms replacement if an unfinished run exists.
2. The game opens the dungeon with the wizard at the starting position.

**1a.** Cancelling replacement keeps the player on the title screen and preserves the save.  
**2a.** If the dungeon or starting position is unavailable, the game shows an error and prevents entry.

### Generate mob waves

**Precondition** — A run is active and a wave is due.  
**Trigger** — The player enters the dungeon or clears the previous wave.  
**Success outcome** — A complete wave appears and the player can fight it.

1. The game places a wave on walkable ground away from the player and announces it. Every fifth wave includes a werebear boss.
2. Enemies pursue and attack the player. Spells damage them, and defeated enemies disappear after their death animation.
3. Clearing the wave earns healing up to the wizard's maximum health and brings on the next wave.

**1a.** If there is too little room for the whole wave, the game reports the problem and retries while the player can keep moving.  
**2a.** If the wizard falls, the game freezes the arena and shows the run results.

### Prepare a spell

**Precondition** — The player can interact with the active arena.  
**Trigger** — The player begins drawing a rune.  
**Success outcome** — The game recognises an available rune and requests one cast at the drawing's position.

1. The player traces the rune in a single drag. The game shows the stroke as wand ink.
2. The player releases the mouse. The game fixes the aim at the centre of the drawing.
3. The game recognises the rune and requests the matching spell while play continues.

**1a.** If the player cancels the drag, the ink clears and the player can start again.  
**2a.** A click or tiny drag clears quietly.  
**3a.** An unknown rune, unavailable spell, or recognition failure makes the drawing fizzle with a reason. The player can try again.

### Cast a spell

**Precondition** — The wizard is alive and a drawing has identified an available spell.  
**Trigger** — Rune recognition requests the cast at the captured aim.  
**Success outcome** — The spell travels toward or takes effect at the intended location and damages enemies it hits.

1. The game checks that the wizard can cast the spell at the intended location.
2. Fireball flies and bursts on impact. Crystal Burst splits into shards when it hits an enemy. Chain Lightning jumps between reachable enemies. Meteor Shower drops meteors around the aim point.
3. The player sees the spell's effect and any enemies it hits lose health.

**1a.** If the shield is raised, the aim is unusable, or a second Meteor Shower is requested while one is active, the game explains why it cannot cast.  
**2a.** If Chain Lightning finds no reachable target, the game shows why and nothing is struck.

### Raise a shield

**Precondition** — The wizard is alive in an active run.  
**Trigger** — The player holds **Space**.  
**Success outcome** — The shield absorbs an incoming hit from the side the wizard faces and then recharges.

1. The wizard raises the shield on the side they face.
2. When an attack reaches that side, the shield absorbs the damage. The impact still pushes the wizard back.
3. The shield breaks and the game shows its recharge. When ready, the player can raise it again.

**1a.** Releasing **Space** lowers the shield. During recharge, it stays down until ready.  
**2a.** Attacks outside the guarded side can still hurt the wizard.

### Save progress on exit

**Precondition** — The wizard is alive in an unfinished run.  
**Trigger** — The player chooses **Quit** from the pause menu or closes the window.  
**Success outcome** — The game saves the run's progress and exits.

1. The player asks to exit and the game stops gameplay.
2. The game saves the current wave, remaining health, active playtime, and total enemies defeated.
3. The game closes.

**2a.** If saving fails, the game keeps the window open, preserves any previous valid save, and offers a retry.

### Continue an unfinished run

**Precondition** — The title screen is open and no run is active.  
**Trigger** — The player chooses **Continue**.  
**Success outcome** — The saved wave restarts with the saved health, playtime, and enemies defeated.

1. The player chooses **Continue** and the game checks the saved progress.
2. The wizard returns to the normal starting position and the saved wave begins with fresh enemies.
3. Active playtime and enemies defeated keep accumulating from the saved totals.

**1a.** With no valid save, the player stays at the title screen. For an unreadable or invalid save, the game shows an error and preserves the file.

### End a run

**Precondition** — The player is in an active run.  
**Trigger** — The wizard loses their last point of health.  
**Success outcome** — The player sees the results for the whole run and can decide what to do next.

1. The game freezes the arena and totals the score, enemies defeated, waves cleared, and active playtime.
2. The results screen shows the totals and offers **Retry**, **Save Run Card**, and **Quit**.

**2a.** If the player chooses **Retry**, a fresh run begins with full health. If it cannot start, the game keeps the results visible and shows an error.

[Results screen screenshot](docs/images/game-over-screen.png)

### Save a run card

**Precondition** — The run has ended and its results are visible.  
**Trigger** — The player chooses **Save Run Card**.  
**Success outcome** — A PNG with the dungeon snapshot and final statistics is saved to the chosen location.

1. The player chooses where to save the card and confirms the destination.
2. The game shows that the image is being prepared.
3. The game saves the card, shows a preview, and confirms where it was saved.

**1a.** Cancelling returns to the results without creating a file. An existing file is replaced only after confirmation.  
**2a.** If the card cannot be generated, the game reports the error and allows a retry.  
**3a.** If the file cannot be written, the game reports the error and the player can choose another destination for the generated image.

## Unfinished-run save behaviour

The game stores one unfinished run in `saves/progress.json` beneath the project directory. [`RunProgress`](src/main/java/entity/RunProgress.java) holds the run identity, wave, health, active playtime, and enemies defeated. **Continue** starts the saved wave with fresh combat state at the normal spawn. **Resume** from the pause menu picks up the current fight in place. Defeated runs are ineligible for Continue. See the [save and continue verification steps](docs/specs/save-and-continue.md).

## External API

**Save Run Card** uses DevMiniTools' HTML-to-Image API. The game submits HTML containing the dungeon snapshot and final statistics to `/api/html-to-image`, checks the render job's status, then downloads and saves the resulting 1200 × 630 PNG. A live API test successfully rendered the run-card layout and returned a valid PNG. If the service is unavailable, the game reports the failure and offers a retry. [DevMiniTools API documentation](https://tool.pagee.io.vn/api-docs)

## Domain entities

| Entity | Key instance fields | Relevant methods |
| --- | --- | --- |
| [`Player`](src/main/java/entity/Player.java) | `positionX`, `positionY`, `speed`, `health`, `maxHealth`, `facingLeft` | `move(...)` applies terrain-aware movement, `takeHit(...)` applies damage and knockback, and `heal(...)` restores health within the cap. |
| [`Spell`](src/main/java/entity/Spell.java) | The interface defines no instance fields. Fireball, Crystal Burst, Chain Lightning, and Meteor Shower each supply a stable ID and display name. | `getId()` identifies a spell for lookup and `getName()` provides its player-facing name. The casting use cases handle effects and damage. |
| [`Enemy`](src/main/java/entity/Enemy.java) | `left`, `top`, `typeId`, `speed`, `health`, `attackCooldownTicks` | `moveToward(...)` moves toward a target, `takeDamage(...)` applies damage, and `advanceAttack()` advances an attack. |
| **World**, represented by [`TileMap`](src/main/java/entity/TileMap.java) and [`EnemyWave`](src/main/java/entity/EnemyWave.java) | `TileMap` holds `tiles` and `tileSize`. `EnemyWave` holds `waveNumber`, `enemies`, and `projectiles`. | `TileMap.isWalkable(...)` checks movement access. `EnemyWave.getActiveEnemies()` returns the living enemies, and `isCleared()` reports whether the wave has been cleared. |

## Architecture and design

Swing views send input through controllers to use-case input boundaries. Interactors apply game rules using entities and depend on interfaces they own for persistence and external services. Presenters implement output boundaries and update view models. The `app` package wires the layers together.

- **Mob movement** uses Strategy. `ChaseStrategy` lets the wave interactor use the dungeon-aware `FlowFieldChase` without owning route planning. [Class and sequence diagrams](docs/diagrams/generate-mob-waves.puml) · [Enemy and world design notes](docs/specs/enemy-and-fireball.md)
- **Spell casting** uses Decorator. `ShieldCastGuard` wraps the existing spell handlers through their shared casting boundary and applies the same shield rule to each. [Crystal Burst design and diagram](docs/specs/crystal-burst.md)
- **Rune recognition** runs on the CPU with a CNN trained in PyTorch and exported to ONNX. It recognises eight shapes, four of which are playable spells. [Drawing capture specification](docs/specs/drawing-capture.md) · [Drawing capture diagram](docs/diagrams/drawing-capture.puml) · [Training, evaluation, and Java integration](docs/recognition-training.md)

## Tests and style

- `mvn test` runs the JUnit suite and writes the JaCoCo report to `target/site/jacoco/index.html`.
- `mvn -Djava.awt.headless=true test` runs the suite in environments without a desktop display.
- `mvn checkstyle:check` reports warnings using the [course style configuration](checkstyle/google_checks.xml).

Asset credits are recorded for [sprites](src/main/resources/sprites/CREDITS.md), [dungeon tiles](src/main/resources/tiles/dungeon/CREDITS.md), [fonts](src/main/resources/fonts/CREDITS.md), [audio](src/main/resources/audio/CREDITS.md), and [the CNN's Quick, Draw! training data](src/main/resources/recognition/ATTRIBUTION.txt).

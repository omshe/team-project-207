# Save and continue verification

An unfinished run retains its wave, remaining health, identity, active elapsed time, and
enemies defeated (save format version 2; version 1 saves still load, with none).
Continue restarts that wave at the normal player spawn with fresh combat state and no extra
healing. The functional contract is in the
[README](../../README.md#unfinished-run-save-behaviour).

## Acceptance coverage

| Behaviour | Automated coverage |
| --- | --- |
| Save to disk, rebuild gameplay, and continue with exact health and accumulated time | `app/RunLifecycleIntegrationTest` |
| Exclude pauses and the interval between sessions | `app/RunLifecycleIntegrationTest`, `entity/RunTimerTest` |
| Restore the normal spawn, full wave, and fresh enemy health; discard projectiles, meteor showers, pending casts, and knockback | `app/RunLifecycleIntegrationTest`, `app/RunContinuationIntegrationTest` |
| Preserve wave and health together immediately before and after a wave transition, without duplicate healing | `app/RunLifecycleIntegrationTest` |
| Restart boss waves 5 and 10 with a fresh boss; award the boss-wave heal only after clearing the wave | `app/RunLifecycleIntegrationTest` |
| Share one shield between input, casting, and combat in new and continued runs; pause recharge and active time together | `app/RunContinuationIntegrationTest` |
| Remove the old save after defeat; prevent a defeated exit from recreating it | `app/RunLifecycleIntegrationTest`, `use_case/save_run/ExitRunInteractorTest` |
| Save through Quit and repeated window-close requests | `app/RunMenuLifecycleIntegrationTest` |
| Preserve existing data after cancellation and menu-only exit; replace it only after confirmation | `app/RunMenuLifecycleIntegrationTest`, `use_case/start_run/NewRunInteractorTest` |
| Disable Continue for missing or corrupt saves, preserve corrupt data, and detect repaired data | `app/RunMenuLifecycleIntegrationTest`, `use_case/load_run/LoadRunInteractorTest` |
| Keep the window open and preserve the previous file after a failed write; close after successful retry | `app/RunMenuLifecycleIntegrationTest`, `use_case/save_run/ExitRunInteractorTest` |
| Reject invalid files, clean up failed replacement attempts, and preserve valid saves when writes are denied | `data_access/FileRunProgressDataAccessObjectTest` |
| Keep enemies defeated across a save, load version 1 saves with none, and show a continued run's whole results on its death screen | `data_access/FileRunProgressDataAccessObjectTest`, `entity/RestoredEntitiesTest`, `app/RunDeathScreenIntegrationTest` |
| Preserve the existing 960 × 640 window size | `app/RunMenuLifecycleIntegrationTest` |

The lifecycle tests use temporary directories. The gameplay checks use a controlled clock
to assert exact elapsed milliseconds. Window tests use the real Swing controls and normal
drawing recognition. They skip when no display is available; the write-permission scenario
also requires POSIX permissions enforced for the current user.

## Verified results

Verified on December 5, 2026:

- After integrating `main` with the werebear fixes and shield feature, the complete regression
  suite passed **1,257 tests**, with zero
  failures, errors, or skips, in the normal checkout. No tests were excluded. This includes
  the real window tests, boss-wave continuation, boss-clear healing across save boundaries,
  discarding active meteor showers on continuation, and shield operation in new and continued runs.
- Before that merge, two separate JVMs launched the actual game against the same temporary
  save directory.
  The first continued wave 7 with health 4 and exited through Quit. The second detected
  that file, continued wave 7 with health 4, and exited through window close. Both retained
  the run identity and accumulated time.
- Production compilation and Checkstyle passed with no Checkstyle warnings.
- All six dependency checks from `AGENTS.md` passed. The conflict-resolution files pass
  `git diff --cached --check`; incoming generated training figures and reports were preserved
  unchanged, including their existing whitespace.

The chain-lightning compilation error was fixed by the incoming changes from `main`.
The complete suite was run with `mvn -q -Djava.awt.headless=false test` so window checks
ran alongside the gameplay and file tests. Checkstyle was run with `mvn checkstyle:check`.

## Repeat the gameplay check

1. Launch with `mvn compile exec:java -Dexec.mainClass=app.Main` and start a run.
2. Reach a wave, take damage, pause, and choose Quit. Relaunch and confirm that Continue
   displays the saved wave, health, and active time.
3. Continue. Confirm normal player spawn, the same wave starting again, saved player health,
   and fresh enemies. Close the window and relaunch to check that exit path too.
4. Choose Play while a save exists, then cancel. Confirm that Continue still offers the
   saved run. Exit from the menu and relaunch; the save should still be available.
5. Confirm replacement with a new run. Confirm it starts at wave 1 with full health.
6. Continue a saved run and allow defeat. Relaunch and confirm that the defeated run is
   unavailable for continuation.
7. Repeat saving and continuing on a boss wave. Confirm the boss is fresh, the player keeps
   the saved health, and clearing the wave grants its normal boss-wave heal once.

Use a disposable working directory for these checks if an existing run should be preserved.

# Commander Pi

## ABXY controls for Neo Forge (2026-11-26)

The Unicorn Mini's logical buttons are assigned to Forge while the Sense joystick
remains unassigned. TableScreen.controllerButton(ControllerButton) accepts one
logical A/B/X/Y press on the JavaFX thread. Reserved keyboard transport bindings
are F20=A, F21=B, F22=X, F23=Y; the ANO's F13-F19 mapping is unchanged.

A invokes the current enabled primary action (confirm/pay/keep/pass), and B invokes
the current enabled secondary action (decline/don't pay/cancel). Dialog actions
are explicitly bound where confirmation semantics are known, independently of
which answer has default styling. Arbitrary multi-option choices are not guessed.
Mandatory dialogs without a decline action remain open. Consultation overlays
can use their existing background-dismiss action for B. Modal inputs do not fall
through to an underlying game prompt; text entry and the loading curtain block
the controller shortcuts. Keyboard repeat is suppressed until release, including
when the initial press was disabled. A physical adapter must send debounced presses.

X toggles enlargement of the ANO-focused card. B closes enlargement without declining
an underlying prompt. Enlarged cards now size to the lower 1024x600 display in
clamshell mode. Y switches the existing sidebar between Log and Stack; in folded
mode it opens Log and closes the floating panel when returning to Stack.

The current local Windows package is outputs/Commander-AI-Windows-ABXY under this
chat folder. Use Start Commander (Matrix preview).cmd for clamshell with both LCD
and matrix previews, or Start Commander (Clamshell).cmd for the game alone.
This implements the application-side bindings. Pi Zero GPIO/USB routing and
emulator mode switching are still pending hardware integration; no emulator or
Sense joystick inputs are bound by this change.

Maven package passed with upstream tests and Checkstyle skipped. The engine-backed
ABXY fixture covered real confirmation/card prompts, reversed/default answer order,
disabled actions, held-key suppression across prompts, modal isolation, unknown
choices, focused-card enlargement, lower-screen bounds, Stack/Log switching,
text-entry blocking and thread checks. Evidence and fixture sources are saved in
verification/artifacts/ABXY-Controls-2026-11-26.zip.

## Life and commander-damage matrices (2026-11-25)

The application publishes live RGB frames for the Unicorn HAT Mini (17x7) and
Sense HAT v2 (8x8) through forge.neo.peripheral.MatrixDisplays.frameProperty().
TableBinder refreshes all four players' authoritative life and commander-damage
values. Turn changes do not reorder seats, and eliminated players keep their slots
and final counters. Returning to a menu clears both displays; a new game clears
old assignments. End-of-game state retains the final totals until menu return.

The Unicorn contains four 4x7 life meters. Left to right: opponent 1, opponent 2,
you, opponent 3. Opponent numbering follows table field order, not active turn.
Each meter fills from bottom left across each row, moving upward. Each point adds
one LED contribution; after 28 points the next layer replaces the first layer's
colors. The eight layers are green, blue, gold, purple, cyan, orange, pink, white.
At 40 life a meter has twelve blue and sixteen green LEDs. Zero/negative life is
unlit. Above 224 life the meter saturates white and a white marker appears in the
spare middle column (rows 0-3 identify meters left to right). Exact totals remain
available in the frame and in the main UI, including values beyond visual capacity.

The Sense uses three consecutive 21-LED tracks, read row by row from top left.
Opponent 1 uses indices 0-20, opponent 2 uses 21-41, opponent 3 uses 42-62; LED 63
is spare. Red marks commander damage dealt to you, blue marks damage dealt by your
commander to that opponent, and purple marks overlapping points. Tracks cap at 21;
exact values remain in metadata. Healing does not reset commander damage and
noncombat damage does not add to it. If a player has multiple commanders, the track
shows their highest individual commander's total, never a sum of different cards.
This first layout targets a maximum of four players and can be changed independently
of the game-state publisher.

Use -Dneo.matrixPreview=true for the live desktop matrix preview. The packager adds
Start Commander (Matrix preview).cmd with clamshell, LCD and matrix previews enabled.
The latest local package is outputs/Commander-AI-Windows-Matrices under this chat
folder. Its preview includes numeric totals and a color/seat legend for evaluation.

MatrixDisplays.currentFrame() supplies the latest immutable snapshot for reconnect.
Frame.json() supplies one versioned JSON object with seat IDs, names, raw totals,
elimination flags, matrix dimensions and row-major RGB pixels as packed 0xRRGGBB
integers. Read/subscribe on the JavaFX thread; any future transport should move I/O
off that thread and resend the latest snapshot on reconnect. This change does not
automatically write a JSON file, run a USB connection, or drive GPIO. The Pi Zero 2 W
receiver, board pin-sharing/wiring checks, brightness/orientation calibration and
physical validation remain pending. No joystick/button assignments changed.

Maven package passed (upstream tests and Checkstyle skipped). An engine-backed
fixture verified real post-prevention combat damage in both directions, ordinary
damage, healing, all four life meters, color layers/capacity boundaries, six full
commander tracks, immutable/deduplicated frames, JSON output, live preview, local
and opponent elimination, menu reset and fresh-game initialization. Evidence,
fixture sources and logs are in verification/artifacts/Matrices-2026-11-25.zip.
Physical device references: https://www.raspberrypi.com/documentation/accessories/sense-hat.html
and https://github.com/pimoroni/unicornhatmini-python .

## LCD damage notifications (2026-11-23)

Positive damage events to players and permanents now display Dmg: followed by the
amount on row one and To: followed by the recipient on row two. Each hit displays
for three seconds; a newer hit replaces it and restarts the timer. Normal updates
continue underneath, so expiry restores the latest turn owner and phase. Menu and
game-over transitions cancel the notification. Life loss without damage does not
create a damage notification. Recipient names use the existing sixteen-column rules.

The current Windows package is outputs/Commander-AI-Windows-LCD-Damage under this
chat folder. Maven packaging passed with upstream tests and Checkstyle skipped.
An engine-backed fixture injected player and card damage through NeoMatchUI's event
handler and verified replacement, timing, current-phase restoration, zero-damage
suppression and game-over cancellation. Evidence is in
verification/artifacts/LCD-Damage-2026-11-23.zip. Physical Teensy output remains pending.

## 1602A turn and phase display (2026-11-23)

The application now publishes a live 16-by-2 character-display frame through
forge.neo.peripheral.Lcd1602.frameProperty(). The first row shows Turn: You or
Turn: followed by the active opponent's name. The second row shows the current phase
or step. Main 1 and Main 2, attackers, blockers, first-strike damage and combat damage
have distinct labels. The status follows the turn owner rather than priority.

Frames contain exactly sixteen printable ASCII characters per row. Names are flattened
to one line, accents are transliterated, unsupported characters become question marks,
and long text is truncated. Each row is space-padded to clear leftover characters.
Frame.text() returns two newline-terminated rows. A future output adapter should
subscribe on the JavaFX thread and send the current frame immediately on reconnect.
Unchanged rows do not generate redundant property notifications.

The TableBinder publishes current status during normal game updates. End-of-game and
menu transitions clear the old phase/player information. The optional -Dneo.lcdPreview=true
flag opens a separate live desktop preview. The Windows packager includes
Start Commander (LCD preview).cmd, enabling both clamshell layout and the preview.
The current Windows package is outputs/Commander-AI-Windows-LCD under this chat folder.

Maven packaging passed with upstream tests and Checkstyle skipped. An engine-backed
fixture exercised all thirteen PhaseType values through TableBinder, active player
changes, row widths, text sanitization, padding, duplicate suppression, terminal/menu
states and the live preview. Evidence is saved in
verification/artifacts/LCD-Status-2026-11-23.zip.

Teensy 4.1 firmware, LCD wiring configuration and the physical Pi-to-Teensy transport
are pending hardware details and device testing. The preview is a software representation
of the character rows. LCD row labels currently use English ASCII text.

## Rotary controller navigation (2026-11-23)

The application side accepts seven logical ANO inputs through
TableScreen.controllerInput(CardNavigation.Input) on the JavaFX thread. Inputs are
ROTATE_LEFT, ROTATE_RIGHT, UP, DOWN, LEFT, RIGHT and SELECT. A Pi Zero input adapter
can call this interface through a future transport receiver. Reserved keyboard events
F13 through F19 provide an existing endpoint for a keyboard-emulating adapter, in that
same order. USB transport and the Zero's ANO reader are still pending.

Rotation follows the displayed hand from left to right, wrapping at the ends. Battlefield
cards are traversed in display order, row by row. Directional presses move between the
hand, local battlefield, opponent battlefields and commander area. In clamshell mode the
spatial map follows the two-screen layout. A dashed gold area outline and a gold card
border mark focus. Area focus remembers card identity across normal view updates, with
a neighboring-card fallback when a card leaves. Large hands and battlefield rows scroll
to keep the focused card visible.

Center press uses the existing mouse-click dispatch path, including its game selection
and legality handling. The first input establishes visible focus; an initial center press
only establishes focus. Keyboard center auto-repeat is suppressed until release.
Mouse presses suspend the controller marker. Board input is blocked during modal decisions
and text entry, and a new game clears controller focus. Menu/dialog navigation and the
physical input connection require further work.

The Windows package is outputs/Commander-AI-Windows-Controller under this chat folder.
The Maven package build passed with upstream tests and Checkstyle skipped. The engine-backed
JavaFX fixture checked rotation, wrap, all four play areas, remembered focus, card removal,
reordering, existing click callbacks, empty areas, center auto-repeat, modal blocking,
a scrolling 40-card hand and game reset. A packaged four-player opening-hand smoke check also reached the human turn and returned to the menu. The preview uses fallback card art. Evidence is saved in verification/artifacts/Controller-Navigation-2026-11-23.zip.

## Two-screen clamshell layout (2026-11-23)

An opt-in clamshell mode targets two landscape 1024 by 600 screens stacked vertically.
The upper display holds two opponents. The lower display holds the local player on the
left and the third opponent on the right, with the local hand across the bottom and
Stack/Log and action controls at the right. Turn/round and phase controls are on the
lower display. Match dialogs and card enlargement overlays are placed on the lower display.

Enable Two stacked screens in the Table settings, or launch with -Dneo.clamshell=true.
The Windows packager creates Start Commander (Clamshell).cmd. With two equal-size display
bounds aligned vertically and edge-to-edge in the OS desktop layout, startup uses a
borderless window spanning both. Matching display scaling is required for that detection.
On one monitor, the same layout runs inside the normal window. Whole-table pan/zoom stays
at 1x in this mode so the display seam stays fixed; individual card enlargement is available.

The latest Windows preview is outputs/Commander-AI-Windows-Clamshell under this chat folder.
The Maven package build passed with upstream tests and Checkstyle skipped. An engine-backed
layout check at 1024 by 1200 verified all four seats, populated battlefields, board bounds
on each side of the hinge, and lower-screen dialogs. A packaged human-plus-three-AI smoke
test kept an opening hand, reached the human turn and returned to the menu. Saved layout
screenshots use card fallbacks in a disposable fixture profile. Physical monitor spanning,
the Pi build, device performance, controller input and prolonged crowded-board play still
need device validation. These changes are local pending the next GitHub upload.

## Commander UI improvements (2026-11-23 handoff)

The Windows UI now has a persistent high-contrast turn-owner badge, stronger active-seat
highlighting and a diamond on the active opponent tab. Event summaries appear in a scrollable
Log tab beside Stack, with an unread marker. Optional effect mana payments show Pay and
Don't pay. The table, turn announcement and game results display rounds around the table.
Creatures with summoning sickness show Forge's original icon, which follows the engine's
sickness and haste state.

These shared UI changes are applied to main and ai-experiments. Development checkouts on
this computer are under Documents/Codex/2026-11-13/i-co/work/commander-pi and commander-pi-ai.
The latest experimental Windows package is under
Documents/Codex/2026-11-13/i-co/outputs/Commander-AI-Windows-Summoning-Sickness.

Windows Maven packaging passed with upstream tests and Checkstyle skipped. Targeted JavaFX
checks covered the active-seat marker, Stack/Log switching and folded-panel behavior,
optional-payment labels, round progression and reset, and sickness-icon updates including
haste, resizing and reused nodes. A four-player opening-hand smoke check reached the human
turn and conceded to the menu. These checks were performed during the November 13 session.
The payment fixtures exercised the real payment input with Esper Sentinel and Rhystic Study
card sources. They did not play out full scripted trigger-resolution scenarios.
Saved check sources and output are in verification/artifacts/UI-Improvements-2026-11-13.zip.

Round counting follows normal seat progression and ignores flagged extra turns. A view
first attached mid-game estimates earlier rounds. Network turn-order reversals and
full-match AI strength remain unverified. Raspberry Pi validation is still pending.

## Start here: project handoff (updated 2026-11-23)

This README is the living handoff for a new developer or Codex session. Read this section,
the build instructions, and the linked AI design notes before changing code. Update this
handoff after substantial work and before switching computers: record what changed,
what was actually verified, known limitations, and the next step. Historical notes below
and saved audit reports describe their own snapshots; this section describes current status.

### Goal and working preferences

- Build a dedicated four-player Commander simulator for a Raspberry Pi 5 and, later,
  a custom controller with Commander-focused buttons. Get the software right first.
- Develop and test on Windows for convenience; periodically validate on the physical Pi.
  There is no validated Pi build or Pi emulation environment yet.
- Keep Commander, Card Encyclopedia, and Customize. Remove unnecessary underlying
  features where safe, while preserving shared code and assets Commander requires.
- Improve usability and readability without speculative performance cuts. Measure on
  the Pi before making further performance tradeoffs; prefer existing settings when useful.
- Keep Forge responsible for rules and legality. Avoid unnecessary deep rules changes
  or changing correct rules behavior merely because its presentation is awkward.
- ChatGPT/API-driven opponents are not part of the current plan. Improve Forge's local AI;
  the user does not want per-game API costs or dependence on Codex usage for gameplay.
- Prefer general analysis of Forge's scripted abilities and reusable capability categories,
  not a growing list of named-card exceptions. New sets are represented by human-authored
  Forge card scripts; the evaluator does not interpret English card text with an LLM.
- For opponent choice, distinguish strategic threat from combat power and the value of
  a specific action. Do not use hand size as a generic threat bonus or random opponent
  selection. Assess whether an attack is useful, survivable, or actually lethal.
- Batch Git commits/uploads at milestones or when requested rather than after every small
  change. Keep this README current locally in between; push before a computer handoff.

### Branches and isolation

Repository: https://github.com/jamoody/commander-pi

- `main`: stable Commander UI baseline; no experimental AI evaluator.
- `ai-experiments`: this branch, containing that UI baseline plus experimental AI changes.
  "AI fork" in prior discussions means this branch and its separate local checkout/build.
- Keep AI changes off `main`. Put shared UI fixes on `main` and bring those commits into
  `ai-experiments` by merge or selective cherry-pick as appropriate. Inspect existing changes
  first; do not replace the AI branch with the stable files or merge experiments back casually.
- Use separate source/build directories, packaged applications and test profiles for stable
  and experimental builds. Do not overwrite the user's running stable installation.

The AI implementation, tests, documentation and audit archives were uploaded in commit
`712ae77238919f9cafb98bebb6592cbaeab954e0`. This handoff update follows it. That upload left
`main` unchanged at `0fbd146bffe110f72d3a6ba14e64f9a4a6e7fdd4`.

### Current state and next work

The Commander UI changes listed below are implemented. The AI branch now adds a general
strategic-ability evaluator and v6 shared opponent assessment, deterministic opponent
selection, bounded attack planning, and integrated removal/burn/discard targeting.
These additions supplement Forge's existing evaluation of ordinary creatures; a zero
strategic bonus does not by itself mean a creature is unrecognized or incorrectly scored.
Coverage is not proof of good decisions. Do not pursue zero uncovered cards with increasingly
specific rules: the next major step is real-game testing of targeting and attack decisions.

The v6 packaged build passed **213 checks**. The AI reactor build passed with Checkstyle;
upstream tests were skipped. Full-match balance, improved win rate, and Raspberry Pi
performance remain **unverified**. The earlier completed four-player baseline game is not
evidence that the new AI has completed full-match validation.

Next steps:

1. On a new machine, reconstruct a build from the pinned source using the instructions below.
   Read the verification sources for their required launch arguments, resources and profiles.
2. Play/test the AI build and compare its choices with the baseline comparison launcher.
   Capture concrete board states and decisions before tuning scores or expanding scope.
3. Continue requested UI fixes while preserving the stable/experimental branch boundary.
4. Validate Linux ARM64 packaging, JavaFX/native dependencies, usability and speed on a real
   Pi 5 before claiming device support or choosing further optimizations.

Read [strategic-threat.md](docs/strategic-threat.md) for the general evaluator and
[opponent-assessment.md](docs/opponent-assessment.md) for v6 integration and limitations.
[meaningful-coverage-audit.md](docs/meaningful-coverage-audit.md) and the numbered audit notes
explain coverage methodology. [Saved verification evidence](verification/artifacts/README.md)
links the committed v5 and v6 ZIP snapshots. Older statements in reports about work being
local or unpushed describe report-generation time, not the current GitHub state.

### Continuing on another computer

Clone the repository with `git clone --branch ai-experiments https://github.com/jamoody/commander-pi.git`
and open that folder in Codex. Ask the new session to read this README and the linked design
notes. GitHub carries the source and evidence, not the full conversation, installed build
tools, downloaded Forge source, generated executables, card-image cache or personal decks
and profiles. Rebuild or copy needed local assets separately; never commit credentials or
personal profiles. Commit/push before leaving one computer and fetch/pull before editing
on another. Check for local changes before synchronizing; do not discard them.

On the original Windows machine, the experimental checkout is
`C:/Users/moody/Documents/Codex/2026-10-29/do/work/commander-pi-ai` and generated packages are
under `C:/Users/moody/Documents/Codex/2026-10-29/do/outputs/Commander-AI-Windows` and
`Commander-Windows`. These are local reference paths, not prerequisites on a new machine.
The repository is an overlay: obtain the pinned Forge engine separately, then apply the
Neo UI sources and version-checked engine overrides. Do not substitute latest upstream.

The Windows packager generates a baseline comparison launcher with both
`-Dforge.ai.disableStrategicThreat=true` and `-Dforge.ai.disableOpponentAssessment=true`.
This disables both experimental evaluators for comparison; it is not a byte-identical
historical build. Specialist legacy AI paths still exist, and randomness has not been
removed globally from Forge or from Magic's rules.

## AI branch overview

This is the **ai-experiments** branch. It adds script-driven removal evaluation and
shared opponent assessment, deterministic opponent selection, and bounded attack planning
on top of the stable Commander UI. See [strategic ability evaluation](docs/strategic-threat.md)
and [opponent assessment, verification and limits](docs/opponent-assessment.md).
Build and run it separately from the stable main branch.

The v6 packaged build passed 213 checks. Full-game balance and Raspberry Pi performance
validation remain pending. [Saved audit and verification artifacts](verification/artifacts/README.md)
include the full v5 coverage audit and final v6 test evidence.

A Commander-only adaptation of [Neo Forge](https://github.com/AdrianLopez98/NeoForge), using the [Forge](https://github.com/Card-Forge/forge) rules engine. The intended device is a Raspberry Pi 5 with a custom controller. Current development and verification are on Windows; Linux ARM64/Pi validation is still pending.

## Current baseline

The main menu contains Commander, Card Encyclopedia, and Customize. Non-Commander mode controllers and screens have been removed. Shared rules, card scripts, deck tools, settings, and match controls remain. The application no longer depends on Forge's Adventure/mobile engine. ChatGPT opponent integration is not implemented.

The baseline compiled successfully with JDK 17 and Maven 3.9. A separate integration check completed a four-player Commander game on turn 39 and checked 40 starting life, commander registration, preconstructed decks, encyclopedia loading, and deck storage. GUI checks covered the menu, encyclopedia, customization, and game table. This is not a claim that the upstream Maven test suite passed. The engine logged recoverable AI fallback warnings; ongoing real-play testing is needed. No measured performance comparison or Pi test has been completed.

## Build

Use JDK 17 and Maven 3.9. Clone Forge at the revision in `upstream.json` into a separate directory, copy this repository's `forge-gui-neo` directory into it, and add `<module>forge-gui-neo</module>` to the root POM's `<modules>` section. Before compiling, apply the version-checked engine fixes from this repository root:

```sh
python scripts/apply_engine_overrides.py --forge <forge-directory>
```

Then, from the Forge root run:

```sh
mvn -B package -Dmaven.test.skip=true -Dcheckstyle.skip=true -pl forge-gui-neo -am
```

The `-am` option is required for the reactor's parent/dependency resolution. The module's `target` directory contains the application JAR and runtime dependencies. Package with `python scripts/package_windows.py --forge <forge-directory> --output <new-output-directory>` on Windows, with `JAVA_HOME` pointing to JDK 17. This packaging script preserves the resource selection used in the verified local build; its portable path handling was added for this repository.

The integration runner is `forge-gui-neo/verification/CommanderSmoke.java`. Compile it against `app/*` in the packaged application and run `CommanderSmoke` with the launch arguments and a disposable `neo.dataDir`. This launches JavaFX and requires a desktop session. Inspect the source before running it.

## Source and licensing

`upstream.json` pins both original source revisions and downloaded archive checksums. The Forge engine is obtained separately at that pinned revision; it is not duplicated in this repository. `docs/source-changes.json` records the initial pruning. This repository starts from a source snapshot, not the full upstream Git history.

Original notices and GPLv3 license are preserved in `LICENSE` and `AVISOS.txt`. Existing third-party resource notices remain with the source. This modified project is not an official Neo Forge or Wizards of the Coast release.

`upstream-reference/` preserves the original build documentation and Linux/macOS packaging files for reference. They describe the full upstream application and have not been adapted or validated for this fork. Their workflows are deliberately outside `.github/workflows` so they do not publish incorrect builds automatically.

## Packaging boundary

Exclude Adventure, Conquest, cube, Draft, puzzles, Sealed, and tutorial resources. Keep `res/quest/commanderprecons`, and only `Commander.dat` under `res/deckgendecks`. Keep every card and token script plus shared art, fonts, audio, AI and metadata. Shared format metadata in the rules engine remains necessary even though those formats are not exposed as playable modes.

Build outputs, personal game profiles, caches, downloaded tools and credentials are not included.

## Archidekt import regression

Only the first (primary/active) category controls inclusion and Commander/Sideboard placement. Secondary Maybeboard and Sideboard tags no longer remove main-deck cards. Active excluded categories still stay excluded, and companion handling is preserved. See [Archidekt category semantics](https://archidekt.com/news/660198).

From this repository root, against a built Windows package:

```powershell
javac -encoding UTF-8 -cp "<package>/app/*" -d .build/checks verification/ArchidektImportCheck.java
java -cp ".build/checks;<package>/app/*" forge.deck.ArchidektImportCheck
```

The 16 offline regression cases require no network or card database. The check can also take an Archidekt API JSON snapshot path and an output text path as two additional arguments. A local snapshot of the reported deck verified 99 main-deck cards plus one commander after the fix; the old importer dropped five cards and moved eight more to Sideboard. Personal deck snapshots are not committed.

## Opponent net-deck selection

The opponent deck picker offers a From the net tab when downloaded decks are available. It uses the existing search, pagination, and selection callback; default random-pool behavior is unchanged. `verification/NetDeckPickerCheck.java` exercises the real HomeScreen picker with 45 fixture net decks, including page two, filtering, exact opponent assignment, saved selection, match handoff, Forge tab access, and empty-cache behavior. Run with a disposable `neo.dataDir` and a screenshot path, against the packaged app and assets.

## Removed spectator and recording features

AI spectating, saved game replay/recording, and action macro recording/playback have been removed from the Neo application, including screens, startup routes, controls, shortcuts, settings and dedicated translations/styles. The game log remains available. The shared Forge interfaces remain compatible; match startup forces replay recording off before HostedMatch can attach a recorder, regardless of older settings. Existing replay files are not deleted.

A clean Maven package build passed. The packaged JAR no longer contains ReplaysScreen, ReplayText or MacroChoices. `verification/HumanCommanderCheck.java` verifies a real human plus three AI seats, 40 starting life, keeping an opening hand, reaching normal play and conceding back to the menu. It deliberately starts with the engine recording preference enabled and checks that match startup disables it. Use a disposable profile and pass a screenshot path. The net-deck picker integration check was rerun after narrowing HomeScreen's start callback. Menu, deck-selection and live-table screenshots were inspected. This pass did not rerun a full game to a natural winner; the earlier turn-39 result describes the initial baseline.

The developer-only AUTO_PLAY test driver still exercises a human seat programmatically; the spectator mode and its CLI command have been removed. Core engine recording/macro interfaces shared with Forge are retained, with no user-facing entry point in this application.

## Opening-hand decision buttons repaired (2026-11-02)

Macro removal accidentally removed the enclosing updateButtons UI callback, disabling normal game decisions as well. Restored the callback for labels, enabled states, OK/Cancel actions, central prompts and selection updates, excluding only the obsolete macro-state call. The image readability work was not extended.

Maven package build passed (suite skipped). New verification/OpeningHandButtonsCheck.java exercises actual JavaFX buttons instead of calling the engine controller directly. The previous binary failed to progress. The repaired packaged build passed direct Keep and Mulligan -> confirm zero-card bottom prompt -> Keep, reached the human turn, and returned to menu cleanly. Logs: work/opening-after-keep.log and work/opening-after-mulligan-final.log. The earlier HumanCommanderCheck did not cover button wiring and should not be used to establish UI input correctness.

Windows commander.jar and local source archive updated. 

## Larger hand cards (2026-11-02)

TableScreen increases the nominal hand width and hand height budget by 20%, preserving fan rotation and existing small-window/scroll safeguards. The battlefield retains its minimum space. No renderer or rules changes in this pass.
Maven package succeeded (suite skipped). Packaged UI Keep-hand check passed through the human turn and clean exit; 1280x800 table screenshot inspected. 

## Acknowledged empty-result notifications (2026-11-02)

NeoMatchUI.message now recognizes the localized engine lblNoValidCards result, including its formatted source/value message, and uses the existing acknowledged dialog path for human games. Source title and full result text remain visible until OK. Other information keeps its existing nonmodal behavior; engine rules are unchanged.

Maven package passed (suite skipped). NoValidCardsCheck reproduced the absent dialog in the previous binary. The updated packaged binary passed background-engine and FX-thread notification tests: dialog present, source/result displayed, prompt updates do not dismiss it, caller waits, OK resumes and closes it. Routine information remains nonmodal; AUTO_PLAY does not block. Screenshot inspected. This verifies notification delivery using Winota-formatted text, not a full scripted Winota combat scenario.

Windows build and local source archive refreshed. 

## Stable baseline before AI experiments (2026-11-03)

This historical stable snapshot includes the restored opening-hand buttons, refreshed card image scaling, 20% larger hand cards and acknowledged no-valid-cards results. CardSharpnessCheck covers resizing and hover resolution. At that point no AI evaluations had changed. Rinoa's token-death behavior was investigated and left unchanged because it followed the rules. Subsequent AI work is now on `ai-experiments`, as described in the current handoff above; `main` remains the stable baseline.

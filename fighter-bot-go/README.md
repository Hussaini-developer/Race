# Fighter Bot Go

An original 2D robot-fighting game for Android. Pure Java + Canvas — no game
engine, no external dependencies. Build your machine, climb the circuit ladder
of six rival bots, and break the undefeated champion OMEGA PRIME.

## Features

- **Procedural skeletal animation** — every bot is articulated (torso, head,
  arms with elbows, legs with knees) and animated from pose keyframes:
  guard, walk cycle, jab/hook/uppercut windup-strike-recover, hit reactions,
  block, exhaustion, overdrive charge, KO fall, victory pose.
- **Combat with depth** — fast jabs (head), heavy hooks (body), uppercut
  launchers, blocking with chip damage, **perfect-block parries** (block
  within 150 ms of impact to stagger the attacker), stamina management with
  exhaustion states, an **Overdrive meter** that fuels a cinematic 3-hit
  rush attack, combo counter, punch-cancel windows for fluid strings.
- **Game feel** — hit-stop freeze frames, screen shake, camera zoom on KO
  slow motion, additive-blend sparks/debris/smoke, floating damage numbers,
  dash afterimages, low-health pulse, crowd camera flashes.
- **Six-rival ladder** — each rival has unique colors, stats and AI behavior
  (aggression, reaction time, block skill, combo length, special usage).
- **Progression** — earn credits, buy POWER / ARMOR / SERVOS / REACTOR
  upgrades in the Workshop; progress persists between sessions.
- **Synthesized audio** — every sound (impacts, whooshes, bell, KO boom,
  crowd ambience) is procedurally generated, no sampled assets.
- **Haptic feedback** on heavy impacts.

## Controls

| Button | Action |
|---|---|
| ◀ / ▶ | Move (double-tap = dash) |
| GUARD | Hold to block; tap just before impact = parry |
| JAB | Fast head punch |
| HOOK | Heavy body punch |
| UPR | Uppercut launcher |
| SPEC | Overdrive rush (when meter is full) |

## Project layout

```
app/src/main/java/com/fighterbot/go/
  MainActivity.java   fullscreen landscape host
  GameView.java       SurfaceView + fixed-timestep game loop
  Game.java           screen flow, effects, persistence
  Fight.java          rounds, hit detection, match logic (pure Java)
  Bot.java            fighter entity + combat state machine (pure Java)
  Pose.java           skeletal pose keyframes + blending (pure Java)
  AiController.java   rival AI decision making (pure Java)
  Opponents.java      ladder data
  Progress.java       credits, upgrades, serialization (pure Java)
  BotRenderer.java    procedural robot painting
  ArenaRenderer.java  crowd, jumbotron, spotlights, ring
  Hud.java            health bars, timer, touch buttons
  Screens.java        menu / ladder / workshop / results
  Particles.java      pooled particle system
  Audio.java          SoundPool + MediaPlayer + haptics
  Input.java          multitouch handling
tools/
  make_sounds.py      regenerates all WAV assets from scratch
  make_icons.py       regenerates launcher icons
  blender/            Blender headless scene: robot portraits + menu backdrop
  jvm-shim/           android.graphics software shim for desktop rendering
  harness/            screenshot harness - renders real game frames to PNG
  qa_check.py         pixel-level visual QA assertions
  build_apk.sh        full manual APK build pipeline
  logic-test/         JVM fuzz + invariant test suite
dist/
  fighterbotgo-1.0.0.apk
screenshots/
  fight_video.gif     rendered gameplay footage
  *.png               key screens (menu, ladder, workshop, fight, KO)
```

## Visual QA pipeline

The game renders identically on desktop through a software implementation of
the android.graphics subset it uses (`tools/jvm-shim`), so real gameplay
frames can be captured, reviewed and asserted against automatically:

```bash
java -cp <shim+game> com.fighterbot.go.ShotHarness   # 52 frames
python3 tools/qa_check.py                            # pixel assertions
```

Character portraits and the menu backdrop are rendered with Blender 4.2
(Cycles) from a fully procedural robot model: `tools/blender/make_renders.py`.

## Compatibility

- Signed with v1 (JAR) + v2 + v3 schemes for all Android versions
- minSdk 21 (Android 5.0+), targetSdk 34

## Building

The build script needs a JDK 21, Android build-tools 34, platform android-34
and R8 (paths configured at the top of the script):

```bash
bash tools/build_apk.sh
# → dist/fighterbotgo-1.0.0.apk (signed with a debug key, v2+v3)
```

## Tests

The combat core is Android-free, so it is fuzz-tested on the JVM:

```bash
javac -d /tmp/ltest app/src/main/java/com/fighterbot/go/{Bot,Pose,Fight,AiController,Opponents,Progress}.java tools/logic-test/LogicTest.java
java -cp /tmp/ltest LogicTest
# → ALL PASS: ~225k invariant checks across 30 random full matches
```

## Originality note

Fighter Bot Go is an original work: all code, art (procedurally drawn),
sound (synthesized), characters and names are original creations. It takes
genre inspiration from robot-fighting games but contains no third-party
assets, code, or trademarks.

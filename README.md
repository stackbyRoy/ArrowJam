# Arrow Jam 🏹

<p align="center">
  <b>Untangle. Tap. Escape.</b><br>
  A modern, premium casual puzzle game built natively with Android & Jetpack Compose.
</p>

---

## 🎯 Overview

**Arrow Jam** is a tactile, spatial puzzle game where players untangle crowded grids of interlocking arrows. Every arrow projects a forward escape trajectory across the board. If its line of sight is clear, the arrow dashes off the board with high velocity. If an obstacle or another arrow blocks its path, it shakes and collides, challenging the player's foresight and strategic planning.

The game features synthesized audio, haptic feedback, handcrafted starter stages, a procedural level generator with post-200 curved arrows, immovable obstacles, and scrollable boards, milestone level-pack expansion, and responsive layouts tailored for both portrait phones and landscape tablets.

---

## ✨ Features

- **Intuitive Core Mechanics**:
  - Direct tap controls to launch straight and curved arrows in their escape trajectories (`UP`, `DOWN`, `LEFT`, `RIGHT`, plus `CLOCKWISE` / `COUNTER_CLOCKWISE` bends).
  - Raycasted collision detection (`CollisionEngine`) against active arrows and immovable obstacles (`BLOCK`, `PILLAR`, `BARRIER`).
  - Three-lives error penalty, smart optimal-move hints (`HintEngine`), and interactive elastic shake animations on blocked taps.
- **Dynamic Procedural Level Engine**:
  - Levels 1–9: Handcrafted introductory stages teaching core maneuvers (singletons, crossroads, interlocks, pinwheels).
  - Levels 10–200: Baseline backward-construction procedural generator (`LevelGenerator`) creating solvability-guaranteed boards.
  - Levels 201+: `Post200LevelGenerator` combining `DifficultyConfig` budgets, 7 `LevelArchetype` modes, curved arrows, immovable obstacles, scrollable `13x13`–`18x18` boards with 2D panning and a viewport mini-map, wave-depth `LevelValidator` checks, and `LevelMetadata` telemetry.
  - Levels 1–300 are available initially, with automatic +100-level expansion milestones unlocked upon completing 80% of available levels.
- **Synthesized Real-Time Audio**:
  - 100% procedural PCM sound generation powered by Android `AudioTrack`.
  - Zero external heavy audio assets: crystal chimes, aerodynamic whooshes, and mechanical clicks generated with harmonic overtones and exponential decays.
- **Haptic Feedback**:
  - Calibrated micro-vibrations for clicks, collisions, and victory moments using Android's `Vibrator` / `VibratorManager`.
- **Adaptive Responsive Design**:
  - Full support for portrait phones and landscape screens (widescreen tablets).
  - Two-column landscape layout on `HomeScreen` and adaptive grid sizing (`GridCells.Adaptive`) on `LevelSelectScreen`, plus 2D panning with a viewport mini-map on `GameBoard` for `13x13+` puzzles.
- **Smart Monetization with Robust Fallbacks**:
  - Google Mobile Ads (AdMob) SDK integration (Interstitial and Rewarded ads for hints).
  - Seamless in-app simulated fallback dialogs when running offline or on Amazon Fire OS without Google Play Services.

---

## 🏗️ Architecture & Tech Stack

Arrow Jam is engineered following modern Android architecture standards, Clean Architecture principles, and Unidirectional Data Flow (UDF):

* **Language**: Kotlin 2.3.20 (JVM 17 toolchain)
* **UI Toolkit**: Jetpack Compose (BOM `2026.03.01`) with Material Design 3
* **State Management**: StateFlow and Kotlin Coroutines
* **Database / Persistence**: SQLite (`SQLiteOpenHelper`) & SharedPreferences
* **Monetization**: Google Mobile Ads (AdMob `23.6.0`) with in-app fallback dialogs
* **Build System**: Gradle 9.1.0 Kotlin DSL (`build.gradle.kts`) with Android Gradle Plugin (AGP 9.0.1)
* **Compatibility**: Minimum SDK 24 (Android 7.0), Target/Compile SDK 36

```text
com.arrowjam (applicationId: com.stackbyroy.arrowjam)
├── ads/                  # AdManager & monetization lifecycle
├── audio/                # In-memory procedural sound & haptics engine
├── core/network/         # Zero-data network monitor
├── data/
│   ├── local/            # SQLite database & DAO (arrow_jam.db)
│   ├── preferences/      # UserPreferences & milestones
│   └── repository/       # GameRepository & settings state
├── domain/
│   ├── difficulty/       # DifficultyBudget, DifficultyCalculator, DifficultyConfig, LevelArchetype, telemetry
│   ├── engine/           # GameEngine, CollisionEngine, HintEngine, LevelValidator, LevelGenerator, Post200LevelGenerator
│   ├── level/            # LevelCatalog (handcrafted 1–9, procedural 10–200, post-200 delegation)
│   └── model/            # GameState, Level, Arrow, ArrowState, CurveConfig, Obstacle, Direction
├── presentation/
│   ├── ads/              # In-app fallback ad dialog
│   ├── game/             # GameScreen, GameBoard (Canvas + pan mini-map), GameViewModel
│   ├── home/             # HomeScreen
│   ├── levels/           # LevelSelectScreen (Adaptive grid & chapter filters)
│   ├── network/          # NoInternetScreen
│   ├── settings/         # SettingsDialog (Sound, Haptics, Reduced Motion)
│   └── splash/           # Animated SplashScreen
└── ui/theme/             # Theme tokens, Color palettes, Typography
```

---

## 🚀 Getting Started

### Prerequisites

* **Android Studio**: Ladybug / Meerkat (2024.2+) or newer
* **Java Development Kit**: JDK 17 (recommended: Eclipse Temurin or Android Studio bundled JDK)
* **Android SDK**: API 36 installed via SDK Manager

### Building from Source

1. **Clone the repository**:
   ```bash
   git clone https://github.com/stackbyRoy/ArrowJam.git
   cd ArrowJam
   ```

2. **Run Unit Tests**:
   ```bash
   ./gradlew testDebugUnitTest
   ```

3. **Build Debug APK**:
   ```bash
   ./gradlew assembleDebug
   ```
   The generated APK will be located at:
   `app/build/outputs/apk/debug/app-debug.apk`

4. **Build Release APK & App Bundle**:
   ```bash
   ./gradlew assembleRelease bundleRelease
   ```
   The generated artifacts will be located at:
   * APK: `app/build/outputs/apk/release/app-release.apk`
   * AAB: `app/build/outputs/bundle/release/app-release.aab`

---

## 🧩 Engine Usage Example

The pure-Kotlin domain layer (`LevelCatalog`, `LevelValidator`, and `GameEngine`) can be exercised directly without an Android runtime:

```kotlin
import com.arrowjam.domain.engine.GameAction
import com.arrowjam.domain.engine.GameEngine
import com.arrowjam.domain.engine.LevelValidator
import com.arrowjam.domain.level.LevelCatalog

val level = requireNotNull(LevelCatalog.getLevel(250))
val validation = LevelValidator().validate(level)
check(validation.isValid) { validation.errorMessage ?: "Invalid level" }

val engine = GameEngine()
engine.loadLevel(level, hintsRemaining = 2)

for (arrowId in validation.solutionOrder) {
    val arrow = level.arrows.first { it.id == arrowId }
    if (engine.tap(arrow.position) is GameAction.ArrowEscaping) {
        engine.completeEscape(arrowId)
    }
}
check(engine.isComplete())
```

Post-200 generation thresholds are centralized in `DifficultyConfig` (`CURVED_ARROWS_START_LEVEL = 201`, `OBSTACLES_START_LEVEL = 205`, `SCROLLABLE_SIZE_THRESHOLD = 13`).

---

## 🛠️ Testing & Verification

JVM unit test suites cover core engine mechanics, models, catalog, and difficulty systems (`app/src/test/java/com/arrowjam/`):
* `DomainModelTest.kt`: Tests `Arrow`, `Direction`, `Obstacle`, and `GameState` geometry, scrollability, and star calculations.
* `CollisionEngineTest.kt`: Tests straight/curved escape paths, border exits, barrier/pillar obstacles, and active arrow hit detection.
* `HintEngineTest.kt`: Tests valid move filtering, obstacle awareness, curved unlocks, and optimal hint selection.
* `LevelValidatorTest.kt`: Tests board bounds, arrow/obstacle overlap rejection, deadlock detection, curved routing, and wave dependency depth.
* `GameEngineTest.kt`: Tests arrow taps, blocked paths, lives/game over, hints, pause/resume, restart, and catalog solvability.
* `LevelCatalogTest.kt`: Tests ID clamping, instance caching, tutorial texts, summary lists, and dynamic difficulty/grid tier boundaries.
* `LevelGeneratorTest.kt`: Tests deterministic pre-200 generation, star thresholds, extreme-density fallback, and post-200 delegation.
* `Post200LevelGeneratorTest.kt`: Tests post-200 curved/obstacle thresholds, 1-cell border margins, and `LevelMetadata` consistency.
* `DynamicLevelEngineTest.kt`: Tests procedural level specs, solvability validation, 400-level summary scaling, and 80% milestone unlocks.
* `AdvancedPost200DifficultyTest.kt`: Tests curved escape paths, obstacle blocking, deterministic seeds, post-200/300+ generated levels, and end-to-end `GameEngine` play-through.
* `DifficultySystemTest.kt`: Tests `DifficultyConfig` progression/archetype pacing across all 7 archetypes and `DifficultyCalculator` scoring.
* `LevelLoggerTest.kt`: Tests `LevelMetadata.toDebugLog()` formatting and JVM-safe telemetry logging.

Run unit tests and Android Lint using (`.\gradlew.bat` on Windows):
```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
```

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

# Arrow Jam 🏹

<p align="center">
  <b>Untangle. Tap. Escape.</b><br>
  A modern, premium casual puzzle game built natively with Android & Jetpack Compose.
</p>

---

## 🎯 Overview

**Arrow Jam** is a tactile, spatial puzzle game where players untangle crowded grids of interlocking arrows. Every arrow projects a forward escape trajectory across the board. If its line of sight is clear, the arrow dashes off the board with high velocity. If an obstacle or another arrow blocks its path, it shakes and collides, challenging the player's foresight and strategic planning.

The game features satisfying synthesized audio, haptic feedback, a dynamic procedural level generator that unlocks milestone packs up to 100+ levels, and responsive layouts tailored for both portrait phones and landscape tablets.

---

## ✨ Features

- **Intuitive Core Mechanics**:
  - Direct tap controls to launch arrows in their facing directions (UP, DOWN, LEFT, RIGHT).
  - Raycasted collision detection ensuring clear paths before escape.
  - Interactive collision feedback with physical elastic spring shake animations.
- **Dynamic Procedural Level Engine**:
  - Handcrafted introductory tutorial stages teaching key maneuvers (singletons, crossroads, switchbacks, spirals).
  - Procedural backward-construction puzzle generator creating solvability-guaranteed complex boards.
  - Automatic 100-level expansion milestones unlocked upon completing 80% of catalog levels.
- **Synthesized Real-Time Audio**:
  - 100% procedural PCM sound generation powered by Android `AudioTrack`.
  - Zero external heavy audio assets: crystal chimes, aerodynamic whooshes, and mechanical clicks generated with harmonic overtones and exponential decays.
- **Haptic Feedback**:
  - Calibrated micro-vibrations for clicks, collisions, and victory moments using Android's `Vibrator` / `VibratorManager`.
- **Adaptive Responsive Design**:
  - Full support for portrait mobile devices and landscape tablet view (16:9 aspect ratio, e.g., 1920x1080, 1280x800).
  - Two-pane sidebar layout for widescreen tablets with centered square puzzle board.
- **Smart Monetization with Robust Fallbacks**:
  - Google Mobile Ads (AdMob) SDK integration (Interstitial and Rewarded ads for hints).
  - Seamless in-app simulated fallback dialogs when running offline or on Amazon Fire OS without Google Play Services.

---

## 🏗️ Architecture & Tech Stack

Arrow Jam is engineered following modern Android architecture standards, Clean Architecture principles, and Unidirectional Data Flow (UDF):

* **Language**: Kotlin 2.0+
* **UI Toolkit**: Jetpack Compose with Material Design 3
* **State Management**: StateFlow, SharedFlow, and Coroutines
* **Database / Persistence**: SQLite (`SQLiteOpenHelper`) & SharedPreferences
* **Monetization**: Google Mobile Ads (AdMob v23.6.0)
* **Build System**: Gradle Kotlin DSL (`build.gradle.kts`) with Android Gradle Plugin (AGP 8.9+)
* **Compatibility**: Minimum SDK 24 (Android 7.0), Target SDK 36

```text
com.arrowjam / com.stackbyroy.arrowjam
├── ads/                  # AdManager & monetization lifecycle
├── audio/                # In-memory procedural sound & haptics engine
├── core/network/         # Zero-data network monitor
├── data/
│   ├── local/            # SQLite database & DAO (arrow_jam.db)
│   ├── preferences/      # UserPreferences & milestones
│   └── repository/       # GameRepository & settings state
├── domain/
│   ├── engine/           # GameEngine, CollisionEngine, LevelGenerator
│   ├── level/            # LevelCatalog
│   └── model/            # GameState, Arrow, ArrowState, Direction
├── presentation/
│   ├── ads/              # In-app fallback ad dialog
│   ├── game/             # GameScreen, GameBoard (Canvas), GameViewModel
│   ├── home/             # HomeScreen
│   ├── levels/           # LevelSelectScreen (Adaptive grid)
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

## 🛠️ Testing & Verification

Comprehensive test suites are included for core engine mechanics:
* `GameEngineTest.kt`: Tests arrow movement, blocked paths, collision resolution, and catalog solvability.
* `DynamicLevelEngineTest.kt`: Tests procedural level generation, solvability validation, and milestone unlocks.

Run tests using:
```bash
./gradlew test
```

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

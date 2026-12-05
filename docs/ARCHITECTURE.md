# Révjog — Software Architecture

## Module Graph

```
:app (Android, Jetpack Compose, Material 3, Hilt, Room, DataStore)
  └── depends on ──▶ :engine (Pure Kotlin JVM — zero Android dependencies)
```

### 1. `:engine` Module (Pure Kotlin)
Completely decoupled from Android APIs so it can be unit-tested on any JVM and reused across platforms:
- `model/Models.kt`: Immutable value objects (`Position`, `Proposal`, `AllocationChoice`, `TurnRecord`, `ScoringSquare`, `ScoreSummary`, `RoundResult`, `StrategicHint`, `RevjogRuleException`).
- `board/Board.kt`: Immutable 6×6 board backed by a 36-byte array (`0 = empty`, `1 = LIGHT`, `2 = DARK`) with `rotate90Clockwise()`, `reflectHorizontal()`, `swapColors()`, and 36-char serialization.
- `rules/ScoringEngine.kt`: Implements the Law of Rarity across all 25 overlapping 2×2 squares plus an allocation-free fast score evaluator for AI search.
- `rules/RevjogEngine.kt`: Pure state machine enforcing two-phase turns (`PROPOSAL` → `ALLOCATION`), role alternation, 18-turn completion, Official Two-Round role reversal, live allocation previews, and practice-only undo.
- `ai/AiEngine.kt`: 5-level AI engine (`BEGINNER` through `MASTER`) and Practice Mode hint generator.
- `simulation/SimulationRunner.kt`: Reproducible seeded benchmark runner for automated game-balance testing.

### 2. `:app` Module (Clean Architecture + MVVM)
- **Data Layer (`data/`)**:
  - `db/`: Versioned Room database (`RevjogDatabase`, `SavedGameEntity`, `MatchHistoryEntity`, `AchievementEntity`, DAOs).
  - `preferences/`: `SettingsRepository` backed by Jetpack DataStore Preferences.
  - `repository/`: `GameRepository` coordinating auto-save, crash/rotation recovery, match history JSON encoding, and achievement persistence.
- **Domain Layer (`domain/`)**:
  - `StatisticsCalculator`: Aggregates win rate, streaks, average/highest score, AI-difficulty splits, and starting-role splits.
  - `AchievementTracker`: Objectively evaluates 10 strategic milestones after each match.
- **Audio & Haptics (`audio/`)**:
  - `SoundManager`: `SoundPool` for low-latency wood/bone SFX, `MediaPlayer` for optional Dorian modal background music, and `VibrationEffect` haptics, synchronized with Activity lifecycle.
- **Presentation Layer (`ui/`)**:
  - `theme/`: 1526 Hungarian Renaissance Material 3 scheme + 3 selectable `BoardThemeStyle` definitions + High Contrast override.
  - `components/RevjogBoard.kt`: Responsive Compose board with external coordinates, river-motif frame, animated discs, dual allocation previews, color-independent symbols, and Law of Rarity 2×2 overlay.
  - `viewmodel/`: Hilt `@HiltViewModel` classes exposing immutable `StateFlow` UI states, offloading all AI computation to `Dispatchers.Default`.
  - `navigation/RevjogNavHost.kt` & `screens/`: 11 complete screens with zero hardcoded strings.

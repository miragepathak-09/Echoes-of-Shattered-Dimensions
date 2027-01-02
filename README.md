# Echoes of Shattered Dimensions

A 2D side-view dark-fantasy action platformer built with Java 17, Swing, and Java 2D (`Graphics2D`). This is Team 5's ST4005CMD Integrative Project.

## Features

- Account registration, login, password recovery, salted password hashing, and temporary lockout after repeated failed logins.
- Four playable realms in the order I, II, IV, and hidden III, with story progression, unlocks, bosses, and ending screens.
- Melee combat with movement, jumping, dashing, guarding, parrying, attacks, poise, stagger, and boss phases.
- Player profiles, equipment, skills, achievements, settings, pause/resume, and a local leaderboard.
- Local JSON persistence with optional MySQL storage and synchronization.
- Procedurally generated sound effects and ambient audio.

## Requirements

- JDK 17 or newer
- Apache NetBeans with the Java with Ant project type
- MySQL is optional; local JSON files under `data/` are used when MySQL is unavailable

## Setup

1. Clone the repository:

   ```powershell
   git clone https://github.com/miragepathak-09/Echoes-of-Shattered-Dimensions.git
   cd Echoes-of-Shattered-Dimensions
   git switch main
   git pull --ff-only origin main
   ```

2. In NetBeans, select **File → Open Project** and choose the folder containing `build.xml`.
3. Build and run the project from NetBeans.

MySQL connection values can be set in NetBeans under **Project Properties → Run → VM Options**:

```text
-Dechoes.db.host=...
-Dechoes.db.port=...
-Dechoes.db.name=...
-Dechoes.db.user=...
-Dechoes.db.pass=...
```

Keep private database credentials out of Git.

## Source layout

- `src/controller/` — authentication, game flow, audio, collision, and progression logic
- `src/model/` — player, enemy, boss, level, equipment, and persistence models
- `src/dao/` and `src/database/` — JSON/MySQL repositories and schema setup
- `src/view/` and `src/controller/ui/` — Swing screens and presentation logic
- `test/` — project regression checks

## Team and user story assignments

| Team member | User stories | Branch |
| --- | --- | --- |
| Karma Gurung | US-01, US-08, US-13, US-19 | `karma` |
| Krishna Bikram Karki | US-02, US-07, US-14, US-20 | `krishna` |
| Himanshu Khadka | US-03, US-09, US-15, US-21 | `himansu` |
| Sabal Dahal | US-04, US-10, US-16, US-22 | `sabal` |
| Miraj Pathak | US-05, US-06, US-11, US-12, US-17, US-18, US-23, US-24 | `miraj` |

## Git workflow

Each contributor works on their assigned branch, syncs from GitHub before adding changes, reviews the diff, and pushes the branch. Team changes are brought together on `merge-all-branches` and proposed for `main` through a pull request.

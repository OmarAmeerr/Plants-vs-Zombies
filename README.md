<div align="center">

[![Download Latest Release](https://img.shields.io/badge/Download%20Now-Windows%20Release-2EA44F?style=for-the-badge&logo=github&logoColor=white)](https://github.com/OmarAmeerr/Plants-vs-Zombies/releases)

# 🌻 Plants vs. Zombies — Java Edition 🧟

**A custom JavaFX tower-defense adventure.**

![Java](https://img.shields.io/badge/Java-JDK%2021%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![JavaFX](https://img.shields.io/badge/JavaFX-Desktop%20UI-007396?style=for-the-badge&logo=java&logoColor=white)
![IDE](https://img.shields.io/badge/IDE-NetBeans-1B6AC6?style=for-the-badge&logo=apachenetbeanside&logoColor=white)
![Platform](https://img.shields.io/badge/Platform-Windows%20%7C%20macOS%20%7C%20Linux-4CAF50?style=for-the-badge)

<br/>

<img src="https://github.com/user-attachments/assets/ef7fcf0e-aba0-4140-88a5-b2d981955982" alt="Plants vs. Zombies Java Edition — Main Menu" width="820"/>

<br/><br/>

[Download](#-getting-started) •
[Overview](#-overview) •
[Features](#-features) •
[Campaign Chapters](#-campaign-chapters) •
[Game Maps](#-game-maps) •
[Plant Selection](#-plant-selection) •
[Gameplay Preview](#-gameplay-preview) •
[Project Structure](#-project-structure) •
[Credits](#-credits)

</div>

---

## 🚀 Getting Started

### Option 1: Download & Play (Windows Standalone)

[![Download Latest Release](https://img.shields.io/badge/Download-Latest%20Windows%20Build-2EA44F?style=for-the-badge&logo=github&logoColor=white)](https://github.com/OmarAmeerr/Plants-vs-Zombies/releases)

1. [**Click here to download the latest Windows release**](https://github.com/OmarAmeerr/Plants-vs-Zombies/releases) from GitHub Releases (download the `.zip` asset).
2. **Extract the entire ZIP folder** — keep `PvZ.exe`, `app/`, `runtime/`, `images/`, `sounds/`, and `data/` together in the same folder.
3. Double-click **`PvZ.exe`** to play. **No Java installation required.**

### Option 2: Run from Source (NetBeans IDE)

#### Prerequisites
- **Java Development Kit (JDK):** JDK 21 LTS, JDK 25 LTS, or JDK 27 (matching your JavaFX SDK version)
- **JavaFX SDK:** OpenJFX SDK matching your JDK version (from [GluonHQ](https://gluonhq.com/products/javafx/)) — *not needed if using a JDK build that already bundles JavaFX*
- **IDE:** Apache NetBeans

#### Setup Steps
1. **Clone the repository:**
   ```bash
   git clone [https://github.com/OmarAmeerr/Plants-vs-Zombies.git](https://github.com/OmarAmeerr/Plants-vs-Zombies.git)
   cd Plants-vs-Zombies
   ```
2. **Open in NetBeans:**
   - Go to **File → Open Project** and select the cloned folder.
3. **Link JavaFX SDK** *(skip if your JDK already bundles JavaFX)*:
   - Right-click the project → **Properties → Libraries** and add your JavaFX SDK `lib` JARs.
   - Under **Properties → Run → VM Options**, add:
     ```text
     --module-path "PATH_TO_YOUR_JAVAFX_SDK/lib" --add-modules javafx.controls,javafx.fxml,javafx.media
     ```
4. **Run the game:**
   - Click **Run Project (`F6`)** to launch `com.pvz.Launcher`.

---

## 🎮 Overview

**Plants vs. Zombies — Java Edition** is a desktop tower-defense game built from the ground up using **Java** and **JavaFX**. Defend your lawn across three distinct worlds—from the classic suburban front yard to a quarantine zone overrun by Clickers and a frozen courtyard facing White Walkers. Manage sun resources, deploy strategic plant defenses, and progress through an auto-saved 15-stage campaign.

---

## ✨ Features

- **3-Chapter Campaign (15 Stages):** Progress from `Day 1-1` through `Day 3-5`, each with unique maps, wave pacing, and enemy rosters.
- **Interactive Tombstone Main Menu:** Custom menu artwork with clickable stone slabs for **Adventure** (resume saved stage), **Chapters**, and **Credits**, plus flower-pot controls for **Options**, **Help**, and **Quit**.
- **Chapter & Stage Selector:** Browse all chapters with live map previews, wave counts, zombie totals, and a `★` marker highlighting your last saved stage.
- **User Accounts & Persistent Saves:** Supports player profiles, account switching, admin badges, and automatic campaign save tracking via `data/progress.txt`.
- **Integrated Audio Engine:** Background music and sound effects with quick mute/unmute toggling directly from the menu.

---

## 🗺️ Campaign Chapters

<div align="center">
  <img src="https://github.com/user-attachments/assets/c95971d2-b106-47ed-bf61-35d7cd10e3b0" alt="Campaign Chapter Select Screen" width="820" />
  <br/>
  <sub><b>Chapter Select</b> — Choose your world and track your progress across 15 handcrafted stages.</sub>
</div>

<br/>

<div align="center">

| Chapter | World | Stages | Enemies |
| :---: | :--- | :---: | :--- |
| **1** | 🌻 **Front Yard** | `Day 1-1` – `1-5` | Classic Zombies, Coneheads, Bucketheads |
| **2** | ☣️ **Quarantine Zone** | `Day 2-1` – `2-5` | The Infected, Relentless Clicker Swarms |
| **3** | ❄️ **Beyond the Wall** | `Day 3-1` – `3-5` | Winterfell Courtyard, White Walkers |

</div>

---

## 🗺️ Game Maps

Explore three distinct worlds—from the classic suburban lawn to two custom crossover battlegrounds inspired by *The Last of Us* and *Game of Thrones*.

<div align="center">

### 🌻 Chapter 1 — Front Yard *(Original PvZ)*
<img src="https://github.com/user-attachments/assets/e5a3c013-41ce-4a2e-88aa-c5126bfd218d" alt="Chapter 1 — Front Yard Map" width="820" />
<br/>
<sub><b>Classic Suburban Lawn</b> — The iconic daytime battlefield inspired by the original <i>Plants vs. Zombies</i>.</sub>

<br/><br/>

### ☣️ Chapter 2 — Quarantine Zone *(The Last of Us Reference)*
<img src="https://github.com/user-attachments/assets/9e4b6da6-e60c-4e4e-98c4-ed27833c9b1a" alt="Chapter 2 — Quarantine Zone Map" width="820" />
<br/>
<sub><b>Overgrown Quarantine Zone</b> — A post-apocalyptic brick-walled outpost inspired by <i>The Last of Us</i>, overrun by The Infected and Clicker swarms.</sub>

<br/><br/>

### ❄️ Chapter 3 — Beyond the Wall *(Game of Thrones Reference)*
<img src="https://github.com/user-attachments/assets/4c03634c-7d32-4e52-8935-9166bf5f852f" alt="Chapter 3 — Beyond the Wall Map" width="820" />
<br/>
<sub><b>Winterfell Courtyard</b> — A frozen northern stronghold inspired by <i>Game of Thrones</i>, defended against marching White Walkers.</sub>

</div>

---

## 🌱 Plant Selection

<div align="center">
  <img src="https://github.com/user-attachments/assets/6a2eb2b0-5597-4213-9a89-404e2a5da634" alt="Plant Selection — Choose Your Seeds Screen" width="820" />
  <br/>
  <sub><b>Choose Your Seeds</b> — Build your 6-plant loadout before each wave begins.</sub>
</div>

<br/>

<div align="center">

| Plant | Sun Cost | Role |
| :--- | :---: | :--- |
| **Sunflower** | `50` | Generates extra sun to fund your defense |
| **Peashooter** | `100` | Reliable single-lane ranged attacker |
| **Wall-nut** | `50` | Sturdy defensive barrier to stall zombies |
| **Snow Pea** | `175` | Fires frozen peas that damage and slow enemies |
| **Cherry Bomb** | `150` | Instant 3×3 area-of-effect explosion |

</div>

---

## 📸 Gameplay Preview

<div align="center">
  <img src="docs/screenshots/demo2.png" alt="Chapter 2 — Quarantine Zone Gameplay" width="780"/><br/>
  <sub><b>Chapter 2: Quarantine Zone (Day 2-1)</b> — Defending the lawn against incoming zombie waves.</sub>
</div>

---

## 📂 Project Structure

```text
├── src/
│   └── com/pvz/
│       ├── Launcher.java             # Packaged launcher wrapper
│       ├── MainApp.java              # JavaFX application entry point
│       ├── model/
│       │   ├── board/                # GameBoard, LevelConfig & wave definitions
│       │   ├── core/                 # GameConstants, Character & MainElement
│       │   ├── plants/               # Plant & PlantType definitions
│       │   ├── projectiles/          # Pea, Sun & LawnMower
│       │   ├── user/                 # User profiles & progress persistence
│       │   └── zombies/              # Zombie & ZombieType definitions
│       └── view/                     # MenuView, GameView, ChapterSelectView, CreditsView,
│                                     # EntityRenderer, AssetManager & SoundManager
├── images/                           # Game sprites, lawn backgrounds, VFX & menu art (mm.png)
├── sounds/                           # Music tracks and sound effects
├── data/                             # Local save files (users.txt, progress.txt — auto-generated)
└── docs/
    └── screenshots/                  # README screenshots (demo1.png, demo2.png)
```

---

## 👥 Credits

<div align="center">
  <img src="https://github.com/user-attachments/assets/85ccd2d9-4019-4d51-93f5-4caecd82d5fc" alt="Plants vs. Zombies Java Edition — Credits Screen" width="820" />
  <br/>
  <sub><b>In-Game Credits</b> — Development team and tech stack showcase.</sub>
</div>

<br/>

<div align="center">

| Developer | Role | Focus |
| :--- | :--- | :--- |
| **Omar Ameer** | Team Lead & Creative Design | Creative direction, art styling & UI design |
| **Marwan Yasser** | Lead Developer | Core architecture, gameplay engine & JavaFX |

</div>

---

## 📜 Disclaimer & License

**Original Code:** No open-source license is granted for this repository. All original source code and documentation may not be copied, redistributed, or re-uploaded without permission.

This project was created for educational and portfolio purposes and is inspired by *Plants vs. Zombies* by PopCap Games. All original trademarks, characters, and copyrights belong to their respective owners.

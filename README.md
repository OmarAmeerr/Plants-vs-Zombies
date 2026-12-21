<div align="center">

[![Download Latest Release](https://img.shields.io/badge/Download%20Now-Windows%20Release-2EA44F?style=for-the-badge&logo=github&logoColor=white)](https://github.com/YOUR_USERNAME/YOUR_REPO_NAME/releases/latest)

# 🌻 Plants vs. Zombies — Java Edition 🧟

**A custom JavaFX tower-defense adventure.**

![Java](https://img.shields.io/badge/Java-JDK%2021%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![JavaFX](https://img.shields.io/badge/JavaFX-Desktop%20UI-007396?style=for-the-badge&logo=java&logoColor=white)
![IDE](https://img.shields.io/badge/IDE-NetBeans-1B6AC6?style=for-the-badge&logo=apachenetbeanside&logoColor=white)
![Platform](https://img.shields.io/badge/Platform-Windows%20%7C%20macOS%20%7C%20Linux-4CAF50?style=for-the-badge)

<br/>

<img src="docs/screenshots/demo1.png" alt="Plants vs. Zombies Java Edition — Main Menu" width="820"/>

<br/><br/>

[Download](#-getting-started) •
[Overview](#-overview) •
[Features](#-features) •
[Campaign Chapters](#-campaign-chapters) •
[Gameplay Preview](#-gameplay-preview) •
[Credits](#-credits)

</div>

---

## 🚀 Getting Started

### Option 1: Download & Play (Windows Standalone)

[![Download Latest Release](https://img.shields.io/badge/Download-Latest%20Windows%20Build-2EA44F?style=for-the-badge&logo=github&logoColor=white)](https://github.com/YOUR_USERNAME/YOUR_REPO_NAME/releases/latest)

1. [**Click here to download the latest Windows release**](https://github.com/YOUR_USERNAME/YOUR_REPO_NAME/releases/latest) from GitHub Releases (download the `.zip` asset).
2. **Extract the entire ZIP folder** — keep `PvZ.exe`, `app/`, `runtime/`, `images/`, `sounds/`, and `data/` together in the same folder.
3. Double-click **`PvZ.exe`** to play. **No Java installation required.**

### Option 2: Run from Source (NetBeans IDE)

#### Prerequisites
- **Java Development Kit (JDK):** JDK 21 LTS or JDK 25 LTS (matching your JavaFX SDK version)
- **JavaFX SDK:** OpenJFX SDK matching your JDK version (from [GluonHQ](https://gluonhq.com/products/javafx/))
- **IDE:** Apache NetBeans

#### Setup Steps
1. **Clone the repository:**
   ```bash
   git clone [https://github.com/YOUR_USERNAME/YOUR_REPO_NAME.git](https://github.com/YOUR_USERNAME/YOUR_REPO_NAME.git)
   cd YOUR_REPO_NAME
   ```
2. **Open in NetBeans:**
   - Go to **File → Open Project** and select the cloned folder.
3. **Link JavaFX SDK:**
   - Right-click the project → **Properties → Libraries** and add your JavaFX SDK `lib` JARs.
   - Under **Properties → Run → VM Options**, add:
     ```text
     --module-path "PATH_TO_YOUR_JAVAFX_SDK/lib" --add-modules javafx.controls,javafx.fxml,javafx.media
     ```
4. **Run the game:**
   - Click **Run Project (`F6`)** to launch `com.pvz.MainApp`.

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

| Chapter | Setting | Stages | Enemies |
| :--- | :--- | :---: | :--- |
| **Chapter 1** | **Front Yard** | Day 1-1 – 1-5 | Classic Zombies, Coneheads, Bucketheads |
| **Chapter 2** | **Quarantine Zone** | Day 2-1 – 2-5 | The Infected, Relentless Clicker Swarms |
| **Chapter 3** | **Beyond the Wall** | Day 3-1 – 3-5 | Winterfell Courtyard, White Walkers |

---

## 📸 Gameplay Preview

<div align="center">
  <img src="docs/screenshots/demo2.png" alt="Chapter 1 — Front Yard Gameplay" width="780"/><br/>
  <sub><b>Chapter 1: Front Yard (Day 1-1)</b> — Defending the lawn against incoming zombie waves.</sub>
</div>

<!--
  Want to add more screenshots later? Drop them into docs/screenshots/ and uncomment this table:
  <table>
    <tr>
      <td align="center"><img src="docs/screenshots/chapter-select.png" width="400"/><br/><b>Chapter Select</b></td>
      <td align="center"><img src="docs/screenshots/gameplay-ch2.png" width="400"/><br/><b>Chapter 2: Quarantine Zone</b></td>
    </tr>
  </table>
-->

---

## 📂 Project Structure

```text
├── src/
│   └── com/pvz/
│       ├── MainApp.java              # Application entry point
│       ├── model/
│       │   ├── board/                # LevelConfig & wave definitions
│       │   ├── core/                 # GameConstants & core logic
│       │   └── user/                 # User profiles & progress persistence
│       └── view/                     # MenuView, GameView, ChapterSelectView, CreditsView, SoundManager
├── images/                           # Game sprites, lawn backgrounds, and menu art (mm.png)
├── sounds/                           # Music tracks and sound effects
├── fonts/                            # Custom UI fonts
├── data/                             # Local save files (users.txt, progress.txt — auto-generated)
└── docs/
    └── screenshots/                  # README screenshots (demo1.png, demo2.png)
```

---

## 👥 Credits

| Name | Role |
| :--- | :--- |
| **Omar Ameer** | Team Lead & Creative Design |
| **Marwan Yasser** | Lead Developer |

---

## 📜 Disclaimer

This project was created for educational and portfolio purposes and is inspired by *Plants vs. Zombies* by PopCap Games. All original trademarks and copyrights belong to their respective owners.

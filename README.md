# 🛡️ CYBER QUEST

**100% Pure Java 17 First-Person 3D Cybersecurity Mission Game — Desktop (LWJGL 3 / OpenGL 3.3 Core) & Android (OpenGL ES 3.0).**

**Author:** YOKESHWARAN A (`Reg. No: 2117250020528`)  
**Institution:** Rajalakshmi Institute of Technology (RIT), Chennai — B.E. Computer Science and Engineering  
**Repository:** [https://github.com/yokeshwaranarunachalam/Cyber-Quest](https://github.com/yokeshwaranarunachalam/Cyber-Quest)

Immerse yourself in a three-sector cybersecurity operations facility. Walk through GLSL 330-lit corridors, interact with mission terminals, and prove your skills across phishing detection, firewall defense, and cryptography — all wrapped in a tactical glassmorphic HUD with zero external textures, fonts, or web wrappers.

---

## ✨ Key Features

### 🎮 First-Person 3D Exploration
- Smooth `WASD` / Arrow Keys movement with mouse-look camera control
- AABB slide-along-wall collision physics for natural movement
- GLSL 330 directional + beacon point lighting with procedural floor grids, wall seams, and containment tanks

### 🏢 Three Distinct Facility Sectors

| Sector | Codename | Mission |
|--------|----------|---------|
| **01 — Cyber Lab** | *Phishing Hunter* | Inspect suspicious emails for sender spoofing, urgent credential traps, and malicious links/attachments. |
| **02 — Server Room** | *Firewall Defender* | Analyze live network traffic (IPs, ports, protocols, activity logs) and enforce `ALLOW` / `BLOCK` firewall policies. |
| **03 — Digital Vault** | *Encryption Master* | Solve Caesar shift, substitution key, and applied cryptography puzzles to unlock the vault. |

### 📊 Progression & Scoring
- **+100** points per correct answer, **−25** per incorrect answer
- **70% unlock threshold** required to advance to the next sector
- Completion bonuses and three rank tiers:
  - 🥉 **Cyber Explorer** · 🥈 **Security Defender** · 🥇 **Cyber Guardian**
- Anti-exploit `bestValidatedScore` storage — no score manipulation
- 3 session lives with shield-pip visualization

### 🖥️ Tactical Glassmorphic HUD
- Rounded-SDF frosted glass cards with vertical gradients, soft drop shadows, and scanline shimmer
- Dual TrueType font atlases (**Segoe UI Bold 32pt** headers + **Consolas Bold 20pt** body) — zero external font files
- Smooth-sliding compass bar with cardinal/intercardinal headings
- 3D-to-2D projected waypoint markers with live distance readout
- Dynamic expanding crosshair reticle with context-sensitive interaction prompts
- `L1` / `L2` / `L3` progress pills color-coded by lock state

---

## 🛠️ Dual-Platform Pure Java Architecture

| Component | Desktop Implementation | Android Implementation |
|-----------|------------------------|------------------------|
| **Language** | Java 17 LTS | Java 17 |
| **Graphics API** | LWJGL 3.3.3 (GLFW + OpenGL 3.3 Core, `#version 330 core`) | Android SDK `GLSurfaceView` (OpenGL ES 3.0, `#version 300 es`) |
| **Build & Packaging** | Apache Maven 3.8+, `maven-shade-plugin 3.5.1` → shaded fat JAR | Android Gradle Plugin `8.2.2`, Gradle `8.5`, `compileSdk 34`, `minSdk 26` |
| **Font Rasterization** | Runtime `java.awt.Font` + `BufferedImage` → OpenGL texture atlas | Runtime `Bitmap` + `Canvas` + `Paint` → OpenGL ES texture atlas |
| **External Assets** | **None** — 100% procedural geometry, shaders, and UI | **None** — 100% procedural geometry, shaders, and UI |

---

## 🎮 Controls

### Desktop (Keyboard + Mouse)

| Action | Key / Input |
|--------|-------------|
| **Move** | `W` `A` `S` `D` or `↑` `←` `↓` `→` Arrow Keys (diagonal normalized) |
| **Look** | Mouse |
| **Interact** | `SPACE` — Activate terminal / Open unlocked door / Advance dialogue |
| **Select Option** | `1` / `2` / `3` or Mouse Click |
| **Retry Mission** | `R` |
| **Pause / Back** | `ESC` — Close terminal / Open pause menu / Exit |

### Android (Multi-Touch Landscape)

| Action | Touch Control |
|--------|---------------|
| **Move** | Bottom-left translucent **Virtual Joystick** |
| **Look** | Drag anywhere on the **right half** of the screen |
| **Interact / Open Door** | Floating **INTERACT** button (glows cyan/emerald in range) |
| **Pause / Results** | Top-right **PAUSE** button (plus **RESULTS** when all sectors are cleared) |
| **Menus & Missions** | Single-tap on any rendered button or answer option |

---

## 🚀 Execution & Deployment Commands

### 1. Local Java 17 Execution (Desktop)

**Prerequisites:** Java JDK 17+ (`java -version`) and Apache Maven 3.8+ (`mvn -version`).

```bash
mvn clean package
java -jar target/CYBER-QUEST.jar
```

> **Note:** `maven-shade-plugin` in `pom.xml` outputs the shaded executable JAR to `~/Desktop/CYBER-QUEST.jar` (`${user.home}/Desktop/CYBER-QUEST.jar`). If running from `target/CYBER-QUEST.jar`, copy or symlink the shaded JAR there, or run `java -jar ~/Desktop/CYBER-QUEST.jar` (or `mvn exec:java`).

### 2. Local Docker Execution (`noVNC` on Port `6080`)

Run the self-contained Linux container (`Java 17 + Mesa Software OpenGL + Xvfb + Fluxbox + x11vnc + noVNC`):

```bash
docker pull yokeshwaran07/cyber-quest:latest
docker run -d -p 6080:6080 yokeshwaran07/cyber-quest:latest
```

Open in any browser:

```
http://localhost:6080/vnc.html?autoconnect=true&resize=scale
```

### 3. Cloud Container Deployment (Koyeb / Render)

Deploy directly from Docker Hub on free or standard container tiers (`512 MB` RAM optimized via `-Xms128m -Xmx256m -XX:+UseSerialGC` and `LIBGL_ALWAYS_SOFTWARE=1`):

1. Create a new **Web Service** on **Koyeb** or **Render** using image:
   ```
   docker.io/yokeshwaran07/cyber-quest:latest
   ```
2. Set the exposed container port / `PORT` environment variable to **`6080`**.
3. Once live, open the encrypted noVNC stream path on your service domain:
   ```
   /vnc.html?autoconnect=true&resize=scale&encrypt=1
   ```

---

## 📱 Build Android APK (Android Studio)

1. Open **Android Studio** (Hedgehog / Iguana or newer with JDK 17).
2. Choose **File → Open** and select the `android/` subdirectory (`CYBER QUEST/android`).
3. Allow Gradle `8.5` (`AGP 8.2.2`, `compileSdk 34`, `minSdk 26`) to sync.
4. Select **Build → Build Bundle(s) / APK(s) → Build APK(s)** (or `./gradlew assembleDebug` inside `android/`) and install onto an Android 8.0+ device or emulator.

---

## 📁 Project Structure

```
CYBER QUEST/
├── pom.xml                          # Desktop Maven config & maven-shade-plugin
├── Dockerfile                       # Multi-stage Java 17 + Mesa + Xvfb + Fluxbox + noVNC (port 6080)
├── .dockerignore                    # Docker build context exclusions
├── README.md                        # Project overview & execution guide
├── PROJECT_DETAILS.md               # Detailed Project Report (DPR) & engineering changelog
│
├── android/                         # Self-contained Android Studio Gradle module (OpenGL ES 3.0)
│   ├── settings.gradle
│   ├── build.gradle
│   ├── gradle.properties
│   ├── gradle/wrapper/gradle-wrapper.properties
│   └── app/
│       ├── build.gradle             # AGP 8.2.2, compileSdk 34, minSdk 26, Java 17
│       └── src/main/
│           ├── AndroidManifest.xml
│           ├── res/values/          # strings.xml, styles.xml
│           └── java/com/cyberquest/android/
│               ├── MainActivity.java
│               ├── GameGLSurfaceView.java
│               ├── GameRenderer.java
│               ├── engine/          # Camera, TouchController, GameManager
│               ├── graphics/        # SceneRenderer (GLSL ES 3.00)
│               ├── world/           # AABB, Room, SecurityDoor, WorldManager
│               ├── interaction/     # MissionStation, InteractionSystem
│               ├── missions/        # Level 1–3 challenges & controllers
│               └── ui/              # HudRenderer (Bitmap atlas), MissionPanel
│
└── src/
    └── main/
        └── java/
            └── com/
                └── cyberquest/
                    ├── Main.java                       # Game loop, input, MVP projection, renderer dispatch
                    │
                    ├── engine/
                    │   ├── GameManager.java             # 6-state campaign manager, unlocks, lives & rank
                    │   ├── Camera.java                  # First-person spherical camera & basis vectors
                    │   └── Input.java                   # Keyboard (WASD + Arrows) & mouse tracking
                    │
                    ├── graphics/
                    │   └── SceneRenderer.java           # GLSL 330 lit 3D world renderer
                    │
                    ├── world/
                    │   ├── AABB.java                    # 3D axis-aligned bounding box & collision math
                    │   ├── Room.java                    # 3D room shell — geometry, props, station & doors
                    │   ├── SecurityDoor.java            # Bulkhead portal with lock/unlock progression
                    │   ├── CyberPropBuilder.java        # Procedural room prop geometry builder
                    │   └── WorldManager.java            # Builds & transitions all three facility sectors
                    │
                    ├── interaction/
                    │   ├── MissionStation.java           # Terminal entity with level gating & state flags
                    │   └── InteractionSystem.java        # Proximity & view-cone interaction solver
                    │
                    ├── missions/
                    │   ├── EmailChallenge.java           # Level 1 — email challenge data model
                    │   ├── PhishingMission.java          # Level 1 — Phishing Hunter controller (6 challenges)
                    │   ├── NetworkPacketChallenge.java   # Level 2 — packet request data model
                    │   ├── FirewallMission.java          # Level 2 — Firewall Defender controller (8 packets)
                    │   ├── CryptoChallenge.java          # Level 3 — cryptography puzzle data model
                    │   └── EncryptionMission.java        # Level 3 — Encryption Master controller (6 puzzles)
                    │
                    └── ui/
                        ├── HudRenderer.java             # Glassmorphic SDF UI, dual fonts, compass & waypoints
                        └── MissionPanel.java            # Polymorphic 3-level modal input router
```

---

## 🎯 Gameplay Flow

```
┌─────────────┐     ┌─────────────┐     ┌──────────────────┐
│  START MENU  │────▶│  BRIEFING   │────▶│  ENTER FACILITY  │
└─────────────┘     └─────────────┘     └────────┬─────────┘
                                                 │
                    ┌────────────────────────────┐│
                    ▼                            ▼│
            ┌──────────────┐            ┌──────────────┐
            │  SECTOR 01   │───70%+───▶ │  SECTOR 02   │
            │  Cyber Lab   │            │  Server Room │
            │  (Phishing)  │            │  (Firewall)  │
            └──────────────┘            └──────┬───────┘
                                               │ 70%+
                                               ▼
                                       ┌──────────────┐     ┌────────────────┐
                                       │  SECTOR 03   │────▶│ FINAL RESULTS  │
                                       │ Digital Vault│     │  & RANK AWARD  │
                                       │ (Encryption) │     └────────────────┘
                                       └──────────────┘
```

---

## 📄 License & Credits

Developed by **YOKESHWARAN A** (`Reg. No: 2117250020528`), Rajalakshmi Institute of Technology, Chennai.  
See [PROJECT_DETAILS.md](PROJECT_DETAILS.md) for the full Detailed Project Report (DPR).

# 🛡️ CYBER QUEST

**A First-Person 3D Cybersecurity Mission Game built with Java 17 — available for Desktop (LWJGL 3 / OpenGL 3.3 Core) and Android (OpenGL ES 3.0).**

Immerse yourself in a three-sector cybersecurity operations facility. Walk through GLSL 330-lit corridors, interact with mission terminals, and prove your skills across phishing detection, firewall defense, and cryptography — all wrapped in a tactical glassmorphic HUD inspired by AAA sci-fi interfaces.

---

## ✨ Key Features

### 🎮 First-Person 3D Exploration
- Smooth `WASD` / Arrow Keys movement with mouse-look camera control
- AABB slide-along-wall collision physics for natural movement
- GLSL 330 directional + beacon point lighting with procedural floor grids and wall seams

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

## 🛠️ Tech Stack

| Component | Version / Details |
|-----------|-------------------|
| **Language** | Java 17 LTS |
| **Desktop Window & Input** | LWJGL 3.3.3 (GLFW bindings), OpenGL 3.3 Core (`#version 330 core`) |
| **Desktop Build & Packaging** | Apache Maven 3.8+, `maven-shade-plugin 3.5.1` → fat JAR |
| **Android Graphics & Input** | Pure Android SDK (`GLSurfaceView`), OpenGL ES 3.0 (`#version 300 es`), Multi-Touch |
| **Android Build Tooling** | Android Gradle Plugin `8.2.2`, Gradle `8.5`, `compileSdk 34`, `minSdk 26` |
| **Font Rasterization** | Desktop `java.awt.Font` / Android `Bitmap` + `Canvas` + `Paint` → OpenGL texture atlases |
| **External Assets** | **None** — all geometry, shaders, and fonts are procedural / system-derived |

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

## 📋 Prerequisites

- **Java JDK 17+** — [Download from Eclipse Adoptium](https://adoptium.net/) or Oracle
- **Apache Maven 3.8+** — [Download from Maven](https://maven.apache.org/download.cgi)
- **GPU with OpenGL 3.3+ support** (any modern dedicated or integrated GPU)
- **Windows 10/11 (64-bit)** — native libraries are bundled for Windows

Verify your setup:

```bash
java -version    # Should show 17 or higher
mvn -version     # Should show 3.8 or higher
```

---

## 🚀 Build & Run

### Build the Fat JAR

```bash
mvn clean package
```

This compiles the project and produces a self-contained executable JAR at:

```
~/Desktop/CYBER-QUEST.jar
```

### Run from Maven (Developer Mode)

```bash
mvn exec:java
```

### Run the Standalone JAR

```bash
java -jar ~/Desktop/CYBER-QUEST.jar
```

Or simply **double-click** `CYBER-QUEST.jar` on your Desktop.

---

## 🐳 Docker Hub & 24/7 Cloud Container Deployment

### 1. Run the Docker Hub Image Locally (`noVNC` on Port `6080`)

1. Pull the pre-built multi-stage Linux image (`Java 17 + Mesa Software OpenGL + Xvfb + x11vnc + noVNC`):
   ```bash
   docker pull yokeshwaran07/cyber-quest:latest
   ```
2. Start the headless 3D container exposing browser-accessible noVNC on port `6080`:
   ```bash
   docker run -d -p 6080:6080 --name cyber-quest yokeshwaran07/cyber-quest:latest
   ```
3. Open `http://localhost:6080/vnc.html?autoconnect=true&resize=scale` in any web browser (or connect directly through the `docs/index.html` GitHub Pages portal).

### 2. Host 24/7 on Render, Koyeb, or Hugging Face Spaces

1. **Render / Koyeb:** Create a new **Web Service** backed by Docker image `docker.io/yokeshwaran07/cyber-quest:latest` (or connect this repository's `Dockerfile`), set the exposed container port to **`6080`**, and deploy.
2. **Hugging Face Spaces:** Create a new **Docker Space**, push or sync `Dockerfile` (with `app_port: 6080` in the Space `README.md` YAML metadata), and wait 30–50 seconds for container initialization.
3. Paste your live HTTPS container URL into the **Live Cloud Server** bar on the GitHub Pages portal (`docs/index.html`) to stream the 3D simulator directly in-browser.

### 3. Enable Automated GitHub Pages (`github.io`) Deployment

1. Push `docs/index.html`, `docs/.nojekyll`, and `.github/workflows/deploy-pages.yml` to the `main` branch.
2. Open your repository on GitHub and navigate to **Settings → Pages → Build and deployment → Source** and select **GitHub Actions**.
3. Wait for the **Deploy CYBER QUEST Portal to GitHub Pages** workflow to succeed (or trigger it manually via **Actions → Run workflow**).
4. Access your published portal at `https://yokeshwaranarunachalam.github.io/Cyber-Quest/` (or `https://2117250020528-yokeshwaran.github.io` if hosted from a user-site repo).

---

## 📱 Build Android APK (Android Studio)

1. Open **Android Studio** (Hedgehog / Iguana or newer with JDK 17).
2. Choose **File → Open** and select the `android/` subdirectory (`CYBER QUEST/android`).
3. Allow Android Studio to sync Gradle `8.5` with AGP `8.2.2` (`compileSdk 34`, `minSdk 26`, zero external dependencies).
4. Select **Build → Build Bundle(s) / APK(s) → Build APK(s)** (or run `./gradlew assembleDebug` inside `android/`).
5. Install the generated debug APK onto a physical Android 8.0+ device or emulator (`android/app/build/outputs/apk/debug/app-debug.apk`), or click **Run ▶** directly in Android Studio.

---

## 📁 Project Structure

```
CYBER QUEST/
├── pom.xml                          # Desktop Maven config & shade plugin (fat JAR → Desktop)
├── README.md                        # This file
├── PROJECT_DETAILS.md               # Detailed Project Report (DPR) — full architecture docs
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

## 📄 License

This project is developed as an educational cybersecurity simulation. See [PROJECT_DETAILS.md](PROJECT_DETAILS.md) for the full Detailed Project Report (DPR).

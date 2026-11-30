# 🛡️ CYBER QUEST

**A First-Person 3D Cybersecurity Mission Game built with Java 17, LWJGL 3, and OpenGL 3.3 Core.**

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
| **Window & Input** | LWJGL 3.3.3 (GLFW bindings) |
| **Rendering** | OpenGL 3.3 Core Profile, GLSL `#version 330 core` |
| **Build Tool** | Apache Maven 3.8+ |
| **Packaging** | `maven-shade-plugin 3.5.1` → self-contained fat JAR |
| **Font Rasterization** | `java.awt.Font` / `Graphics2D` → OpenGL texture atlases at startup |
| **External Assets** | **None** — all geometry, shaders, and fonts are procedural / system-derived |

---

## 🎮 Controls

| Action | Key / Input |
|--------|-------------|
| **Move** | `W` `A` `S` `D` or `↑` `←` `↓` `→` Arrow Keys (diagonal normalized) |
| **Look** | Mouse |
| **Interact** | `SPACE` — Activate terminal / Open unlocked door / Advance dialogue |
| **Select Option** | `1` / `2` / `3` or Mouse Click |
| **Retry Mission** | `R` |
| **Pause / Back** | `ESC` — Close terminal / Open pause menu / Exit |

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

## 📁 Project Structure

```
CYBER QUEST/
├── pom.xml                          # Maven build config & shade plugin (fat JAR → Desktop)
├── README.md                        # This file
├── PROJECT_DETAILS.md               # Detailed Project Report (DPR) — full architecture docs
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

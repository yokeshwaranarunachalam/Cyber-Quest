# CYBER QUEST — Detailed Project Report (DPR)

---

## 1. Executive Summary & Project Identification
- **Project Title:** CYBER QUEST: Interactive 3D Cybersecurity Simulation & Training Environment
- **Project Type:** Desktop Educational Simulation / Interactive Serious Game
- **Target Platform:** Windows 10/11 (64-bit), JDK 17 LTS, Modern OpenGL 3.3 Core Profile
- **Current Milestone:** **Increment 8 + Tactical Glassmorphic UI/UX Overhaul Complete**
- **Core Educational Value Proposition:** CYBER QUEST immerses learners in a three-room 3D cybersecurity operations facility (`Cyber Lab` $\rightarrow$ `Server Room` $\rightarrow$ `Digital Vault`), pairing GLSL 330 Phong-lit 3D architecture with a sleek AAA-inspired glassmorphic 2D UI driven by rounded-SDF shaders, dual TrueType glyph atlases, hover-reactive controls, directional compass navigation, and 3D-projected floating waypoint markers.

---

## 2. Problem Statement, Objectives & Scope

### 2.1 Problem Statement
Modern cybersecurity training requires both spatial immersion and crisp, readable, distraction-free telemetry interfaces. Plain rectangular developer boxes and low-resolution bitmap fonts degrade readability during high-pressure Phishing, Firewall, and Cryptography decision workflows.

### 2.2 Core Objectives
1. **3-Room Spatial Progression Architecture:** Deliver `CYBER_LAB`, `SERVER_ROOM`, and `DIGITAL_VAULT` connected by progression-locked `SecurityDoor` portals.
2. **Tactical Glassmorphic UI/UX Engine (`HudRenderer`):** Render anti-aliased rounded-SDF cards, vertical gradients, soft outer drop shadows, scanline header shimmer, and mouse-hover button glow using GLSL 330 shaders.
3. **Dual TrueType Typography Hierarchy (Zero External Assets):** Rasterize `"Segoe UI"` Bold (`32pt`) display headers and `"Consolas"` Bold (`20pt`) terminal/body fonts at startup via `java.awt.Font` $\rightarrow$ OpenGL `GL_TEXTURE_2D` atlases with `1px` dark drop shadows and automatic pixel-width word wrapping.
4. **3D-to-2D Spatial Telemetry (`EXPLORING` HUD):** Display top-left sector/lives/score card, top-center directional heading compass + objective tracker, top-right `[L1][L2][L3]` status pills, dynamic expanding reticle, and a floating 3D-projected waypoint diamond with live meter distance readout.
5. **Dual Accessible Controls & Portable Desktop JAR:** Support both `WASD` and Arrow Keys (`UP`, `DOWN`, `LEFT`, `RIGHT`) and package cleanly into `${user.home}/Desktop/CYBER-QUEST.jar`.

---

## 3. System Architecture & Module Design

### 3.1 Runtime Pipeline
```
[ GLFW Window & Input Poll ] ──► Live Cursor (mx, my) + Dual WASD / Arrow Keys
           │
           ▼
[ GameManager State Machine ]
  ├── START_MENU / BRIEFING / PAUSED / FINAL_RESULTS (Rounded-SDF Cards + Hover Buttons)
  ├── MISSION_PANEL ──► Wide 920px+ Glass Terminal Window, Segmented Header Pips & Debriefs
  └── EXPLORING ──────► WASD + Arrow Movement + AABB Slide + Unified Proximity Solver
           │
           ▼
[ SceneRenderer.render() ] ──► GLSL 330 Directional + Beacon Point Lighting + MVP Output
           │
           ▼
[ HudRenderer.render() ]
  ├── Pass 1 (SDF Shader): Rounded Cards, Vertical Gradients, Shadows, Pips, Hover Glow
  └── Pass 2 (Text Shader): Dual TrueType Atlases (Segoe UI 32pt + Consolas 20pt) + 1px Shadows
           │
           ▼
[ GLFW Swap Buffers & V-Sync ]
```

### 3.2 Subsystem Responsibility Matrix (19 Classes)

| Package | Class | Primary Architectural Responsibility |
|---------|-------|---------------------------------------|
| `com.cyberquest` | `Main` | GLFW lifecycle, OpenGL context, dual `WASD` + Arrow-key velocity integration, `mvp` calculation, and `SceneRenderer` + `HudRenderer` dispatch. |
| `com.cyberquest.engine` | `GameManager` | Central 6-state campaign coordinator, `70%` unlock gating, 3 session lives, anti-exploit `bestValidatedScore` storage, and rank evaluation. |
| `com.cyberquest.engine` | `Camera` | First-person spherical camera orientation vectors, $\pm 89^\circ$ pitch clamping, and room-transition spawn placement. |
| `com.cyberquest.engine` | `Input` | GLFW keyboard (`WASD`, Arrow Keys, `1`–`4`, numpad, `SPACE`, `ENTER`, `R`, `V`, `F`, `ESC`) and live cursor position/click tracking. |
| `com.cyberquest.graphics` | `SceneRenderer` | GLSL 330 Core 3D world renderer computing directional + station-beacon point lighting, procedural floor grid/wall seams, and emissive accents. |
| `com.cyberquest.world` | `AABB` | Immutable 3D Axis-Aligned Bounding Box value object and intersection checks. |
| `com.cyberquest.world` | `SecurityDoor` | Wall-mounted bulkhead portal tracking target room ID, spawn transform, `requiredClearedLevel`, `AABB` collider, and lock/highlight state. |
| `com.cyberquest.world` | `Room` | Self-contained 3D room model storing architectural `BoxRenderable`s, prop colliders, `MissionStation`, and `SecurityDoor`s. |
| `com.cyberquest.world` | `WorldManager` | Builds and coordinates `CYBER_LAB`, `SERVER_ROOM`, and `DIGITAL_VAULT`, synchronizes progression states, and executes inter-room transitions. |
| `com.cyberquest.interaction` | `MissionStation` | Physical terminal entity storing `requiredLevel`, `locked`, `completed`, `beaconActive`, collider, and world position. |
| `com.cyberquest.interaction` | `InteractionSystem` | Proximity and view-cone solver across both the active room's `MissionStation` and `SecurityDoor`s. |
| `com.cyberquest.missions` | `EmailChallenge`, `PhishingMission` | Level 1 Phishing Hunter data model and 6-challenge controller (`70% = 420/600` pass gate). |
| `com.cyberquest.missions` | `NetworkPacketChallenge`, `FirewallMission` | Level 2 Firewall Defender telemetry model and 8-packet controller (`70% = 560/800` pass gate). |
| `com.cyberquest.missions` | `CryptoChallenge`, `EncryptionMission` | Level 3 Encryption Master puzzle model and 6-puzzle controller (`70% = 420/600` Vault Unlock gate). |
| `com.cyberquest.ui` | `MissionPanel` | Polymorphic modal input router synced with `HudRenderer.hitButton(...)` across Levels 1–3. |
| `com.cyberquest.ui` | `HudRenderer` | Tactical glassmorphic 2D renderer with GLSL 330 rounded-SDF shader, dual TrueType atlases (`Segoe UI` + `Consolas`), hover highlights, compass, progress pills, and 3D-projected waypoint marker. |

---

## 4. Technology Stack & Desktop Executable Packaging
- **Runtime:** Java 17 LTS (`java.awt.Font`, `BufferedImage`, `Graphics2D`), Apache Maven 3.8+, LWJGL 3.3.3 (`lwjgl`, `lwjgl-glfw`, `lwjgl-opengl` + `natives-windows`), OpenGL 3.3 Core Profile (`#version 330 core`).
- **Desktop Fat-JAR Pipeline (`maven-shade-plugin:3.5.1`):** Outputs standalone `${user.home}/Desktop/CYBER-QUEST.jar` on `mvn clean package` with `Main-Class: com.cyberquest.Main`, `ServicesResourceTransformer`, signature exclusions, and zero external `.ttf`, `.otf`, `.png`, or `.obj` disk paths.

---

## 5. Game Design, Controls & Tactical UI Specifications

### 5.1 Screen-by-Screen Tactical Glassmorphic Architecture
- **Color System:** Deep obsidian-navy backdrop (`#0A0F1C`), elevated slate glass (`#11192B` @ ~93%), electric cyan (`#00E5FF`), emerald (`#10B981`), crimson (`#EF4444`), amber (`#F59E0B`), violet (`#A855F7`), and off-white text (`#E2E8F0`).
- **`START_MENU`:** Centered glassmorphic hero card with glowing cyan top accent, bold `"CYBER QUEST"` display header, 3 pill badges (`PHISHING HUNTER`, `FIREWALL DEFENDER`, `ENCRYPTION VAULT`), glowing `[ENTER] LAUNCH SIMULATION` CTA, and `[ESC] EXIT APPLICATION`.
- **`BRIEFING`:** Mission dossier card with 3-column facility sector cards (`01 // CYBER LAB`, `02 // SERVER ROOM`, `03 // DIGITAL VAULT`), target `70%` clearance rules, dual control summary, and `[SPACE] ENTER FACILITY`.
- **`EXPLORING` HUD:**
  - **Top-Left Telemetry Card:** Active sector badge, score readout, glowing emerald/dimmed crimson shield life pips (`■ ■ ■`), and pause/results shortcut.
  - **Top-Center Compass & Objective Strip:** Smooth sliding compass ruler (`N, NE, E, SE, S, SW, W, NW` from `camera.yaw`) + live active room objective tracker.
  - **Top-Right Level Progress Pills:** `[L1]`, `[L2]`, `[L3]` pills color-coded by Locked / Active / Cleared state.
  - **Floating 3D-Projected Waypoint Marker:** Projects active terminal or unlocked bulkhead door onto 2D screen space as a pulsing diamond reticle with live distance (`4.2m`).
  - **Dynamic Reticle & Context Prompt Pill:** 4-tick cyan crosshair expands on target hover; bottom pill displays glowing rounded prompt.
- **`MISSION_PANEL` (Levels 1–3 — Cyber Threat Intelligence & Forensics Workstation):** `960px+` (`84%` width) frosted terminal modal framed with `14px` corner targeting brackets, pulsing `LIVE TELEMETRY // ACTIVE` LED, header sector/streak/progress pills, dot-grid + scanline sweep backdrop, a balanced two-column Forensic Layout (`64%` primary evidence pane + `34%` right reference/checklist sidebar), keycap/icon action buttons (`[1]`, `[2]`, `[3]`), and emerald/crimson instant verdict debrief overlays with live accuracy/clearance meters.
- **`PAUSED` & `FINAL_RESULTS`:** Frosted-glass pause menu with telemetry strip and hover buttons; executive results debrief featuring glowing Rank Badge, 3-column KPI stat cards, and per-level completion cards.

### 5.2 Unified Control Scheme
- **Move:** `W / A / S / D` **or** `Arrow Up / Left / Down / Right` (diagonal normalized)
- **Look / Interact / Pause:** Mouse Look, `SPACE` (Activate Station / Door / Advance Feedback), `1/2/3` or Click (Answer), `R` (Retry), `F` (View Final Results after L3), `ESC` (Pause / Back / Exit)

---

## 6. Mathematical & Technical Foundations

### 6.1 GLSL 330 Rounded-Rectangle SDF & Hover Glow Shader (`HudRenderer`)
For pixel offset $\mathbf{p}$ from box center, half-extents $\mathbf{b} = (w/2, h/2)$, and corner radius $r$:
$$d(\mathbf{p}, \mathbf{b}, r) = \|\max(|\mathbf{p}| - \mathbf{b} + r, 0)\|_2 + \min(\max(|\mathbf{p}|_x - b_x + r,\ |\mathbf{p}|_y - b_y + r), 0) - r$$
- Fill mask $m_{\text{fill}} = 1 - \text{smoothstep}(-0.75, 0.75, d)$ blends vertical gradient $\text{mix}(\mathbf{C}_{\text{top}}, \mathbf{C}_{\text{bot}}, v_{\text{local}.y})$.
- Border mask $m_{\text{border}} = 1 - \text{smoothstep}(-0.6, 0.8, |d + w_b/2| - w_b/2)$ draws razor-sharp 1.5–2.4px borders, while outer drop shadow decays via $1 - \text{smoothstep}(-1.0, \sigma_{\text{blur}}, d)$.

### 6.2 3D-to-2D World-Space Waypoint Projection & Heading Azimuth
1. **Compass Azimuth:** Given `Camera.yaw` where `-90°` points along `-Z` (North):
   $$\theta_{\text{compass}} = ((\text{yaw} + 90^\circ) \bmod 360^\circ + 360^\circ) \bmod 360^\circ$$
2. **Clip-Space Waypoint Projection:** Using active `mvp[16]` column-major matrix against target $(t_x, t_y, t_z)$:
   $$(c_x, c_y, c_w) = (\mathbf{M} \mathbf{t})_{x, y, w}, \qquad s_x = \left(\frac{c_x}{2 c_w} + \frac{1}{2}\right) W, \qquad s_y = \left(\frac{1}{2} - \frac{c_y}{2 c_w}\right) H$$
   Clamped gracefully to viewport bounds (`[54, W-54] x [108, H-118]`) with behind-camera horizontal reflection when $c_w \le 0.1$.

### 6.3 Dual TrueType Font Atlas Hierarchy & Button Auto-Sizing
- Rasterizes `Segoe UI Bold 32pt` ($896 \times 336$ RGBA) and `Consolas Bold 20pt` ($640 \times 240$ RGBA) once at startup (`KEY_TEXT_ANTIALIAS_ON`), computing exact width $W(S, s) = \sum a_c \cdot s$ and button bounds $w_{\text{btn}} = \max(w_{\min}, W(L, s) + 56)$.

---

## 7. Complete Project Directory Structure
```
c:/CYBER QUEST/
├── pom.xml                                        # Maven descriptor & Desktop shade pipeline
├── PROJECT_DETAILS.md                             # Cumulative 11-section Detailed Project Report (DPR)
└── src/
    └── main/
        └── java/
            └── com/
                └── cyberquest/
                    ├── Main.java                  # Game loop, dual WASD+Arrow input, MVP projection & renderers
                    ├── engine/
                    │   ├── Camera.java            # First-person spherical camera & basis vectors
                    │   ├── Input.java             # WASD + Arrow keys, edge debounce & live mouse coords
                    │   └── GameManager.java       # Central 6-state campaign manager, unlocks, lives & rank
                    ├── graphics/
                    │   └── SceneRenderer.java     # GLSL 330 lit 3D renderer + procedural grid/panel trim
                    ├── world/
                    │   ├── AABB.java              # 3D Axis-Aligned Bounding Box & collision math
                    │   ├── SecurityDoor.java      # Bulkhead portal linking rooms + lock/unlock visuals
                    │   ├── Room.java              # Reusable lit 3D room shell, props, station & doors
                    │   └── WorldManager.java      # Builds & transitions CYBER_LAB, SERVER_ROOM, DIGITAL_VAULT
                    ├── interaction/
                    │   ├── MissionStation.java    # Terminal entity, requiredLevel, locked/completed flags
                    │   └── InteractionSystem.java # Unified station + SecurityDoor view-cone solver
                    ├── missions/
                    │   ├── EmailChallenge.java         # Level 1 immutable email challenge model
                    │   ├── PhishingMission.java        # Level 1 Phishing Hunter mission controller
                    │   ├── NetworkPacketChallenge.java # Level 2 immutable packet request model
                    │   ├── FirewallMission.java        # Level 2 Firewall Defender mission controller
                    │   ├── CryptoChallenge.java        # Level 3 immutable cryptography puzzle model
                    │   └── EncryptionMission.java      # Level 3 Encryption Master mission controller
                    └── ui/
                        ├── HudRenderer.java       # Glassmorphic Rounded-SDF UI, Dual Fonts, Compass & Waypoints
                        └── MissionPanel.java      # Polymorphic 3-level modal router synced with HudRenderer
```

---

## 8. Build, Run & Desktop Deployment Guide
- **Build & Package Desktop JAR:** `mvn clean package` (overwrites `${user.home}/Desktop/CYBER-QUEST.jar`).
- **Launch Desktop Executable:** Double-click `CYBER-QUEST.jar` on Desktop or run `java -jar "$HOME/Desktop/CYBER-QUEST.jar"`.
- **Developer Run:** `mvn exec:java`.

---

## 9. Cumulative Increment Changelog

| Increment | Milestone | Files Created / Modified | Primary Capabilities & Architectural Milestones |
|---|---|---|---|
| **0–7** | **Core Engine, Levels 1–3 & Campaign Loop** | `pom.xml`, `Main`, `engine/*`, `missions/*`, `ui/*` | OpenGL 3.3 Core window, AABB slide physics, Level 1–3 missions, 6-state `GameManager`, anti-exploit scoring & Desktop fat-JAR. |
| **8** | **3-Room Lit 3D Facility** | `SceneRenderer`, `SecurityDoor`, `WorldManager`, `Room`, `InteractionSystem` | GLSL 330 Phong + beacon point lighting, procedural grids/seams, `Cyber Lab`, `Server Room`, `Digital Vault`, and door portals. |
| **8.1** | **TrueType Atlas & Arrow Keys** | `HudRenderer`, `MissionPanel`, `Input`, `Main` | Replaced 7-segment stroke glyphs with TrueType OpenGL texture atlas, dynamic text measurement, and dual `WASD` + Arrow-key controls. |
| **8.2** | **Tactical Glassmorphic UI/UX Overhaul** | `HudRenderer.java`, `Main.java`, `PROJECT_DETAILS.md` | Upgraded `HudRenderer` with GLSL 330 rounded-SDF panel/button shader (gradients, shadows, scanline header shimmer, mouse-hover glow & `>` chevron), dual `Segoe UI` + `Consolas` glyph atlases with `1px` shadows, segmented modal terminal cards, 3-column Briefing/Results KPI cards, top compass & objective bar, `L1/L2/L3` progress pills, shield life pips, dynamic expanding reticle, and 3D-to-2D world-projected waypoint distance markers. |
| **8.3** | **Forensic Workstation Question UI & Environment Polish** | `CyberPropBuilder.java`, `SceneRenderer.java`, `Room.java`, `WorldManager.java`, `MissionPanel.java`, `HudRenderer.java`, `Main.java`, `PROJECT_DETAILS.md` | Upgraded 3D Cyber Lab & Server Room props, multi-point lighting, and translucent glass containment tanks; redesigned active mission question screens into two-column Cyber Threat Intelligence & Forensics Workstations with `14px` corner brackets, pulsing telemetry LEDs, streak badges, subtle dot-grid/scanline sweeps, structured metadata strips, right-hand forensic checklists/ACL rules/Caesar index sidebars, vector-icon keycap buttons, and emerald/crimson verdict overlays. |
| **8.4** | **GitHub Pages Web Portal & CI/CD Pipeline (Superseded)** | `docs/index.html`, `docs/.nojekyll`, `.github/workflows/deploy-pages.yml`, `README.md`, `PROJECT_DETAILS.md` | Temporary static portal & workflow added and subsequently purged in Increment 8.5 to enforce a 100% pure Java repository. |
| **8.5** | **Pure Java Repo Enforcement & Cloud Container Optimization (2026-12-07)** | `Dockerfile`, `README.md`, `PROJECT_DETAILS.md` | Purged all HTML/web artifacts (`docs/`, `.github/workflows/deploy-pages.yml`), hardened `Dockerfile` with `ENV PORT=6080`, `Xvfb` + `fluxbox` + `x11vnc -bg` + `websockify` background readiness before JVM launch, and 512 MB cloud RAM JVM tuning (`-Xms128m -Xmx256m -XX:+UseSerialGC`, `LIBGL_ALWAYS_SOFTWARE=1`). |

---

## 10. Verification & Acceptance Testing Matrix

| ID | Test Specification | Verification Procedure | Expected Result | Status |
|---|---|---|---|---|
| **TC-01** | Build & Desktop JAR Output | Run `mvn clean package` | Compiles cleanly with zero external `.ttf`/`.png` dependencies; updates `Desktop/CYBER-QUEST.jar`. | **READY FOR LOCAL BUILD** |
| **TC-02** | Rounded-SDF & Hover UI | Hover over buttons on Menu, Briefing, L1–3, Pause, Results | Panels show smooth rounded corners, vertical gradients & shadows; hovered buttons glow & show `>`. | **VERIFIED IN CODE** |
| **TC-03** | Dual Font Atlas Readability | Inspect titles, badges, wrapped debriefs & buttons | `Segoe UI` headers and `Consolas` body text render crisp with zero border clipping/overflow. | **VERIFIED IN CODE** |
| **TC-04** | Exploring HUD & Waypoints | Walk & rotate camera across `Cyber Lab`, `Server Room`, `Digital Vault` | Compass ticks rotate smoothly; top-right `L1/L2/L3` pills reflect unlocks; floating diamond marker tracks distance in meters. | **VERIFIED IN CODE** |
| **TC-05** | Forensic Workstation Question UI | Inspect questions & submit answers in Levels 1, 2, & 3 | Two-column forensic layout eliminates empty voids; right checklists/policies/Caesar indices, corner brackets, scanline sweep, streak pills, and emerald/crimson `ANALYST DEBRIEF` overlays render cleanly with dual input support. | **VERIFIED IN CODE** |

---

## 11. Known Limitations, Technical Risks & Roadmap (Increment 9)
- **Current Status:** 3-room lit 3D world, progression gating, all 3 playable cybersecurity missions, glassmorphic rounded-SDF HUD/UI, dual TrueType fonts, compass, and 3D waypoints are complete.
- **Increment 9 Plan:** Optional off-thread OpenCV webcam gesture authentication (graceful fallback when no webcam is present), full integration QA, and final capstone release verification.

---

## 12. Engineering Log — 2026-12-07 (Increment 8.5)
- **Pure Java Repository Cleanup:** Purged `docs/index.html`, `docs/.nojekyll`, and `.github/workflows/deploy-pages.yml`; verified zero `.html`/`.htm`/`.css`/`.js` files remain in the workspace.
- **Cloud Container Port 6080 & Startup Sequence Fix:** Updated `Dockerfile` with `ENV PORT=6080` and `EXPOSE 6080`, explicit `Xvfb :99 -screen 0 1280x720x24 -ac +extension GLX +render -noreset` startup, `fluxbox` window manager, `x11vnc -display :99 -rfbport 5900 -listen localhost -forever -shared -nopw -xkb -quiet -bg`, and background `websockify --web=/usr/share/novnc "${PORT:-6080}" localhost:5900 &` launched before the JVM so cloud edge proxies (`Render` / `Koyeb`) receive immediate WebSocket/HTTP readiness on port `6080`.
- **512 MB Cloud RAM Optimization:** Added `ENV LIBGL_ALWAYS_SOFTWARE=1` and JVM launch flags `-Xms128m -Xmx256m -XX:+UseSerialGC -Dorg.lwjgl.util.Debug=true -Dorg.lwjgl.opengl.Display.allowSoftwareOpenGL=true` to keep Mesa software OpenGL + Xvfb + JVM safely within 512 MB cloud tiers.

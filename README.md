# 🛡️ CYBER QUEST

**First-Person 3D Cybersecurity Mission Game — Playable Directly in Browser on GitHub Pages (WebGL 2.0), Desktop (Java 17 + LWJGL 3), and Android (OpenGL ES 3.0).**

**Author:** YOKESHWARAN A (`Reg. No: 2117250020528`)  
**Institution:** Rajalakshmi Institute of Technology (RIT), Chennai — B.E. Computer Science and Engineering  
**Live GitHub Pages (`github.io`) Edition:** [https://yokeshwaranarunachalam.github.io/Cyber-Quest/](https://yokeshwaranarunachalam.github.io/Cyber-Quest/)  
**Repository:** [https://github.com/yokeshwaranarunachalam/Cyber-Quest](https://github.com/yokeshwaranarunachalam/Cyber-Quest)

Immerse yourself in a three-sector cybersecurity operations facility. Walk through GLSL-lit 3D corridors, interact with forensic mission terminals, enforce firewall ACL rules, and break cryptographic seals — playable immediately in any modern browser on GitHub Pages with **zero Docker or server required**, or natively via Java 17 Desktop JAR and Android APK.

---

## 🌐 GitHub Pages (`github.io`) Deployment — Zero Docker Required

Because GitHub Pages serves static client-side web applications, `docs/` ships a faithful **WebGL 2.0 (`#version 300 es`) browser edition** mirroring the 3D facility geometry, multi-point-light shader, AABB collision physics, and all 20 missions from the Java codebase, while `.github/workflows/deploy-pages.yml` compiles `CYBER-QUEST.jar` with Maven and attaches it to `docs/downloads/CYBER-QUEST.jar` on every push to `main`.

1. Open **Settings → Pages → Build and deployment → Source** in your GitHub repository and select **GitHub Actions**.
2. Push to `main` (or trigger **Actions → Deploy CYBER QUEST to GitHub Pages → Run workflow**).
3. Play live at **`https://yokeshwaranarunachalam.github.io/Cyber-Quest/`** and download the latest Maven-built **`CYBER-QUEST.jar`** directly from the portal.

---

## ✨ Key Features

### 🎮 First-Person 3D Exploration
- Smooth `WASD` / Arrow Keys movement with Pointer Lock (or click-drag) mouse-look camera control
- AABB slide-along-wall collision physics for natural movement
- Directional + multi-point-light GLSL shader (`#version 330 core` Desktop / `#version 300 es` WebGL & Android) with procedural floor grids, wall seams, rotating containment tank cube, and blinking server rack LEDs

### 🏢 Three Distinct Facility Sectors

| Sector | Codename | Mission |
|--------|----------|---------|
| **01 — Cyber Lab** | *Phishing Hunter* | Inspect 6 corporate emails for sender spoofing, CEO fraud, and malicious links/attachments. |
| **02 — Server Room** | *Firewall Defender* | Analyze 8 live network packets (IPs, ports, protocols, activity logs) and enforce `ALLOW` / `BLOCK` policies. |
| **03 — Digital Vault** | *Encryption Master* | Solve 6 Caesar shift, symbol/Atbash substitution, and applied cryptography puzzles to unlock the vault. |

### 📊 Progression & Scoring
- **+100** points per correct answer, **−25** per incorrect answer
- **70% unlock threshold** required to advance to the next sector
- Completion bonuses (+200) + flawless bonuses (+100) and four rank tiers:
  - **Recruit** · **Cyber Explorer** · **Security Defender** · **Cyber Guardian**
- Anti-exploit `bestScore` storage and 3 session lives with shield-pip visualization

---

## 🛠️ Platform Matrix

| Platform | Graphics & Runtime | Build / Hosting |
|----------|--------------------|-----------------|
| **Web (`github.io`)** | WebGL 2.0 (`GLSL ES 3.00`), HTML5, CSS3, ES Modules | `docs/` deployed via `.github/workflows/deploy-pages.yml` |
| **Desktop (Java 17)** | LWJGL 3.3.3 (GLFW + OpenGL 3.3 Core) | `mvn clean package` → `~/Desktop/CYBER-QUEST.jar` |
| **Android (Mobile)** | `GLSurfaceView` (OpenGL ES 3.0), Multi-Touch | `android/` (AGP `8.2.2`, Gradle `8.5`, `minSdk 26`) |

---

## 🎮 Controls

| Action | Web (`github.io`) / Desktop | Android |
|--------|-----------------------------|---------|
| **Move** | `W` `A` `S` `D` or `↑` `←` `↓` `→` Arrow Keys | Bottom-left Virtual Joystick |
| **Look** | Click viewport for Mouse Look (or click-drag in browser) | Drag right half of screen |
| **Interact** | `SPACE` (or `E` in browser) | Floating **INTERACT** button |
| **Select Option** | `1` / `2` / `3` or Click | Single-tap option |
| **Pause / Back** | `ESC` / `P` | Top-right **PAUSE** button |

---

## 🚀 Local Java 17 Desktop Execution

```bash
mvn clean package
java -jar ~/Desktop/CYBER-QUEST.jar
```

Or developer mode:

```bash
mvn exec:java
```

---

## 📁 Project Structure

```
CYBER QUEST/
├── .github/workflows/deploy-pages.yml  # Maven JAR build + GitHub Pages deployment
├── docs/                               # GitHub Pages WebGL 2.0 playable port
│   ├── .nojekyll
│   ├── index.html                      # HUD, Start Menu, Briefing, Forensic Workstation, Results
│   ├── game.css                        # Tactical dark glassmorphic styling
│   ├── world3d.js                      # WebGL 2.0 engine, 3D rooms, props, AABB physics & waypoints
│   ├── missions.js                     # Exact 20 challenges & GameManager state machine
│   └── app.js                          # Main 60fps loop, Pointer Lock & input bindings
├── pom.xml                             # Desktop Maven config & maven-shade-plugin
├── android/                            # Self-contained Android Studio Gradle module (OpenGL ES 3.0)
├── src/main/java/com/cyberquest/       # Pure Java 17 + LWJGL 3 Desktop source
├── README.md                           # Project overview & deployment guide
└── PROJECT_DETAILS.md                  # Detailed Project Report (DPR)
```

---

## 📄 License & Credits

Developed by **YOKESHWARAN A** (`Reg. No: 2117250020528`), Rajalakshmi Institute of Technology, Chennai.  
See [PROJECT_DETAILS.md](PROJECT_DETAILS.md) for the full Detailed Project Report (DPR).

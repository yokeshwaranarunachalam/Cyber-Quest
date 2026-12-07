import { GameManager } from "./missions.js";
import {
  Camera,
  InteractionSystem,
  SceneRenderer,
  WorldManager,
  computeMVP,
  projectToScreen,
} from "./world3d.js";

const canvas = document.getElementById("gl-canvas");
const gl = canvas.getContext("webgl2", { antialias: true, alpha: false });
if (!gl) {
  document.body.innerHTML =
    '<div style="padding:40px;color:#fff;font-family:sans-serif"><h2>WebGL 2.0 is required to run CYBER QUEST in the browser.</h2></div>';
  throw new Error("WebGL 2.0 unavailable");
}

gl.enable(gl.DEPTH_TEST);
gl.clearColor(0.04, 0.06, 0.1, 1.0);

const gm = new GameManager();
const world = new WorldManager();
const interaction = new InteractionSystem();
const renderer = new SceneRenderer(gl);
const camera = new Camera(0, 1.6, 3.5);

interaction.registerRoom(world.activeRoom);
world.syncProgression(gm);
world.spawnCameraAtActiveRoom(camera);
renderer.uploadRoom(world.activeRoom);

// DOM references
const screens = {
  START_MENU: document.getElementById("screen-start"),
  BRIEFING: document.getElementById("screen-briefing"),
  EXPLORING: document.getElementById("hud-exploring"),
  MISSION_PANEL: document.getElementById("screen-mission"),
  PAUSED: document.getElementById("screen-pause"),
  FINAL_RESULTS: document.getElementById("screen-results"),
};

const hudSector = document.getElementById("hud-sector");
const hudObjective = document.getElementById("hud-objective");
const hudScore = document.getElementById("hud-score");
const hudLives = document.getElementById("hud-lives");
const hudCompassDir = document.getElementById("hud-compass-dir");
const hudCompassSub = document.getElementById("hud-compass-sub");
const pillL1 = document.getElementById("pill-l1");
const pillL2 = document.getElementById("pill-l2");
const pillL3 = document.getElementById("pill-l3");
const btnHudResults = document.getElementById("btn-hud-results");
const reticle = document.getElementById("reticle");
const promptBanner = document.getElementById("prompt-banner");
const wpMarker = document.getElementById("waypoint-marker");
const wpLabel = document.getElementById("wp-label");

// Mission modal elements
const msSectorPill = document.getElementById("ms-sector-pill");
const msCounterPill = document.getElementById("ms-counter-pill");
const msScorePill = document.getElementById("ms-score-pill");
const msProgressFill = document.getElementById("ms-progress-fill");
const msTitle = document.getElementById("ms-title");
const msMeta = document.getElementById("ms-meta");
const msPayload = document.getElementById("ms-payload");
const msVerdict = document.getElementById("ms-verdict");
const msVerdictTitle = document.getElementById("ms-verdict-title");
const msVerdictText = document.getElementById("ms-verdict-text");
const msSummary = document.getElementById("ms-summary");
const msActions = document.getElementById("ms-actions");
const msSidebarTitle = document.getElementById("ms-sidebar-title");
const msSidebarList = document.getElementById("ms-sidebar-list");

// Input state
const keysDown = new Set();
const touchMove = { fwd: false, back: false, left: false, right: false };
let draggingLook = false;
let lastPointerX = 0;
let lastPointerY = 0;
let lastCandidate = null;
let lastDoor = null;

function releasePointerLock() {
  if (document.pointerLockElement === canvas) {
    document.exitPointerLock?.();
  }
}

function syncScreens() {
  for (const [k, el] of Object.entries(screens)) {
    el.classList.toggle("hidden", gm.currentState !== k);
  }
  if (gm.currentState !== "EXPLORING") {
    releasePointerLock();
    keysDown.clear();
  }
  if (gm.currentState === "MISSION_PANEL") renderMissionModal();
  if (gm.currentState === "PAUSED") {
    document.getElementById("pause-progress").textContent = `${gm.getCompletedCount()} / 3 SECTORS`;
  }
  if (gm.currentState === "FINAL_RESULTS") renderFinalResults();
}

function resetWorldAndStart() {
  gm.startNewGame();
  world.resetToStartRoom();
  world.spawnCameraAtActiveRoom(camera);
  interaction.registerRoom(world.activeRoom);
  world.syncProgression(gm);
  renderer.uploadRoom(world.activeRoom);
  lastCandidate = null;
  lastDoor = null;
  syncScreens();
}

function attemptInteract() {
  if (gm.currentState !== "EXPLORING") return;
  const cand = interaction.activeCandidate;
  const door = interaction.activeDoor;
  if (cand) {
    if (gm.openStation(cand)) {
      syncScreens();
    }
  } else if (door && door.unlocked) {
    if (world.transitionThroughDoor(door, camera, interaction)) {
      world.syncProgression(gm);
      renderer.uploadRoom(world.activeRoom);
      lastCandidate = null;
      lastDoor = null;
    }
  }
}

function getActiveMission() {
  if (gm.activeStationId === "CYBER_LAB_TERMINAL") return { level: 1, m: gm.phishingMission };
  if (gm.activeStationId === "FIREWALL_CONTROL_STATION") return { level: 2, m: gm.firewallMission };
  if (gm.activeStationId === "DIGITAL_VAULT_TERMINAL") return { level: 3, m: gm.encryptionMission };
  return null;
}

function escapeHtml(s) {
  return String(s)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}

function renderMissionModal() {
  const active = getActiveMission();
  if (!active) return;
  const { level, m } = active;
  const pct = m.getPercentageScore();
  msProgressFill.style.width = `${pct}%`;

  const sectorMeta =
    level === 1 ? ["LEVEL 1 // PHISHING HUNTER", "cyan", "PHISHING TRIAGE CHECKLIST", [
      "Inspect the exact sender domain for lookalike characters (e.g., paypa1 vs paypal).",
      "Flag artificial coercive urgency ('24 hours', legal threats, executive gift card requests).",
      "Reject unexpected .docm macro attachments or external credential login portals.",
      "Legitimate IT/HR notices never ask for passwords or gift cards via email."
    ]] :
    level === 2 ? ["LEVEL 2 // FIREWALL DEFENDER", "amber", "FIREWALL ACL POLICY MATRIX", [
      "BLOCK unauthenticated external SSH (22) & RDP (3389) brute-force or exposure.",
      "BLOCK outbound Reverse Shell C2 (4444), SMB lateral sweeps (445), & DNS exfil tunnels.",
      "ALLOW verified internal HTTPS (443) mutual-TLS & intra-VLAN PostgreSQL (5432).",
      "ALLOW authorized outbound NTP (123) time synchronization."
    ]] :
    ["LEVEL 3 // ENCRYPTION MASTER", "violet", "CRYPTOGRAPHIC REFERENCE", [
      "Caesar Shift (-3): D->A, E->B, F->C ... W->T, V->S, X->U, Y->V, Z->W.",
      "Symbol Substitution: Check each mapped character literally (e.g., $=S, 3=E, @=A, 0=O).",
      "Atbash Cipher: Reflect alphabet symmetrically (A<->Z, B<->Y, C<->X ...).",
      "Confidentiality uses recipient's Public Key; passwords must use salted Argon2/Bcrypt hashes."
    ]];

  msSectorPill.className = `pill ${sectorMeta[1] === "cyan" ? "" : sectorMeta[1]}`;
  msSectorPill.textContent = sectorMeta[0];
  msCounterPill.textContent =
    m.state === "SUMMARY"
      ? `COMPLETE (${m.challenges.length}/${m.challenges.length})`
      : `CASE ${m.currentIndex + 1} / ${m.challenges.length}`;
  msScorePill.textContent = `SCORE: ${m.score} • ${pct}% (GATE 70%)`;

  msSidebarTitle.className = `pill ${sectorMeta[1] === "cyan" ? "" : sectorMeta[1]}`;
  msSidebarTitle.textContent = sectorMeta[2];
  msSidebarList.className = `checklist ${sectorMeta[1] === "cyan" ? "" : sectorMeta[1]}`;
  msSidebarList.innerHTML = sectorMeta[3].map((t) => `<li>${escapeHtml(t)}</li>`).join("");

  msVerdict.classList.add("hidden");
  msSummary.classList.add("hidden");
  msActions.innerHTML = "";

  if (m.state === "SUMMARY") {
    const passed = m.isPassed();
    msTitle.textContent = passed ? "MISSION CLEARED — ACCESS GRANTED" : "THRESHOLD NOT MET (< 70%)";
    msMeta.innerHTML = `
      <div class="meta-chip"><div class="meta-label">ACCURACY</div><div class="meta-val">${pct}% (${m.correctCount}/${m.challenges.length})</div></div>
      <div class="meta-chip"><div class="meta-label">BONUSES EARNED</div><div class="meta-val">+${m.completionBonus + m.flawlessBonus} PTS</div></div>
    `;
    msPayload.innerHTML = passed
      ? level < 3
        ? `<strong>Sector Verified!</strong> Security Door unlocked. Proceed through the north bulkhead door to advance.`
        : `<strong>Digital Vault Unlocked!</strong> All three cybersecurity sectors are now verified.`
      : `Score <strong>${pct}%</strong> is below the <strong>70%</strong> clearance threshold. Retry this terminal to unlock the next sector.`;

    msSummary.classList.remove("hidden");
    msSummary.innerHTML = `<div class="pill ${passed ? "emerald" : "crimson"}">FINAL SECTOR SCORE: ${m.score} PTS</div>`;

    const exitBtn = document.createElement("button");
    exitBtn.className = "btn primary";
    exitBtn.textContent = "RETURN TO FACILITY [SPACE / ESC]";
    exitBtn.onclick = () => { gm.closeMissionPanel(); syncScreens(); };
    msActions.appendChild(exitBtn);

    if (gm.areAllLevelsCompleted()) {
      const finBtn = document.createElement("button");
      finBtn.className = "btn emerald";
      finBtn.textContent = "VIEW FINAL RESULTS [F]";
      finBtn.onclick = () => { gm.finishGame(); syncScreens(); };
      msActions.appendChild(finBtn);
    }
    return;
  }

  const ch = m.getCurrentChallenge();
  if (level === 1) {
    msTitle.textContent = ch.subject;
    msMeta.innerHTML = `
      <div class="meta-chip"><div class="meta-label">SENDER</div><div class="meta-val">${escapeHtml(ch.senderName)}<br>${escapeHtml(ch.senderEmail)}</div></div>
      <div class="meta-chip"><div class="meta-label">LINK / ATTACHMENT</div><div class="meta-val">${escapeHtml(ch.linkOrAttachment)}</div></div>
    `;
    msPayload.textContent = ch.body;
  } else if (level === 2) {
    msTitle.textContent = `${ch.id} // ${ch.protocol} (PORT ${ch.port})`;
    msMeta.innerHTML = `
      <div class="meta-chip"><div class="meta-label">SOURCE IP</div><div class="meta-val">${escapeHtml(ch.sourceIp)}</div></div>
      <div class="meta-chip"><div class="meta-label">DESTINATION IP</div><div class="meta-val">${escapeHtml(ch.destinationIp)}</div></div>
    `;
    msPayload.textContent = ch.activity;
  } else {
    msTitle.textContent = ch.title;
    msMeta.innerHTML = `
      <div class="meta-chip"><div class="meta-label">PUZZLE TYPE</div><div class="meta-val">${escapeHtml(ch.puzzleType)}</div></div>
      <div class="meta-chip"><div class="meta-label">KEY RULE / HINT</div><div class="meta-val">${escapeHtml(ch.hint)}</div></div>
    `;
    msPayload.textContent = ch.prompt;
  }

  if (m.state === "FEEDBACK") {
    msVerdict.classList.remove("hidden");
    msVerdict.classList.toggle("bad", !m.lastAnswerCorrect);
    msVerdictTitle.textContent = m.lastAnswerCorrect ? "VERDICT: CORRECT (+100 PTS)" : "VERDICT: INCORRECT (-25 PTS)";
    msVerdictText.textContent = ch.explanation;

    const nextBtn = document.createElement("button");
    nextBtn.className = "btn primary";
    nextBtn.textContent = m.currentIndex + 1 < m.challenges.length ? "NEXT CASE [SPACE]" : "VIEW SECTOR SUMMARY [SPACE]";
    nextBtn.onclick = () => {
      m.advance();
      gm.evaluateActiveMissionOutcome();
      world.syncProgression(gm);
      renderer.uploadRoom(world.activeRoom);
      renderMissionModal();
    };
    msActions.appendChild(nextBtn);
    return;
  }

  // INSPECTING decision buttons
  if (level === 1) {
    const b1 = document.createElement("button");
    b1.className = "btn crimson";
    b1.textContent = "[1] REPORT PHISHING";
    b1.onclick = () => { m.submitDecision(true); renderMissionModal(); };
    const b2 = document.createElement("button");
    b2.className = "btn emerald";
    b2.textContent = "[2] MARK LEGITIMATE";
    b2.onclick = () => { m.submitDecision(false); renderMissionModal(); };
    msActions.append(b1, b2);
  } else if (level === 2) {
    const b1 = document.createElement("button");
    b1.className = "btn crimson";
    b1.textContent = "[1] BLOCK PACKET";
    b1.onclick = () => { m.submitDecision(true); renderMissionModal(); };
    const b2 = document.createElement("button");
    b2.className = "btn emerald";
    b2.textContent = "[2] ALLOW TRAFFIC";
    b2.onclick = () => { m.submitDecision(false); renderMissionModal(); };
    msActions.append(b1, b2);
  } else {
    ch.options.forEach((opt, idx) => {
      const b = document.createElement("button");
      b.className = "btn primary full";
      b.textContent = `[${idx + 1}] ${opt}`;
      b.onclick = () => { m.submitOption(idx); renderMissionModal(); };
      msActions.appendChild(b);
    });
  }
}

function renderFinalResults() {
  const rank = gm.evaluateRank();
  const totalCorrect = gm.getTotalCorrect();
  const totalIncorrect = gm.getTotalIncorrect();
  const totalAnswered = totalCorrect + totalIncorrect;
  const acc = totalAnswered > 0 ? Math.round((totalCorrect * 100) / totalAnswered) : 0;

  const rankPill = document.getElementById("res-rank-pill");
  rankPill.textContent = rank.tier;
  document.getElementById("res-rank-title").textContent = rank.label;
  document.getElementById("res-rank-title").style.color = rank.color;
  document.getElementById("res-rank-sub").textContent = gm.areAllLevelsCompleted()
    ? "All three cybersecurity facility sectors verified and unlocked."
    : "Campaign ended early. Replay any remaining sectors to earn Cyber Guardian.";
  document.getElementById("res-score").textContent = gm.getTotalScore();
  document.getElementById("res-acc").textContent = `${acc}%`;
  document.getElementById("res-lives").textContent = `${gm.lives} / 3`;
  document.getElementById("res-sectors").textContent = `${gm.getCompletedCount()} / 3`;

  document.getElementById("res-breakdown").innerHTML = `
    <div class="subcard">
      <h3 style="color:var(--cyan);">L1 // PHISHING HUNTER</h3>
      <p>Score: <strong>${gm.level1BestScore}</strong> &bull; ${gm.level1Completed ? "CLEARED" : "INCOMPLETE"}</p>
    </div>
    <div class="subcard">
      <h3 style="color:var(--amber);">L2 // FIREWALL DEFENDER</h3>
      <p>Score: <strong>${gm.level2BestScore}</strong> &bull; ${gm.level2Completed ? "CLEARED" : "LOCKED/INCOMPLETE"}</p>
    </div>
    <div class="subcard">
      <h3 style="color:var(--violet);">L3 // ENCRYPTION MASTER</h3>
      <p>Score: <strong>${gm.level3BestScore}</strong> &bull; ${gm.level3Completed ? "CLEARED" : "LOCKED/INCOMPLETE"}</p>
    </div>
  `;
}

// Button handlers
document.getElementById("btn-start-campaign").onclick = resetWorldAndStart;
document.getElementById("btn-briefing-enter").onclick = () => { gm.beginExploration(); syncScreens(); };
document.getElementById("btn-briefing-back").onclick = () => { gm.currentState = "START_MENU"; syncScreens(); };
document.getElementById("btn-hud-pause").onclick = () => { gm.togglePause(); syncScreens(); };
document.getElementById("btn-hud-results").onclick = () => { gm.finishGame(); syncScreens(); };
document.getElementById("btn-touch-interact").onclick = attemptInteract;

document.getElementById("btn-ms-retry").onclick = () => {
  const active = getActiveMission();
  if (!active) return;
  active.m.reset();
  gm.evaluateActiveMissionOutcome();
  renderMissionModal();
};
document.getElementById("btn-ms-close").onclick = () => { gm.closeMissionPanel(); syncScreens(); };

document.getElementById("btn-pause-resume").onclick = () => { gm.beginExploration(); syncScreens(); };
document.getElementById("btn-pause-briefing").onclick = () => { gm.enterBriefing(); syncScreens(); };
document.getElementById("btn-pause-restart").onclick = resetWorldAndStart;
document.getElementById("btn-pause-menu").onclick = () => { gm.currentState = "START_MENU"; syncScreens(); };

document.getElementById("btn-res-retry").onclick = resetWorldAndStart;
document.getElementById("btn-res-menu").onclick = () => { gm.currentState = "START_MENU"; syncScreens(); };

// Touch D-Pad
document.querySelectorAll(".touch-btn").forEach((btn) => {
  const dir = btn.dataset.move;
  const set = (v) => { touchMove[dir] = v; };
  btn.addEventListener("pointerdown", (e) => { e.preventDefault(); set(true); });
  btn.addEventListener("pointerup", () => set(false));
  btn.addEventListener("pointerleave", () => set(false));
  btn.addEventListener("pointercancel", () => set(false));
});

// Canvas pointer look (Pointer Lock + fallback drag look)
canvas.addEventListener("mousedown", (e) => {
  if (gm.currentState !== "EXPLORING") return;
  draggingLook = true;
  lastPointerX = e.clientX;
  lastPointerY = e.clientY;
  if (document.pointerLockElement !== canvas) {
    canvas.requestPointerLock?.();
  }
});
window.addEventListener("mouseup", () => { draggingLook = false; });
window.addEventListener("mousemove", (e) => {
  if (gm.currentState !== "EXPLORING") return;
  if (document.pointerLockElement === canvas) {
    camera.applyMouseDelta(e.movementX, e.movementY);
  } else if (draggingLook) {
    const dx = e.clientX - lastPointerX;
    const dy = e.clientY - lastPointerY;
    lastPointerX = e.clientX;
    lastPointerY = e.clientY;
    camera.applyMouseDelta(dx * 1.4, dy * 1.4);
  }
});

// Keyboard events
window.addEventListener("keydown", (e) => {
  const code = e.code;
  keysDown.add(code);

  if (["Space", "ArrowUp", "ArrowDown", "ArrowLeft", "ArrowRight"].includes(code)) {
    if (gm.currentState === "EXPLORING" || gm.currentState === "MISSION_PANEL") {
      e.preventDefault();
    }
  }

  if (gm.currentState === "START_MENU") {
    if (code === "Space" || code === "Enter") resetWorldAndStart();
  } else if (gm.currentState === "BRIEFING") {
    if (code === "Space" || code === "Enter") { gm.beginExploration(); syncScreens(); }
    else if (code === "Escape") { gm.currentState = "START_MENU"; syncScreens(); }
  } else if (gm.currentState === "EXPLORING") {
    if (code === "Space" || code === "KeyE") attemptInteract();
    else if (code === "KeyP" || code === "Escape") { gm.togglePause(); syncScreens(); }
    else if (code === "KeyF" && gm.areAllLevelsCompleted()) { gm.finishGame(); syncScreens(); }
  } else if (gm.currentState === "MISSION_PANEL") {
    const active = getActiveMission();
    if (!active) return;
    const { level, m } = active;
    if (code === "Escape") { gm.closeMissionPanel(); syncScreens(); return; }
    if (code === "KeyR") { m.reset(); gm.evaluateActiveMissionOutcome(); renderMissionModal(); return; }
    if (m.state === "INSPECTING") {
      if (code === "Digit1" || code === "Numpad1") {
        if (level === 3) m.submitOption(0); else m.submitDecision(true);
        renderMissionModal();
      } else if (code === "Digit2" || code === "Numpad2") {
        if (level === 3) m.submitOption(1); else m.submitDecision(false);
        renderMissionModal();
      } else if ((code === "Digit3" || code === "Numpad3") && level === 3) {
        m.submitOption(2);
        renderMissionModal();
      }
    } else if (m.state === "FEEDBACK" && (code === "Space" || code === "Enter")) {
      m.advance();
      gm.evaluateActiveMissionOutcome();
      world.syncProgression(gm);
      renderer.uploadRoom(world.activeRoom);
      renderMissionModal();
    } else if (m.state === "SUMMARY") {
      if (code === "Space" || code === "Enter") { gm.closeMissionPanel(); syncScreens(); }
      else if (code === "KeyF" && gm.areAllLevelsCompleted()) { gm.finishGame(); syncScreens(); }
    }
  } else if (gm.currentState === "PAUSED") {
    if (code === "Escape" || code === "KeyP" || code === "Digit1") { gm.beginExploration(); syncScreens(); }
    else if (code === "Digit2") { gm.enterBriefing(); syncScreens(); }
    else if (code === "Digit3") { resetWorldAndStart(); }
    else if (code === "Digit4") { gm.currentState = "START_MENU"; syncScreens(); }
  } else if (gm.currentState === "FINAL_RESULTS") {
    if (code === "KeyR") resetWorldAndStart();
  }
});

window.addEventListener("keyup", (e) => {
  keysDown.delete(e.code);
});

function resizeCanvas() {
  const dpr = Math.min(window.devicePixelRatio || 1, 2);
  const w = Math.max(1, Math.floor(window.innerWidth * dpr));
  const h = Math.max(1, Math.floor(window.innerHeight * dpr));
  if (canvas.width !== w || canvas.height !== h) {
    canvas.width = w;
    canvas.height = h;
  }
}

function updateHUD(mvp) {
  const room = world.activeRoom;
  hudSector.textContent = `SECTOR // ${room.displayName}`;
  hudScore.textContent = String(gm.getTotalScore());
  hudLives.innerHTML = Array.from({ length: 3 }, (_, i) => `<span class="pip ${i < gm.lives ? "alive" : ""}"></span>`).join("");

  // Compass heading
  const deg = ((camera.yaw % 360) + 360) % 360;
  const card = ["E", "SE", "S", "SW", "W", "NW", "N", "NE"][Math.round(deg / 45) % 8];
  hudCompassDir.textContent = `${card} • ${Math.round(deg)}°`;
  hudCompassSub.textContent = document.pointerLockElement === canvas ? "MOUSE LOCKED (ESC TO RELEASE)" : "CLICK 3D VIEW FOR MOUSE LOOK";

  const setPill = (el, num, unlocked, done) => {
    el.className = done ? "pill emerald" : unlocked ? "pill" : "pill muted";
    el.textContent = `L${num} ${done ? "CLEAR" : unlocked ? "OPEN" : "LOCK"}`;
  };
  setPill(pillL1, 1, gm.level1Unlocked, gm.level1Completed);
  setPill(pillL2, 2, gm.level2Unlocked, gm.level2Completed);
  setPill(pillL3, 3, gm.level3Unlocked, gm.level3Completed);
  btnHudResults.classList.toggle("hidden", !gm.areAllLevelsCompleted());

  // Objective + Waypoint target
  let targetObj = null;
  let targetLabel = "";
  const st = room.missionStation;
  if (st && !st.completed && !st.locked) {
    targetObj = { x: st.x, y: 1.9, z: st.z };
    targetLabel = st.title.split("—")[0].trim();
    hudObjective.textContent = `Inspect ${targetLabel}`;
  } else {
    const northUnlocked = room.doors.find((d) => d.northWallDoor && d.unlocked);
    if (northUnlocked) {
      targetObj = { x: northUnlocked.x, y: 2.1, z: northUnlocked.z };
      targetLabel = `ENTER ${northUnlocked.targetDisplayName}`;
      hudObjective.textContent = `Proceed to ${northUnlocked.targetDisplayName}`;
    } else if (gm.areAllLevelsCompleted()) {
      hudObjective.textContent = "All Sectors Secured — Press [F] for Final Results";
    } else {
      hudObjective.textContent = "Explore facility sector";
    }
  }

  if (targetObj) {
    const proj = projectToScreen(mvp, targetObj.x, targetObj.y, targetObj.z, window.innerWidth, window.innerHeight);
    if (proj && proj.inView) {
      const dist = Math.hypot(targetObj.x - camera.x, targetObj.z - camera.z);
      wpMarker.classList.remove("hidden");
      wpMarker.style.left = `${proj.x}px`;
      wpMarker.style.top = `${proj.y}px`;
      wpLabel.textContent = `${targetLabel} • ${dist.toFixed(1)}m`;
    } else {
      wpMarker.classList.add("hidden");
    }
  } else {
    wpMarker.classList.add("hidden");
  }

  const prompt = interaction.getActivePromptText();
  promptBanner.classList.toggle("hidden", !prompt);
  promptBanner.textContent = prompt;
  const locked = interaction.isTargetLocked();
  const pos = interaction.isTargetPositive();
  promptBanner.classList.toggle("locked", locked);
  promptBanner.classList.toggle("positive", !locked && pos);
  reticle.className = "reticle" + (prompt ? (locked ? " locked" : pos ? " positive" : " active") : "");
}

let lastMs = performance.now();
function frame(now) {
  const dt = Math.min(0.05, Math.max(0.001, (now - lastMs) / 1000));
  lastMs = now;
  const tSec = now / 1000;

  resizeCanvas();
  gl.viewport(0, 0, canvas.width, canvas.height);
  gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);

  if (gm.currentState === "EXPLORING") {
    const fwd = camera.getForward();
    const rgt = camera.getRight();
    let hfx = fwd[0], hfz = fwd[2];
    const hLen = Math.hypot(hfx, hfz) || 1;
    hfx /= hLen; hfz /= hLen;

    let mx = 0, mz = 0;
    if (keysDown.has("KeyW") || keysDown.has("ArrowUp") || touchMove.fwd) { mx += hfx; mz += hfz; }
    if (keysDown.has("KeyS") || keysDown.has("ArrowDown") || touchMove.back) { mx -= hfx; mz -= hfz; }
    if (keysDown.has("KeyD") || keysDown.has("ArrowRight") || touchMove.right) { mx += rgt[0]; mz += rgt[2]; }
    if (keysDown.has("KeyA") || keysDown.has("ArrowLeft") || touchMove.left) { mx -= rgt[0]; mz -= rgt[2]; }
    const mLen = Math.hypot(mx, mz);
    if (mLen > 1) { mx /= mLen; mz /= mLen; }

    const speed = 3.2 * dt;
    const resolved = world.activeRoom.resolveMovement(camera.x, camera.y - 1.6, camera.z, mx * speed, mz * speed);
    camera.x = resolved[0];
    camera.z = resolved[2];

    interaction.update(camera.x, camera.z, hfx, hfz);
    const progChanged = world.syncProgression(gm);
    if (interaction.activeCandidate !== lastCandidate || interaction.activeDoor !== lastDoor || progChanged) {
      renderer.uploadRoom(world.activeRoom);
      lastCandidate = interaction.activeCandidate;
      lastDoor = interaction.activeDoor;
    }
  }

  const mvp = computeMVP(canvas.width, canvas.height, camera);
  renderer.render(mvp, camera.x, camera.y, camera.z, world.activeRoom, tSec);

  if (gm.currentState === "EXPLORING") {
    updateHUD(mvp);
  }
  requestAnimationFrame(frame);
}

syncScreens();
requestAnimationFrame(frame);

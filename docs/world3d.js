// Pure WebGL 2.0 3D World Engine & Procedural Prop Builder for CYBER QUEST
// Mirrors: Camera.java, AABB.java, Room.java, SecurityDoor.java, CyberPropBuilder.java, WorldManager.java, InteractionSystem.java, SceneRenderer.java

const DEG2RAD = Math.PI / 180;

export class Camera {
  constructor(x = 0, y = 1.6, z = 3.5) {
    this.x = x;
    this.y = y;
    this.z = z;
    this.yaw = -90;
    this.pitch = 0;
    this.sens = 0.12;
  }

  applyMouseDelta(dx, dy) {
    this.yaw += dx * this.sens;
    this.pitch -= dy * this.sens;
    if (this.pitch > 89) this.pitch = 89;
    if (this.pitch < -89) this.pitch = -89;
  }

  getForward() {
    const ry = this.yaw * DEG2RAD;
    const rp = this.pitch * DEG2RAD;
    const cp = Math.cos(rp);
    const fx = cp * Math.cos(ry);
    const fy = Math.sin(rp);
    const fz = cp * Math.sin(ry);
    const len = Math.hypot(fx, fy, fz) || 1;
    return [fx / len, fy / len, fz / len];
  }

  getRight() {
    const rad = (this.yaw + 90) * DEG2RAD;
    return [Math.cos(rad), 0, Math.sin(rad)];
  }
}

export class AABB {
  constructor(minX, minY, minZ, maxX, maxY, maxZ) {
    this.minX = minX;
    this.minY = minY;
    this.minZ = minZ;
    this.maxX = maxX;
    this.maxY = maxY;
    this.maxZ = maxZ;
  }

  static fromFoot(x, y, z, hw, h) {
    return new AABB(x - hw, y, z - hw, x + hw, y + h, z + hw);
  }

  intersects(o) {
    return (
      this.minX < o.maxX && this.maxX > o.minX &&
      this.minY < o.maxY && this.maxY > o.minY &&
      this.minZ < o.maxZ && this.maxZ > o.minZ
    );
  }
}

export class MissionStation {
  constructor(id, title, requiredLevel, x, y, z, halfW, halfD, height, interactRadius) {
    this.id = id;
    this.title = title;
    this.requiredLevel = requiredLevel;
    this.x = x;
    this.y = y;
    this.z = z;
    this.halfW = halfW;
    this.halfD = halfD;
    this.height = height;
    this.interactRadius = interactRadius;
    this.locked = requiredLevel > 1;
    this.completed = false;
    this.beaconActive = false;
    this.collider = new AABB(x - halfW, y, z - halfD, x + halfW, y + height, z + halfD);
  }

  isPlayerInRange(px, pz) {
    const dx = this.x - px;
    const dz = this.z - pz;
    return dx * dx + dz * dz <= this.interactRadius * this.interactRadius;
  }
}

export class SecurityDoor {
  constructor(id, title, targetRoomId, targetDisplayName, requiredClearedLevel,
              x, y, z, halfW, halfD, height, northWallDoor,
              destX, destY, destZ, destYaw) {
    this.id = id;
    this.title = title;
    this.targetRoomId = targetRoomId;
    this.targetDisplayName = targetDisplayName;
    this.requiredClearedLevel = requiredClearedLevel;
    this.x = x;
    this.y = y;
    this.z = z;
    this.halfW = halfW;
    this.halfD = halfD;
    this.height = height;
    this.northWallDoor = northWallDoor;
    this.destX = destX;
    this.destY = destY;
    this.destZ = destZ;
    this.destYaw = destYaw;
    this.unlocked = false;
    this.highlighted = false;
    this.interactRadius = 2.6;
    this.collider = new AABB(x - halfW, y, z - halfD, x + halfW, y + height, z + halfD);
  }

  isPlayerInRange(px, pz) {
    const dx = this.x - px;
    const dz = this.z - pz;
    return dx * dx + dz * dz <= this.interactRadius * this.interactRadius;
  }
}

const SIGN_GLYPHS = {
  A: [0x0e, 0x11, 0x11, 0x1f, 0x11, 0x11, 0x11],
  B: [0x1e, 0x11, 0x11, 0x1e, 0x11, 0x11, 0x1e],
  C: [0x0e, 0x11, 0x10, 0x10, 0x10, 0x11, 0x0e],
  D: [0x1c, 0x12, 0x11, 0x11, 0x11, 0x12, 0x1c],
  E: [0x1f, 0x10, 0x10, 0x1e, 0x10, 0x10, 0x1f],
  I: [0x0e, 0x04, 0x04, 0x04, 0x04, 0x04, 0x0e],
  K: [0x11, 0x12, 0x14, 0x18, 0x14, 0x12, 0x11],
  L: [0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x1f],
  N: [0x11, 0x19, 0x15, 0x13, 0x11, 0x11, 0x11],
  O: [0x0e, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0e],
  P: [0x1e, 0x11, 0x11, 0x1e, 0x10, 0x10, 0x10],
  R: [0x1e, 0x11, 0x11, 0x1e, 0x14, 0x12, 0x11],
  T: [0x1f, 0x04, 0x04, 0x04, 0x04, 0x04, 0x04],
  U: [0x11, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0e],
  X: [0x11, 0x11, 0x0a, 0x04, 0x0a, 0x11, 0x11],
  "/": [0x01, 0x02, 0x02, 0x04, 0x08, 0x08, 0x10],
};

function clamp01(v) {
  return v < 0 ? 0 : v > 1 ? 1 : v;
}

function emitVertex(list, x, y, z, nx, ny, nz, r, g, b, alpha, emissive) {
  list.push(x, y, z, nx, ny, nz, clamp01(r), clamp01(g), clamp01(b), alpha, emissive);
}

function emitQuad(list, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4,
                  nx, ny, nz, r, g, b, alpha, emissive) {
  emitVertex(list, x1, y1, z1, nx, ny, nz, r, g, b, alpha, emissive);
  emitVertex(list, x2, y2, z2, nx, ny, nz, r, g, b, alpha, emissive);
  emitVertex(list, x3, y3, z3, nx, ny, nz, r, g, b, alpha, emissive);
  emitVertex(list, x1, y1, z1, nx, ny, nz, r, g, b, alpha, emissive);
  emitVertex(list, x3, y3, z3, nx, ny, nz, r, g, b, alpha, emissive);
  emitVertex(list, x4, y4, z4, nx, ny, nz, r, g, b, alpha, emissive);
}

export function emitBox(list, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, alpha, emissive) {
  emitQuad(list, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, 0, 0, 1, r, g, b, alpha, emissive);
  emitQuad(list, maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, 0, 0, -1, r, g, b, alpha, emissive);
  emitQuad(list, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, minX, maxY, minZ, 0, 1, 0, r, g, b, alpha, emissive);
  emitQuad(list, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, 0, -1, 0, r, g, b, alpha, emissive);
  emitQuad(list, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, -1, 0, 0, r, g, b, alpha, emissive);
  emitQuad(list, maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, 1, 0, 0, r, g, b, alpha, emissive);
}

export function emitOrientedBox(list, cx, cy, cz, hx, hy, hz, yawDeg, pitchDeg, r, g, b, alpha, emissive) {
  const yr = yawDeg * DEG2RAD;
  const pr = pitchDeg * DEG2RAD;
  const cosY = Math.cos(yr), sinY = Math.sin(yr);
  const cosP = Math.cos(pr), sinP = Math.sin(pr);
  const corners = [
    [-hx, -hy, hz], [hx, -hy, hz], [hx, hy, hz], [-hx, hy, hz],
    [-hx, -hy, -hz], [hx, -hy, -hz], [hx, hy, -hz], [-hx, hy, -hz],
  ];
  const xformed = corners.map(([lx, ly, lz]) => {
    const py = ly * cosP - lz * sinP;
    const pz = ly * sinP + lz * cosP;
    return [cx + lx * cosY + pz * sinY, cy + py, cz - lx * sinY + pz * cosY];
  });
  const faces = [[0, 1, 2, 3], [5, 4, 7, 6], [3, 2, 6, 7], [4, 5, 1, 0], [4, 0, 3, 7], [1, 5, 6, 2]];
  const norms = [[0, 0, 1], [0, 0, -1], [0, 1, 0], [0, -1, 0], [-1, 0, 0], [1, 0, 0]];
  for (let f = 0; f < 6; f++) {
    const [nx, ny, nz] = norms[f];
    const py = ny * cosP - nz * sinP;
    const pz = ny * sinP + nz * cosP;
    const rnx = nx * cosY + pz * sinY;
    const rnz = -nx * sinY + pz * cosY;
    const p0 = xformed[faces[f][0]], p1 = xformed[faces[f][1]], p2 = xformed[faces[f][2]], p3 = xformed[faces[f][3]];
    emitQuad(list, p0[0], p0[1], p0[2], p1[0], p1[1], p1[2], p2[0], p2[1], p2[2], p3[0], p3[1], p3[2],
      rnx, py, rnz, r, g, b, alpha, emissive);
  }
}

function emitFramedDesk(room, minX, maxX, minZ, maxZ, height, topCol, trimCol) {
  room.addBox(minX - 0.04, height - 0.08, minZ - 0.04, maxX + 0.04, height, maxZ + 0.04, 0.1, 0.13, 0.18, false);
  room.addBox(minX, height - 0.05, minZ, maxX, height + 0.005, maxZ, topCol[0], topCol[1], topCol[2], false);
  room.addBox(minX - 0.045, height - 0.06, minZ, maxX + 0.045, height - 0.03, maxZ + 0.045, trimCol[0], trimCol[1], trimCol[2], true);
  room.addBox(minX + 0.08, 0, minZ + 0.08, maxX - 0.08, height - 0.08, maxZ - 0.08, 0.08, 0.11, 0.16, false);
  const legW = 0.1;
  room.addBox(minX, 0, minZ, minX + legW, height - 0.08, minZ + legW, 0.12, 0.15, 0.21, false);
  room.addBox(maxX - legW, 0, minZ, maxX, height - 0.08, minZ + legW, 0.12, 0.15, 0.21, false);
  room.addBox(minX, 0, maxZ - legW, minX + legW, height - 0.08, maxZ, 0.12, 0.15, 0.21, false);
  room.addBox(maxX - legW, 0, maxZ - legW, maxX, height - 0.08, maxZ, 0.12, 0.15, 0.21, false);
}

function emitWallPillarsAndPanels(room, hw, hd, height, frameCol, accentCol) {
  const corners = [[-hw, -hd], [hw, -hd], [-hw, hd], [hw, hd]];
  for (const [cx, cz] of corners) {
    const px = cx + (cx < 0 ? 0.16 : -0.16);
    const pz = cz + (cz < 0 ? 0.16 : -0.16);
    room.addBox(px - 0.2, 0, pz - 0.2, px + 0.2, height, pz + 0.2, 0.09, 0.11, 0.16, false);
    room.addBox(px - 0.24, 0, pz - 0.24, px + 0.24, 0.22, pz + 0.24, 0.06, 0.08, 0.11, false);
    room.addBox(px - 0.24, height - 0.26, pz - 0.24, px + 0.24, height, pz + 0.24, 0.06, 0.08, 0.11, false);
    room.addBox(px - 0.21, 0.24, pz - 0.21, px + 0.21, height - 0.28, pz + 0.21, accentCol[0] * 0.65, accentCol[1] * 0.65, accentCol[2] * 0.65, true);
    const fx = cx < 0 ? -hw + 0.65 : hw - 0.65;
    const fz = cz < 0 ? -hd + 0.65 : hd - 0.65;
    room.addBox(Math.min(cx, fx), 0.002, Math.min(cz, fz), Math.max(cx, fx), 0.014, Math.max(cz, fz), 0.07, 0.09, 0.13, false);
  }
  for (const zc of [-hd * 0.48, hd * 0.48]) {
    room.addBox(-hw, 0, zc - 0.18, -hw + 0.2, height, zc + 0.18, frameCol[0], frameCol[1], frameCol[2], false);
    room.addBox(-hw, 0.25, zc - 0.04, -hw + 0.21, height - 0.25, zc + 0.04, accentCol[0], accentCol[1], accentCol[2], true);
    room.addBox(hw - 0.2, 0, zc - 0.18, hw, height, zc + 0.18, frameCol[0], frameCol[1], frameCol[2], false);
    room.addBox(hw - 0.21, 0.25, zc - 0.04, hw, height - 0.25, zc + 0.04, accentCol[0], accentCol[1], accentCol[2], true);
  }
  room.addBox(-hw, 1.25, -hd, hw, 1.32, -hd + 0.06, frameCol[0], frameCol[1], frameCol[2], false);
  room.addBox(-hw, 1.25, hd - 0.06, hw, 1.32, hd, frameCol[0], frameCol[1], frameCol[2], false);
  room.addBox(-hw, 1.25, -hd, -hw + 0.06, 1.32, hd, frameCol[0], frameCol[1], frameCol[2], false);
  room.addBox(hw - 0.06, 1.25, -hd, hw, 1.32, hd, frameCol[0], frameCol[1], frameCol[2], false);
}

function emitCeilingTrussesAndPipes(room, hw, hd, height, lightStripX, lightCol) {
  for (const s of [-1, 1]) {
    const lx = s * lightStripX;
    room.addBox(lx - 0.12, height - 0.08, -hd + 0.6, lx + 0.12, height - 0.01, hd - 0.6, lightCol[0], lightCol[1], lightCol[2], true);
    const px1 = lx + s * 0.34;
    const px2 = lx + s * 0.5;
    room.addBox(px1 - 0.045, height - 0.18, -hd + 0.4, px1 + 0.045, height - 0.08, hd - 0.4, 0.12, 0.14, 0.18, false);
    room.addBox(px2 - 0.035, height - 0.15, -hd + 0.4, px2 + 0.035, height - 0.07, hd - 0.4, 0.16, 0.18, 0.22, false);
  }
  for (let i = 0; i < 4; i++) {
    const tz = -hd + ((2 * hd) / 5) * (i + 1);
    room.addBox(-hw + 0.2, height - 0.26, tz - 0.1, hw - 0.2, height - 0.02, tz + 0.1, 0.08, 0.1, 0.14, false);
    room.addBox(-1.1, height - 0.06, tz - 0.65, 1.1, height - 0.01, tz - 0.25, 0.06, 0.08, 0.11, false);
    for (let v = -3; v <= 3; v++) {
      const vx = v * 0.28;
      room.addBox(vx - 0.03, height - 0.08, tz - 0.6, vx + 0.03, height - 0.05, tz - 0.3, 0.14, 0.17, 0.22, false);
    }
  }
}

function emitMonitorWithWireframe(list, cx, cy, cz, yawDeg, pitchDeg, halfW, halfH, glow) {
  emitOrientedBox(list, cx, cy - halfH - 0.08, cz, 0.1, 0.015, 0.08, yawDeg, 0, 0.1, 0.12, 0.16, 1, 0);
  emitOrientedBox(list, cx, cy - halfH * 0.65, cz, 0.025, halfH * 0.45, 0.025, yawDeg, 0, 0.12, 0.14, 0.19, 1, 0);
  emitOrientedBox(list, cx, cy, cz, halfW + 0.03, halfH + 0.03, 0.025, yawDeg, pitchDeg, 0.09, 0.11, 0.16, 1, 0);
  emitOrientedBox(list, cx, cy, cz, halfW, halfH, 0.03, yawDeg, pitchDeg, glow[0] * 0.32, glow[1] * 0.32, glow[2] * 0.32, 1, 1);
  for (let row = -2; row <= 2; row++) {
    const barW = halfW * (0.45 + 0.35 * Math.abs((row + 1) % 2));
    emitOrientedBox(list, cx, cy + row * (halfH * 0.28), cz, barW, 0.008, 0.033, yawDeg, pitchDeg, glow[0], glow[1], glow[2], 1, 1);
  }
}

function emitKeyboardConsole(list, cx, cy, cz, yawDeg, pitchDeg, halfW, halfD, glow) {
  emitOrientedBox(list, cx, cy, cz, halfW, 0.018, halfD, yawDeg, pitchDeg, 0.09, 0.11, 0.16, 1, 0);
  emitOrientedBox(list, cx, cy + 0.016, cz, halfW * 0.86, 0.006, halfD * 0.7, yawDeg, pitchDeg, glow[0] * 0.75, glow[1] * 0.75, glow[2] * 0.75, 1, 1);
  emitOrientedBox(list, cx, cy + 0.022, cz, halfW * 0.8, 0.006, halfD * 0.6, yawDeg, pitchDeg, 0.15, 0.18, 0.24, 1, 0);
}

function emitVialDataCoreRack(list, cx, cy, cz, col) {
  emitBox(list, cx - 0.28, cy, cz - 0.12, cx + 0.28, cy + 0.05, cz + 0.12, 0.08, 0.1, 0.15, 1, 0);
  emitBox(list, cx - 0.28, cy + 0.36, cz - 0.11, cx + 0.28, cy + 0.4, cz + 0.11, 0.08, 0.1, 0.15, 1, 0);
  emitBox(list, cx - 0.27, cy + 0.05, cz - 0.09, cx - 0.23, cy + 0.36, cz + 0.09, 0.11, 0.13, 0.18, 1, 0);
  emitBox(list, cx + 0.23, cy + 0.05, cz - 0.09, cx + 0.27, cy + 0.36, cz + 0.09, 0.11, 0.13, 0.18, 1, 0);
  for (let i = 0; i < 4; i++) {
    const vx = cx - 0.165 + i * 0.11;
    emitBox(list, vx - 0.032, cy + 0.05, cz - 0.032, vx + 0.032, cy + 0.08, cz + 0.032, 0.14, 0.16, 0.22, 1, 0);
    emitBox(list, vx - 0.025, cy + 0.08, cz - 0.025, vx + 0.025, cy + 0.33, cz + 0.025, col[0], col[1], col[2], 1, 1);
    emitBox(list, vx - 0.032, cy + 0.33, cz - 0.032, vx + 0.032, cy + 0.36, cz + 0.032, 0.14, 0.16, 0.22, 1, 0);
  }
}

function emitDesktopHologramProjector(room, cx, cy, cz, holoCol) {
  const oq = room.staticOpaqueVerts;
  emitBox(oq, cx - 0.16, cy, cz - 0.16, cx + 0.16, cy + 0.04, cz + 0.16, 0.09, 0.11, 0.16, 1, 0);
  emitBox(oq, cx - 0.12, cy + 0.04, cz - 0.12, cx + 0.12, cy + 0.065, cz + 0.12, holoCol[0], holoCol[1], holoCol[2], 1, 1);
  room.addTransparentBox(cx - 0.14, cy + 0.065, cz - 0.14, cx + 0.14, cy + 0.44, cz + 0.14, holoCol[0], holoCol[1], holoCol[2], 0.22, true);
  room.animatedProviders.push((verts, t) => {
    const bob = 0.03 * Math.sin(t * 2.8);
    emitOrientedBox(verts, cx, cy + 0.28 + bob, cz, 0.075, 0.075, 0.075, t * 75, 35, holoCol[0], holoCol[1], holoCol[2], 1, 1);
  });
}

function emitContainmentTankWithArtifact(room, cx, cy, cz, holoCol) {
  const oq = room.staticOpaqueVerts;
  const hw = 0.5, hd = 0.45, tankH = 1.08;
  emitBox(oq, cx - hw - 0.04, cy, cz - hd - 0.04, cx + hw + 0.04, cy + 0.14, cz + hd + 0.04, 0.09, 0.12, 0.17, 1, 0);
  emitBox(oq, cx - hw, cy + 0.14, cz - hd, cx + hw, cy + 0.16, cz + hd, holoCol[0] * 0.7, holoCol[1] * 0.7, holoCol[2] * 0.7, 1, 1);
  emitBox(oq, cx - hw - 0.04, cy + tankH - 0.12, cz - hd - 0.04, cx + hw + 0.04, cy + tankH, cz + hd + 0.04, 0.09, 0.12, 0.17, 1, 0);
  emitBox(oq, cx - hw + 0.08, cy + tankH - 0.14, cz - hd + 0.08, cx + hw - 0.08, cy + tankH - 0.12, cz + hd - 0.08, holoCol[0], holoCol[1], holoCol[2], 1, 1);
  for (const [sx, sz] of [[-hw, -hd], [hw, -hd], [-hw, hd], [hw, hd]]) {
    emitBox(oq, cx + sx - 0.045, cy + 0.14, cz + sz - 0.045, cx + sx + 0.045, cy + tankH - 0.12, cz + sz + 0.045, 0.12, 0.15, 0.21, 1, 0);
  }
  room.addTransparentBox(cx - hw + 0.03, cy + 0.16, cz - hd + 0.03, cx + hw - 0.03, cy + tankH - 0.14, cz + hd - 0.03, 0.15, 0.85, 1.0, 0.24, true);
  room.animatedProviders.push((verts, t) => {
    const bob = 0.04 * Math.sin(t * 2.1);
    const cubeY = cy + 0.56 + bob;
    emitOrientedBox(verts, cx, cubeY, cz, 0.16, 0.16, 0.16, t * 55, t * 32, 0.12, 0.96, 1, 1, 1);
    emitOrientedBox(verts, cx, cubeY, cz, 0.22, 0.03, 0.22, -t * 40, 18, 0, 0.72, 0.95, 1, 1);
  });
}

function emitDiagnosticTablet(list, cx, cy, cz, yawDeg, accent) {
  emitOrientedBox(list, cx, cy + 0.015, cz, 0.18, 0.012, 0.13, yawDeg, 8, 0.08, 0.1, 0.14, 1, 0);
  emitOrientedBox(list, cx, cy + 0.025, cz, 0.15, 0.008, 0.1, yawDeg, 8, accent[0] * 0.65, accent[1] * 0.65, accent[2] * 0.65, 1, 1);
}

function emitServerRackBank(room, minX, maxX, minZ, maxZ, facingEast, rackIndex) {
  const oq = room.staticOpaqueVerts;
  const height = 2.95;
  const frontX = facingEast ? maxX : minX;
  const faceDir = facingEast ? 1 : -1;
  emitBox(oq, minX, 0, minZ, maxX, height, maxZ, 0.08, 0.1, 0.14, 1, 0);
  emitBox(oq, minX - 0.04, height - 0.12, minZ - 0.04, maxX + 0.04, height + 0.02, maxZ + 0.04, 0.13, 0.15, 0.2, 1, 0);
  emitBox(oq, minX - 0.04, 0, minZ - 0.04, maxX + 0.04, 0.12, maxZ + 0.04, 0.13, 0.15, 0.2, 1, 0);
  const midZ = (minZ + maxZ) * 0.5;
  emitBox(oq, frontX - 0.05, 0.12, minZ, frontX + 0.04 * faceDir, height - 0.12, minZ + 0.1, 0.15, 0.17, 0.23, 1, 0);
  emitBox(oq, frontX - 0.05, 0.12, midZ - 0.06, frontX + 0.04 * faceDir, height - 0.12, midZ + 0.06, 0.15, 0.17, 0.23, 1, 0);
  emitBox(oq, frontX - 0.05, 0.12, maxZ - 0.1, frontX + 0.04 * faceDir, height - 0.12, maxZ, 0.15, 0.17, 0.23, 1, 0);
  const bays = [[minZ + 0.12, midZ - 0.08], [midZ + 0.08, maxZ - 0.12]];
  for (let b = 0; b < 2; b++) {
    const [bz1, bz2] = bays[b];
    for (let g = 0; g < 3; g++) {
      const gy = 0.18 + g * 0.1;
      emitBox(oq, frontX - 0.01, gy, bz1 + 0.06, frontX + 0.02 * faceDir, gy + 0.04, bz2 - 0.06, 0.16, 0.18, 0.22, 1, 0);
      const tgy = 2.52 + g * 0.1;
      emitBox(oq, frontX - 0.01, tgy, bz1 + 0.06, frontX + 0.02 * faceDir, tgy + 0.04, bz2 - 0.06, 0.16, 0.18, 0.22, 1, 0);
    }
    for (let s = 0; s < 6; s++) {
      const sy = 0.62 + s * 0.3;
      emitBox(oq, frontX - 0.02, sy, bz1 + 0.04, frontX + 0.01 * faceDir, sy + 0.22, bz2 - 0.04, 0.05, 0.06, 0.09, 1, 0);
      emitBox(oq, frontX, sy + 0.08, bz1 + 0.1, frontX + 0.025 * faceDir, sy + 0.13, bz2 - 0.32, 1.0, 0.52, 0.1, 1, 1);
    }
  }
  room.animatedProviders.push((verts, time) => {
    for (let b = 0; b < 2; b++) {
      const bz2 = bays[b][1];
      for (let s = 0; s < 6; s += 2) {
        const sy = 0.62 + s * 0.3;
        const on = Math.sin(time * (3.2 + (rackIndex + b + s) * 0.7) + (rackIndex * 1.9 + s)) > -0.15;
        const r = on ? 1.0 : 0.22;
        const g = on ? (s === 0 ? 0.85 : 0.38) : 0.1;
        const bl = on ? 0.12 : 0.04;
        const lz = bz2 - 0.18;
        emitBox(verts, Math.min(frontX, frontX + 0.03 * faceDir), sy + 0.07, lz - 0.04,
          Math.max(frontX, frontX + 0.03 * faceDir), sy + 0.14, lz + 0.04, r, g, bl, 1, 1);
      }
    }
  });
}

function emitFloorCableTray(room, x1, z1, x2, z2, halfWidth, trimCol) {
  const minX = Math.min(x1, x2) - halfWidth;
  const maxX = Math.max(x1, x2) + halfWidth;
  const minZ = Math.min(z1, z2) - halfWidth;
  const maxZ = Math.max(z1, z2) + halfWidth;
  room.addBox(minX, 0, minZ, maxX, 0.038, maxZ, 0.04, 0.05, 0.07, false);
  room.addBox(minX + halfWidth * 0.55, 0.038, minZ + halfWidth * 0.55, maxX - halfWidth * 0.55, 0.046, maxZ - halfWidth * 0.55, trimCol[0], trimCol[1], trimCol[2], true);
}

function emitDetailedStation(list, st, facing) {
  const sx = st.x, sy = st.y, sz = st.z;
  const active = st.beaconActive;
  let screenCol, beaconCol;
  if (st.locked) {
    screenCol = active ? [0.62, 0.16, 0.14] : [0.32, 0.09, 0.09];
    beaconCol = [1.0, 0.22, 0.18];
  } else if (st.completed) {
    screenCol = active ? [0.16, 0.98, 0.45] : [0.1, 0.56, 0.26];
    beaconCol = [0.2, 1.0, 0.4];
  } else if (st.requiredLevel === 2) {
    screenCol = active ? [1.0, 0.56, 0.12] : [0.55, 0.28, 0.08];
    beaconCol = active ? [1.0, 0.72, 0.22] : [0.75, 0.42, 0.12];
  } else if (st.requiredLevel === 3) {
    screenCol = active ? [0.78, 0.35, 1.0] : [0.38, 0.16, 0.56];
    beaconCol = active ? [0.9, 0.55, 1.0] : [0.55, 0.25, 0.85];
  } else {
    screenCol = active ? [0.1, 0.94, 1.0] : [0.06, 0.45, 0.6];
    beaconCol = active ? [0.18, 0.96, 1.0] : [0.12, 0.6, 0.88];
  }

  if (facing === "WEST_MINUS_X") {
    emitBox(list, sx - 0.38, sy, sz - 0.6, sx + 0.38, sy + 1.02, sz + 0.6, 0.11, 0.13, 0.17, 1, 0);
    emitBox(list, sx - 0.44, sy, sz - 0.65, sx + 0.42, sy + 0.1, sz + 0.65, 0.07, 0.09, 0.12, 1, 0);
    emitBox(list, sx - 0.4, sy + 0.98, sz - 0.62, sx + 0.4, sy + 1.04, sz + 0.62, 0.08, 0.1, 0.14, 1, 0);
    emitOrientedBox(list, sx - 0.32, sy + 1.08, sz, 0.16, 0.03, 0.46, 0, 0, 0.09, 0.11, 0.15, 1, 0);
    emitKeyboardConsole(list, sx - 0.3, sy + 1.11, sz, -90, 16, 0.38, 0.14, beaconCol);
    emitOrientedBox(list, sx + 0.05, sy + 1.46, sz, 0.04, 0.34, 0.3, 0, 0, 0.08, 0.1, 0.14, 1, 0);
    emitOrientedBox(list, sx - 0.01, sy + 1.46, sz, 0.01, 0.28, 0.25, 0, 0, screenCol[0], screenCol[1], screenCol[2], 1, 1);
    emitOrientedBox(list, sx - 0.04, sy + 1.46, sz - 0.48, 0.03, 0.32, 0.22, -26, 0, 0.08, 0.1, 0.14, 1, 0);
    emitOrientedBox(list, sx - 0.08, sy + 1.46, sz - 0.48, 0.01, 0.26, 0.18, -26, 0, screenCol[0] * 0.9, screenCol[1] * 0.9, screenCol[2] * 0.9, 1, 1);
    emitOrientedBox(list, sx - 0.04, sy + 1.46, sz + 0.48, 0.03, 0.32, 0.22, 26, 0, 0.08, 0.1, 0.14, 1, 0);
    emitOrientedBox(list, sx - 0.08, sy + 1.46, sz + 0.48, 0.01, 0.26, 0.18, 26, 0, screenCol[0] * 0.9, screenCol[1] * 0.9, screenCol[2] * 0.9, 1, 1);
    emitBox(list, sx - 0.06, sy + 1.82, sz - 0.16, sx + 0.12, sy + 1.94, sz + 0.16, beaconCol[0], beaconCol[1], beaconCol[2], 1, 1);
  } else {
    emitBox(list, sx - 0.6, sy, sz - 0.4, sx + 0.6, sy + 1.02, sz + 0.36, 0.11, 0.14, 0.2, 1, 0);
    emitBox(list, sx - 0.65, sy, sz - 0.44, sx + 0.65, sy + 0.1, sz + 0.42, 0.07, 0.09, 0.14, 1, 0);
    emitBox(list, sx - 0.62, sy + 0.98, sz - 0.42, sx + 0.62, sy + 1.05, sz + 0.42, 0.08, 0.11, 0.16, 1, 0);
    emitKeyboardConsole(list, sx, sy + 1.08, sz + 0.25, 0, 18, 0.44, 0.14, beaconCol);
    emitBox(list, sx - 0.54, sy + 1.12, sz - 0.3, sx + 0.54, sy + 1.84, sz + 0.12, 0.08, 0.11, 0.16, 1, 0);
    emitBox(list, sx - 0.46, sy + 1.2, sz + 0.11, sx + 0.46, sy + 1.76, sz + 0.14, screenCol[0], screenCol[1], screenCol[2], 1, 1);
    emitBox(list, sx - 0.55, sy + 1.18, sz + 0.1, sx - 0.5, sy + 1.78, sz + 0.14, beaconCol[0], beaconCol[1], beaconCol[2], 1, 1);
    emitBox(list, sx + 0.5, sy + 1.18, sz + 0.1, sx + 0.55, sy + 1.78, sz + 0.14, beaconCol[0], beaconCol[1], beaconCol[2], 1, 1);
    emitBox(list, sx - 0.18, sy + 1.84, sz - 0.14, sx + 0.18, sy + 1.96, sz + 0.06, beaconCol[0], beaconCol[1], beaconCol[2], 1, 1);
  }
}

function emitFirewallHoloShield(verts, cx, cy, cz, timeSec) {
  const bob = 0.06 * Math.sin(timeSec * 2.6);
  const yaw = timeSec * 48;
  const sy = cy + bob;
  emitOrientedBox(verts, cx, sy + 0.14, cz, 0.22, 0.04, 0.04, yaw, 0, 1, 0.58, 0.1, 1, 1);
  emitOrientedBox(verts, cx, sy - 0.04, cz, 0.16, 0.18, 0.03, yaw, 0, 1, 0.45, 0.08, 1, 1);
  emitOrientedBox(verts, cx, sy - 0.18, cz, 0.08, 0.08, 0.035, yaw, 45, 1, 0.72, 0.18, 1, 1);
  emitOrientedBox(verts, cx, sy, cz, 0.07, 0.12, 0.055, yaw, 0, 1, 0.9, 0.45, 1, 1);
}

function emitDoorSignage(list, cx, cy, zPlane, facingPlusZ, text, col) {
  const px = 0.022;
  const charAdvance = px * 6.5;
  const dirX = facingPlusZ ? 1 : -1;
  const startX = cx - text.length * charAdvance * 0.5 * dirX;
  emitBox(list, cx - 1.15, cy - 0.16, zPlane - 0.02, cx + 1.15, cy + 0.16, zPlane + 0.02, 0.04, 0.05, 0.08, 1, 0);
  const zOut = zPlane + (facingPlusZ ? 0.024 : -0.024);
  for (let i = 0; i < text.length; i++) {
    const bits = SIGN_GLYPHS[text[i].toUpperCase()];
    if (!bits) continue;
    const charX = startX + i * charAdvance * dirX;
    for (let r = 0; r < 7; r++) {
      const rowBits = bits[r];
      for (let c = 0; c < 5; c++) {
        if ((rowBits & (1 << (4 - c))) !== 0) {
          const gx = charX + c * px * dirX;
          const gy = cy + (3 - r) * px;
          emitBox(list, Math.min(gx, gx + px * dirX), gy - px * 0.45, zOut - 0.005,
            Math.max(gx, gx + px * dirX), gy + px * 0.45, zOut + 0.005, col[0], col[1], col[2], 1, 1);
        }
      }
    }
  }
}

function emitDetailedSecurityDoor(list, door) {
  const x = door.x, z = door.z;
  const open = door.unlocked, hilite = door.highlighted;
  const led = open
    ? (hilite ? [0.18, 1.0, 0.58] : [0.1, 0.88, 0.45])
    : (hilite ? [1.0, 0.24, 0.22] : [0.88, 0.14, 0.14]);
  const panelCol = open ? [0.13, 0.21, 0.2] : [0.17, 0.14, 0.17];
  const zSign = door.northWallDoor ? 1 : -1;
  const zFace = z + 0.18 * zSign;
  emitBox(list, x - 1.42, 0, z - 0.24, x - 1.12, 3.22, z + 0.24, 0.14, 0.17, 0.22, 1, 0);
  emitBox(list, x + 1.12, 0, z - 0.24, x + 1.42, 3.22, z + 0.24, 0.14, 0.17, 0.22, 1, 0);
  emitBox(list, x - 1.46, 2.82, z - 0.26, x + 1.46, 3.3, z + 0.26, 0.11, 0.14, 0.18, 1, 0);
  emitBox(list, x - 1.12, 0, z - 0.12, x - 0.02, 2.82, z + 0.12, panelCol[0], panelCol[1], panelCol[2], 1, 0);
  emitBox(list, x + 0.02, 0, z - 0.12, x + 1.12, 2.82, z + 0.12, panelCol[0], panelCol[1], panelCol[2], 1, 0);
  emitBox(list, x - 1.05, 1.32, z - 0.15, x + 1.05, 1.44, z + 0.15, 0.1, 0.12, 0.16, 1, 0);
  emitBox(list, x - 1.32, 0.2, zFace - 0.05, x - 1.2, 2.74, zFace + 0.05, led[0], led[1], led[2], 1, 1);
  emitBox(list, x + 1.2, 0.2, zFace - 0.05, x + 1.32, 2.74, zFace + 0.05, led[0], led[1], led[2], 1, 1);
  const signText = open ? (door.northWallDoor ? "EXIT // OPEN" : "RETURN // OPEN") : "EXIT // LOCKED";
  emitDoorSignage(list, x, 3.06, z + 0.27 * zSign, door.northWallDoor, signText, led);
}

export class Room {
  constructor(roomId, displayName, spawnX, spawnY, spawnZ, spawnYaw) {
    this.roomId = roomId;
    this.displayName = displayName;
    this.spawnX = spawnX;
    this.spawnY = spawnY;
    this.spawnZ = spawnZ;
    this.spawnYaw = spawnYaw;
    this.colliders = [];
    this.staticOpaqueVerts = [];
    this.staticTransVerts = [];
    this.roomLights = [];
    this.doors = [];
    this.animatedProviders = [];
    this.missionStation = null;
    this.stationFacing = "SOUTH_PLUS_Z";
  }
  addCollider(box) { this.colliders.push(box); }
  addPointLight(x, y, z, r, g, b, intensity) { this.roomLights.push({ x, y, z, r, g, b, intensity }); }
  addBox(minX, minY, minZ, maxX, maxY, maxZ, r, g, b, emissive) {
    emitBox(this.staticOpaqueVerts, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, 1.0, emissive ? 1.0 : 0.0);
  }
  addTransparentBox(minX, minY, minZ, maxX, maxY, maxZ, r, g, b, alpha, emissive) {
    emitBox(this.staticTransVerts, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, alpha, emissive ? 1.0 : 0.0);
  }
  addSolidProp(minX, minY, minZ, maxX, maxY, maxZ, r, g, b) {
    this.addBox(minX, minY, minZ, maxX, maxY, maxZ, r, g, b, false);
    this.colliders.push(new AABB(minX, minY, minZ, maxX, maxY, maxZ));
  }
  setMissionStation(station, facing) {
    this.missionStation = station;
    this.stationFacing = facing;
    if (station) this.colliders.push(station.collider);
  }
  addSecurityDoor(door) {
    this.doors.push(door);
    this.colliders.push(door.collider);
  }
  collides(box) {
    for (const c of this.colliders) if (box.intersects(c)) return true;
    return false;
  }
  resolveMovement(curX, curY, curZ, dx, dz, hw = 0.35, h = 1.8) {
    let newX = curX + dx;
    if (this.collides(AABB.fromFoot(newX, curY, curZ, hw, h))) newX = curX;
    let newZ = curZ + dz;
    if (this.collides(AABB.fromFoot(newX, curY, newZ, hw, h))) newZ = curZ;
    return [newX, curY, newZ];
  }
  buildGeometry() {
    const list = this.staticOpaqueVerts.slice();
    if (this.missionStation) emitDetailedStation(list, this.missionStation, this.stationFacing);
    for (const d of this.doors) emitDetailedSecurityDoor(list, d);
    return new Float32Array(list);
  }
  buildTransparentGeometry() {
    return new Float32Array(this.staticTransVerts);
  }
  buildAnimatedGeometry(timeSec) {
    if (!this.animatedProviders.length) return null;
    const dyn = [];
    for (const p of this.animatedProviders) p(dyn, timeSec);
    return new Float32Array(dyn);
  }
}

function buildShell(room, hw, hd, height, floorRgb, ceilRgb, wallRgb, trimRgb) {
  room.addBox(-hw, -0.2, -hd, hw, 0, hd, floorRgb[0], floorRgb[1], floorRgb[2], false);
  room.addBox(-hw, height, -hd, hw, height + 0.2, hd, ceilRgb[0], ceilRgb[1], ceilRgb[2], false);
  room.addSolidProp(-hw - 0.5, 0, -hd - 0.5, hw + 0.5, height, -hd, wallRgb[0], wallRgb[1], wallRgb[2]);
  room.addSolidProp(-hw - 0.5, 0, hd, hw + 0.5, height, hd + 0.5, wallRgb[0], wallRgb[1], wallRgb[2]);
  room.addSolidProp(-hw - 0.5, 0, -hd, -hw, height, hd, wallRgb[0] * 0.92, wallRgb[1] * 0.92, wallRgb[2] * 0.92);
  room.addSolidProp(hw, 0, -hd, hw + 0.5, height, hd, wallRgb[0] * 0.96, wallRgb[1] * 0.96, wallRgb[2] * 0.96);
  room.addBox(-hw + 0.02, 0.04, -hd + 0.01, hw - 0.02, 0.1, -hd + 0.03, trimRgb[0], trimRgb[1], trimRgb[2], true);
  room.addBox(-hw + 0.02, 0.04, hd - 0.03, hw - 0.02, 0.1, hd - 0.01, trimRgb[0], trimRgb[1], trimRgb[2], true);
  room.addBox(-hw + 0.01, 0.04, -hd + 0.02, -hw + 0.03, 0.1, hd - 0.02, trimRgb[0], trimRgb[1], trimRgb[2], true);
  room.addBox(hw - 0.03, 0.04, -hd + 0.02, hw - 0.01, 0.1, hd - 0.02, trimRgb[0], trimRgb[1], trimRgb[2], true);
}

export class WorldManager {
  constructor() {
    this.rooms = {};
    this.buildCyberLab();
    this.buildServerRoom();
    this.buildDigitalVault();
    this.resetToStartRoom();
  }
  resetToStartRoom() { this.activeRoom = this.rooms.CYBER_LAB; }
  spawnCameraAtActiveRoom(cam) {
    cam.x = this.activeRoom.spawnX;
    cam.y = this.activeRoom.spawnY;
    cam.z = this.activeRoom.spawnZ;
    cam.yaw = this.activeRoom.spawnYaw;
    cam.pitch = 0;
  }

  buildCyberLab() {
    const lab = new Room("CYBER_LAB", "CYBER LAB", 0, 1.6, 3.5, -90);
    const cyan = [0.06, 0.88, 1.0], trimDark = [0.09, 0.12, 0.17];
    buildShell(lab, 6, 6, 4, [0.11, 0.16, 0.22], [0.07, 0.09, 0.14], [0.18, 0.25, 0.34], cyan);
    emitWallPillarsAndPanels(lab, 6, 6, 4, trimDark, cyan);
    emitCeilingTrussesAndPipes(lab, 6, 6, 4, 3.45, cyan);

    emitFramedDesk(lab, -5.2, -3.4, -1.6, 1.6, 0.86, [0.13, 0.18, 0.25], cyan);
    lab.addCollider(new AABB(-5.24, 0, -1.64, -3.36, 2.05, 1.64));
    emitContainmentTankWithArtifact(lab, -4.3, 0.86, 0, cyan);
    emitDiagnosticTablet(lab.staticOpaqueVerts, -4.1, 0.865, 1.05, -65, cyan);
    emitDiagnosticTablet(lab.staticOpaqueVerts, -4.45, 0.865, -1.02, -110, cyan);
    lab.addPointLight(-3.8, 1.75, 0, 0.1, 0.88, 1, 0.9);

    emitFramedDesk(lab, 3.6, 5.2, -0.8, 2.4, 0.86, [0.13, 0.18, 0.25], cyan);
    lab.addCollider(new AABB(3.56, 0, -0.84, 5.24, 1.85, 2.44));
    emitMonitorWithWireframe(lab.staticOpaqueVerts, 4.48, 1.24, 0.42, -74, 0, 0.26, 0.17, cyan);
    emitMonitorWithWireframe(lab.staticOpaqueVerts, 4.48, 1.24, 1.02, -106, 0, 0.26, 0.17, cyan);
    emitKeyboardConsole(lab.staticOpaqueVerts, 3.96, 0.88, 0.72, -90, 10, 0.3, 0.12, cyan);
    emitVialDataCoreRack(lab.staticOpaqueVerts, 4.45, 0.865, -0.36, cyan);
    emitDesktopHologramProjector(lab, 4.25, 0.865, 1.92, cyan);
    lab.addPointLight(3.7, 1.65, 0.8, 0.1, 0.86, 1, 0.85);

    lab.addSolidProp(-5.55, 0, -5.55, -4.15, 2.25, -4.35, 0.13, 0.17, 0.24);
    lab.addBox(-5.57, 2.2, -5.57, -4.13, 2.28, -4.33, 0.07, 0.09, 0.13, false);
    lab.addBox(-4.2, 0.4, -4.34, -4.14, 1.95, -4.31, cyan[0], cyan[1], cyan[2], true);

    lab.setMissionStation(new MissionStation("CYBER_LAB_TERMINAL", "CYBER LAB TERMINAL — PHISHING HUNTER", 1, -2.3, 0, -3.0, 0.6, 0.4, 1.8, 2.5), "SOUTH_PLUS_Z");
    lab.addSecurityDoor(new SecurityDoor("DOOR_LAB_TO_SERVER", "SECURITY DOOR -> SERVER ROOM", "SERVER_ROOM", "SERVER ROOM", 1, 0, 0, -5.84, 1.35, 0.25, 3.1, true, 0, 1.6, 6.0, -90));
    this.rooms.CYBER_LAB = lab;
  }

  buildServerRoom() {
    const srv = new Room("SERVER_ROOM", "SERVER ROOM", 0, 1.6, 6.0, -90);
    const amber = [1.0, 0.56, 0.12], trimDark = [0.09, 0.1, 0.14];
    buildShell(srv, 7, 8, 4, [0.09, 0.1, 0.14], [0.06, 0.07, 0.1], [0.14, 0.16, 0.22], amber);
    emitWallPillarsAndPanels(srv, 7, 8, 4, trimDark, amber);
    emitCeilingTrussesAndPipes(srv, 7, 8, 4, 1.45, amber);
    const zPairs = [-5.6, -2.0, 1.2, 4.8];
    let rackIdx = 0;
    for (let i = 0; i < zPairs.length; i += 2) {
      const zMin = zPairs[i], zMax = zPairs[i + 1];
      srv.addCollider(new AABB(-5.25, 0, zMin - 0.04, -3.55, 2.98, zMax + 0.04));
      emitServerRackBank(srv, -5.2, -3.6, zMin, zMax, true, rackIdx++);
      srv.addCollider(new AABB(3.55, 0, zMin - 0.04, 5.25, 2.98, zMax + 0.04));
      emitServerRackBank(srv, 3.6, 5.2, zMin, zMax, false, rackIdx++);
    }
    srv.addPointLight(-3.1, 1.8, -3.8, 1, 0.54, 0.12, 0.85);
    srv.addPointLight(-3.1, 1.8, 3.0, 1, 0.54, 0.12, 0.75);
    srv.addPointLight(3.1, 1.8, 3.0, 1, 0.54, 0.12, 0.75);
    emitFloorCableTray(srv, -3.6, -3.4, 0.8, -3.4, 0.11, amber);
    emitFloorCableTray(srv, 0.8, -3.4, 0.8, -0.4, 0.11, amber);
    emitFloorCableTray(srv, 0.8, -0.4, 1.8, -0.4, 0.11, amber);
    emitFloorCableTray(srv, 3.6, -3.2, 2.4, -3.2, 0.11, amber);
    emitFloorCableTray(srv, 2.4, -3.2, 2.4, -0.4, 0.11, amber);
    emitFloorCableTray(srv, 3.6, 2.4, 2.4, 2.4, 0.11, amber);
    emitFloorCableTray(srv, 2.4, -0.4, 2.4, 2.4, 0.11, amber);

    const sx = 2.2, sz = -0.4;
    srv.addBox(sx - 0.82, 0.005, sz - 1.02, sx + 0.72, 0.02, sz - 0.94, amber[0], amber[1], amber[2], true);
    srv.addBox(sx - 0.82, 0.005, sz + 0.94, sx + 0.72, 0.02, sz + 1.02, amber[0], amber[1], amber[2], true);
    srv.addBox(sx - 0.82, 0.005, sz - 1.02, sx - 0.74, 0.02, sz + 1.02, amber[0], amber[1], amber[2], true);
    srv.addBox(sx + 0.64, 0.005, sz - 1.02, sx + 0.72, 0.02, sz + 1.02, amber[0], amber[1], amber[2], true);
    srv.setMissionStation(new MissionStation("FIREWALL_CONTROL_STATION", "FIREWALL CONTROL STATION — FIREWALL DEFENDER", 2, sx, 0, sz, 0.45, 0.65, 1.85, 2.5), "WEST_MINUS_X");
    srv.animatedProviders.push((verts, t) => emitFirewallHoloShield(verts, sx - 0.05, 2.3, sz, t));
    srv.addSecurityDoor(new SecurityDoor("DOOR_SERVER_TO_LAB", "SECURITY DOOR -> CYBER LAB", "CYBER_LAB", "CYBER LAB", 1, 0, 0, 7.84, 1.35, 0.25, 3.1, false, 0, 1.6, -4.0, 90));
    srv.addSecurityDoor(new SecurityDoor("DOOR_SERVER_TO_VAULT", "SECURITY DOOR -> DIGITAL VAULT", "DIGITAL_VAULT", "DIGITAL VAULT", 2, 0, 0, -7.84, 1.35, 0.25, 3.1, true, 0, 1.6, 5.0, -90));
    this.rooms.SERVER_ROOM = srv;
  }

  buildDigitalVault() {
    const vault = new Room("DIGITAL_VAULT", "DIGITAL VAULT", 0, 1.6, 5.0, -90);
    const gold = [0.92, 0.74, 0.22], violet = [0.78, 0.35, 1.0];
    buildShell(vault, 7, 7, 4.5, [0.1, 0.09, 0.15], [0.06, 0.05, 0.1], [0.15, 0.13, 0.22], gold);
    emitWallPillarsAndPanels(vault, 7, 7, 4.5, [0.1, 0.09, 0.16], violet);
    emitCeilingTrussesAndPipes(vault, 7, 7, 4.5, 2.85, violet);
    for (const [px, pz] of [[-4.2, -4.2], [4.2, -4.2], [-4.2, 3.8], [4.2, 3.8]]) {
      vault.addSolidProp(px - 0.5, 0, pz - 0.5, px + 0.5, 4.5, pz + 0.5, 0.13, 0.12, 0.19);
      vault.addBox(px - 0.55, 0.28, pz - 0.55, px + 0.55, 0.44, pz + 0.55, gold[0], gold[1], gold[2], true);
      vault.addBox(px - 0.55, 4.05, pz - 0.55, px + 0.55, 4.22, pz + 0.55, violet[0], violet[1], violet[2], true);
    }
    vault.addBox(-2, 0, -3.2, 2, 0.18, -0.6, 0.18, 0.15, 0.28, false);
    vault.addBox(-2.03, 0.16, -3.23, 2.03, 0.21, -0.57, gold[0], gold[1], gold[2], true);
    vault.addSolidProp(-1.8, 0, -3.6, 1.8, 2.8, -2.9, 0.12, 0.1, 0.2);
    vault.addPointLight(-2.6, 2.4, 0, violet[0], violet[1], violet[2], 0.75);
    vault.addPointLight(2.6, 2.4, 0, violet[0], violet[1], violet[2], 0.75);
    vault.setMissionStation(new MissionStation("DIGITAL_VAULT_TERMINAL", "DIGITAL VAULT TERMINAL — ENCRYPTION MASTER", 3, 0, 0, -1.6, 0.6, 0.4, 1.8, 2.5), "SOUTH_PLUS_Z");
    vault.addSecurityDoor(new SecurityDoor("DOOR_VAULT_TO_SERVER", "SECURITY DOOR -> SERVER ROOM", "SERVER_ROOM", "SERVER ROOM", 2, 0, 0, 6.84, 1.35, 0.25, 3.1, false, 0, 1.6, -5.8, 90));
    this.rooms.DIGITAL_VAULT = vault;
  }

  syncProgression(gm) {
    let changed = false;
    for (const room of Object.values(this.rooms)) {
      const st = room.missionStation;
      if (st) {
        const shouldLock = !gm.canAccessStation(st.id);
        const shouldComp = gm.isStationCompleted(st.id);
        if (st.locked !== shouldLock || st.completed !== shouldComp) {
          st.locked = shouldLock;
          st.completed = shouldComp;
          changed = true;
        }
      }
      for (const door of room.doors) {
        const unlock =
          door.requiredClearedLevel === 1 ? gm.level1Completed :
          door.requiredClearedLevel === 2 ? gm.level2Completed :
          door.requiredClearedLevel === 3 ? gm.level3Completed : false;
        if (door.unlocked !== unlock) {
          door.unlocked = unlock;
          changed = true;
        }
      }
    }
    return changed;
  }

  transitionThroughDoor(door, camera, interactionSystem) {
    if (!door || !door.unlocked) return false;
    const nextRoom = this.rooms[door.targetRoomId];
    if (!nextRoom) return false;
    this.activeRoom = nextRoom;
    camera.x = door.destX;
    camera.y = door.destY;
    camera.z = door.destZ;
    camera.yaw = door.destYaw;
    camera.pitch = 0;
    interactionSystem.registerRoom(nextRoom);
    return true;
  }
}

export class InteractionSystem {
  constructor() {
    this.stations = [];
    this.doors = [];
    this.activeCandidate = null;
    this.activeDoor = null;
  }
  registerRoom(room) {
    this.stations = room && room.missionStation ? [room.missionStation] : [];
    this.doors = room ? room.doors.slice() : [];
    this.activeCandidate = null;
    this.activeDoor = null;
  }
  update(px, pz, fwdX, fwdZ) {
    let bestSt = null, bestDoor = null, bestDistSq = Infinity;
    for (const st of this.stations) {
      if (st.isPlayerInRange(px, pz)) {
        const toX = st.x - px, toZ = st.z - pz;
        const d2 = toX * toX + toZ * toZ;
        const d = Math.sqrt(d2) || 0.0001;
        const dot = fwdX * (toX / d) + fwdZ * (toZ / d);
        if (dot > 0.3 && d2 < bestDistSq) { bestDistSq = d2; bestSt = st; bestDoor = null; }
      }
    }
    for (const door of this.doors) {
      if (door.isPlayerInRange(px, pz)) {
        const toX = door.x - px, toZ = door.z - pz;
        const d2 = toX * toX + toZ * toZ;
        const d = Math.sqrt(d2) || 0.0001;
        const dot = fwdX * (toX / d) + fwdZ * (toZ / d);
        if (dot > 0.3 && d2 < bestDistSq) { bestDistSq = d2; bestSt = null; bestDoor = door; }
      }
    }
    this.activeCandidate = bestSt;
    this.activeDoor = bestDoor;
    for (const st of this.stations) st.beaconActive = st === bestSt;
    for (const d of this.doors) d.highlighted = d === bestDoor;
  }
  getActivePromptText() {
    if (this.activeCandidate) {
      const st = this.activeCandidate;
      if (st.locked) return `[LOCKED] COMPLETE LEVEL ${Math.max(1, st.requiredLevel - 1)} TO UNLOCK`;
      if (st.completed) return `[SPACE] REPLAY: ${st.title} (CLEARED)`;
      return `[SPACE] INTERACT: ${st.title}`;
    }
    if (this.activeDoor) {
      const d = this.activeDoor;
      if (!d.unlocked) return `[LOCKED] COMPLETE LEVEL ${d.requiredClearedLevel} TO OPEN DOOR`;
      return `[SPACE] ENTER ${d.targetDisplayName}`;
    }
    return "";
  }
  isTargetLocked() {
    if (this.activeCandidate) return this.activeCandidate.locked;
    if (this.activeDoor) return !this.activeDoor.unlocked;
    return false;
  }
  isTargetPositive() {
    if (this.activeCandidate) return this.activeCandidate.completed;
    if (this.activeDoor) return this.activeDoor.unlocked;
    return false;
  }
}

const VS_SRC = `#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec4 aColor;
layout(location = 3) in float aEmissive;
uniform mat4 uMVP;
out vec3 vWorldPos;
out vec3 vNormal;
out vec4 vColor;
out float vEmissive;
void main() {
  vWorldPos = aPos;
  vNormal = aNormal;
  vColor = aColor;
  vEmissive = aEmissive;
  gl_Position = uMVP * vec4(aPos, 1.0);
}`;

const FS_SRC = `#version 300 es
precision highp float;
#define MAX_LIGHTS 8
in vec3 vWorldPos;
in vec3 vNormal;
in vec4 vColor;
in float vEmissive;
uniform vec3 uCamPos;
uniform int uNumLights;
uniform vec3 uLightPos[MAX_LIGHTS];
uniform vec3 uLightColor[MAX_LIGHTS];
uniform float uLightIntensity[MAX_LIGHTS];
out vec4 FragColor;
void main() {
  if (vEmissive > 0.5) {
    FragColor = vec4(clamp(vColor.rgb * 1.18, 0.0, 1.0), vColor.a);
    return;
  }
  vec3 N = normalize(vNormal);
  vec3 baseColor = vColor.rgb;
  if (N.y > 0.85 && vWorldPos.y < 0.08) {
    vec2 grid = abs(fract(vWorldPos.xz * 0.5 - 0.5) - 0.5) / 0.5;
    float edge = step(0.955, max(grid.x, grid.y));
    vec2 checker = floor(vWorldPos.xz * 0.5);
    float alt = mod(checker.x + checker.y, 2.0);
    baseColor *= (0.93 + 0.09 * alt);
    baseColor = mix(baseColor, baseColor * 0.55, edge);
  } else if (abs(N.y) < 0.35 && vWorldPos.y > 0.15) {
    float hLine = step(0.965, 1.0 - abs(fract(vWorldPos.y * 0.5) - 0.5) * 2.0);
    float vCoord = abs(N.x) > 0.5 ? vWorldPos.z : vWorldPos.x;
    float vLine = step(0.972, 1.0 - abs(fract(vCoord * 0.5) - 0.5) * 2.0);
    baseColor = mix(baseColor, baseColor * 0.68, max(hLine, vLine) * 0.65);
  }
  vec3 V = normalize(uCamPos - vWorldPos);
  vec3 dirL = normalize(vec3(0.28, 0.90, 0.34));
  float dirDiff = max(dot(N, dirL), 0.0);
  vec3 dirH = normalize(dirL + V);
  float dirSpec = pow(max(dot(N, dirH), 0.0), 28.0) * 0.16;
  vec3 lit = baseColor * (0.24 + 0.58 * dirDiff) + vec3(dirSpec);
  for (int i = 0; i < MAX_LIGHTS; i++) {
    if (i >= uNumLights) break;
    vec3 toLight = uLightPos[i] - vWorldPos;
    float dist = length(toLight);
    vec3 L = toLight / max(dist, 0.001);
    float diff = max(dot(N, L), 0.0);
    vec3 H = normalize(L + V);
    float spec = pow(max(dot(N, H), 0.0), 32.0) * 0.18;
    float atten = 1.0 / (1.0 + 0.22 * dist + 0.11 * dist * dist);
    lit += (baseColor * diff + vec3(spec)) * uLightColor[i] * (atten * uLightIntensity[i]);
  }
  FragColor = vec4(clamp(lit, 0.0, 1.0), vColor.a);
}`;

function compileShader(gl, type, src) {
  const s = gl.createShader(type);
  gl.shaderSource(s, src);
  gl.compileShader(s);
  if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) {
    throw new Error(gl.getShaderInfoLog(s) || "Shader compile error");
  }
  return s;
}

export class SceneRenderer {
  constructor(gl) {
    this.gl = gl;
    const vs = compileShader(gl, gl.VERTEX_SHADER, VS_SRC);
    const fs = compileShader(gl, gl.FRAGMENT_SHADER, FS_SRC);
    this.prog = gl.createProgram();
    gl.attachShader(this.prog, vs);
    gl.attachShader(this.prog, fs);
    gl.linkProgram(this.prog);
    gl.deleteShader(vs);
    gl.deleteShader(fs);

    this.uMVP = gl.getUniformLocation(this.prog, "uMVP");
    this.uCamPos = gl.getUniformLocation(this.prog, "uCamPos");
    this.uNumLights = gl.getUniformLocation(this.prog, "uNumLights");
    this.uLightPos = Array.from({ length: 8 }, (_, i) => gl.getUniformLocation(this.prog, `uLightPos[${i}]`));
    this.uLightColor = Array.from({ length: 8 }, (_, i) => gl.getUniformLocation(this.prog, `uLightColor[${i}]`));
    this.uLightIntensity = Array.from({ length: 8 }, (_, i) => gl.getUniformLocation(this.prog, `uLightIntensity[${i}]`));

    this.opaque = this.createMesh();
    this.trans = this.createMesh();
    this.anim = this.createMesh();
  }

  createMesh() {
    const gl = this.gl;
    const vao = gl.createVertexArray();
    const vbo = gl.createBuffer();
    gl.bindVertexArray(vao);
    gl.bindBuffer(gl.ARRAY_BUFFER, vbo);
    const stride = 11 * 4;
    gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 3, gl.FLOAT, false, stride, 0);
    gl.enableVertexAttribArray(1); gl.vertexAttribPointer(1, 3, gl.FLOAT, false, stride, 3 * 4);
    gl.enableVertexAttribArray(2); gl.vertexAttribPointer(2, 4, gl.FLOAT, false, stride, 6 * 4);
    gl.enableVertexAttribArray(3); gl.vertexAttribPointer(3, 1, gl.FLOAT, false, stride, 10 * 4);
    gl.bindVertexArray(null);
    return { vao, vbo, count: 0 };
  }

  uploadMesh(mesh, data, usage) {
    const gl = this.gl;
    if (!data || data.length === 0) { mesh.count = 0; return; }
    gl.bindBuffer(gl.ARRAY_BUFFER, mesh.vbo);
    gl.bufferData(gl.ARRAY_BUFFER, data, usage);
    mesh.count = (data.length / 11) | 0;
  }

  uploadRoom(room) {
    this.uploadMesh(this.opaque, room.buildGeometry(), this.gl.STATIC_DRAW);
    this.uploadMesh(this.trans, room.buildTransparentGeometry(), this.gl.STATIC_DRAW);
  }

  render(mvp, camX, camY, camZ, room, timeSec) {
    const gl = this.gl;
    gl.useProgram(this.prog);
    gl.uniformMatrix4fv(this.uMVP, false, mvp);
    gl.uniform3f(this.uCamPos, camX, camY, camZ);

    const lights = room.roomLights;
    const n = Math.min(lights.length, 8);
    gl.uniform1i(this.uNumLights, n);
    for (let i = 0; i < n; i++) {
      const l = lights[i];
      gl.uniform3f(this.uLightPos[i], l.x, l.y, l.z);
      gl.uniform3f(this.uLightColor[i], l.r, l.g, l.b);
      gl.uniform1f(this.uLightIntensity[i], l.intensity);
    }

    if (this.opaque.count > 0) {
      gl.bindVertexArray(this.opaque.vao);
      gl.drawArrays(gl.TRIANGLES, 0, this.opaque.count);
    }

    const animData = room.buildAnimatedGeometry(timeSec);
    if (animData && animData.length > 0) {
      this.uploadMesh(this.anim, animData, gl.DYNAMIC_DRAW);
      gl.bindVertexArray(this.anim.vao);
      gl.drawArrays(gl.TRIANGLES, 0, this.anim.count);
    }

    if (this.trans.count > 0) {
      gl.enable(gl.BLEND);
      gl.blendFunc(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA);
      gl.depthMask(false);
      gl.bindVertexArray(this.trans.vao);
      gl.drawArrays(gl.TRIANGLES, 0, this.trans.count);
      gl.depthMask(true);
      gl.disable(gl.BLEND);
    }
    gl.bindVertexArray(null);
  }
}

export function computeMVP(width, height, camera) {
  const aspect = Math.max(width, 1) / Math.max(height, 1);
  const tanHalf = Math.tan((70 * 0.5) * DEG2RAD);
  const near = 0.1, far = 100.0;
  const proj = new Float32Array(16);
  proj[0] = 1 / (aspect * tanHalf);
  proj[5] = 1 / tanHalf;
  proj[10] = -(far + near) / (far - near);
  proj[11] = -1;
  proj[14] = -(2 * far * near) / (far - near);

  const fwd = camera.getForward();
  const rgt = camera.getRight();
  const upX = rgt[1] * fwd[2] - rgt[2] * fwd[1];
  const upY = rgt[2] * fwd[0] - rgt[0] * fwd[2];
  const upZ = rgt[0] * fwd[1] - rgt[1] * fwd[0];

  const view = new Float32Array([
    rgt[0], upX, -fwd[0], 0,
    rgt[1], upY, -fwd[1], 0,
    rgt[2], upZ, -fwd[2], 0,
    -(rgt[0] * camera.x + rgt[1] * camera.y + rgt[2] * camera.z),
    -(upX * camera.x + upY * camera.y + upZ * camera.z),
    fwd[0] * camera.x + fwd[1] * camera.y + fwd[2] * camera.z,
    1,
  ]);

  const mvp = new Float32Array(16);
  for (let row = 0; row < 4; row++) {
    for (let col = 0; col < 4; col++) {
      mvp[col * 4 + row] =
        proj[row] * view[col * 4] +
        proj[4 + row] * view[col * 4 + 1] +
        proj[8 + row] * view[col * 4 + 2] +
        proj[12 + row] * view[col * 4 + 3];
    }
  }
  return mvp;
}

export function projectToScreen(mvp, wx, wy, wz, width, height) {
  const cx = mvp[0] * wx + mvp[4] * wy + mvp[8] * wz + mvp[12];
  const cy = mvp[1] * wx + mvp[5] * wy + mvp[9] * wz + mvp[13];
  const cw = mvp[3] * wx + mvp[7] * wy + mvp[11] * wz + mvp[15];
  if (cw <= 0.05) return null;
  const ndcX = cx / cw;
  const ndcY = cy / cw;
  return {
    x: (ndcX * 0.5 + 0.5) * width,
    y: (0.5 - ndcY * 0.5) * height,
    inView: ndcX >= -0.92 && ndcX <= 0.92 && ndcY >= -0.85 && ndcY <= 0.85,
  };
}

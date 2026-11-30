package com.cyberquest.world;

import com.cyberquest.interaction.MissionStation;

import java.util.List;

/**
 * Modular 3D architectural and cyberpunk prop geometry builder.
 * Emits beveled dark-metallic frames, angled consoles, server rack cabinets,
 * specimen data-core vials, hologram projectors, containment tanks, glowing signage,
 * and animated rotating/blinking cyber props in pure OpenGL vertex arrays.
 */
public final class CyberPropBuilder {
    private CyberPropBuilder() {}

    // ---------------------------------------------------------
    // CORE GEOMETRY PRIMITIVES (11-FLOAT INTERLEAVED VERTICES)
    // ---------------------------------------------------------
    public static void emitBox(List<Float> list,
                               float minX, float minY, float minZ,
                               float maxX, float maxY, float maxZ,
                               float r, float g, float b, float alpha, float emissive) {
        emitQuad(list, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ,
                0, 0, 1, r, g, b, alpha, emissive);
        emitQuad(list, maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ,
                0, 0, -1, r, g, b, alpha, emissive);
        emitQuad(list, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, minX, maxY, minZ,
                0, 1, 0, r, g, b, alpha, emissive);
        emitQuad(list, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ,
                0, -1, 0, r, g, b, alpha, emissive);
        emitQuad(list, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ,
                -1, 0, 0, r, g, b, alpha, emissive);
        emitQuad(list, maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ,
                1, 0, 0, r, g, b, alpha, emissive);
    }

    /**
     * Emits an arbitrarily rotated rectangular box around its center (cx, cy, cz) using Y-then-X Euler angles.
     */
    public static void emitOrientedBox(List<Float> list,
                                       float cx, float cy, float cz,
                                       float hx, float hy, float hz,
                                       float yawDeg, float pitchDeg,
                                       float r, float g, float b, float alpha, float emissive) {
        double yr = Math.toRadians(yawDeg);
        double pr = Math.toRadians(pitchDeg);
        float cosY = (float) Math.cos(yr), sinY = (float) Math.sin(yr);
        float cosP = (float) Math.cos(pr), sinP = (float) Math.sin(pr);

        float[][] corners = {
                {-hx, -hy,  hz}, { hx, -hy,  hz}, { hx,  hy,  hz}, {-hx,  hy,  hz}, // front (+Z)
                {-hx, -hy, -hz}, { hx, -hy, -hz}, { hx,  hy, -hz}, {-hx,  hy, -hz}  // back (-Z)
        };
        float[][] xformed = new float[8][3];
        for (int i = 0; i < 8; i++) {
            float lx = corners[i][0], ly = corners[i][1], lz = corners[i][2];
            // Pitch around X
            float py = ly * cosP - lz * sinP;
            float pz = ly * sinP + lz * cosP;
            // Yaw around Y
            float wx = lx * cosY + pz * sinY;
            float wz = -lx * sinY + pz * cosY;
            xformed[i][0] = cx + wx;
            xformed[i][1] = cy + py;
            xformed[i][2] = cz + wz;
        }

        int[][] faces = {
                {0, 1, 2, 3}, {5, 4, 7, 6}, {3, 2, 6, 7},
                {4, 5, 1, 0}, {4, 0, 3, 7}, {1, 5, 6, 2}
        };
        float[][] faceNormals = {
                {0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}, {-1, 0, 0}, {1, 0, 0}
        };
        for (int f = 0; f < 6; f++) {
            float nx = faceNormals[f][0], ny = faceNormals[f][1], nz = faceNormals[f][2];
            float py = ny * cosP - nz * sinP;
            float pz = ny * sinP + nz * cosP;
            float rnx = nx * cosY + pz * sinY;
            float rnz = -nx * sinY + pz * cosY;

            float[] p0 = xformed[faces[f][0]];
            float[] p1 = xformed[faces[f][1]];
            float[] p2 = xformed[faces[f][2]];
            float[] p3 = xformed[faces[f][3]];
            emitQuad(list,
                    p0[0], p0[1], p0[2], p1[0], p1[1], p1[2],
                    p2[0], p2[1], p2[2], p3[0], p3[1], p3[2],
                    rnx, py, rnz, r, g, b, alpha, emissive);
        }
    }

    public static void emitQuad(List<Float> list,
                                float x1, float y1, float z1, float x2, float y2, float z2,
                                float x3, float y3, float z3, float x4, float y4, float z4,
                                float nx, float ny, float nz,
                                float r, float g, float b, float alpha, float emissive) {
        emitVertex(list, x1, y1, z1, nx, ny, nz, r, g, b, alpha, emissive);
        emitVertex(list, x2, y2, z2, nx, ny, nz, r, g, b, alpha, emissive);
        emitVertex(list, x3, y3, z3, nx, ny, nz, r, g, b, alpha, emissive);

        emitVertex(list, x1, y1, z1, nx, ny, nz, r, g, b, alpha, emissive);
        emitVertex(list, x3, y3, z3, nx, ny, nz, r, g, b, alpha, emissive);
        emitVertex(list, x4, y4, z4, nx, ny, nz, r, g, b, alpha, emissive);
    }

    private static void emitVertex(List<Float> list,
                                   float x, float y, float z,
                                   float nx, float ny, float nz,
                                   float r, float g, float b, float alpha, float emissive) {
        list.add(x); list.add(y); list.add(z);
        list.add(nx); list.add(ny); list.add(nz);
        list.add(Math.min(1.0f, Math.max(0.0f, r)));
        list.add(Math.min(1.0f, Math.max(0.0f, g)));
        list.add(Math.min(1.0f, Math.max(0.0f, b)));
        list.add(alpha);
        list.add(emissive);
    }

    // ---------------------------------------------------------
    // ARCHITECTURAL SHELL, BEVELS, PILLARS & CONDUITS
    // ---------------------------------------------------------
    public static void emitFramedDesk(Room room, float minX, float maxX, float minZ, float maxZ, float height,
                                      float[] topCol, float[] trimCol) {
        // Dark steel bevel tabletop overhang
        room.addBox(minX - 0.04f, height - 0.08f, minZ - 0.04f, maxX + 0.04f, height, maxZ + 0.04f,
                0.10f, 0.13f, 0.18f, false);
        room.addBox(minX, height - 0.05f, minZ, maxX, height + 0.005f, maxZ, topCol[0], topCol[1], topCol[2], false);
        // Emissive front/inner lip edge trim
        room.addBox(minX - 0.045f, height - 0.06f, minZ, maxX + 0.045f, height - 0.03f, maxZ + 0.045f,
                trimCol[0], trimCol[1], trimCol[2], true);
        // Desk cabinet body & corner legs
        room.addBox(minX + 0.08f, 0.0f, minZ + 0.08f, maxX - 0.08f, height - 0.08f, maxZ - 0.08f,
                0.08f, 0.11f, 0.16f, false);
        float legW = 0.10f;
        room.addBox(minX, 0.0f, minZ, minX + legW, height - 0.08f, minZ + legW, 0.12f, 0.15f, 0.21f, false);
        room.addBox(maxX - legW, 0.0f, minZ, maxX, height - 0.08f, minZ + legW, 0.12f, 0.15f, 0.21f, false);
        room.addBox(minX, 0.0f, maxZ - legW, minX + legW, height - 0.08f, maxZ, 0.12f, 0.15f, 0.21f, false);
        room.addBox(maxX - legW, 0.0f, maxZ - legW, maxX, height - 0.08f, maxZ, 0.12f, 0.15f, 0.21f, false);
    }

    public static void emitWallPillarsAndPanels(Room room, float hw, float hd, float height,
                                                 float[] frameCol, float[] accentCol) {
        // Corner structural pillars with top/bottom dark metallic collars
        float[][] corners = {{-hw, -hd}, {hw, -hd}, {-hw, hd}, {hw, hd}};
        for (float[] c : corners) {
            float px = c[0] + (c[0] < 0 ? 0.16f : -0.16f);
            float pz = c[1] + (c[1] < 0 ? 0.16f : -0.16f);
            room.addBox(px - 0.20f, 0.0f, pz - 0.20f, px + 0.20f, height, pz + 0.20f, 0.09f, 0.11f, 0.16f, false);
            room.addBox(px - 0.24f, 0.0f, pz - 0.24f, px + 0.24f, 0.22f, pz + 0.24f, 0.06f, 0.08f, 0.11f, false);
            room.addBox(px - 0.24f, height - 0.26f, pz - 0.24f, px + 0.24f, height, pz + 0.24f, 0.06f, 0.08f, 0.11f, false);
            room.addBox(px - 0.21f, 0.24f, pz - 0.21f, px + 0.21f, height - 0.28f, pz + 0.21f, accentCol[0] * 0.65f, accentCol[1] * 0.65f, accentCol[2] * 0.65f, true);
        }

        // Mid-wall vertical columns on East & West walls
        float[] zCols = {-hd * 0.48f, hd * 0.48f};
        for (float zc : zCols) {
            // West column
            room.addBox(-hw, 0.0f, zc - 0.18f, -hw + 0.20f, height, zc + 0.18f, frameCol[0], frameCol[1], frameCol[2], false);
            room.addBox(-hw, 0.25f, zc - 0.04f, -hw + 0.21f, height - 0.25f, zc + 0.04f, accentCol[0], accentCol[1], accentCol[2], true);
            // East column
            room.addBox(hw - 0.20f, 0.0f, zc - 0.18f, hw, height, zc + 0.18f, frameCol[0], frameCol[1], frameCol[2], false);
            room.addBox(hw - 0.21f, 0.25f, zc - 0.04f, hw, height - 0.25f, zc + 0.04f, accentCol[0], accentCol[1], accentCol[2], true);
        }

        // Wall horizontal dado/bevel trim panels
        room.addBox(-hw, 1.25f, -hd, hw, 1.32f, -hd + 0.06f, frameCol[0], frameCol[1], frameCol[2], false);
        room.addBox(-hw, 1.25f, hd - 0.06f, hw, 1.32f, hd, frameCol[0], frameCol[1], frameCol[2], false);
        room.addBox(-hw, 1.25f, -hd, -hw + 0.06f, 1.32f, hd, frameCol[0], frameCol[1], frameCol[2], false);
        room.addBox(hw - 0.06f, 1.25f, -hd, hw, 1.32f, hd, frameCol[0], frameCol[1], frameCol[2], false);

        // Floor corner metal plates
        for (float[] c : corners) {
            float fx = c[0] < 0 ? -hw + 0.65f : hw - 0.65f;
            float fz = c[1] < 0 ? -hd + 0.65f : hd - 0.65f;
            room.addBox(Math.min(c[0], fx), 0.002f, Math.min(c[1], fz), Math.max(c[0], fx), 0.014f, Math.max(c[1], fz),
                    0.07f, 0.09f, 0.13f, false);
        }
    }

    public static void emitCeilingTrussesAndPipes(Room room, float hw, float hd, float height,
                                                  float lightStripX, float[] lightCol) {
        // Parallel overhead pipes/conduits running beside the light strips
        for (int s = -1; s <= 1; s += 2) {
            float lx = s * lightStripX;
            room.addBox(lx - 0.12f, height - 0.08f, -hd + 0.6f, lx + 0.12f, height - 0.01f, hd - 0.6f, lightCol[0], lightCol[1], lightCol[2], true);
            // Parallel dark steel conduit pipe outer & inner
            float px1 = lx + s * 0.34f;
            float px2 = lx + s * 0.50f;
            room.addBox(px1 - 0.045f, height - 0.18f, -hd + 0.4f, px1 + 0.045f, height - 0.08f, hd - 0.4f, 0.12f, 0.14f, 0.18f, false);
            room.addBox(px2 - 0.035f, height - 0.15f, -hd + 0.4f, px2 + 0.035f, height - 0.07f, hd - 0.4f, 0.16f, 0.18f, 0.22f, false);
        }

        // Cross ceiling trusses spanning West <-> East
        int numTrusses = 4;
        for (int i = 0; i < numTrusses; i++) {
            float tz = -hd + (2.0f * hd / (numTrusses + 1)) * (i + 1);
            room.addBox(-hw + 0.2f, height - 0.26f, tz - 0.10f, hw - 0.2f, height - 0.02f, tz + 0.10f, 0.08f, 0.10f, 0.14f, false);
            // Central ceiling vent louver panel between trusses
            room.addBox(-1.1f, height - 0.06f, tz - 0.65f, 1.1f, height - 0.01f, tz - 0.25f, 0.06f, 0.08f, 0.11f, false);
            for (int v = -3; v <= 3; v++) {
                float vx = v * 0.28f;
                room.addBox(vx - 0.03f, height - 0.08f, tz - 0.60f, vx + 0.03f, height - 0.05f, tz - 0.30f, 0.14f, 0.17f, 0.22f, false);
            }
        }
    }

    // ---------------------------------------------------------
    // SECTOR 01: CYBER LAB TABLE PROPS
    // ---------------------------------------------------------
    public static void emitMonitorWithWireframe(List<Float> list, float cx, float cy, float cz,
                                                float yawDeg, float pitchDeg,
                                                float halfW, float halfH, float[] screenGlow) {
        // Metallic stand post & base
        emitOrientedBox(list, cx, cy - halfH - 0.08f, cz, 0.10f, 0.015f, 0.08f, yawDeg, 0.0f, 0.10f, 0.12f, 0.16f, 1.0f, 0.0f);
        emitOrientedBox(list, cx, cy - halfH * 0.65f, cz, 0.025f, halfH * 0.45f, 0.025f, yawDeg, 0.0f, 0.12f, 0.14f, 0.19f, 1.0f, 0.0f);
        // Dark beveled monitor chassis
        emitOrientedBox(list, cx, cy, cz, halfW + 0.03f, halfH + 0.03f, 0.025f, yawDeg, pitchDeg, 0.09f, 0.11f, 0.16f, 1.0f, 0.0f);
        // Recessed glowing screen background
        emitOrientedBox(list, cx, cy, cz, halfW, halfH, 0.030f, yawDeg, pitchDeg,
                screenGlow[0] * 0.32f, screenGlow[1] * 0.32f, screenGlow[2] * 0.32f, 1.0f, 1.0f);
        // Glowing cyan wireframe bars / waveform lines on screen front
        for (int row = -2; row <= 2; row++) {
            float barW = halfW * (0.45f + 0.35f * Math.abs((row + 1) % 2));
            emitOrientedBox(list, cx, cy + row * (halfH * 0.28f), cz, barW, 0.008f, 0.033f,
                    yawDeg, pitchDeg, screenGlow[0], screenGlow[1], screenGlow[2], 1.0f, 1.0f);
        }
    }

    public static void emitKeyboardConsole(List<Float> list, float cx, float cy, float cz,
                                           float yawDeg, float pitchDeg,
                                           float halfW, float halfD, float[] backlightCol) {
        emitOrientedBox(list, cx, cy, cz, halfW, 0.018f, halfD, yawDeg, pitchDeg, 0.09f, 0.11f, 0.16f, 1.0f, 0.0f);
        emitOrientedBox(list, cx, cy + 0.016f, cz, halfW * 0.86f, 0.006f, halfD * 0.70f, yawDeg, pitchDeg,
                backlightCol[0] * 0.75f, backlightCol[1] * 0.75f, backlightCol[2] * 0.75f, 1.0f, 1.0f);
        emitOrientedBox(list, cx, cy + 0.022f, cz, halfW * 0.80f, 0.006f, halfD * 0.60f, yawDeg, pitchDeg,
                0.15f, 0.18f, 0.24f, 1.0f, 0.0f);
    }

    public static void emitVialDataCoreRack(List<Float> list, float cx, float cy, float cz, float[] coreCol) {
        // Rack chassis base & top bridge
        emitBox(list, cx - 0.28f, cy, cz - 0.12f, cx + 0.28f, cy + 0.05f, cz + 0.12f, 0.08f, 0.10f, 0.15f, 1.0f, 0.0f);
        emitBox(list, cx - 0.28f, cy + 0.36f, cz - 0.11f, cx + 0.28f, cy + 0.40f, cz + 0.11f, 0.08f, 0.10f, 0.15f, 1.0f, 0.0f);
        emitBox(list, cx - 0.27f, cy + 0.05f, cz - 0.09f, cx - 0.23f, cy + 0.36f, cz + 0.09f, 0.11f, 0.13f, 0.18f, 1.0f, 0.0f);
        emitBox(list, cx + 0.23f, cy + 0.05f, cz - 0.09f, cx + 0.27f, cy + 0.36f, cz + 0.09f, 0.11f, 0.13f, 0.18f, 1.0f, 0.0f);

        // 4 glowing cyan specimen vials / data cores
        for (int i = 0; i < 4; i++) {
            float vx = cx - 0.165f + i * 0.11f;
            emitBox(list, vx - 0.032f, cy + 0.05f, cz - 0.032f, vx + 0.032f, cy + 0.08f, cz + 0.032f, 0.14f, 0.16f, 0.22f, 1.0f, 0.0f);
            emitBox(list, vx - 0.025f, cy + 0.08f, cz - 0.025f, vx + 0.025f, cy + 0.33f, cz + 0.025f,
                    coreCol[0], coreCol[1], coreCol[2], 1.0f, 1.0f);
            emitBox(list, vx - 0.032f, cy + 0.33f, cz - 0.032f, vx + 0.032f, cy + 0.36f, cz + 0.032f, 0.14f, 0.16f, 0.22f, 1.0f, 0.0f);
        }
    }

    public static void emitDesktopHologramProjector(Room room, float cx, float cy, float cz, float[] holoCol) {
        List<Float> opaque = room.getOpaqueVertexList();
        // Metallic emitter base + glowing ring
        emitBox(opaque, cx - 0.16f, cy, cz - 0.16f, cx + 0.16f, cy + 0.04f, cz + 0.16f, 0.09f, 0.11f, 0.16f, 1.0f, 0.0f);
        emitBox(opaque, cx - 0.12f, cy + 0.04f, cz - 0.12f, cx + 0.12f, cy + 0.065f, cz + 0.12f, holoCol[0], holoCol[1], holoCol[2], 1.0f, 1.0f);
        // Translucent hologram beam cone
        room.addTransparentBox(cx - 0.14f, cy + 0.065f, cz - 0.14f, cx + 0.14f, cy + 0.44f, cz + 0.14f,
                holoCol[0], holoCol[1], holoCol[2], 0.22f, true);
        // Animated rotating wireframe artifact above emitter
        room.addAnimatedProvider((verts, t) -> {
            float yaw = t * 75.0f;
            float bob = 0.03f * (float) Math.sin(t * 2.8f);
            emitOrientedBox(verts, cx, cy + 0.28f + bob, cz, 0.075f, 0.075f, 0.075f,
                    yaw, 35.0f, holoCol[0], holoCol[1], holoCol[2], 1.0f, 1.0f);
        });
    }

    public static void emitContainmentTankWithArtifact(Room room, float cx, float cy, float cz, float[] holoCol) {
        List<Float> opaque = room.getOpaqueVertexList();
        float hw = 0.50f, hd = 0.45f, tankH = 1.08f;

        // Metallic containment plinth base & top cap
        emitBox(opaque, cx - hw - 0.04f, cy, cz - hd - 0.04f, cx + hw + 0.04f, cy + 0.14f, cz + hd + 0.04f, 0.09f, 0.12f, 0.17f, 1.0f, 0.0f);
        emitBox(opaque, cx - hw, cy + 0.14f, cz - hd, cx + hw, cy + 0.16f, cz + hd, holoCol[0] * 0.7f, holoCol[1] * 0.7f, holoCol[2] * 0.7f, 1.0f, 1.0f);

        emitBox(opaque, cx - hw - 0.04f, cy + tankH - 0.12f, cz - hd - 0.04f, cx + hw + 0.04f, cy + tankH, cz + hd + 0.04f, 0.09f, 0.12f, 0.17f, 1.0f, 0.0f);
        emitBox(opaque, cx - hw + 0.08f, cy + tankH - 0.14f, cz - hd + 0.08f, cx + hw - 0.08f, cy + tankH - 0.12f, cz + hd - 0.08f, holoCol[0], holoCol[1], holoCol[2], 1.0f, 1.0f);

        // Four corner metallic structural frame struts
        float[][] struts = {{-hw, -hd}, {hw, -hd}, {-hw, hd}, {hw, hd}};
        for (float[] s : struts) {
            emitBox(opaque, cx + s[0] - 0.045f, cy + 0.14f, cz + s[1] - 0.045f,
                    cx + s[0] + 0.045f, cy + tankH - 0.12f, cz + s[1] + 0.045f, 0.12f, 0.15f, 0.21f, 1.0f, 0.0f);
        }

        // Translucent cyan containment glass panes
        room.addTransparentBox(cx - hw + 0.03f, cy + 0.16f, cz - hd + 0.03f,
                cx + hw - 0.03f, cy + tankH - 0.14f, cz + hd - 0.03f,
                0.15f, 0.85f, 1.00f, 0.24f, true);

        // Animated rotating glowing cyan cube/artifact inside the containment tank
        room.addAnimatedProvider((verts, t) -> {
            float bob = 0.04f * (float) Math.sin(t * 2.1f);
            float cubeY = cy + 0.56f + bob;
            emitOrientedBox(verts, cx, cubeY, cz, 0.16f, 0.16f, 0.16f,
                    t * 55.0f, t * 32.0f, 0.12f, 0.96f, 1.0f, 1.0f, 1.0f);
            emitOrientedBox(verts, cx, cubeY, cz, 0.22f, 0.03f, 0.22f,
                    -t * 40.0f, 18.0f, 0.0f, 0.72f, 0.95f, 1.0f, 1.0f);
        });
    }

    public static void emitDiagnosticTablet(List<Float> list, float cx, float cy, float cz, float yawDeg, float[] accent) {
        emitOrientedBox(list, cx, cy + 0.015f, cz, 0.18f, 0.012f, 0.13f, yawDeg, 8.0f, 0.08f, 0.10f, 0.14f, 1.0f, 0.0f);
        emitOrientedBox(list, cx, cy + 0.025f, cz, 0.15f, 0.008f, 0.10f, yawDeg, 8.0f,
                accent[0] * 0.65f, accent[1] * 0.65f, accent[2] * 0.65f, 1.0f, 1.0f);
    }

    // ---------------------------------------------------------
    // SECTOR 02: SERVER ROOM RACKS & FLOOR CABLES
    // ---------------------------------------------------------
    public static void emitServerRackBank(Room room, float minX, float maxX, float minZ, float maxZ,
                                          boolean facingEast, int rackIndex) {
        List<Float> opaque = room.getOpaqueVertexList();
        float height = 2.95f;
        float frontX = facingEast ? maxX : minX;
        float faceDir = facingEast ? 1.0f : -1.0f;

        // Dark metallic cabinet outer housing + beveled corner posts
        emitBox(opaque, minX, 0.0f, minZ, maxX, height, maxZ, 0.08f, 0.10f, 0.14f, 1.0f, 0.0f);
        emitBox(opaque, minX - 0.04f, height - 0.12f, minZ - 0.04f, maxX + 0.04f, height + 0.02f, maxZ + 0.04f, 0.13f, 0.15f, 0.20f, 1.0f, 0.0f);
        emitBox(opaque, minX - 0.04f, 0.0f, minZ - 0.04f, maxX + 0.04f, 0.12f, maxZ + 0.04f, 0.13f, 0.15f, 0.20f, 1.0f, 0.0f);

        // Front frame pillars dividing rack into 2 server columns
        float midZ = (minZ + maxZ) * 0.5f;
        emitBox(opaque, frontX - 0.05f, 0.12f, minZ, frontX + 0.04f * faceDir, height - 0.12f, minZ + 0.10f, 0.15f, 0.17f, 0.23f, 1.0f, 0.0f);
        emitBox(opaque, frontX - 0.05f, 0.12f, midZ - 0.06f, frontX + 0.04f * faceDir, height - 0.12f, midZ + 0.06f, 0.15f, 0.17f, 0.23f, 1.0f, 0.0f);
        emitBox(opaque, frontX - 0.05f, 0.12f, maxZ - 0.10f, frontX + 0.04f * faceDir, height - 0.12f, maxZ, 0.15f, 0.17f, 0.23f, 1.0f, 0.0f);

        // Two server bays: West/North column and South column
        float[][] bays = {{minZ + 0.12f, midZ - 0.08f}, {midZ + 0.08f, maxZ - 0.12f}};
        for (int b = 0; b < 2; b++) {
            float bz1 = bays[b][0], bz2 = bays[b][1];
            // Bottom & top ventilation grilles
            for (int g = 0; g < 3; g++) {
                float gy = 0.18f + g * 0.10f;
                emitBox(opaque, frontX - 0.01f, gy, bz1 + 0.06f, frontX + 0.02f * faceDir, gy + 0.04f, bz2 - 0.06f, 0.16f, 0.18f, 0.22f, 1.0f, 0.0f);
                float tgy = 2.52f + g * 0.10f;
                emitBox(opaque, frontX - 0.01f, tgy, bz1 + 0.06f, frontX + 0.02f * faceDir, tgy + 0.04f, bz2 - 0.06f, 0.16f, 0.18f, 0.22f, 1.0f, 0.0f);
            }

            // 6 recessed server blades with glowing amber blade slots
            for (int s = 0; s < 6; s++) {
                float sy = 0.62f + s * 0.30f;
                emitBox(opaque, frontX - 0.02f, sy, bz1 + 0.04f, frontX + 0.01f * faceDir, sy + 0.22f, bz2 - 0.04f, 0.05f, 0.06f, 0.09f, 1.0f, 0.0f);
                emitBox(opaque, frontX, sy + 0.08f, bz1 + 0.10f, frontX + 0.025f * faceDir, sy + 0.13f, bz2 - 0.32f, 1.0f, 0.52f, 0.10f, 1.0f, 1.0f);
            }
        }

        // Animated blinking status indicator LEDs per rack bay
        final int seed = rackIndex;
        room.addAnimatedProvider((verts, time) -> {
            for (int b = 0; b < 2; b++) {
                float bz2 = bays[b][1];
                for (int s = 0; s < 6; s += 2) {
                    float sy = 0.62f + s * 0.30f;
                    double phase = Math.sin(time * (3.2 + (seed + b + s) * 0.7) + (seed * 1.9 + s));
                    boolean on = phase > -0.15;
                    float r = on ? 1.0f : 0.22f;
                    float g = on ? (s == 0 ? 0.85f : 0.38f) : 0.10f;
                    float bl = on ? 0.12f : 0.04f;
                    float lz = bz2 - 0.18f;
                    emitBox(verts, Math.min(frontX, frontX + 0.03f * faceDir), sy + 0.07f, lz - 0.04f,
                            Math.max(frontX, frontX + 0.03f * faceDir), sy + 0.14f, lz + 0.04f, r, g, bl, 1.0f, 1.0f);
                }
            }
        });
    }

    public static void emitFloorCableTray(Room room, float x1, float z1, float x2, float z2, float halfWidth, float[] trimCol) {
        float minX = Math.min(x1, x2) - halfWidth;
        float maxX = Math.max(x1, x2) + halfWidth;
        float minZ = Math.min(z1, z2) - halfWidth;
        float maxZ = Math.max(z1, z2) + halfWidth;
        room.addBox(minX, 0.0f, minZ, maxX, 0.038f, maxZ, 0.04f, 0.05f, 0.07f, false);
        room.addBox(minX + halfWidth * 0.55f, 0.038f, minZ + halfWidth * 0.55f,
                maxX - halfWidth * 0.55f, 0.046f, maxZ - halfWidth * 0.55f, trimCol[0], trimCol[1], trimCol[2], true);
    }

    // ---------------------------------------------------------
    // DETAILED MISSION TERMINALS & DOOR SIGNAGE
    // ---------------------------------------------------------
    public static void emitDetailedStation(List<Float> list, MissionStation st, Room.StationFacing facing) {
        float sx = st.getX(), sy = st.getY(), sz = st.getZ();
        boolean active = st.isBeaconActive();

        float[] screenCol;
        float[] beaconCol;
        if (st.isLocked()) {
            screenCol = active ? new float[]{0.62f, 0.16f, 0.14f} : new float[]{0.32f, 0.09f, 0.09f};
            beaconCol = new float[]{1.0f, 0.22f, 0.18f};
        } else if (st.isCompleted()) {
            screenCol = active ? new float[]{0.16f, 0.98f, 0.45f} : new float[]{0.10f, 0.56f, 0.26f};
            beaconCol = new float[]{0.20f, 1.0f, 0.40f};
        } else if (st.getRequiredLevel() == 2) {
            screenCol = active ? new float[]{1.0f, 0.56f, 0.12f} : new float[]{0.55f, 0.28f, 0.08f};
            beaconCol = active ? new float[]{1.0f, 0.72f, 0.22f} : new float[]{0.75f, 0.42f, 0.12f};
        } else if (st.getRequiredLevel() == 3) {
            screenCol = active ? new float[]{0.78f, 0.35f, 1.0f} : new float[]{0.38f, 0.16f, 0.56f};
            beaconCol = active ? new float[]{0.90f, 0.55f, 1.0f} : new float[]{0.55f, 0.25f, 0.85f};
        } else {
            screenCol = active ? new float[]{0.10f, 0.94f, 1.0f} : new float[]{0.06f, 0.45f, 0.60f};
            beaconCol = active ? new float[]{0.18f, 0.96f, 1.0f} : new float[]{0.12f, 0.60f, 0.88f};
        }

        if (facing == Room.StationFacing.WEST_MINUS_X) {
            // Sector 02 Firewall Station: dual-screen curved console facing -X
            emitBox(list, sx - 0.38f, sy, sz - 0.60f, sx + 0.38f, sy + 1.02f, sz + 0.60f, 0.11f, 0.13f, 0.17f, 1.0f, 0.0f);
            // Dark beveled base collar & glowing trim
            emitBox(list, sx - 0.44f, sy, sz - 0.65f, sx + 0.42f, sy + 0.10f, sz + 0.65f, 0.07f, 0.09f, 0.12f, 1.0f, 0.0f);
            emitBox(list, sx - 0.40f, sy + 0.98f, sz - 0.62f, sx + 0.40f, sy + 1.04f, sz + 0.62f, 0.08f, 0.10f, 0.14f, 1.0f, 0.0f);
            // Angled front keyboard console deck facing -X
            emitOrientedBox(list, sx - 0.32f, sy + 1.08f, sz, 0.16f, 0.03f, 0.46f, 0.0f, 0.0f, 0.09f, 0.11f, 0.15f, 1.0f, 0.0f);
            emitKeyboardConsole(list, sx - 0.30f, sy + 1.11f, sz, -90.0f, 16.0f, 0.38f, 0.14f, beaconCol);

            // Central screen + North/South angled curved wing screens
            emitOrientedBox(list, sx + 0.05f, sy + 1.46f, sz, 0.04f, 0.34f, 0.30f, 0.0f, 0.0f, 0.08f, 0.10f, 0.14f, 1.0f, 0.0f);
            emitOrientedBox(list, sx - 0.01f, sy + 1.46f, sz, 0.01f, 0.28f, 0.25f, 0.0f, 0.0f, screenCol[0], screenCol[1], screenCol[2], 1.0f, 1.0f);
            // North curved wing (-Z, angled inward toward -X)
            emitOrientedBox(list, sx - 0.04f, sy + 1.46f, sz - 0.48f, 0.03f, 0.32f, 0.22f, -26.0f, 0.0f, 0.08f, 0.10f, 0.14f, 1.0f, 0.0f);
            emitOrientedBox(list, sx - 0.08f, sy + 1.46f, sz - 0.48f, 0.01f, 0.26f, 0.18f, -26.0f, 0.0f, screenCol[0] * 0.9f, screenCol[1] * 0.9f, screenCol[2] * 0.9f, 1.0f, 1.0f);
            // South curved wing (+Z, angled inward toward -X)
            emitOrientedBox(list, sx - 0.04f, sy + 1.46f, sz + 0.48f, 0.03f, 0.32f, 0.22f, 26.0f, 0.0f, 0.08f, 0.10f, 0.14f, 1.0f, 0.0f);
            emitOrientedBox(list, sx - 0.08f, sy + 1.46f, sz + 0.48f, 0.01f, 0.26f, 0.18f, 26.0f, 0.0f, screenCol[0] * 0.9f, screenCol[1] * 0.9f, screenCol[2] * 0.9f, 1.0f, 1.0f);

            emitBox(list, sx - 0.06f, sy + 1.82f, sz - 0.16f, sx + 0.12f, sy + 1.94f, sz + 0.16f, beaconCol[0], beaconCol[1], beaconCol[2], 1.0f, 1.0f);
        } else {
            // Standard North-facing (+Z) Console with metallic bevels + angled keyboard tray
            emitBox(list, sx - 0.60f, sy, sz - 0.40f, sx + 0.60f, sy + 1.02f, sz + 0.36f, 0.11f, 0.14f, 0.20f, 1.0f, 0.0f);
            emitBox(list, sx - 0.65f, sy, sz - 0.44f, sx + 0.65f, sy + 0.10f, sz + 0.42f, 0.07f, 0.09f, 0.14f, 1.0f, 0.0f);
            emitBox(list, sx - 0.62f, sy + 0.98f, sz - 0.42f, sx + 0.62f, sy + 1.05f, sz + 0.42f, 0.08f, 0.11f, 0.16f, 1.0f, 0.0f);

            // Sloped keyboard console deck facing +Z
            emitKeyboardConsole(list, sx, sy + 1.08f, sz + 0.25f, 0.0f, 18.0f, 0.44f, 0.14f, beaconCol);

            // Beveled screen frame + glowing display + side trim strips
            emitBox(list, sx - 0.54f, sy + 1.12f, sz - 0.30f, sx + 0.54f, sy + 1.84f, sz + 0.12f, 0.08f, 0.11f, 0.16f, 1.0f, 0.0f);
            emitBox(list, sx - 0.46f, sy + 1.20f, sz + 0.11f, sx + 0.46f, sy + 1.76f, sz + 0.14f, screenCol[0], screenCol[1], screenCol[2], 1.0f, 1.0f);
            emitBox(list, sx - 0.55f, sy + 1.18f, sz + 0.10f, sx - 0.50f, sy + 1.78f, sz + 0.14f, beaconCol[0], beaconCol[1], beaconCol[2], 1.0f, 1.0f);
            emitBox(list, sx + 0.50f, sy + 1.18f, sz + 0.10f, sx + 0.55f, sy + 1.78f, sz + 0.14f, beaconCol[0], beaconCol[1], beaconCol[2], 1.0f, 1.0f);
            emitBox(list, sx - 0.18f, sy + 1.84f, sz - 0.14f, sx + 0.18f, sy + 1.96f, sz + 0.06f, beaconCol[0], beaconCol[1], beaconCol[2], 1.0f, 1.0f);
        }
    }

    public static void emitFirewallHoloShield(List<Float> verts, float cx, float cy, float cz, float timeSec) {
        float bob = 0.06f * (float) Math.sin(timeSec * 2.6f);
        float yaw = timeSec * 48.0f;
        float sy = cy + bob;
        // Glowing outer shield chevron bars & inner core diamond
        emitOrientedBox(verts, cx, sy + 0.14f, cz, 0.22f, 0.04f, 0.04f, yaw, 0.0f, 1.0f, 0.58f, 0.10f, 1.0f, 1.0f);
        emitOrientedBox(verts, cx, sy - 0.04f, cz, 0.16f, 0.18f, 0.03f, yaw, 0.0f, 1.0f, 0.45f, 0.08f, 1.0f, 1.0f);
        emitOrientedBox(verts, cx, sy - 0.18f, cz, 0.08f, 0.08f, 0.035f, yaw, 45.0f, 1.0f, 0.72f, 0.18f, 1.0f, 1.0f);
        emitOrientedBox(verts, cx, sy, cz, 0.07f, 0.12f, 0.055f, yaw, 0.0f, 1.0f, 0.90f, 0.45f, 1.0f, 1.0f);
    }

    public static void emitDetailedSecurityDoor(List<Float> list, SecurityDoor door) {
        float x = door.getX();
        float z = door.getZ();
        boolean open = door.isUnlocked();
        boolean hilite = door.isHighlighted();

        float[] led = open
                ? (hilite ? new float[]{0.18f, 1.0f, 0.58f} : new float[]{0.10f, 0.88f, 0.45f})
                : (hilite ? new float[]{1.0f, 0.24f, 0.22f} : new float[]{0.88f, 0.14f, 0.14f});
        float[] panelCol = open ? new float[]{0.13f, 0.21f, 0.20f} : new float[]{0.17f, 0.14f, 0.17f};

        float zSign = door.isNorthWallDoor() ? 1.0f : -1.0f;
        float zFace = z + 0.18f * zSign;

        // Heavy beveled steel frame posts & lintel
        emitBox(list, x - 1.42f, 0.0f, z - 0.24f, x - 1.12f, 3.22f, z + 0.24f, 0.14f, 0.17f, 0.22f, 1.0f, 0.0f);
        emitBox(list, x + 1.12f, 0.0f, z - 0.24f, x + 1.42f, 3.22f, z + 0.24f, 0.14f, 0.17f, 0.22f, 1.0f, 0.0f);
        emitBox(list, x - 1.46f, 2.82f, z - 0.26f, x + 1.46f, 3.30f, z + 0.26f, 0.11f, 0.14f, 0.18f, 1.0f, 0.0f);

        // Bulkhead split leaves + armored center seam & horizontal crossbars
        emitBox(list, x - 1.12f, 0.0f, z - 0.12f, x - 0.02f, 2.82f, z + 0.12f, panelCol[0], panelCol[1], panelCol[2], 1.0f, 0.0f);
        emitBox(list, x + 0.02f, 0.0f, z - 0.12f, x + 1.12f, 2.82f, z + 0.12f, panelCol[0], panelCol[1], panelCol[2], 1.0f, 0.0f);
        emitBox(list, x - 1.05f, 1.32f, z - 0.15f, x + 1.05f, 1.44f, z + 0.15f, 0.10f, 0.12f, 0.16f, 1.0f, 0.0f);

        // Vertical neon status light strips framing both sides of the door
        emitBox(list, x - 1.32f, 0.20f, zFace - 0.05f, x - 1.20f, 2.74f, zFace + 0.05f, led[0], led[1], led[2], 1.0f, 1.0f);
        emitBox(list, x + 1.20f, 0.20f, zFace - 0.05f, x + 1.32f, 2.74f, zFace + 0.05f, led[0], led[1], led[2], 1.0f, 1.0f);

        // Overhead glowing status signboard ("EXIT // LOCKED" or "EXIT // OPEN")
        String signText = open ? (door.isNorthWallDoor() ? "EXIT // OPEN" : "RETURN // OPEN")
                               : "EXIT // LOCKED";
        emitDoorSignage(list, x, 3.06f, z + 0.27f * zSign, door.isNorthWallDoor(), signText, led);
    }

    /**
     * Emits crisp 3D pixel-grid neon signage onto the door transom plate without needing font files.
     */
    private static void emitDoorSignage(List<Float> list, float cx, float cy, float zPlane,
                                        boolean facingPlusZ, String text, float[] col) {
        float px = 0.022f;
        float charAdvance = px * 6.5f;
        float totalW = text.length() * charAdvance;
        float dirX = facingPlusZ ? 1.0f : -1.0f;
        float startX = cx - (totalW * 0.5f) * dirX;

        // Signboard dark backdrop plate
        emitBox(list, cx - 1.15f, cy - 0.16f, zPlane - 0.02f, cx + 1.15f, cy + 0.16f, zPlane + 0.02f,
                0.04f, 0.05f, 0.08f, 1.0f, 0.0f);

        float zOut = zPlane + (facingPlusZ ? 0.024f : -0.024f);
        for (int i = 0; i < text.length(); i++) {
            byte[] bits = getSignGlyph(text.charAt(i));
            float charX = startX + i * charAdvance * dirX;
            for (int r = 0; r < 7; r++) {
                byte rowBits = bits[r];
                for (int c = 0; c < 5; c++) {
                    if ((rowBits & (1 << (4 - c))) != 0) {
                        float gx = charX + c * px * dirX;
                        float gy = cy + (3 - r) * px;
                        emitBox(list,
                                Math.min(gx, gx + px * dirX), gy - px * 0.45f, zOut - 0.005f,
                                Math.max(gx, gx + px * dirX), gy + px * 0.45f, zOut + 0.005f,
                                col[0], col[1], col[2], 1.0f, 1.0f);
                    }
                }
            }
        }
    }

    private static byte[] getSignGlyph(char c) {
        return switch (Character.toUpperCase(c)) {
            case 'A' -> new byte[]{0x0E, 0x11, 0x11, 0x1F, 0x11, 0x11, 0x11};
            case 'B' -> new byte[]{0x1E, 0x11, 0x11, 0x1E, 0x11, 0x11, 0x1E};
            case 'C' -> new byte[]{0x0E, 0x11, 0x10, 0x10, 0x10, 0x11, 0x0E};
            case 'D' -> new byte[]{0x1C, 0x12, 0x11, 0x11, 0x11, 0x12, 0x1C};
            case 'E' -> new byte[]{0x1F, 0x10, 0x10, 0x1E, 0x10, 0x10, 0x1F};
            case 'I' -> new byte[]{0x0E, 0x04, 0x04, 0x04, 0x04, 0x04, 0x0E};
            case 'K' -> new byte[]{0x11, 0x12, 0x14, 0x18, 0x14, 0x12, 0x11};
            case 'L' -> new byte[]{0x10, 0x10, 0x10, 0x10, 0x10, 0x10, 0x1F};
            case 'N' -> new byte[]{0x11, 0x19, 0x15, 0x13, 0x11, 0x11, 0x11};
            case 'O' -> new byte[]{0x0E, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E};
            case 'P' -> new byte[]{0x1E, 0x11, 0x11, 0x1E, 0x10, 0x10, 0x10};
            case 'R' -> new byte[]{0x1E, 0x11, 0x11, 0x1E, 0x14, 0x12, 0x11};
            case 'T' -> new byte[]{0x1F, 0x04, 0x04, 0x04, 0x04, 0x04, 0x04};
            case 'U' -> new byte[]{0x11, 0x11, 0x11, 0x11, 0x11, 0x11, 0x0E};
            case 'X' -> new byte[]{0x11, 0x11, 0x0A, 0x04, 0x0A, 0x11, 0x11};
            case '/' -> new byte[]{0x01, 0x02, 0x02, 0x04, 0x08, 0x08, 0x10};
            default -> new byte[]{0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00};
        };
    }
}

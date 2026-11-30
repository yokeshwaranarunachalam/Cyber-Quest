package com.cyberquest.ui;

import com.cyberquest.engine.Camera;
import com.cyberquest.engine.GameManager;
import com.cyberquest.interaction.InteractionSystem;
import com.cyberquest.interaction.MissionStation;
import com.cyberquest.missions.CryptoChallenge;
import com.cyberquest.missions.EmailChallenge;
import com.cyberquest.missions.EncryptionMission;
import com.cyberquest.missions.FirewallMission;
import com.cyberquest.missions.NetworkPacketChallenge;
import com.cyberquest.missions.PhishingMission;
import com.cyberquest.world.Room;
import com.cyberquest.world.SecurityDoor;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL13.glActiveTexture;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

/**
 * AAA-inspired tactical glassmorphic 2D HUD & UI Renderer featuring:
 * - GLSL 330 Rounded-Rectangle SDF panels, gradients, glowing borders, scanlines & drop shadows
 * - Dual runtime-rasterized TrueType glyph atlases (Display Segoe UI + Monospace Consolas)
 * - Interactive mouse-hover highlighting & auto-fitted button hitboxes
 * - Top compass strip, objective tracker, level progress pips & 3D-projected waypoint marker
 */
public class HudRenderer {

    // ---------------------------------------------------------
    // GLSL 330 SHADERS (SDF UI CARDS & TRUE-TYPE TEXT ATLAS)
    // ---------------------------------------------------------
    private static final String SDF_VS = "#version 330 core\n" +
            "layout (location = 0) in vec2 aPos;\n" +
            "uniform mat4 uOrtho;\n" +
            "uniform vec4 uBounds;\n" +
            "uniform float uShadowPad;\n" +
            "out vec2 vPixelPos;\n" +
            "out vec2 vLocalUV;\n" +
            "void main() {\n" +
            "    float x = mix(uBounds.x - uShadowPad, uBounds.x + uBounds.z + uShadowPad, aPos.x);\n" +
            "    float y = mix(uBounds.y - uShadowPad, uBounds.y + uBounds.w + uShadowPad, aPos.y);\n" +
            "    vec2 center = vec2(uBounds.x + uBounds.z * 0.5, uBounds.y + uBounds.w * 0.5);\n" +
            "    vPixelPos = vec2(x, y) - center;\n" +
            "    vLocalUV = vec2((x - uBounds.x) / max(uBounds.z, 1.0), (y - uBounds.y) / max(uBounds.w, 1.0));\n" +
            "    gl_Position = uOrtho * vec4(x, y, 0.0, 1.0);\n" +
            "}\n";

    private static final String SDF_FS = "#version 330 core\n" +
            "in vec2 vPixelPos;\n" +
            "in vec2 vLocalUV;\n" +
            "uniform vec2 uHalfSize;\n" +
            "uniform float uCornerRadius;\n" +
            "uniform float uBorderWidth;\n" +
            "uniform float uShadowBlur;\n" +
            "uniform float uScanline;\n" +
            "uniform float uTime;\n" +
            "uniform vec4 uTopColor;\n" +
            "uniform vec4 uBotColor;\n" +
            "uniform vec4 uBorderColor;\n" +
            "uniform vec4 uShadowColor;\n" +
            "out vec4 FragColor;\n" +
            "float sdRoundedBox(vec2 p, vec2 b, float r) {\n" +
            "    vec2 q = abs(p) - b + r;\n" +
            "    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;\n" +
            "}\n" +
            "void main() {\n" +
            "    float maxR = min(uCornerRadius, min(uHalfSize.x, uHalfSize.y));\n" +
            "    float dist = sdRoundedBox(vPixelPos, uHalfSize, maxR);\n" +
            "    float shadowA = (uShadowBlur > 0.5) ? (1.0 - smoothstep(-1.0, uShadowBlur, dist)) * uShadowColor.a : 0.0;\n" +
            "    float fillMask = 1.0 - smoothstep(-0.75, 0.75, dist);\n" +
            "    vec4 fillCol = mix(uTopColor, uBotColor, clamp(vLocalUV.y, 0.0, 1.0));\n" +
            "    if (uScanline > 0.5 && fillMask > 0.01) {\n" +
            "        float wave = 0.5 + 0.5 * sin(vLocalUV.y * 42.0 - uTime * 3.5);\n" +
            "        fillCol.rgb += vec3(0.015, 0.030, 0.045) * wave;\n" +
            "    }\n" +
            "    float halfB = max(uBorderWidth * 0.5, 0.0);\n" +
            "    float borderMask = (uBorderWidth > 0.05) ? (1.0 - smoothstep(-0.6, 0.8, abs(dist + halfB) - halfB)) : 0.0;\n" +
            "    vec4 res = vec4(uShadowColor.rgb, shadowA);\n" +
            "    vec4 fillOut = vec4(fillCol.rgb, fillCol.a * fillMask);\n" +
            "    res.rgb = mix(res.rgb, fillOut.rgb, fillMask);\n" +
            "    res.a = max(res.a, fillOut.a);\n" +
            "    float bA = borderMask * uBorderColor.a;\n" +
            "    res.rgb = mix(res.rgb, uBorderColor.rgb, bA);\n" +
            "    res.a = max(res.a, bA);\n" +
            "    if (res.a < 0.002) discard;\n" +
            "    FragColor = res;\n" +
            "}\n";

    private static final String TEXT_VS = "#version 330 core\n" +
            "layout (location = 0) in vec2 aPos;\n" +
            "layout (location = 1) in vec2 aTexCoord;\n" +
            "layout (location = 2) in vec4 aColor;\n" +
            "uniform mat4 uOrtho;\n" +
            "out vec2 vTexCoord;\n" +
            "out vec4 vColor;\n" +
            "void main() {\n" +
            "    gl_Position = uOrtho * vec4(aPos, 0.0, 1.0);\n" +
            "    vTexCoord = aTexCoord;\n" +
            "    vColor = aColor;\n" +
            "}\n";

    private static final String TEXT_FS = "#version 330 core\n" +
            "in vec2 vTexCoord;\n" +
            "in vec4 vColor;\n" +
            "uniform sampler2D uFontAtlas;\n" +
            "out vec4 FragColor;\n" +
            "void main() {\n" +
            "    if (vTexCoord.x >= 0.0) {\n" +
            "        float alpha = texture(uFontAtlas, vTexCoord).a;\n" +
            "        FragColor = vec4(vColor.rgb, vColor.a * alpha);\n" +
            "    } else {\n" +
            "        FragColor = vColor;\n" +
            "    }\n" +
            "}\n";

    // ---------------------------------------------------------
    // COHESIVE CYBERSECURITY COLOR PALETTE
    // ---------------------------------------------------------
    private static final float[] COL_PANEL_TOP    = {0.075f, 0.112f, 0.184f, 0.93f};
    private static final float[] COL_PANEL_BOT    = {0.044f, 0.068f, 0.118f, 0.95f};
    private static final float[] COL_INSET_TOP    = {0.036f, 0.055f, 0.100f, 0.92f};
    private static final float[] COL_INSET_BOT    = {0.024f, 0.038f, 0.072f, 0.95f};
    private static final float[] COL_SHADOW_DARK  = {0.000f, 0.005f, 0.015f, 0.55f};
    private static final float[] COL_CYAN         = {0.000f, 0.898f, 1.000f, 1.00f};
    private static final float[] COL_EMERALD      = {0.063f, 0.725f, 0.506f, 1.00f};
    private static final float[] COL_CRIMSON      = {0.937f, 0.267f, 0.267f, 1.00f};
    private static final float[] COL_AMBER        = {0.961f, 0.620f, 0.043f, 1.00f};
    private static final float[] COL_VIOLET       = {0.659f, 0.333f, 0.969f, 1.00f};
    private static final float[] COL_TEXT_BRIGHT  = {0.940f, 0.965f, 0.990f, 1.00f};
    private static final float[] COL_TEXT_BODY    = {0.886f, 0.910f, 0.941f, 1.00f};
    private static final float[] COL_TEXT_MUTED   = {0.580f, 0.660f, 0.760f, 1.00f};

    // Button Registry Keys
    public static final String BTN_START = "START_MISSION";
    public static final String BTN_START_EXIT = "START_EXIT";
    public static final String BTN_BRIEFING_ENTER = "BRIEFING_ENTER";
    public static final String BTN_PAUSE_RESUME = "PAUSE_RESUME";
    public static final String BTN_PAUSE_BRIEFING = "PAUSE_BRIEFING";
    public static final String BTN_PAUSE_RESTART = "PAUSE_RESTART";
    public static final String BTN_PAUSE_EXIT = "PAUSE_EXIT";
    public static final String BTN_FINAL_RETRY = "FINAL_RETRY";
    public static final String BTN_FINAL_EXIT = "FINAL_EXIT";

    public static final String BTN_MISSION_OPT_0 = "MISSION_OPT_0";
    public static final String BTN_MISSION_OPT_1 = "MISSION_OPT_1";
    public static final String BTN_MISSION_OPT_2 = "MISSION_OPT_2";
    public static final String BTN_MISSION_NEXT = "MISSION_NEXT";
    public static final String BTN_MISSION_RETRY = "MISSION_RETRY";
    public static final String BTN_MISSION_RESULTS = "MISSION_RESULTS";
    public static final String BTN_MISSION_RETURN = "MISSION_RETURN";

    // Dual Font Atlas helper
    private static final class FontAtlas {
        private static final int FIRST_CHAR = 32;
        private static final int LAST_CHAR = 126;
        private static final int COLS = 16;
        private static final int ROWS = 6;
        private static final int PAD_X = 4;
        private static final int PAD_Y = 2;

        final int textureId;
        final float lineHeight;
        final float[] widths = new float[128];
        final float[] drawW = new float[128];
        final float[] u1 = new float[128];
        final float[] v1 = new float[128];
        final float[] u2 = new float[128];
        final float[] v2 = new float[128];

        FontAtlas(String preferredName, String fallbackFamily, int sizePt, int cellSize) {
            Font font = new Font(preferredName, Font.BOLD, sizePt);
            if (!preferredName.equalsIgnoreCase(font.getFamily())) {
                font = new Font(fallbackFamily, Font.BOLD, sizePt);
            }
            int atlasW = COLS * cellSize;
            int atlasH = ROWS * cellSize;

            BufferedImage img = new BufferedImage(atlasW, atlasH, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = img.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);

            g2d.setBackground(new Color(0, 0, 0, 0));
            g2d.clearRect(0, 0, atlasW, atlasH);
            g2d.setFont(font);
            g2d.setColor(Color.WHITE);

            FontMetrics fm = g2d.getFontMetrics();
            int ascent = fm.getAscent();
            this.lineHeight = fm.getHeight() + 2.0f;

            for (int c = FIRST_CHAR; c <= LAST_CHAR; c++) {
                int idx = c - FIRST_CHAR;
                int col = idx % COLS;
                int row = idx / COLS;
                int cx = col * cellSize;
                int cy = row * cellSize;

                g2d.drawString(String.valueOf((char) c), cx + PAD_X, cy + PAD_Y + ascent);
                float adv = fm.charWidth((char) c);
                float qW = Math.min(cellSize - 2.0f, adv + PAD_X * 2.0f);

                widths[c] = adv;
                drawW[c] = qW;
                u1[c] = (float) cx / atlasW;
                v1[c] = (float) cy / atlasH;
                u2[c] = (cx + qW) / atlasW;
                v2[c] = (cy + lineHeight) / atlasH;
            }
            g2d.dispose();

            int[] pixels = new int[atlasW * atlasH];
            img.getRGB(0, 0, atlasW, atlasH, pixels, 0, atlasW);

            ByteBuffer buf = MemoryUtil.memAlloc(atlasW * atlasH * 4);
            for (int argb : pixels) {
                buf.put((byte) ((argb >> 16) & 0xFF));
                buf.put((byte) ((argb >> 8) & 0xFF));
                buf.put((byte) (argb & 0xFF));
                buf.put((byte) ((argb >> 24) & 0xFF));
            }
            buf.flip();

            textureId = glGenTextures();
            glBindTexture(GL_TEXTURE_2D, textureId);
            glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, atlasW, atlasH, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
            glBindTexture(GL_TEXTURE_2D, 0);
            MemoryUtil.memFree(buf);
        }

        float measure(String text, float scale) {
            if (text == null || text.isEmpty()) return 0.0f;
            float maxW = 0.0f, curW = 0.0f;
            for (int i = 0; i < text.length(); i++) {
                char raw = text.charAt(i);
                if (raw == '\n') {
                    maxW = Math.max(maxW, curW);
                    curW = 0.0f;
                    continue;
                }
                curW += widths[sanitizeChar(raw)] * scale;
            }
            return Math.max(maxW, curW);
        }

        void cleanup() {
            glDeleteTextures(textureId);
        }
    }

    // GL Resources
    private final int sdfProgram;
    private final int sdfOrthoLoc, sdfBoundsLoc, sdfShadowPadLoc, sdfHalfSizeLoc;
    private final int sdfCornerRadLoc, sdfBorderWidthLoc, sdfShadowBlurLoc, sdfScanlineLoc, sdfTimeLoc;
    private final int sdfTopColLoc, sdfBotColLoc, sdfBorderColLoc, sdfShadowColLoc;
    private final int sdfVao, sdfVbo;

    private final int textProgram;
    private final int textOrthoLoc, textAtlasLoc;
    private final int textVao, textVbo;

    private final FontAtlas displayFont;
    private final FontAtlas monoFont;

    private final float[] orthoMatrix = new float[16];
    private final List<Float> displayTextVerts = new ArrayList<>();
    private final List<Float> monoTextVerts = new ArrayList<>();
    private final Map<String, float[]> buttonBounds = new HashMap<>();

    private int curWinW = 1280;
    private int curWinH = 720;
    private float liveMouseX = 0.0f;
    private float liveMouseY = 0.0f;
    private boolean hoverEnabled = true;
    private float currentTime = 0.0f;

    public HudRenderer() {
        // Compile SDF Program
        sdfProgram = linkProgram(SDF_VS, SDF_FS);
        sdfOrthoLoc = glGetUniformLocation(sdfProgram, "uOrtho");
        sdfBoundsLoc = glGetUniformLocation(sdfProgram, "uBounds");
        sdfShadowPadLoc = glGetUniformLocation(sdfProgram, "uShadowPad");
        sdfHalfSizeLoc = glGetUniformLocation(sdfProgram, "uHalfSize");
        sdfCornerRadLoc = glGetUniformLocation(sdfProgram, "uCornerRadius");
        sdfBorderWidthLoc = glGetUniformLocation(sdfProgram, "uBorderWidth");
        sdfShadowBlurLoc = glGetUniformLocation(sdfProgram, "uShadowBlur");
        sdfScanlineLoc = glGetUniformLocation(sdfProgram, "uScanline");
        sdfTimeLoc = glGetUniformLocation(sdfProgram, "uTime");
        sdfTopColLoc = glGetUniformLocation(sdfProgram, "uTopColor");
        sdfBotColLoc = glGetUniformLocation(sdfProgram, "uBotColor");
        sdfBorderColLoc = glGetUniformLocation(sdfProgram, "uBorderColor");
        sdfShadowColLoc = glGetUniformLocation(sdfProgram, "uShadowColor");

        sdfVao = glGenVertexArrays();
        sdfVbo = glGenBuffers();
        glBindVertexArray(sdfVao);
        glBindBuffer(GL_ARRAY_BUFFER, sdfVbo);
        float[] unitQuad = {
                0.0f, 0.0f,  1.0f, 0.0f,  1.0f, 1.0f,
                0.0f, 0.0f,  1.0f, 1.0f,  0.0f, 1.0f
        };
        glBufferData(GL_ARRAY_BUFFER, unitQuad, GL_STATIC_DRAW);
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 2 * Float.BYTES, 0);
        glEnableVertexAttribArray(0);

        // Compile Text / Flat Batch Program
        textProgram = linkProgram(TEXT_VS, TEXT_FS);
        textOrthoLoc = glGetUniformLocation(textProgram, "uOrtho");
        textAtlasLoc = glGetUniformLocation(textProgram, "uFontAtlas");

        textVao = glGenVertexArrays();
        textVbo = glGenBuffers();
        glBindVertexArray(textVao);
        glBindBuffer(GL_ARRAY_BUFFER, textVbo);
        int stride = 8 * Float.BYTES;
        glVertexAttribPointer(0, 2, GL_FLOAT, false, stride, 0);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(1, 2, GL_FLOAT, false, stride, 2 * Float.BYTES);
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(2, 4, GL_FLOAT, false, stride, 4 * Float.BYTES);
        glEnableVertexAttribArray(2);

        // Runtime-generated TrueType Glyph Atlases (zero external .ttf files)
        displayFont = new FontAtlas("Segoe UI", Font.SANS_SERIF, 32, 56);
        monoFont = new FontAtlas("Consolas", Font.MONOSPACED, 20, 40);
    }

    public boolean hitButton(String buttonId, float mx, float my) {
        float[] r = buttonBounds.get(buttonId);
        return r != null && mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3];
    }

    public static float getMissionCardWidth(int winW) {
        return Math.min(Math.max(920.0f, winW * 0.82f), winW - 40.0f);
    }

    public static float getMissionCardHeight(int winH) {
        return Math.min(Math.max(560.0f, winH * 0.82f), winH - 40.0f);
    }

    public void render(int winW, int winH, GameManager gm, InteractionSystem interactionSystem,
                       Room activeRoom, Camera camera, float[] mvp, float mouseX, float mouseY) {
        if (winW <= 0 || winH <= 0) return;

        this.curWinW = winW;
        this.curWinH = winH;
        this.liveMouseX = mouseX;
        this.liveMouseY = mouseY;
        this.currentTime = (float) GLFW.glfwGetTime();
        this.hoverEnabled = (gm.getCurrentState() != GameManager.GameState.EXPLORING);

        buttonBounds.clear();
        displayTextVerts.clear();
        monoTextVerts.clear();

        glDisable(GL_DEPTH_TEST);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        setOrtho(orthoMatrix, 0.0f, winW, winH, 0.0f, -1.0f, 1.0f);

        switch (gm.getCurrentState()) {
            case START_MENU -> renderStartMenu(winW, winH);
            case BRIEFING -> renderBriefing(winW, winH);
            case EXPLORING -> renderExploringHud(winW, winH, gm, interactionSystem, activeRoom, camera, mvp);
            case MISSION_PANEL -> renderMissionModal(winW, winH, gm.getMissionPanel());
            case PAUSED -> renderPauseMenu(winW, winH, gm);
            case FINAL_RESULTS -> renderFinalResults(winW, winH, gm);
        }

        // Flush any remaining batched glyphs cleanly
        flushText(monoTextVerts, monoFont.textureId);
        flushText(displayTextVerts, displayFont.textureId);

        glDisable(GL_BLEND);
        glEnable(GL_DEPTH_TEST);
    }

    // ---------------------------------------------------------
    // 1. START MENU
    // ---------------------------------------------------------
    private void renderStartMenu(int winW, int winH) {
        drawRoundedBox(0, 0, winW, winH, 0.0f, 0.0f, 0.0f, false,
                new float[]{0.035f, 0.055f, 0.105f, 1.0f}, new float[]{0.015f, 0.025f, 0.055f, 1.0f},
                new float[]{0, 0, 0, 0}, COL_SHADOW_DARK);

        float panelW = Math.min(820.0f, winW - 60.0f);
        float panelH = Math.min(480.0f, winH - 60.0f);
        float px = (winW - panelW) * 0.5f;
        float py = (winH - panelH) * 0.5f;
        float cx = winW * 0.5f;

        drawRoundedBox(px, py, panelW, panelH, 16.0f, 2.0f, 22.0f, true,
                COL_PANEL_TOP, COL_PANEL_BOT, new float[]{0.0f, 0.85f, 1.0f, 0.85f}, COL_SHADOW_DARK);

        // Glowing top cyber accent strip
        drawRoundedBox(px + 24.0f, py + 10.0f, panelW - 48.0f, 4.0f, 2.0f, 0.0f, 8.0f, false,
                COL_CYAN, COL_CYAN, COL_CYAN, new float[]{0.0f, 0.9f, 1.0f, 0.45f});

        drawTextCentered(displayFont, displayTextVerts, "CYBER QUEST", cx, py + 54.0f, 2.0f, COL_CYAN);
        drawTextCentered(monoFont, monoTextVerts, "TACTICAL 3D CYBERSECURITY OPERATIONS SIMULATOR", cx, py + 136.0f, 0.92f, COL_TEXT_BODY);

        // 3 Feature Pill Badges
        float pillY = py + 186.0f;
        drawBadge(cx - 210.0f, pillY, "PHISHING HUNTER", COL_CYAN);
        drawBadge(cx, pillY, "FIREWALL DEFENDER", COL_AMBER);
        drawBadge(cx + 210.0f, pillY, "ENCRYPTION VAULT", COL_VIOLET);

        // CTA Buttons
        drawButton(BTN_START, "[ENTER] LAUNCH SIMULATION", cx, py + 266.0f, 360.0f, 54.0f,
                displayFont, 0.72f,
                new float[]{0.05f, 0.42f, 0.28f, 0.96f}, new float[]{0.03f, 0.28f, 0.18f, 0.98f},
                COL_EMERALD, COL_TEXT_BRIGHT);

        drawButton(BTN_START_EXIT, "[ESC] EXIT APPLICATION", cx, py + 342.0f, 260.0f, 46.0f,
                monoFont, 0.86f,
                new float[]{0.38f, 0.10f, 0.14f, 0.92f}, new float[]{0.24f, 0.06f, 0.09f, 0.95f},
                COL_CRIMSON, COL_TEXT_BRIGHT);

        flushLayer();
    }

    // ---------------------------------------------------------
    // 2. MISSION BRIEFING
    // ---------------------------------------------------------
    private void renderBriefing(int winW, int winH) {
        drawRoundedBox(0, 0, winW, winH, 0.0f, 0.0f, 0.0f, false,
                new float[]{0.03f, 0.05f, 0.095f, 1.0f}, new float[]{0.015f, 0.025f, 0.05f, 1.0f},
                new float[]{0, 0, 0, 0}, COL_SHADOW_DARK);

        float cardW = getMissionCardWidth(winW);
        float cardH = getMissionCardHeight(winH);
        float cardX = (winW - cardW) * 0.5f;
        float cardY = (winH - cardH) * 0.5f;
        float cx = winW * 0.5f;

        drawRoundedBox(cardX, cardY, cardW, cardH, 16.0f, 2.0f, 20.0f, false,
                COL_PANEL_TOP, COL_PANEL_BOT, new float[]{0.0f, 0.85f, 1.0f, 0.8f}, COL_SHADOW_DARK);

        // Header bar with scanline shimmer
        drawRoundedBox(cardX + 4.0f, cardY + 4.0f, cardW - 8.0f, 54.0f, 12.0f, 1.0f, 0.0f, true,
                new float[]{0.08f, 0.16f, 0.28f, 0.98f}, new float[]{0.05f, 0.10f, 0.20f, 0.98f},
                new float[]{0.0f, 0.85f, 1.0f, 0.45f}, COL_SHADOW_DARK);
        drawTextCentered(displayFont, displayTextVerts, "MISSION DOSSIER // CYBER QUEST FACILITY", cx, cardY + 13.0f, 0.82f, COL_CYAN);

        float padX = cardX + 28.0f;
        float innerW = cardW - 56.0f;

        drawText(monoFont, monoTextVerts, "OPERATIONAL DIRECTIVE:", padX, cardY + 74.0f, 0.88f, COL_AMBER);
        drawWrappedText(monoFont, monoTextVerts,
                "Corporate infrastructure is under multi-vector attack across three isolated security zones. " +
                "Locate each room's terminal, neutralize the threat with at least 70% accuracy to open the North bulkhead door, and unlock the Digital Vault.",
                padX, cardY + 102.0f, innerW, 0.84f, COL_TEXT_BODY);

        // 3-Column Facility Sectors Grid
        float gridY = cardY + 186.0f;
        float colGap = 16.0f;
        float colW = (innerW - colGap * 2.0f) / 3.0f;
        float colH = 148.0f;

        drawSectorCard(padX, gridY, colW, colH, "01 // CYBER LAB", "PHISHING HUNTER",
                "Inspect 6 inbound emails for domain spoofing & credential theft.", "PASS: 70% (420+ PTS)", COL_CYAN);
        drawSectorCard(padX + colW + colGap, gridY, colW, colH, "02 // SERVER ROOM", "FIREWALL DEFENDER",
                "Filter 8 live packets: drop brute-force, RDP, C2 & DNS tunnels.", "PASS: 70% (560+ PTS)", COL_AMBER);
        drawSectorCard(padX + (colW + colGap) * 2.0f, gridY, colW, colH, "03 // DIGITAL VAULT", "ENCRYPTION MASTER",
                "Break Caesar & substitution ciphers and defend vault crypto rules.", "PASS: 70% + VAULT UNLOCK", COL_VIOLET);

        // Controls Card
        float ctrlY = cardY + 352.0f;
        drawRoundedBox(padX, ctrlY, innerW, 108.0f, 10.0f, 1.0f, 0.0f, false,
                COL_INSET_TOP, COL_INSET_BOT, new float[]{0.2f, 0.45f, 0.65f, 0.5f}, COL_SHADOW_DARK);
        drawText(monoFont, monoTextVerts, "CONTROLS & RULES:", padX + 18.0f, ctrlY + 14.0f, 0.86f, COL_EMERALD);
        drawText(monoFont, monoTextVerts, "[WASD / ARROWS] Move     [MOUSE] Look     [SPACE] Terminal / Open Door", padX + 18.0f, ctrlY + 44.0f, 0.82f, COL_TEXT_BRIGHT);
        drawText(monoFont, monoTextVerts, "[1 / 2 / 3] or Click: Answer Challenges     [ESC] Pause Menu     [3 LIVES]", padX + 18.0f, ctrlY + 72.0f, 0.82f, COL_TEXT_BODY);

        drawButton(BTN_BRIEFING_ENTER, "[SPACE] ENTER FACILITY", cx, cardY + cardH - 72.0f, 380.0f, 48.0f,
                displayFont, 0.70f,
                new float[]{0.05f, 0.42f, 0.28f, 0.96f}, new float[]{0.03f, 0.28f, 0.18f, 0.98f},
                COL_EMERALD, COL_TEXT_BRIGHT);

        flushLayer();
    }

    private void drawSectorCard(float x, float y, float w, float h,
                                String sectorTitle, String missionName, String desc, String gate, float[] accent) {
        drawRoundedBox(x, y, w, h, 10.0f, 1.5f, 8.0f, false,
                COL_INSET_TOP, COL_INSET_BOT, new float[]{accent[0], accent[1], accent[2], 0.65f}, COL_SHADOW_DARK);
        drawRoundedBox(x + 12.0f, y + 10.0f, w - 24.0f, 3.0f, 1.5f, 0.0f, 0.0f, false, accent, accent, accent, COL_SHADOW_DARK);
        drawText(monoFont, monoTextVerts, sectorTitle, x + 14.0f, y + 20.0f, 0.84f, accent);
        drawText(monoFont, monoTextVerts, missionName, x + 14.0f, y + 44.0f, 0.78f, COL_TEXT_BRIGHT);
        drawWrappedText(monoFont, monoTextVerts, desc, x + 14.0f, y + 70.0f, w - 28.0f, 0.68f, COL_TEXT_MUTED);
        drawText(monoFont, monoTextVerts, gate, x + 14.0f, y + h - 26.0f, 0.70f, COL_EMERALD);
    }

    // ---------------------------------------------------------
    // 3. EXPLORING IN-GAME TACTICAL HUD
    // ---------------------------------------------------------
    private void renderExploringHud(int winW, int winH, GameManager gm, InteractionSystem interactionSystem,
                                    Room activeRoom, Camera camera, float[] mvp) {
        float cx = winW * 0.5f;
        float cy = winH * 0.5f;

        // A. Top-Left Telemetry Pill (Sector, Lives Pips, Score)
        int sectorNum = getSectorNumber(activeRoom);
        String roomTitle = "SECTOR 0" + sectorNum + " // " + (activeRoom != null ? activeRoom.getDisplayName() : "CYBER LAB");
        String scoreStr = String.format(Locale.US, "SCORE: %04d PTS", gm.getTotalScore());
        float tlW = Math.max(310.0f, Math.max(monoFont.measure(roomTitle, 0.84f), displayFont.measure(scoreStr, 0.65f)) + 44.0f);
        float tlH = 98.0f;

        drawRoundedBox(20.0f, 18.0f, tlW, tlH, 12.0f, 1.5f, 12.0f, false,
                COL_PANEL_TOP, COL_PANEL_BOT, new float[]{0.0f, 0.85f, 1.0f, 0.70f}, COL_SHADOW_DARK);
        drawRoundedBox(20.0f, 28.0f, 4.0f, tlH - 20.0f, 2.0f, 0.0f, 0.0f, false, COL_CYAN, COL_CYAN, COL_CYAN, COL_SHADOW_DARK);

        drawText(monoFont, monoTextVerts, roomTitle, 36.0f, 28.0f, 0.84f, COL_CYAN);
        drawText(displayFont, displayTextVerts, scoreStr, 36.0f, 52.0f, 0.64f, COL_TEXT_BRIGHT);

        // Lives Shield Pips
        drawText(monoFont, monoTextVerts, "LIVES:", 36.0f, 86.0f, 0.74f, COL_TEXT_MUTED);
        for (int i = 0; i < GameManager.INITIAL_LIVES; i++) {
            boolean alive = i < gm.getLives();
            float[] pipCol = alive ? COL_EMERALD : new float[]{0.25f, 0.14f, 0.16f, 0.6f};
            float[] pipBorder = alive ? COL_EMERALD : COL_CRIMSON;
            drawRoundedBox(104.0f + i * 24.0f, 87.0f, 16.0f, 14.0f, 3.0f, 1.0f, 0.0f, false, pipCol, pipCol, pipBorder, COL_SHADOW_DARK);
        }
        String shortcutStr = gm.areAllLevelsCompleted() ? "[F] RESULTS" : "[ESC] PAUSE";
        float[] shortcutCol = gm.areAllLevelsCompleted() ? COL_EMERALD : COL_TEXT_MUTED;
        drawText(monoFont, monoTextVerts, shortcutStr, tlW - 88.0f, 86.0f, 0.72f, shortcutCol);

        // B. Top-Center Directional Compass & Active Objective Strip
        float compW = Math.min(440.0f, Math.max(300.0f, winW - tlW - 260.0f));
        float compX = cx - compW * 0.5f;
        drawRoundedBox(compX, 18.0f, compW, 64.0f, 12.0f, 1.5f, 10.0f, false,
                COL_PANEL_TOP, COL_PANEL_BOT, new float[]{0.0f, 0.85f, 1.0f, 0.55f}, COL_SHADOW_DARK);

        float yawDeg = camera != null ? camera.yaw : -90.0f;
        renderCompassTicks(compX, 24.0f, compW, yawDeg);

        String objectiveText = getActiveObjectiveLabel(gm, activeRoom);
        drawTextCentered(monoFont, monoTextVerts, objectiveText, cx, 55.0f, 0.74f, COL_AMBER);

        // C. Top-Right Level Progress Pills [L1] [L2] [L3]
        float trW = 216.0f;
        float trX = winW - trW - 20.0f;
        drawRoundedBox(trX, 18.0f, trW, 50.0f, 12.0f, 1.5f, 10.0f, false,
                COL_PANEL_TOP, COL_PANEL_BOT, new float[]{0.0f, 0.85f, 1.0f, 0.65f}, COL_SHADOW_DARK);
        drawLevelPill(trX + 12.0f, 27.0f, "L1", gm.isLevel1Completed(), gm.isLevel1Unlocked());
        drawLevelPill(trX + 78.0f, 27.0f, "L2", gm.isLevel2Completed(), gm.isLevel2Unlocked());
        drawLevelPill(trX + 144.0f, 27.0f, "L3", gm.isLevel3Completed(), gm.isLevel3Unlocked());

        // D. Floating 3D World-to-Screen Waypoint Marker
        renderWorldWaypoint(winW, winH, gm, activeRoom, camera, mvp);

        // E. Dynamic Center Crosshair (expands when aiming at interactable target)
        boolean targeted = (interactionSystem.getActiveCandidate() != null || interactionSystem.getActiveDoor() != null);
        float spread = targeted ? 9.0f : 5.0f;
        float tickLen = 7.0f;
        float[] retCol = targeted
                ? (interactionSystem.isActiveTargetLocked() ? COL_AMBER : COL_EMERALD)
                : COL_CYAN;
        drawRoundedBox(cx - spread - tickLen, cy - 1.5f, tickLen, 3.0f, 1.0f, 0.0f, 2.0f, false, retCol, retCol, retCol, COL_SHADOW_DARK);
        drawRoundedBox(cx + spread, cy - 1.5f, tickLen, 3.0f, 1.0f, 0.0f, 2.0f, false, retCol, retCol, retCol, COL_SHADOW_DARK);
        drawRoundedBox(cx - 1.5f, cy - spread - tickLen, 3.0f, tickLen, 1.0f, 0.0f, 2.0f, false, retCol, retCol, retCol, COL_SHADOW_DARK);
        drawRoundedBox(cx - 1.5f, cy + spread, 3.0f, tickLen, 1.0f, 0.0f, 2.0f, false, retCol, retCol, retCol, COL_SHADOW_DARK);

        // F. Bottom-Center Context Prompt Pill
        String promptStr = interactionSystem.getActivePromptText();
        if (!promptStr.isEmpty()) {
            float pw = Math.min(winW - 40.0f, Math.max(420.0f, monoFont.measure(promptStr, 0.86f) + 56.0f));
            float ph = 46.0f;
            float px = cx - pw * 0.5f;
            float py = winH - 86.0f;

            float[] accent = COL_CYAN;
            if (interactionSystem.isActiveTargetLocked()) accent = COL_AMBER;
            else if (interactionSystem.isActiveTargetPositive()) accent = COL_EMERALD;

            drawRoundedBox(px, py, pw, ph, 23.0f, 2.0f, 14.0f, false,
                    COL_PANEL_TOP, COL_PANEL_BOT, accent, new float[]{accent[0], accent[1], accent[2], 0.35f});
            drawTextCentered(monoFont, monoTextVerts, promptStr, cx, py + 12.0f, 0.86f, accent);
        }

        flushLayer();
    }

    private void renderCompassTicks(float x, float y, float w, float yawDeg) {
        float heading = ((yawDeg + 90.0f) % 360.0f + 360.0f) % 360.0f;
        float cx = x + w * 0.5f;
        String[] dirs = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        float pxPerDeg = w / 150.0f;

        // Center notch
        drawRoundedBox(cx - 1.5f, y - 2.0f, 3.0f, 6.0f, 1.0f, 0.0f, 0.0f, false, COL_CYAN, COL_CYAN, COL_CYAN, COL_SHADOW_DARK);

        for (int i = 0; i < 8; i++) {
            float dirAngle = i * 45.0f;
            float delta = ((dirAngle - heading + 540.0f) % 360.0f) - 180.0f;
            if (Math.abs(delta) <= 64.0f) {
                float tx = cx + delta * pxPerDeg;
                boolean cardinal = (i % 2 == 0);
                float[] col = cardinal ? COL_TEXT_BRIGHT : COL_TEXT_MUTED;
                drawTextCentered(monoFont, monoTextVerts, dirs[i], tx, y + 4.0f, cardinal ? 0.78f : 0.64f, col);
            }
        }
    }

    private void drawLevelPill(float x, float y, String tag, boolean completed, boolean unlocked) {
        float[] fillTop = completed ? new float[]{0.08f, 0.36f, 0.24f, 0.95f}
                : (unlocked ? new float[]{0.08f, 0.24f, 0.38f, 0.95f} : new float[]{0.08f, 0.10f, 0.15f, 0.80f});
        float[] border = completed ? COL_EMERALD : (unlocked ? COL_CYAN : new float[]{0.3f, 0.36f, 0.45f, 0.6f});
        float[] txtCol = completed ? COL_EMERALD : (unlocked ? COL_CYAN : COL_TEXT_MUTED);

        drawRoundedBox(x, y, 58.0f, 32.0f, 8.0f, 1.5f, 4.0f, false, fillTop, COL_INSET_BOT, border, COL_SHADOW_DARK);
        drawTextCentered(monoFont, monoTextVerts, tag, x + 29.0f, y + 6.0f, 0.80f, txtCol);
    }

    private void renderWorldWaypoint(int winW, int winH, GameManager gm, Room activeRoom, Camera camera, float[] mvp) {
        if (activeRoom == null || camera == null || mvp == null) return;

        float tx = 0.0f, ty = 2.0f, tz = 0.0f;
        String label = "";
        float[] color = COL_CYAN;
        boolean hasTarget = false;

        MissionStation station = activeRoom.getMissionStation();
        boolean levelCleared = station != null && station.isCompleted();

        if (station != null && !levelCleared) {
            tx = station.getX();
            ty = station.getY() + 2.25f;
            tz = station.getZ();
            label = "TERMINAL";
            color = COL_CYAN;
            hasTarget = true;
        } else {
            for (SecurityDoor d : activeRoom.getDoors()) {
                if (d.isNorthWallDoor() && d.isUnlocked()) {
                    tx = d.getX();
                    ty = d.getY() + 2.45f;
                    tz = d.getZ();
                    label = d.getTargetDisplayName();
                    color = COL_EMERALD;
                    hasTarget = true;
                    break;
                }
            }
            if (!hasTarget && station != null) {
                tx = station.getX();
                ty = station.getY() + 2.25f;
                tz = station.getZ();
                label = "CLEARED";
                color = COL_EMERALD;
                hasTarget = true;
            }
        }
        if (!hasTarget) return;

        float dx = tx - camera.x;
        float dz = tz - camera.z;
        float dist = (float) Math.sqrt(dx * dx + dz * dz);

        float clipX = mvp[0] * tx + mvp[4] * ty + mvp[8]  * tz + mvp[12];
        float clipY = mvp[1] * tx + mvp[5] * ty + mvp[9]  * tz + mvp[13];
        float clipW = mvp[3] * tx + mvp[7] * ty + mvp[11] * tz + mvp[15];

        float sx, sy;
        if (clipW > 0.1f) {
            sx = (clipX / clipW * 0.5f + 0.5f) * winW;
            sy = (0.5f - clipY / clipW * 0.5f) * winH;
        } else {
            // Target is behind player: snap smoothly to left/right edge at mid-height
            sx = (-clipX > 0) ? (winW - 56.0f) : 56.0f;
            sy = winH * 0.48f;
        }

        sx = Math.max(54.0f, Math.min(winW - 54.0f, sx));
        sy = Math.max(108.0f, Math.min(winH - 118.0f, sy));

        // Glowing waypoint diamond indicator + distance tag
        float pulse = 0.85f + 0.15f * (float) Math.sin(currentTime * 4.5f);
        float[] glowBorder = {color[0], color[1], color[2], pulse};
        drawRoundedBox(sx - 9.0f, sy - 9.0f, 18.0f, 18.0f, 9.0f, 2.0f, 8.0f, false,
                new float[]{0.05f, 0.08f, 0.14f, 0.90f}, COL_INSET_BOT, glowBorder, new float[]{color[0], color[1], color[2], 0.4f});
        drawRoundedBox(sx - 3.5f, sy - 3.5f, 7.0f, 7.0f, 3.5f, 0.0f, 0.0f, false,
                glowBorder, glowBorder, glowBorder, COL_SHADOW_DARK);

        String distLabel = label + " (" + String.format(Locale.US, "%.1fm", dist) + ")";
        float pillW = monoFont.measure(distLabel, 0.66f) + 18.0f;
        drawRoundedBox(sx - pillW * 0.5f, sy + 14.0f, pillW, 22.0f, 6.0f, 1.0f, 4.0f, false,
                COL_PANEL_TOP, COL_PANEL_BOT, new float[]{color[0], color[1], color[2], 0.65f}, COL_SHADOW_DARK);
        drawTextCentered(monoFont, monoTextVerts, distLabel, sx, sy + 17.0f, 0.66f, color);
    }

    private static int getSectorNumber(Room room) {
        if (room == null) return 1;
        return switch (room.getRoomId()) {
            case "SERVER_ROOM" -> 2;
            case "DIGITAL_VAULT" -> 3;
            default -> 1;
        };
    }

    private static String getActiveObjectiveLabel(GameManager gm, Room activeRoom) {
        if (gm.areAllLevelsCompleted()) return "OBJECTIVE: ALL SECTORS CLEARED - PRESS [F] FOR RESULTS";
        if (activeRoom != null) {
            if ("CYBER_LAB".equals(activeRoom.getRoomId())) {
                return gm.isLevel1Completed() ? "OBJECTIVE: ENTER NORTH DOOR -> SERVER ROOM" : "OBJECTIVE: ACCESS CYBER LAB TERMINAL";
            }
            if ("SERVER_ROOM".equals(activeRoom.getRoomId())) {
                return gm.isLevel2Completed() ? "OBJECTIVE: ENTER NORTH DOOR -> DIGITAL VAULT" : "OBJECTIVE: ACCESS FIREWALL STATION";
            }
            if ("DIGITAL_VAULT".equals(activeRoom.getRoomId())) {
                return "OBJECTIVE: DECRYPT DIGITAL VAULT TERMINAL";
            }
        }
        return "OBJECTIVE: EXPLORE FACILITY";
    }

    // ---------------------------------------------------------
    // 4. MISSION MODAL CARDS (LEVELS 1, 2 & 3)
    // ---------------------------------------------------------
    private void renderMissionModal(int winW, int winH, MissionPanel panel) {
        drawRoundedBox(0, 0, winW, winH, 0.0f, 0.0f, 0.0f, false,
                new float[]{0.015f, 0.025f, 0.055f, 0.78f}, new float[]{0.01f, 0.015f, 0.04f, 0.85f},
                new float[]{0, 0, 0, 0}, COL_SHADOW_DARK);

        float cardW = getMissionCardWidth(winW);
        float cardH = getMissionCardHeight(winH);
        float cardX = (winW - cardW) * 0.5f;
        float cardY = (winH - cardH) * 0.5f;

        float[] themeCol = switch (panel.getActiveMission()) {
            case LEVEL_2_FIREWALL -> COL_AMBER;
            case LEVEL_3_ENCRYPTION -> COL_VIOLET;
            default -> COL_CYAN;
        };

        drawRoundedBox(cardX, cardY, cardW, cardH, 16.0f, 2.0f, 24.0f, false,
                COL_PANEL_TOP, COL_PANEL_BOT, themeCol, COL_SHADOW_DARK);

        switch (panel.getActiveMission()) {
            case LEVEL_1_PHISHING -> renderPhishingMission(cardX, cardY, cardW, cardH, panel.getPhishingMission());
            case LEVEL_2_FIREWALL -> renderFirewallMission(cardX, cardY, cardW, cardH, panel.getFirewallMission());
            case LEVEL_3_ENCRYPTION -> renderEncryptionMission(cardX, cardY, cardW, cardH, panel.getEncryptionMission());
        }

        flushLayer();
    }

    private void renderMissionHeader(float cardX, float cardY, float cardW,
                                     String title, String badgeText, int currentIdx, int totalCount, int score,
                                     float[] accent) {
        drawRoundedBox(cardX + 4.0f, cardY + 4.0f, cardW - 8.0f, 58.0f, 12.0f, 1.0f, 0.0f, true,
                new float[]{0.08f, 0.14f, 0.24f, 0.98f}, new float[]{0.05f, 0.09f, 0.18f, 0.98f},
                new float[]{accent[0], accent[1], accent[2], 0.50f}, COL_SHADOW_DARK);

        drawText(displayFont, displayTextVerts, title, cardX + 24.0f, cardY + 14.0f, 0.72f, accent);

        // Segmented Progress Pips in header center
        float pipW = 20.0f;
        float pipGap = 5.0f;
        float totalPipsW = totalCount * pipW + (totalCount - 1) * pipGap;
        float pipStartX = cardX + cardW * 0.56f - totalPipsW * 0.5f;
        for (int i = 0; i < totalCount; i++) {
            boolean done = i < currentIdx;
            boolean active = i == currentIdx;
            float[] fill = done ? COL_EMERALD : (active ? accent : new float[]{0.14f, 0.20f, 0.30f, 0.8f});
            drawRoundedBox(pipStartX + i * (pipW + pipGap), cardY + 24.0f, pipW, 8.0f, 4.0f, 0.0f, 0.0f, false,
                    fill, fill, fill, COL_SHADOW_DARK);
        }
        String countTag = (currentIdx >= totalCount) ? badgeText : ((currentIdx + 1) + " / " + totalCount);
        drawTextCentered(monoFont, monoTextVerts, countTag, cardX + cardW * 0.56f, cardY + 37.0f, 0.66f, COL_TEXT_MUTED);

        String scoreStr = "SCORE: " + score + " PTS";
        float sw = displayFont.measure(scoreStr, 0.64f);
        drawText(displayFont, displayTextVerts, scoreStr, cardX + cardW - sw - 24.0f, cardY + 16.0f, 0.64f, COL_AMBER);
    }

    private void renderPhishingMission(float cardX, float cardY, float cardW, float cardH, PhishingMission mission) {
        int idx = (mission.getState() == PhishingMission.State.SUMMARY) ? mission.getTotalCount() : mission.getCurrentIndex();
        renderMissionHeader(cardX, cardY, cardW, "LEVEL 1 // PHISHING HUNTER", "MISSION SUMMARY",
                idx, mission.getTotalCount(), mission.getScore(), COL_CYAN);

        float cx = cardX + cardW * 0.5f;
        float boxX = cardX + 26.0f, boxY = cardY + 76.0f, boxW = cardW - 52.0f, boxH = cardH - 162.0f;
        drawRoundedBox(boxX, boxY, boxW, boxH, 12.0f, 1.5f, 8.0f, false,
                COL_INSET_TOP, COL_INSET_BOT, new float[]{0.0f, 0.7f, 0.9f, 0.45f}, COL_SHADOW_DARK);

        switch (mission.getState()) {
            case INSPECTING -> {
                EmailChallenge ch = mission.getCurrentChallenge();
                drawBadge(boxX + 110.0f, boxY + 14.0f, "PHISHING ANALYSIS", COL_CYAN);

                drawText(monoFont, monoTextVerts, "FROM:          " + ch.getSenderDisplay() + " <" + ch.getSenderAddress() + ">", boxX + 20.0f, boxY + 52.0f, 0.80f, COL_CYAN);
                drawText(monoFont, monoTextVerts, "SUBJECT:       " + ch.getSubject(), boxX + 20.0f, boxY + 80.0f, 0.80f, COL_AMBER);
                drawText(monoFont, monoTextVerts, "LINK / ATTACH: " + ch.getAttachmentOrLink(), boxX + 20.0f, boxY + 108.0f, 0.80f, COL_CRIMSON);

                drawRoundedBox(boxX + 18.0f, boxY + 140.0f, boxW - 36.0f, 2.0f, 1.0f, 0.0f, 0.0f, false,
                        new float[]{0.15f, 0.35f, 0.50f, 0.7f}, new float[]{0.15f, 0.35f, 0.50f, 0.7f}, COL_CYAN, COL_SHADOW_DARK);

                drawText(monoFont, monoTextVerts, "INTERCEPTED MESSAGE BODY:", boxX + 20.0f, boxY + 154.0f, 0.74f, COL_TEXT_MUTED);
                drawWrappedText(monoFont, monoTextVerts, ch.getBody(), boxX + 20.0f, boxY + 182.0f, boxW - 40.0f, 0.84f, COL_TEXT_BRIGHT);

                float btnY = cardY + cardH - 68.0f;
                drawButton(BTN_MISSION_OPT_0, "[1] PHISHING (MALICIOUS)", cardX + cardW * 0.28f, btnY, 310.0f, 46.0f,
                        monoFont, 0.84f,
                        new float[]{0.44f, 0.11f, 0.14f, 0.96f}, new float[]{0.28f, 0.06f, 0.09f, 0.98f},
                        COL_CRIMSON, COL_TEXT_BRIGHT);
                drawButton(BTN_MISSION_OPT_1, "[2] LEGITIMATE (AUTHENTIC)", cardX + cardW * 0.72f, btnY, 310.0f, 46.0f,
                        monoFont, 0.84f,
                        new float[]{0.08f, 0.38f, 0.24f, 0.96f}, new float[]{0.04f, 0.24f, 0.15f, 0.98f},
                        COL_EMERALD, COL_TEXT_BRIGHT);
            }
            case FEEDBACK -> {
                EmailChallenge ch = mission.getCurrentChallenge();
                boolean ok = mission.isLastAnswerCorrect();
                float[] bCol = ok ? COL_EMERALD : COL_CRIMSON;
                String bTxt = ok ? "DECISION VERIFIED: CORRECT! (+100 PTS)" : "DETECTION ERROR: INCORRECT! (-25 PTS)";
                drawBanner(boxX + 16.0f, boxY + 16.0f, boxW - 32.0f, bTxt, bCol);

                String typeStr = ch.isPhishing() ? "PHISHING ATTACK" : "LEGITIMATE COMMUNICATION";
                drawText(monoFont, monoTextVerts, "CLASSIFICATION: " + typeStr, boxX + 24.0f, boxY + 84.0f, 0.84f, COL_AMBER);
                drawText(monoFont, monoTextVerts, "SENDER ADDRESS: " + ch.getSenderAddress(), boxX + 24.0f, boxY + 112.0f, 0.80f, COL_CYAN);

                drawRoundedBox(boxX + 18.0f, boxY + 146.0f, boxW - 36.0f, boxH - 164.0f, 10.0f, 1.0f, 0.0f, false,
                        COL_PANEL_TOP, COL_PANEL_BOT, new float[]{0.0f, 0.8f, 1.0f, 0.45f}, COL_SHADOW_DARK);
                drawText(monoFont, monoTextVerts, "THREAT ANALYSIS & DEBRIEF:", boxX + 32.0f, boxY + 162.0f, 0.78f, COL_CYAN);
                drawWrappedText(monoFont, monoTextVerts, ch.getExplanation(), boxX + 32.0f, boxY + 194.0f, boxW - 64.0f, 0.82f, COL_TEXT_BODY);

                drawButton(BTN_MISSION_NEXT, "[SPACE] NEXT EMAIL ->", cx, cardY + cardH - 68.0f, 320.0f, 46.0f,
                        monoFont, 0.86f,
                        new float[]{0.08f, 0.30f, 0.45f, 0.96f}, new float[]{0.05f, 0.20f, 0.32f, 0.98f},
                        COL_CYAN, COL_TEXT_BRIGHT);
            }
            case SUMMARY -> {
                boolean passed = mission.isPassed();
                drawBanner(boxX + 16.0f, boxY + 16.0f, boxW - 32.0f,
                        passed ? "LEVEL 1 CLEARED - SERVER ROOM DOOR UNLOCKED!" : "MISSION FAILED (-1 LIFE, 70% REQUIRED)",
                        passed ? COL_EMERALD : COL_CRIMSON);

                float ty = boxY + 86.0f;
                drawText(monoFont, monoTextVerts, "CORRECT CLASSIFICATIONS:   " + mission.getCorrectCount() + " / " + mission.getTotalCount(), boxX + 28.0f, ty, 0.86f, COL_EMERALD);
                drawText(monoFont, monoTextVerts, "INCORRECT CLASSIFICATIONS: " + mission.getIncorrectCount() + " / " + mission.getTotalCount(), boxX + 28.0f, ty + 34.0f, 0.86f, COL_CRIMSON);
                drawText(monoFont, monoTextVerts, "BASE CHALLENGE SCORE:      " + mission.getBaseScore() + " / 600 PTS (" + mission.getPercentageScore() + "%)", boxX + 28.0f, ty + 68.0f, 0.86f, COL_CYAN);

                if (passed) {
                    drawText(monoFont, monoTextVerts, "COMPLETION BONUS:          +" + mission.getCompletionBonus() + " PTS", boxX + 28.0f, ty + 102.0f, 0.84f, COL_AMBER);
                    if (mission.getFlawlessBonus() > 0) {
                        drawText(monoFont, monoTextVerts, "FLAWLESS CLEAR BONUS:      +" + mission.getFlawlessBonus() + " PTS", boxX + 28.0f, ty + 136.0f, 0.84f, COL_EMERALD);
                    }
                } else {
                    drawText(monoFont, monoTextVerts, "REQUIREMENT: AT LEAST 420 PTS (5/6 CORRECT) TO PASS", boxX + 28.0f, ty + 102.0f, 0.82f, COL_AMBER);
                }

                drawText(displayFont, displayTextVerts, "FINAL LEVEL 1 SCORE: " + mission.getScore() + " PTS", boxX + 28.0f, ty + 180.0f, 0.78f, COL_TEXT_BRIGHT);

                float btnY = cardY + cardH - 68.0f;
                drawButton(BTN_MISSION_RETRY, "[R] RETRY MISSION", cardX + cardW * 0.27f, btnY, 270.0f, 46.0f,
                        monoFont, 0.84f, new float[]{0.40f, 0.24f, 0.08f, 0.96f}, new float[]{0.26f, 0.14f, 0.04f, 0.98f}, COL_AMBER, COL_TEXT_BRIGHT);
                drawButton(BTN_MISSION_RETURN, "[ESC] RETURN TO LAB", cardX + cardW * 0.73f, btnY, 270.0f, 46.0f,
                        monoFont, 0.84f, new float[]{0.08f, 0.28f, 0.42f, 0.96f}, new float[]{0.05f, 0.18f, 0.28f, 0.98f}, COL_CYAN, COL_TEXT_BRIGHT);
            }
        }
    }

    private void renderFirewallMission(float cardX, float cardY, float cardW, float cardH, FirewallMission mission) {
        int idx = (mission.getState() == FirewallMission.State.SUMMARY) ? mission.getTotalCount() : mission.getCurrentIndex();
        renderMissionHeader(cardX, cardY, cardW, "LEVEL 2 // FIREWALL DEFENDER", "INCIDENT REPORT",
                idx, mission.getTotalCount(), mission.getScore(), COL_AMBER);

        float cx = cardX + cardW * 0.5f;
        float boxX = cardX + 26.0f, boxY = cardY + 76.0f, boxW = cardW - 52.0f, boxH = cardH - 162.0f;
        drawRoundedBox(boxX, boxY, boxW, boxH, 12.0f, 1.5f, 8.0f, false,
                COL_INSET_TOP, COL_INSET_BOT, new float[]{0.96f, 0.62f, 0.04f, 0.45f}, COL_SHADOW_DARK);

        switch (mission.getState()) {
            case INSPECTING -> {
                NetworkPacketChallenge ch = mission.getCurrentChallenge();
                drawBadge(boxX + 115.0f, boxY + 14.0f, "PACKET INSPECTION", COL_AMBER);
                drawBadge(boxX + boxW - 140.0f, boxY + 14.0f, "BLOCKED: " + mission.getMaliciousBlockedCount() + "/5", COL_CRIMSON);

                drawText(monoFont, monoTextVerts, "SOURCE IP:      " + ch.getSourceIp(), boxX + 20.0f, boxY + 52.0f, 0.80f, COL_AMBER);
                drawText(monoFont, monoTextVerts, "DESTINATION IP: " + ch.getDestinationIp(), boxX + 20.0f, boxY + 80.0f, 0.80f, COL_CYAN);
                drawText(monoFont, monoTextVerts, "PORT / PROTO:   PORT " + ch.getPort() + " (" + ch.getProtocol() + ")", boxX + 20.0f, boxY + 108.0f, 0.80f, COL_TEXT_BRIGHT);

                drawRoundedBox(boxX + 18.0f, boxY + 140.0f, boxW - 36.0f, 2.0f, 1.0f, 0.0f, 0.0f, false,
                        new float[]{0.45f, 0.30f, 0.15f, 0.7f}, new float[]{0.45f, 0.30f, 0.15f, 0.7f}, COL_AMBER, COL_SHADOW_DARK);

                drawText(monoFont, monoTextVerts, "TRAFFIC BEHAVIOR TELEMETRY:", boxX + 20.0f, boxY + 154.0f, 0.74f, COL_TEXT_MUTED);
                drawWrappedText(monoFont, monoTextVerts, ch.getActivitySummary(), boxX + 20.0f, boxY + 182.0f, boxW - 40.0f, 0.84f, COL_TEXT_BRIGHT);

                float btnY = cardY + cardH - 68.0f;
                drawButton(BTN_MISSION_OPT_0, "[1] ALLOW (PERMIT TRAFFIC)", cardX + cardW * 0.28f, btnY, 310.0f, 46.0f,
                        monoFont, 0.84f,
                        new float[]{0.08f, 0.38f, 0.24f, 0.96f}, new float[]{0.04f, 0.24f, 0.15f, 0.98f},
                        COL_EMERALD, COL_TEXT_BRIGHT);
                drawButton(BTN_MISSION_OPT_1, "[2] BLOCK (DROP PACKET)", cardX + cardW * 0.72f, btnY, 310.0f, 46.0f,
                        monoFont, 0.84f,
                        new float[]{0.44f, 0.11f, 0.14f, 0.96f}, new float[]{0.28f, 0.06f, 0.09f, 0.98f},
                        COL_CRIMSON, COL_TEXT_BRIGHT);
            }
            case FEEDBACK -> {
                NetworkPacketChallenge ch = mission.getCurrentChallenge();
                boolean ok = mission.isLastAnswerCorrect();
                drawBanner(boxX + 16.0f, boxY + 16.0f, boxW - 32.0f,
                        ok ? "FIREWALL RULE VERIFIED: CORRECT! (+100 PTS)" : "POLICY BREACH: INCORRECT! (-25 PTS)",
                        ok ? COL_EMERALD : COL_CRIMSON);

                String mandated = ch.isMalicious() ? "BLOCK (MALICIOUS TRAFFIC)" : "ALLOW (LEGITIMATE SERVICE)";
                drawText(monoFont, monoTextVerts, "MANDATED ACTION: " + mandated, boxX + 24.0f, boxY + 84.0f, 0.84f, COL_AMBER);
                drawText(monoFont, monoTextVerts, "TARGET PORT:     PORT " + ch.getPort() + " (" + ch.getProtocol() + ")", boxX + 24.0f, boxY + 112.0f, 0.80f, COL_CYAN);

                drawRoundedBox(boxX + 18.0f, boxY + 146.0f, boxW - 36.0f, boxH - 164.0f, 10.0f, 1.0f, 0.0f, false,
                        COL_PANEL_TOP, COL_PANEL_BOT, new float[]{0.96f, 0.62f, 0.04f, 0.45f}, COL_SHADOW_DARK);
                drawText(monoFont, monoTextVerts, "NETWORK FORENSIC DEBRIEF:", boxX + 32.0f, boxY + 162.0f, 0.78f, COL_AMBER);
                drawWrappedText(monoFont, monoTextVerts, ch.getExplanation(), boxX + 32.0f, boxY + 194.0f, boxW - 64.0f, 0.82f, COL_TEXT_BODY);

                drawButton(BTN_MISSION_NEXT, "[SPACE] NEXT PACKET ->", cx, cardY + cardH - 68.0f, 320.0f, 46.0f,
                        monoFont, 0.86f,
                        new float[]{0.18f, 0.24f, 0.40f, 0.96f}, new float[]{0.12f, 0.16f, 0.28f, 0.98f},
                        COL_CYAN, COL_TEXT_BRIGHT);
            }
            case SUMMARY -> {
                boolean passed = mission.isPassed();
                drawBanner(boxX + 16.0f, boxY + 16.0f, boxW - 32.0f,
                        passed ? "LEVEL 2 CLEARED - DIGITAL VAULT DOOR UNLOCKED!" : "DEFENSE BREACHED (-1 LIFE, 70% REQUIRED)",
                        passed ? COL_EMERALD : COL_CRIMSON);

                float ty = boxY + 82.0f;
                drawText(monoFont, monoTextVerts, "CORRECT POLICY DECISIONS:  " + mission.getCorrectCount() + " / " + mission.getTotalCount(), boxX + 28.0f, ty, 0.84f, COL_EMERALD);
                drawText(monoFont, monoTextVerts, "INCORRECT DECISIONS:       " + mission.getIncorrectCount() + " / " + mission.getTotalCount(), boxX + 28.0f, ty + 30.0f, 0.84f, COL_CRIMSON);
                drawText(monoFont, monoTextVerts, "MALICIOUS THREATS BLOCKED: " + mission.getMaliciousBlockedCount() + " / " + mission.getTotalMaliciousCount(), boxX + 28.0f, ty + 60.0f, 0.84f, COL_AMBER);
                drawText(monoFont, monoTextVerts, "BASE CHALLENGE SCORE:      " + mission.getBaseScore() + " / 800 PTS (" + mission.getPercentageScore() + "%)", boxX + 28.0f, ty + 90.0f, 0.84f, COL_CYAN);

                if (passed) {
                    drawText(monoFont, monoTextVerts, "COMPLETION BONUS:          +" + mission.getCompletionBonus() + " PTS", boxX + 28.0f, ty + 120.0f, 0.82f, COL_AMBER);
                    if (mission.getFlawlessBonus() > 0) {
                        drawText(monoFont, monoTextVerts, "FLAWLESS DEFENSE BONUS:    +" + mission.getFlawlessBonus() + " PTS", boxX + 28.0f, ty + 148.0f, 0.82f, COL_EMERALD);
                    }
                } else {
                    drawText(monoFont, monoTextVerts, "REQUIREMENT: AT LEAST 560 PTS (7/8 CORRECT) TO PASS", boxX + 28.0f, ty + 120.0f, 0.80f, COL_AMBER);
                }

                drawText(displayFont, displayTextVerts, "FINAL LEVEL 2 SCORE: " + mission.getScore() + " PTS", boxX + 28.0f, ty + 190.0f, 0.78f, COL_TEXT_BRIGHT);

                float btnY = cardY + cardH - 68.0f;
                drawButton(BTN_MISSION_RETRY, "[R] RETRY MISSION", cardX + cardW * 0.27f, btnY, 270.0f, 46.0f,
                        monoFont, 0.84f, new float[]{0.40f, 0.24f, 0.08f, 0.96f}, new float[]{0.26f, 0.14f, 0.04f, 0.98f}, COL_AMBER, COL_TEXT_BRIGHT);
                drawButton(BTN_MISSION_RETURN, "[ESC] RETURN TO ROOM", cardX + cardW * 0.73f, btnY, 270.0f, 46.0f,
                        monoFont, 0.84f, new float[]{0.08f, 0.28f, 0.42f, 0.96f}, new float[]{0.05f, 0.18f, 0.28f, 0.98f}, COL_CYAN, COL_TEXT_BRIGHT);
            }
        }
    }

    private void renderEncryptionMission(float cardX, float cardY, float cardW, float cardH, EncryptionMission mission) {
        int idx = (mission.getState() == EncryptionMission.State.SUMMARY) ? mission.getTotalCount() : mission.getCurrentIndex();
        renderMissionHeader(cardX, cardY, cardW, "LEVEL 3 // ENCRYPTION MASTER", "VAULT AUDIT",
                idx, mission.getTotalCount(), mission.getScore(), COL_VIOLET);

        float cx = cardX + cardW * 0.5f;

        switch (mission.getState()) {
            case INSPECTING -> {
                CryptoChallenge ch = mission.getCurrentChallenge();
                float boxX = cardX + 26.0f, boxY = cardY + 74.0f, boxW = cardW - 52.0f, boxH = 216.0f;
                drawRoundedBox(boxX, boxY, boxW, boxH, 12.0f, 1.5f, 8.0f, false,
                        COL_INSET_TOP, COL_INSET_BOT, new float[]{0.66f, 0.33f, 0.97f, 0.55f}, COL_SHADOW_DARK);

                String typeBadge = ch.getType().name().replace('_', ' ');
                drawBadge(boxX + 115.0f, boxY + 14.0f, typeBadge, COL_VIOLET);
                drawText(monoFont, monoTextVerts, ch.getPromptHeader(), boxX + 236.0f, boxY + 18.0f, 0.78f, COL_CYAN);

                drawWrappedText(monoFont, monoTextVerts, ch.getCiphertextOrScenario(), boxX + 20.0f, boxY + 56.0f, boxW - 40.0f, 0.84f, COL_AMBER);

                drawRoundedBox(boxX + 18.0f, boxY + 142.0f, boxW - 36.0f, 2.0f, 1.0f, 0.0f, 0.0f, false,
                        new float[]{0.45f, 0.24f, 0.70f, 0.7f}, new float[]{0.45f, 0.24f, 0.70f, 0.7f}, COL_VIOLET, COL_SHADOW_DARK);
                drawWrappedText(monoFont, monoTextVerts, ch.getClueOrKey(), boxX + 20.0f, boxY + 158.0f, boxW - 40.0f, 0.80f, COL_CYAN);

                String[] options = ch.getOptions();
                String[] optIds = {BTN_MISSION_OPT_0, BTN_MISSION_OPT_1, BTN_MISSION_OPT_2};
                float optStartY = cardY + 306.0f;
                float optStepY = 56.0f;

                for (int i = 0; i < 3; i++) {
                    drawButton(optIds[i], "[" + (i + 1) + "] " + options[i], cx, optStartY + i * optStepY, boxW - 20.0f, 44.0f,
                            monoFont, 0.82f,
                            new float[]{0.11f, 0.09f, 0.24f, 0.95f}, new float[]{0.07f, 0.05f, 0.16f, 0.98f},
                            COL_VIOLET, COL_TEXT_BRIGHT);
                }

                drawTextCentered(monoFont, monoTextVerts, "PRESS [1] [2] [3] OR CLICK AN OPTION  |  [ESC] EXIT", cx, cardY + cardH - 36.0f, 0.72f, COL_TEXT_MUTED);
            }
            case FEEDBACK -> {
                CryptoChallenge ch = mission.getCurrentChallenge();
                boolean ok = mission.isLastAnswerCorrect();
                float boxX = cardX + 26.0f, boxY = cardY + 76.0f, boxW = cardW - 52.0f, boxH = cardH - 162.0f;
                drawRoundedBox(boxX, boxY, boxW, boxH, 12.0f, 1.5f, 8.0f, false,
                        COL_INSET_TOP, COL_INSET_BOT, new float[]{0.66f, 0.33f, 0.97f, 0.55f}, COL_SHADOW_DARK);

                drawBanner(boxX + 16.0f, boxY + 16.0f, boxW - 32.0f,
                        ok ? "DECRYPTED! +100 PTS" : "DECRYPTION FAILED! -25 PTS",
                        ok ? COL_EMERALD : COL_CRIMSON);

                int cIdx = ch.getCorrectOptionIndex();
                drawText(monoFont, monoTextVerts, "CORRECT SOLUTION:", boxX + 24.0f, boxY + 82.0f, 0.78f, COL_CYAN);
                drawText(monoFont, monoTextVerts, "[" + (cIdx + 1) + "] " + ch.getOptions()[cIdx], boxX + 24.0f, boxY + 110.0f, 0.84f, COL_AMBER);

                drawRoundedBox(boxX + 18.0f, boxY + 146.0f, boxW - 36.0f, boxH - 164.0f, 10.0f, 1.0f, 0.0f, false,
                        COL_PANEL_TOP, COL_PANEL_BOT, new float[]{0.66f, 0.33f, 0.97f, 0.45f}, COL_SHADOW_DARK);
                drawText(monoFont, monoTextVerts, "CRYPTOGRAPHIC DEBRIEF:", boxX + 32.0f, boxY + 162.0f, 0.78f, COL_VIOLET);
                drawWrappedText(monoFont, monoTextVerts, ch.getExplanation(), boxX + 32.0f, boxY + 194.0f, boxW - 64.0f, 0.82f, COL_TEXT_BODY);

                drawButton(BTN_MISSION_NEXT, "[SPACE] NEXT PUZZLE ->", cx, cardY + cardH - 68.0f, 320.0f, 46.0f,
                        monoFont, 0.86f,
                        new float[]{0.24f, 0.14f, 0.44f, 0.96f}, new float[]{0.15f, 0.08f, 0.30f, 0.98f},
                        COL_VIOLET, COL_TEXT_BRIGHT);
            }
            case SUMMARY -> {
                float boxX = cardX + 26.0f, boxY = cardY + 76.0f, boxW = cardW - 52.0f, boxH = cardH - 162.0f;
                drawRoundedBox(boxX, boxY, boxW, boxH, 12.0f, 1.5f, 8.0f, false,
                        COL_INSET_TOP, COL_INSET_BOT, new float[]{0.66f, 0.33f, 0.97f, 0.55f}, COL_SHADOW_DARK);

                boolean unlocked = mission.isVaultUnlocked();
                drawBanner(boxX + 16.0f, boxY + 16.0f, boxW - 32.0f,
                        unlocked ? "DIGITAL VAULT UNLOCKED - ALL MISSIONS COMPLETE!" : "VAULT LOCKED (-1 LIFE, MINIMUM 70% REQUIRED)",
                        unlocked ? COL_EMERALD : COL_CRIMSON);

                float ty = boxY + 86.0f;
                drawText(monoFont, monoTextVerts, "CORRECT PUZZLES:   " + mission.getCorrectCount() + " / " + mission.getTotalCount(), boxX + 28.0f, ty, 0.86f, COL_EMERALD);
                drawText(monoFont, monoTextVerts, "INCORRECT PUZZLES: " + mission.getIncorrectCount() + " / " + mission.getTotalCount(), boxX + 28.0f, ty + 34.0f, 0.86f, COL_CRIMSON);
                drawText(monoFont, monoTextVerts, "BASE CIPHER SCORE: " + mission.getBaseScore() + " / 600 PTS (" + mission.getPercentageScore() + "%)", boxX + 28.0f, ty + 68.0f, 0.86f, COL_CYAN);

                if (unlocked) {
                    drawText(monoFont, monoTextVerts, "VAULT UNLOCK BONUS:     +" + mission.getCompletionBonus() + " PTS", boxX + 28.0f, ty + 102.0f, 0.84f, COL_AMBER);
                    if (mission.getFlawlessBonus() > 0) {
                        drawText(monoFont, monoTextVerts, "FLAWLESS CIPHER BONUS:  +" + mission.getFlawlessBonus() + " PTS", boxX + 28.0f, ty + 136.0f, 0.84f, COL_EMERALD);
                    }
                } else {
                    drawText(monoFont, monoTextVerts, "REQUIREMENT: AT LEAST 420 PTS (5/6 CORRECT) TO UNLOCK VAULT", boxX + 28.0f, ty + 102.0f, 0.82f, COL_AMBER);
                }

                drawText(displayFont, displayTextVerts, "FINAL LEVEL 3 SCORE: " + mission.getScore() + " PTS", boxX + 28.0f, ty + 180.0f, 0.78f, COL_TEXT_BRIGHT);

                float btnY = cardY + cardH - 68.0f;
                if (unlocked) {
                    drawButton(BTN_MISSION_RETRY, "[R] RETRY", cardX + cardW * 0.19f, btnY, 190.0f, 46.0f,
                            monoFont, 0.82f, new float[]{0.40f, 0.24f, 0.08f, 0.96f}, new float[]{0.26f, 0.14f, 0.04f, 0.98f}, COL_AMBER, COL_TEXT_BRIGHT);
                    drawButton(BTN_MISSION_RESULTS, "[V / ENTER] FINAL RESULTS", cardX + cardW * 0.50f, btnY, 270.0f, 46.0f,
                            monoFont, 0.84f, new float[]{0.08f, 0.40f, 0.24f, 0.98f}, new float[]{0.04f, 0.26f, 0.15f, 0.98f}, COL_EMERALD, COL_TEXT_BRIGHT);
                    drawButton(BTN_MISSION_RETURN, "[ESC] ROOM", cardX + cardW * 0.81f, btnY, 190.0f, 46.0f,
                            monoFont, 0.82f, new float[]{0.22f, 0.14f, 0.42f, 0.96f}, new float[]{0.14f, 0.08f, 0.28f, 0.98f}, COL_VIOLET, COL_TEXT_BRIGHT);
                } else {
                    drawButton(BTN_MISSION_RETRY, "[R] RETRY MISSION", cardX + cardW * 0.27f, btnY, 270.0f, 46.0f,
                            monoFont, 0.84f, new float[]{0.40f, 0.24f, 0.08f, 0.96f}, new float[]{0.26f, 0.14f, 0.04f, 0.98f}, COL_AMBER, COL_TEXT_BRIGHT);
                    drawButton(BTN_MISSION_RETURN, "[ESC] RETURN TO ROOM", cardX + cardW * 0.73f, btnY, 270.0f, 46.0f,
                            monoFont, 0.84f, new float[]{0.22f, 0.14f, 0.42f, 0.96f}, new float[]{0.14f, 0.08f, 0.28f, 0.98f}, COL_VIOLET, COL_TEXT_BRIGHT);
                }
            }
        }
    }

    // ---------------------------------------------------------
    // 5. PAUSE MENU
    // ---------------------------------------------------------
    private void renderPauseMenu(int winW, int winH, GameManager gm) {
        drawRoundedBox(0, 0, winW, winH, 0.0f, 0.0f, 0.0f, false,
                new float[]{0.015f, 0.025f, 0.055f, 0.78f}, new float[]{0.01f, 0.015f, 0.04f, 0.84f},
                new float[]{0, 0, 0, 0}, COL_SHADOW_DARK);

        float panelW = 520.0f;
        float panelH = 420.0f;
        float px = (winW - panelW) * 0.5f;
        float py = (winH - panelH) * 0.5f;
        float cx = winW * 0.5f;

        drawRoundedBox(px, py, panelW, panelH, 16.0f, 2.0f, 24.0f, false,
                COL_PANEL_TOP, COL_PANEL_BOT, COL_CYAN, COL_SHADOW_DARK);

        drawRoundedBox(px + 4.0f, py + 4.0f, panelW - 8.0f, 54.0f, 12.0f, 1.0f, 0.0f, true,
                new float[]{0.08f, 0.16f, 0.28f, 0.98f}, new float[]{0.05f, 0.10f, 0.20f, 0.98f},
                new float[]{0.0f, 0.85f, 1.0f, 0.5f}, COL_SHADOW_DARK);
        drawTextCentered(displayFont, displayTextVerts, "SYSTEM PAUSED", cx, py + 12.0f, 0.86f, COL_CYAN);

        // Session Telemetry Strip
        String stats = "SCORE: " + gm.getTotalScore() + " PTS   |   CLEARED: " + gm.getCompletedCount() + "/3   |   LIVES: " + gm.getLives();
        drawRoundedBox(px + 28.0f, py + 72.0f, panelW - 56.0f, 34.0f, 8.0f, 1.0f, 0.0f, false,
                COL_INSET_TOP, COL_INSET_BOT, new float[]{0.2f, 0.4f, 0.6f, 0.45f}, COL_SHADOW_DARK);
        drawTextCentered(monoFont, monoTextVerts, stats, cx, py + 79.0f, 0.74f, COL_TEXT_BODY);

        String[] ids = {BTN_PAUSE_RESUME, BTN_PAUSE_BRIEFING, BTN_PAUSE_RESTART, BTN_PAUSE_EXIT};
        String[] labels = {
                "[ESC / 1] RESUME OPERATION",
                "[2] VIEW MISSION DOSSIER",
                "[3] RESTART SIMULATION",
                "[4] EXIT APPLICATION"
        };
        float[][] topFills = {
                {0.08f, 0.38f, 0.24f, 0.96f},
                {0.08f, 0.26f, 0.42f, 0.96f},
                {0.40f, 0.24f, 0.08f, 0.96f},
                {0.42f, 0.11f, 0.14f, 0.96f}
        };
        float[][] botFills = {
                {0.04f, 0.24f, 0.15f, 0.98f},
                {0.05f, 0.16f, 0.28f, 0.98f},
                {0.26f, 0.14f, 0.04f, 0.98f},
                {0.26f, 0.06f, 0.09f, 0.98f}
        };
        float[][] borders = {COL_EMERALD, COL_CYAN, COL_AMBER, COL_CRIMSON};

        for (int i = 0; i < 4; i++) {
            drawButton(ids[i], labels[i], cx, py + 124.0f + i * 66.0f, 380.0f, 48.0f,
                    monoFont, 0.86f, topFills[i], botFills[i], borders[i], COL_TEXT_BRIGHT);
        }

        flushLayer();
    }

    // ---------------------------------------------------------
    // 6. FINAL RESULTS EXECUTIVE DEBRIEF
    // ---------------------------------------------------------
    private void renderFinalResults(int winW, int winH, GameManager gm) {
        drawRoundedBox(0, 0, winW, winH, 0.0f, 0.0f, 0.0f, false,
                new float[]{0.03f, 0.05f, 0.095f, 1.0f}, new float[]{0.015f, 0.025f, 0.05f, 1.0f},
                new float[]{0, 0, 0, 0}, COL_SHADOW_DARK);

        float cardW = getMissionCardWidth(winW);
        float cardH = getMissionCardHeight(winH);
        float cardX = (winW - cardW) * 0.5f;
        float cardY = (winH - cardH) * 0.5f;
        float cx = winW * 0.5f;

        drawRoundedBox(cardX, cardY, cardW, cardH, 16.0f, 2.0f, 22.0f, false,
                COL_PANEL_TOP, COL_PANEL_BOT, COL_EMERALD, COL_SHADOW_DARK);

        drawRoundedBox(cardX + 4.0f, cardY + 4.0f, cardW - 8.0f, 54.0f, 12.0f, 1.0f, 0.0f, true,
                new float[]{0.08f, 0.16f, 0.28f, 0.98f}, new float[]{0.05f, 0.10f, 0.20f, 0.98f},
                new float[]{0.06f, 0.72f, 0.50f, 0.55f}, COL_SHADOW_DARK);
        drawTextCentered(displayFont, displayTextVerts, "CYBER QUEST // EXECUTIVE MISSION DEBRIEF", cx, cardY + 13.0f, 0.82f, COL_EMERALD);

        float padX = cardX + 28.0f;
        float innerW = cardW - 56.0f;

        // Glowing Rank Badge Card
        GameManager.Rank rank = gm.evaluateRank();
        float[] rankAccent = switch (rank) {
            case CYBER_GUARDIAN -> COL_EMERALD;
            case SECURITY_DEFENDER -> COL_CYAN;
            case CYBER_EXPLORER -> COL_AMBER;
            default -> COL_CRIMSON;
        };
        drawRoundedBox(padX, cardY + 72.0f, innerW, 74.0f, 12.0f, 2.0f, 10.0f, false,
                new float[]{rankAccent[0] * 0.24f, rankAccent[1] * 0.24f, rankAccent[2] * 0.24f, 0.95f},
                new float[]{rankAccent[0] * 0.12f, rankAccent[1] * 0.12f, rankAccent[2] * 0.12f, 0.98f},
                rankAccent, new float[]{rankAccent[0], rankAccent[1], rankAccent[2], 0.35f});
        drawTextCentered(displayFont, displayTextVerts, "ACHIEVEMENT RANK: " + gm.getRankDisplayName(), cx, cardY + 80.0f, 0.84f, COL_TEXT_BRIGHT);
        drawTextCentered(monoFont, monoTextVerts, gm.getRankDescription(), cx, cardY + 118.0f, 0.76f, COL_TEXT_BODY);

        // 3-Column KPI Stat Grid
        float kpiY = cardY + 162.0f;
        float gap = 16.0f;
        float kpiW = (innerW - gap * 2.0f) / 3.0f;
        drawKpiCard(padX, kpiY, kpiW, 88.0f, "TOTAL VALIDATED SCORE", gm.getTotalScore() + " / 2900", COL_AMBER);
        drawKpiCard(padX + kpiW + gap, kpiY, kpiW, 88.0f, "CHALLENGE ACCURACY", gm.getTotalCorrect() + " OK  |  " + gm.getTotalIncorrect() + " ERR", COL_CYAN);
        drawKpiCard(padX + (kpiW + gap) * 2.0f, kpiY, kpiW, 88.0f, "REMAINING LIVES", gm.getLives() + " / 3 SHIELDS", gm.getLives() > 0 ? COL_EMERALD : COL_CRIMSON);

        // Per-Level Completion Cards
        float lvlY = cardY + 266.0f;
        float lvlH = cardH - 354.0f;
        drawLevelSummaryCard(padX, lvlY, kpiW, lvlH, "LEVEL 01", "PHISHING HUNTER",
                gm.isLevel1Completed(), gm.getLevel1BestScore(), COL_CYAN);
        drawLevelSummaryCard(padX + kpiW + gap, lvlY, kpiW, lvlH, "LEVEL 02", "FIREWALL DEFENDER",
                gm.isLevel2Completed(), gm.getLevel2BestScore(), COL_AMBER);
        drawLevelSummaryCard(padX + (kpiW + gap) * 2.0f, lvlY, kpiW, lvlH, "LEVEL 03", "ENCRYPTION MASTER",
                gm.isLevel3Completed(), gm.getLevel3BestScore(), COL_VIOLET);

        float btnY = cardY + cardH - 68.0f;
        drawButton(BTN_FINAL_RETRY, "[R] PLAY AGAIN", cardX + cardW * 0.28f, btnY, 270.0f, 46.0f,
                monoFont, 0.86f, new float[]{0.08f, 0.38f, 0.24f, 0.96f}, new float[]{0.04f, 0.24f, 0.15f, 0.98f}, COL_EMERALD, COL_TEXT_BRIGHT);
        drawButton(BTN_FINAL_EXIT, "[ESC] EXIT APPLICATION", cardX + cardW * 0.72f, btnY, 270.0f, 46.0f,
                monoFont, 0.86f, new float[]{0.44f, 0.11f, 0.14f, 0.96f}, new float[]{0.28f, 0.06f, 0.09f, 0.98f}, COL_CRIMSON, COL_TEXT_BRIGHT);

        flushLayer();
    }

    private void drawKpiCard(float x, float y, float w, float h, String title, String value, float[] accent) {
        drawRoundedBox(x, y, w, h, 10.0f, 1.5f, 6.0f, false,
                COL_INSET_TOP, COL_INSET_BOT, new float[]{accent[0], accent[1], accent[2], 0.55f}, COL_SHADOW_DARK);
        drawTextCentered(monoFont, monoTextVerts, title, x + w * 0.5f, y + 14.0f, 0.72f, COL_TEXT_MUTED);
        drawTextCentered(displayFont, displayTextVerts, value, x + w * 0.5f, y + 40.0f, 0.74f, accent);
    }

    private void drawLevelSummaryCard(float x, float y, float w, float h,
                                      String levelTag, String title, boolean cleared, int score, float[] accent) {
        float[] border = cleared ? COL_EMERALD : new float[]{0.35f, 0.20f, 0.22f, 0.65f};
        drawRoundedBox(x, y, w, h, 10.0f, 1.5f, 6.0f, false,
                COL_INSET_TOP, COL_INSET_BOT, border, COL_SHADOW_DARK);
        drawText(monoFont, monoTextVerts, levelTag, x + 16.0f, y + 14.0f, 0.74f, accent);
        drawText(monoFont, monoTextVerts, title, x + 16.0f, y + 38.0f, 0.82f, COL_TEXT_BRIGHT);

        String statusTxt = cleared ? "CLEARED  (" + score + " PTS)" : "INCOMPLETE";
        drawText(monoFont, monoTextVerts, statusTxt, x + 16.0f, y + h - 32.0f, 0.80f, cleared ? COL_EMERALD : COL_CRIMSON);
    }

    // ---------------------------------------------------------
    // UI COMPONENT PRIMITIVES (BADGES, BANNERS, HOVER BUTTONS)
    // ---------------------------------------------------------
    private void drawBadge(float centerX, float y, String text, float[] accent) {
        float bw = monoFont.measure(text, 0.72f) + 26.0f;
        float bx = centerX - bw * 0.5f;
        drawRoundedBox(bx, y, bw, 26.0f, 13.0f, 1.2f, 4.0f, false,
                new float[]{accent[0] * 0.20f, accent[1] * 0.20f, accent[2] * 0.20f, 0.90f},
                new float[]{accent[0] * 0.10f, accent[1] * 0.10f, accent[2] * 0.10f, 0.95f},
                new float[]{accent[0], accent[1], accent[2], 0.80f}, COL_SHADOW_DARK);
        drawTextCentered(monoFont, monoTextVerts, text, centerX, y + 4.0f, 0.72f, accent);
    }

    private void drawBanner(float x, float y, float w, String text, float[] accent) {
        drawRoundedBox(x, y, w, 48.0f, 10.0f, 1.5f, 8.0f, false,
                new float[]{accent[0] * 0.30f, accent[1] * 0.30f, accent[2] * 0.30f, 0.94f},
                new float[]{accent[0] * 0.16f, accent[1] * 0.16f, accent[2] * 0.16f, 0.96f},
                accent, new float[]{accent[0], accent[1], accent[2], 0.35f});
        drawTextCentered(displayFont, displayTextVerts, text, x + w * 0.5f, y + 10.0f, 0.72f, COL_TEXT_BRIGHT);
    }

    private void drawButton(String id, String label,
                            float centerX, float y, float minWidth, float height,
                            FontAtlas font, float scale,
                            float[] topCol, float[] botCol, float[] borderCol, float[] textCol) {
        float textW = font.measure(label, scale);
        float actualW = Math.max(minWidth, textW + 56.0f);
        float x = centerX - actualW * 0.5f;

        float[] rect = {x, y, actualW, height};
        buttonBounds.put(id, rect);

        boolean hovered = hoverEnabled
                && liveMouseX >= x && liveMouseX <= x + actualW
                && liveMouseY >= y && liveMouseY <= y + height;

        float[] drawTop = hovered ? brighten(topCol, 0.12f) : topCol;
        float[] drawBot = hovered ? brighten(botCol, 0.09f) : botCol;
        float[] drawBorder = hovered ? brighten(borderCol, 0.25f) : new float[]{borderCol[0], borderCol[1], borderCol[2], 0.85f};
        float[] drawShadow = hovered ? new float[]{borderCol[0], borderCol[1], borderCol[2], 0.45f} : COL_SHADOW_DARK;

        drawRoundedBox(x, y, actualW, height, 10.0f, hovered ? 2.4f : 1.5f, hovered ? 14.0f : 8.0f, false,
                drawTop, drawBot, drawBorder, drawShadow);

        List<Float> targetVerts = (font == displayFont) ? displayTextVerts : monoTextVerts;
        float textY = y + (height - font.lineHeight * scale) * 0.5f;
        if (hovered) {
            drawText(font, targetVerts, ">", x + 16.0f, textY, scale, drawBorder);
        }
        drawTextCentered(font, targetVerts, label, centerX, textY, scale, textCol);
    }

    private static float[] brighten(float[] c, float delta) {
        return new float[]{
                Math.min(1.0f, c[0] + delta),
                Math.min(1.0f, c[1] + delta),
                Math.min(1.0f, c[2] + delta),
                Math.min(1.0f, c[3] + delta)
        };
    }

    // ---------------------------------------------------------
    // SDF & BATCHED TEXT RENDERING PRIMITIVES
    // ---------------------------------------------------------
    private void drawRoundedBox(float x, float y, float w, float h,
                                float cornerRadius, float borderWidth, float shadowBlur, boolean scanline,
                                float[] topCol, float[] botCol, float[] borderCol, float[] shadowCol) {
        // Flush any queued text before drawing an SDF surface on top (guarantees exact painter's order)
        flushLayer();

        glUseProgram(sdfProgram);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer fb = stack.floats(orthoMatrix);
            glUniformMatrix4fv(sdfOrthoLoc, false, fb);
        }
        glUniform4f(sdfBoundsLoc, x, y, w, h);
        glUniform1f(sdfShadowPadLoc, shadowBlur + 2.0f);
        glUniform2f(sdfHalfSizeLoc, w * 0.5f, h * 0.5f);
        glUniform1f(sdfCornerRadLoc, cornerRadius);
        glUniform1f(sdfBorderWidthLoc, borderWidth);
        glUniform1f(sdfShadowBlurLoc, shadowBlur);
        glUniform1f(sdfScanlineLoc, scanline ? 1.0f : 0.0f);
        glUniform1f(sdfTimeLoc, currentTime);

        glUniform4f(sdfTopColLoc, topCol[0], topCol[1], topCol[2], topCol[3]);
        glUniform4f(sdfBotColLoc, botCol[0], botCol[1], botCol[2], botCol[3]);
        glUniform4f(sdfBorderColLoc, borderCol[0], borderCol[1], borderCol[2], borderCol[3]);
        glUniform4f(sdfShadowColLoc, shadowCol[0], shadowCol[1], shadowCol[2], shadowCol[3]);

        glBindVertexArray(sdfVao);
        glDrawArrays(GL_TRIANGLES, 0, 6);
    }

    private void flushLayer() {
        flushText(monoTextVerts, monoFont.textureId);
        flushText(displayTextVerts, displayFont.textureId);
    }

    private void flushText(List<Float> verts, int textureId) {
        if (verts.isEmpty()) return;

        float[] buffer = new float[verts.size()];
        for (int i = 0; i < verts.size(); i++) buffer[i] = verts.get(i);
        verts.clear();

        glUseProgram(textProgram);
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, textureId);
        glUniform1i(textAtlasLoc, 0);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer fb = stack.floats(orthoMatrix);
            glUniformMatrix4fv(textOrthoLoc, false, fb);
        }

        glBindVertexArray(textVao);
        glBindBuffer(GL_ARRAY_BUFFER, textVbo);
        glBufferData(GL_ARRAY_BUFFER, buffer, GL_STREAM_DRAW);
        glDrawArrays(GL_TRIANGLES, 0, buffer.length / 8);
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    private void drawTextCentered(FontAtlas font, List<Float> verts, String text,
                                  float centerX, float y, float scale, float[] color) {
        float w = font.measure(text, scale);
        drawText(font, verts, text, centerX - w * 0.5f, y, scale, color);
    }

    private void drawWrappedText(FontAtlas font, List<Float> verts, String text,
                                 float startX, float startY, float maxWidth, float scale, float[] color) {
        if (text == null || text.isEmpty()) return;
        String[] paragraphs = text.split("\n");
        float curY = startY;
        float stepY = font.lineHeight * scale + 4.0f * scale;

        for (String para : paragraphs) {
            String[] words = para.split(" ");
            StringBuilder line = new StringBuilder();
            for (String w : words) {
                String candidate = line.length() == 0 ? w : line + " " + w;
                if (line.length() > 0 && font.measure(candidate, scale) > maxWidth) {
                    drawText(font, verts, line.toString(), startX, curY, scale, color);
                    curY += stepY;
                    line = new StringBuilder(w);
                } else {
                    line = new StringBuilder(candidate);
                }
            }
            if (line.length() > 0) {
                drawText(font, verts, line.toString(), startX, curY, scale, color);
                curY += stepY;
            }
        }
    }

    private void drawText(FontAtlas font, List<Float> verts, String text,
                          float startX, float startY, float scale, float[] color) {
        if (text == null || text.isEmpty()) return;
        float curX = startX;
        float curY = startY;
        float lineAdvance = font.lineHeight * scale + 4.0f * scale;

        for (int i = 0; i < text.length(); i++) {
            char raw = text.charAt(i);
            if (raw == '\n') {
                curX = startX;
                curY += lineAdvance;
                continue;
            }
            char c = sanitizeChar(raw);
            if (c != ' ') {
                float qx = curX - FontAtlas.PAD_X * scale;
                float qy = curY - FontAtlas.PAD_Y * scale;
                float qw = font.drawW[c] * scale;
                float qh = font.lineHeight * scale;
                // Subtle 1px drop shadow for razor-sharp contrast
                addTexturedQuad(verts, qx + 1.0f, qy + 1.4f, qw, qh, font.u1[c], font.v1[c], font.u2[c], font.v2[c],
                        0.02f, 0.03f, 0.06f, 0.72f * color[3]);
                addTexturedQuad(verts, qx, qy, qw, qh, font.u1[c], font.v1[c], font.u2[c], font.v2[c],
                        color[0], color[1], color[2], color[3]);
            }
            curX += font.widths[c] * scale;
        }
    }

    private static char sanitizeChar(char raw) {
        if (raw == '—' || raw == '–') return '-';
        if (raw == '·') return '|';
        if (raw >= FontAtlas.FIRST_CHAR && raw <= FontAtlas.LAST_CHAR) return raw;
        return ' ';
    }

    public void cleanup() {
        displayFont.cleanup();
        monoFont.cleanup();
        glDeleteProgram(sdfProgram);
        glDeleteVertexArrays(sdfVao);
        glDeleteBuffers(sdfVbo);
        glDeleteProgram(textProgram);
        glDeleteVertexArrays(textVao);
        glDeleteBuffers(textVbo);
    }

    private static int linkProgram(String vsSrc, String fsSrc) {
        int vs = glCreateShader(GL_VERTEX_SHADER);
        glShaderSource(vs, vsSrc);
        glCompileShader(vs);

        int fs = glCreateShader(GL_FRAGMENT_SHADER);
        glShaderSource(fs, fsSrc);
        glCompileShader(fs);

        int prog = glCreateProgram();
        glAttachShader(prog, vs);
        glAttachShader(prog, fs);
        glLinkProgram(prog);

        glDeleteShader(vs);
        glDeleteShader(fs);
        return prog;
    }

    private static void setOrtho(float[] m, float left, float right, float bottom, float top, float near, float far) {
        java.util.Arrays.fill(m, 0.0f);
        m[0] = 2.0f / (right - left);
        m[5] = 2.0f / (top - bottom);
        m[10] = -2.0f / (far - near);
        m[12] = -(right + left) / (right - left);
        m[13] = -(top + bottom) / (top - bottom);
        m[14] = -(far + near) / (far - near);
        m[15] = 1.0f;
    }

    private static void addTexturedQuad(List<Float> list, float x, float y, float w, float h,
                                        float u1, float v1, float u2, float v2,
                                        float r, float g, float b, float a) {
        float x2 = x + w;
        float y2 = y + h;
        addV(list, x, y, u1, v1, r, g, b, a);
        addV(list, x2, y, u2, v1, r, g, b, a);
        addV(list, x2, y2, u2, v2, r, g, b, a);

        addV(list, x, y, u1, v1, r, g, b, a);
        addV(list, x2, y2, u2, v2, r, g, b, a);
        addV(list, x, y2, u1, v2, r, g, b, a);
    }

    private static void addV(List<Float> list, float x, float y, float u, float v, float r, float g, float b, float a) {
        list.add(x); list.add(y);
        list.add(u); list.add(v);
        list.add(r); list.add(g); list.add(b); list.add(a);
    }
}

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
 * Tactical Glassmorphic 2D HUD & Cyber Threat Intelligence / Forensics Workstation Renderer.
 * - GLSL 330 Rounded-Rectangle SDF panels, gradients, corner brackets, subtle scanline & dot-grid sweeps
 * - Dual runtime TrueType atlases (Display Segoe UI + Monospace Consolas) with 1px drop shadows
 * - Two-column Forensic Workstation layouts for Level 1 (Phishing), Level 2 (Firewall), & Level 3 (Encryption)
 * - Live compass bar, level progress pills, and 3D-projected floating waypoint markers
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
            "out vec2 vScreenPos;\n" +
            "void main() {\n" +
            "    float x = mix(uBounds.x - uShadowPad, uBounds.x + uBounds.z + uShadowPad, aPos.x);\n" +
            "    float y = mix(uBounds.y - uShadowPad, uBounds.y + uBounds.w + uShadowPad, aPos.y);\n" +
            "    vec2 center = vec2(uBounds.x + uBounds.z * 0.5, uBounds.y + uBounds.w * 0.5);\n" +
            "    vPixelPos = vec2(x, y) - center;\n" +
            "    vLocalUV = vec2((x - uBounds.x) / max(uBounds.z, 1.0), (y - uBounds.y) / max(uBounds.w, 1.0));\n" +
            "    vScreenPos = vec2(x, y);\n" +
            "    gl_Position = uOrtho * vec4(x, y, 0.0, 1.0);\n" +
            "}\n";

    private static final String SDF_FS = "#version 330 core\n" +
            "in vec2 vPixelPos;\n" +
            "in vec2 vLocalUV;\n" +
            "in vec2 vScreenPos;\n" +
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
            "        if (uScanline > 1.5) {\n" +
            "            vec2 cell = mod(vScreenPos, 18.0);\n" +
            "            float dotGrid = step(cell.x, 1.6) * step(cell.y, 1.6);\n" +
            "            float sweepPos = fract(uTime * 0.18);\n" +
            "            float sweepDist = abs(vLocalUV.y - sweepPos);\n" +
            "            float sweep = (1.0 - smoothstep(0.0, 0.09, sweepDist)) * 0.055;\n" +
            "            fillCol.rgb += vec3(0.020, 0.045, 0.065) * dotGrid + uBorderColor.rgb * sweep;\n" +
            "        } else {\n" +
            "            float wave = 0.5 + 0.5 * sin(vLocalUV.y * 42.0 - uTime * 3.5);\n" +
            "            fillCol.rgb += vec3(0.015, 0.030, 0.045) * wave;\n" +
            "        }\n" +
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
    private static final float[] COL_PANEL_TOP    = {0.075f, 0.112f, 0.184f, 0.94f};
    private static final float[] COL_PANEL_BOT    = {0.044f, 0.068f, 0.118f, 0.96f};
    private static final float[] COL_INSET_TOP    = {0.042f, 0.064f, 0.115f, 0.94f};
    private static final float[] COL_INSET_BOT    = {0.026f, 0.040f, 0.076f, 0.96f};
    private static final float[] COL_ROW_TINT     = {0.065f, 0.098f, 0.165f, 0.92f};
    private static final float[] COL_SHADOW_DARK  = {0.000f, 0.005f, 0.015f, 0.55f};
    private static final float[] COL_CYAN         = {0.000f, 0.898f, 1.000f, 1.00f};
    private static final float[] COL_EMERALD      = {0.063f, 0.725f, 0.506f, 1.00f};
    private static final float[] COL_CRIMSON      = {0.937f, 0.267f, 0.267f, 1.00f};
    private static final float[] COL_AMBER        = {0.961f, 0.620f, 0.043f, 1.00f};
    private static final float[] COL_VIOLET       = {0.659f, 0.333f, 0.969f, 1.00f};
    private static final float[] COL_TEXT_BRIGHT  = {0.945f, 0.970f, 0.995f, 1.00f};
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

    private enum GlyphIcon { NONE, ALERT, SHIELD, KEY }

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

    private float liveMouseX = 0.0f;
    private float liveMouseY = 0.0f;
    private boolean hoverEnabled = true;
    private float currentTime = 0.0f;

    public HudRenderer() {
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

        displayFont = new FontAtlas("Segoe UI", Font.SANS_SERIF, 32, 56);
        monoFont = new FontAtlas("Consolas", Font.MONOSPACED, 20, 40);
    }

    public boolean hitButton(String buttonId, float mx, float my) {
        float[] r = buttonBounds.get(buttonId);
        return r != null && mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3];
    }

    public static float getMissionCardWidth(int winW) {
        return Math.min(Math.max(960.0f, winW * 0.84f), winW - 40.0f);
    }

    public static float getMissionCardHeight(int winH) {
        return Math.min(Math.max(580.0f, winH * 0.85f), winH - 36.0f);
    }

    public void render(int winW, int winH, GameManager gm, InteractionSystem interactionSystem,
                       Room activeRoom, Camera camera, float[] mvp, float mouseX, float mouseY) {
        if (winW <= 0 || winH <= 0) return;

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

        flushText(monoTextVerts, monoFont.textureId);
        flushText(displayTextVerts, displayFont.textureId);

        glDisable(GL_BLEND);
        glEnable(GL_DEPTH_TEST);
    }

    // ---------------------------------------------------------
    // 1. START MENU
    // ---------------------------------------------------------
    private void renderStartMenu(int winW, int winH) {
        drawRoundedBox(0, 0, winW, winH, 0.0f, 0.0f, 0.0f, 0.0f,
                new float[]{0.035f, 0.055f, 0.105f, 1.0f}, new float[]{0.015f, 0.025f, 0.055f, 1.0f},
                new float[]{0, 0, 0, 0}, COL_SHADOW_DARK);

        float panelW = Math.min(820.0f, winW - 60.0f);
        float panelH = Math.min(480.0f, winH - 60.0f);
        float px = (winW - panelW) * 0.5f;
        float py = (winH - panelH) * 0.5f;
        float cx = winW * 0.5f;

        drawRoundedBox(px, py, panelW, panelH, 16.0f, 2.0f, 22.0f, 1.0f,
                COL_PANEL_TOP, COL_PANEL_BOT, new float[]{0.0f, 0.85f, 1.0f, 0.85f}, COL_SHADOW_DARK);

        drawRoundedBox(px + 24.0f, py + 10.0f, panelW - 48.0f, 4.0f, 2.0f, 0.0f, 8.0f, 0.0f,
                COL_CYAN, COL_CYAN, COL_CYAN, new float[]{0.0f, 0.9f, 1.0f, 0.45f});

        drawTextCentered(displayFont, displayTextVerts, "CYBER QUEST", cx, py + 54.0f, 2.0f, COL_CYAN);
        drawTextCentered(monoFont, monoTextVerts, "TACTICAL 3D CYBERSECURITY OPERATIONS SIMULATOR", cx, py + 136.0f, 0.92f, COL_TEXT_BODY);

        float pillY = py + 186.0f;
        drawBadge(cx - 210.0f, pillY, "PHISHING HUNTER", COL_CYAN);
        drawBadge(cx, pillY, "FIREWALL DEFENDER", COL_AMBER);
        drawBadge(cx + 210.0f, pillY, "ENCRYPTION VAULT", COL_VIOLET);

        drawButton(BTN_START, "[ENTER] LAUNCH SIMULATION", cx, py + 266.0f, 360.0f, 54.0f,
                displayFont, 0.72f,
                new float[]{0.05f, 0.42f, 0.28f, 0.96f}, new float[]{0.03f, 0.28f, 0.18f, 0.98f},
                COL_EMERALD, COL_TEXT_BRIGHT, GlyphIcon.SHIELD);

        drawButton(BTN_START_EXIT, "[ESC] EXIT APPLICATION", cx, py + 342.0f, 260.0f, 46.0f,
                monoFont, 0.86f,
                new float[]{0.38f, 0.10f, 0.14f, 0.92f}, new float[]{0.24f, 0.06f, 0.09f, 0.95f},
                COL_CRIMSON, COL_TEXT_BRIGHT, GlyphIcon.NONE);

        flushLayer();
    }

    // ---------------------------------------------------------
    // 2. MISSION BRIEFING
    // ---------------------------------------------------------
    private void renderBriefing(int winW, int winH) {
        drawRoundedBox(0, 0, winW, winH, 0.0f, 0.0f, 0.0f, 0.0f,
                new float[]{0.03f, 0.05f, 0.095f, 1.0f}, new float[]{0.015f, 0.025f, 0.05f, 1.0f},
                new float[]{0, 0, 0, 0}, COL_SHADOW_DARK);

        float cardW = getMissionCardWidth(winW);
        float cardH = getMissionCardHeight(winH);
        float cardX = (winW - cardW) * 0.5f;
        float cardY = (winH - cardH) * 0.5f;
        float cx = winW * 0.5f;

        drawRoundedBox(cardX, cardY, cardW, cardH, 16.0f, 2.0f, 20.0f, 0.0f,
                COL_PANEL_TOP, COL_PANEL_BOT, new float[]{0.0f, 0.85f, 1.0f, 0.8f}, COL_SHADOW_DARK);

        drawRoundedBox(cardX + 4.0f, cardY + 4.0f, cardW - 8.0f, 54.0f, 12.0f, 1.0f, 0.0f, 1.0f,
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

        float gridY = cardY + 186.0f;
        float colGap = 16.0f;
        float colW = (innerW - colGap * 2.0f) / 3.0f;
        float colH = 154.0f;

        drawSectorCard(padX, gridY, colW, colH, "01 // CYBER LAB", "PHISHING HUNTER",
                "Inspect 6 inbound emails for domain spoofing & credential theft.", "PASS: 70% (420+ PTS)", COL_CYAN);
        drawSectorCard(padX + colW + colGap, gridY, colW, colH, "02 // SERVER ROOM", "FIREWALL DEFENDER",
                "Filter 8 live packets: drop brute-force, RDP, C2 & DNS tunnels.", "PASS: 70% (560+ PTS)", COL_AMBER);
        drawSectorCard(padX + (colW + colGap) * 2.0f, gridY, colW, colH, "03 // DIGITAL VAULT", "ENCRYPTION MASTER",
                "Break Caesar & substitution ciphers and defend vault crypto rules.", "PASS: 70% + VAULT UNLOCK", COL_VIOLET);

        float ctrlY = cardY + 358.0f;
        drawRoundedBox(padX, ctrlY, innerW, 112.0f, 10.0f, 1.0f, 0.0f, 0.0f,
                COL_INSET_TOP, COL_INSET_BOT, new float[]{0.2f, 0.45f, 0.65f, 0.5f}, COL_SHADOW_DARK);
        drawText(monoFont, monoTextVerts, "CONTROLS & RULES:", padX + 18.0f, ctrlY + 14.0f, 0.86f, COL_EMERALD);
        drawText(monoFont, monoTextVerts, "[WASD / ARROWS] Move     [MOUSE] Look     [SPACE] Terminal / Open Door", padX + 18.0f, ctrlY + 44.0f, 0.82f, COL_TEXT_BRIGHT);
        drawText(monoFont, monoTextVerts, "[1 / 2 / 3] or Click: Answer Challenges     [ESC] Pause Menu     [3 LIVES]", padX + 18.0f, ctrlY + 72.0f, 0.82f, COL_TEXT_BODY);

        drawButton(BTN_BRIEFING_ENTER, "[SPACE] ENTER FACILITY", cx, cardY + cardH - 72.0f, 380.0f, 48.0f,
                displayFont, 0.70f,
                new float[]{0.05f, 0.42f, 0.28f, 0.96f}, new float[]{0.03f, 0.28f, 0.18f, 0.98f},
                COL_EMERALD, COL_TEXT_BRIGHT, GlyphIcon.SHIELD);

        flushLayer();
    }

    private void drawSectorCard(float x, float y, float w, float h,
                                String sectorTitle, String missionName, String desc, String gate, float[] accent) {
        drawRoundedBox(x, y, w, h, 10.0f, 1.5f, 8.0f, 0.0f,
                COL_INSET_TOP, COL_INSET_BOT, new float[]{accent[0], accent[1], accent[2], 0.65f}, COL_SHADOW_DARK);
        drawRoundedBox(x + 12.0f, y + 10.0f, w - 24.0f, 3.0f, 1.5f, 0.0f, 0.0f, 0.0f, accent, accent, accent, COL_SHADOW_DARK);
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

        int sectorNum = getSectorNumber(activeRoom);
        String roomTitle = "SECTOR 0" + sectorNum + " // " + (activeRoom != null ? activeRoom.getDisplayName() : "CYBER LAB");
        String scoreStr = String.format(Locale.US, "SCORE: %04d PTS", gm.getTotalScore());
        float tlW = Math.max(310.0f, Math.max(monoFont.measure(roomTitle, 0.84f), displayFont.measure(scoreStr, 0.65f)) + 44.0f);
        float tlH = 98.0f;

        drawRoundedBox(20.0f, 18.0f, tlW, tlH, 12.0f, 1.5f, 12.0f, 0.0f,
                COL_PANEL_TOP, COL_PANEL_BOT, new float[]{0.0f, 0.85f, 1.0f, 0.70f}, COL_SHADOW_DARK);
        drawRoundedBox(20.0f, 28.0f, 4.0f, tlH - 20.0f, 2.0f, 0.0f, 0.0f, 0.0f, COL_CYAN, COL_CYAN, COL_CYAN, COL_SHADOW_DARK);

        drawText(monoFont, monoTextVerts, roomTitle, 36.0f, 28.0f, 0.84f, COL_CYAN);
        drawText(displayFont, displayTextVerts, scoreStr, 36.0f, 52.0f, 0.64f, COL_TEXT_BRIGHT);

        drawText(monoFont, monoTextVerts, "LIVES:", 36.0f, 86.0f, 0.74f, COL_TEXT_MUTED);
        for (int i = 0; i < GameManager.INITIAL_LIVES; i++) {
            boolean alive = i < gm.getLives();
            float[] pipCol = alive ? COL_EMERALD : new float[]{0.25f, 0.14f, 0.16f, 0.6f};
            float[] pipBorder = alive ? COL_EMERALD : COL_CRIMSON;
            drawRoundedBox(104.0f + i * 24.0f, 87.0f, 16.0f, 14.0f, 3.0f, 1.0f, 0.0f, 0.0f, pipCol, pipCol, pipBorder, COL_SHADOW_DARK);
        }
        String shortcutStr = gm.areAllLevelsCompleted() ? "[F] RESULTS" : "[ESC] PAUSE";
        float[] shortcutCol = gm.areAllLevelsCompleted() ? COL_EMERALD : COL_TEXT_MUTED;
        drawText(monoFont, monoTextVerts, shortcutStr, tlW - 88.0f, 86.0f, 0.72f, shortcutCol);

        float compW = Math.min(440.0f, Math.max(300.0f, winW - tlW - 260.0f));
        float compX = cx - compW * 0.5f;
        drawRoundedBox(compX, 18.0f, compW, 64.0f, 12.0f, 1.5f, 10.0f, 0.0f,
                COL_PANEL_TOP, COL_PANEL_BOT, new float[]{0.0f, 0.85f, 1.0f, 0.55f}, COL_SHADOW_DARK);

        float yawDeg = camera != null ? camera.yaw : -90.0f;
        renderCompassTicks(compX, 24.0f, compW, yawDeg);

        String objectiveText = getActiveObjectiveLabel(gm, activeRoom);
        drawTextCentered(monoFont, monoTextVerts, objectiveText, cx, 55.0f, 0.74f, COL_AMBER);

        float trW = 216.0f;
        float trX = winW - trW - 20.0f;
        drawRoundedBox(trX, 18.0f, trW, 50.0f, 12.0f, 1.5f, 10.0f, 0.0f,
                COL_PANEL_TOP, COL_PANEL_BOT, new float[]{0.0f, 0.85f, 1.0f, 0.65f}, COL_SHADOW_DARK);
        drawLevelPill(trX + 12.0f, 27.0f, "L1", gm.isLevel1Completed(), gm.isLevel1Unlocked());
        drawLevelPill(trX + 78.0f, 27.0f, "L2", gm.isLevel2Completed(), gm.isLevel2Unlocked());
        drawLevelPill(trX + 144.0f, 27.0f, "L3", gm.isLevel3Completed(), gm.isLevel3Unlocked());

        renderWorldWaypoint(winW, winH, activeRoom, camera, mvp);

        boolean targeted = (interactionSystem.getActiveCandidate() != null || interactionSystem.getActiveDoor() != null);
        float spread = targeted ? 9.0f : 5.0f;
        float tickLen = 7.0f;
        float[] retCol = targeted
                ? (interactionSystem.isActiveTargetLocked() ? COL_AMBER : COL_EMERALD)
                : COL_CYAN;
        drawRoundedBox(cx - spread - tickLen, cy - 1.5f, tickLen, 3.0f, 1.0f, 0.0f, 2.0f, 0.0f, retCol, retCol, retCol, COL_SHADOW_DARK);
        drawRoundedBox(cx + spread, cy - 1.5f, tickLen, 3.0f, 1.0f, 0.0f, 2.0f, 0.0f, retCol, retCol, retCol, COL_SHADOW_DARK);
        drawRoundedBox(cx - 1.5f, cy - spread - tickLen, 3.0f, tickLen, 1.0f, 0.0f, 2.0f, 0.0f, retCol, retCol, retCol, COL_SHADOW_DARK);
        drawRoundedBox(cx - 1.5f, cy + spread, 3.0f, tickLen, 1.0f, 0.0f, 2.0f, 0.0f, retCol, retCol, retCol, COL_SHADOW_DARK);

        String promptStr = interactionSystem.getActivePromptText();
        if (!promptStr.isEmpty()) {
            float pw = Math.min(winW - 40.0f, Math.max(420.0f, monoFont.measure(promptStr, 0.86f) + 56.0f));
            float ph = 46.0f;
            float px = cx - pw * 0.5f;
            float py = winH - 86.0f;

            float[] accent = COL_CYAN;
            if (interactionSystem.isActiveTargetLocked()) accent = COL_AMBER;
            else if (interactionSystem.isActiveTargetPositive()) accent = COL_EMERALD;

            drawRoundedBox(px, py, pw, ph, 23.0f, 2.0f, 14.0f, 0.0f,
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

        drawRoundedBox(cx - 1.5f, y - 2.0f, 3.0f, 6.0f, 1.0f, 0.0f, 0.0f, 0.0f, COL_CYAN, COL_CYAN, COL_CYAN, COL_SHADOW_DARK);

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

        drawRoundedBox(x, y, 58.0f, 32.0f, 8.0f, 1.5f, 4.0f, 0.0f, fillTop, COL_INSET_BOT, border, COL_SHADOW_DARK);
        drawTextCentered(monoFont, monoTextVerts, tag, x + 29.0f, y + 6.0f, 0.80f, txtCol);
    }

    private void renderWorldWaypoint(int winW, int winH, Room activeRoom, Camera camera, float[] mvp) {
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
            sx = (-clipX > 0) ? (winW - 56.0f) : 56.0f;
            sy = winH * 0.48f;
        }

        sx = Math.max(54.0f, Math.min(winW - 54.0f, sx));
        sy = Math.max(108.0f, Math.min(winH - 118.0f, sy));

        float pulse = 0.85f + 0.15f * (float) Math.sin(currentTime * 4.5f);
        float[] glowBorder = {color[0], color[1], color[2], pulse};
        drawRoundedBox(sx - 9.0f, sy - 9.0f, 18.0f, 18.0f, 9.0f, 2.0f, 8.0f, 0.0f,
                new float[]{0.05f, 0.08f, 0.14f, 0.90f}, COL_INSET_BOT, glowBorder, new float[]{color[0], color[1], color[2], 0.4f});
        drawRoundedBox(sx - 3.5f, sy - 3.5f, 7.0f, 7.0f, 3.5f, 0.0f, 0.0f, 0.0f,
                glowBorder, glowBorder, glowBorder, COL_SHADOW_DARK);

        String distLabel = label + " (" + String.format(Locale.US, "%.1fm", dist) + ")";
        float pillW = monoFont.measure(distLabel, 0.66f) + 18.0f;
        drawRoundedBox(sx - pillW * 0.5f, sy + 14.0f, pillW, 22.0f, 6.0f, 1.0f, 4.0f, 0.0f,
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
    // 4. FORENSIC WORKSTATION MISSION MODAL (LEVELS 1, 2 & 3)
    // ---------------------------------------------------------
    private void renderMissionModal(int winW, int winH, MissionPanel panel) {
        drawRoundedBox(0, 0, winW, winH, 0.0f, 0.0f, 0.0f, 0.0f,
                new float[]{0.015f, 0.025f, 0.055f, 0.80f}, new float[]{0.01f, 0.015f, 0.04f, 0.86f},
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

        // Main glass modal panel
        drawRoundedBox(cardX, cardY, cardW, cardH, 16.0f, 2.0f, 24.0f, 0.0f,
                COL_PANEL_TOP, COL_PANEL_BOT, themeCol, COL_SHADOW_DARK);

        // 14px L-shaped corner targeting brackets on the outer modal frame
        drawCornerBrackets(cardX, cardY, cardW, cardH, 14.0f, 2.5f, themeCol);

        switch (panel.getActiveMission()) {
            case LEVEL_1_PHISHING -> renderPhishingMission(cardX, cardY, cardW, cardH, panel, panel.getPhishingMission());
            case LEVEL_2_FIREWALL -> renderFirewallMission(cardX, cardY, cardW, cardH, panel, panel.getFirewallMission());
            case LEVEL_3_ENCRYPTION -> renderEncryptionMission(cardX, cardY, cardW, cardH, panel, panel.getEncryptionMission());
        }

        flushLayer();
    }

    private void drawCornerBrackets(float x, float y, float w, float h, float len, float th, float[] col) {
        float off = 6.0f;
        float lx = x - off, rx = x + w + off;
        float ty = y - off, by = y + h + off;
        // Top-Left
        drawSolidBar(lx, ty, len, th, col);
        drawSolidBar(lx, ty, th, len, col);
        // Top-Right
        drawSolidBar(rx - len, ty, len, th, col);
        drawSolidBar(rx - th, ty, th, len, col);
        // Bottom-Left
        drawSolidBar(lx, by - th, len, th, col);
        drawSolidBar(lx, by - len, th, len, col);
        // Bottom-Right
        drawSolidBar(rx - len, by - th, len, th, col);
        drawSolidBar(rx - th, by - len, th, len, col);
    }

    private void drawSolidBar(float x, float y, float w, float h, float[] col) {
        drawRoundedBox(x, y, w, h, 1.0f, 0.0f, 3.0f, 0.0f, col, col, col, new float[]{col[0], col[1], col[2], 0.3f});
    }

    private void renderForensicHeader(float cardX, float cardY, float cardW,
                                      String sectorCode, String missionTitle,
                                      int currentIdx, int totalCount, int streak, int score,
                                      float[] accent) {
        drawRoundedBox(cardX + 4.0f, cardY + 4.0f, cardW - 8.0f, 60.0f, 12.0f, 1.2f, 0.0f, 1.0f,
                new float[]{0.08f, 0.14f, 0.24f, 0.98f}, new float[]{0.05f, 0.09f, 0.18f, 0.98f},
                new float[]{accent[0], accent[1], accent[2], 0.50f}, COL_SHADOW_DARK);

        // Sector Pill + Level Title
        float secW = monoFont.measure(sectorCode, 0.68f) + 18.0f;
        drawRoundedBox(cardX + 18.0f, cardY + 13.0f, secW, 24.0f, 6.0f, 1.0f, 2.0f, 0.0f,
                new float[]{accent[0] * 0.22f, accent[1] * 0.22f, accent[2] * 0.22f, 0.95f},
                COL_INSET_BOT, accent, COL_SHADOW_DARK);
        drawTextCentered(monoFont, monoTextVerts, sectorCode, cardX + 18.0f + secW * 0.5f, cardY + 16.0f, 0.68f, accent);

        float titleX = cardX + 26.0f + secW;
        drawText(displayFont, displayTextVerts, missionTitle, titleX, cardY + 10.0f, 0.68f, accent);

        // Pulsing LIVE TELEMETRY LED under title
        float pulse = 0.55f + 0.45f * (float) Math.sin(currentTime * 5.0f);
        float[] ledCol = {COL_EMERALD[0], COL_EMERALD[1], COL_EMERALD[2], pulse};
        drawRoundedBox(cardX + 20.0f, cardY + 42.0f, 8.0f, 8.0f, 4.0f, 0.0f, 5.0f, 0.0f, ledCol, ledCol, ledCol, ledCol);
        drawText(monoFont, monoTextVerts, "LIVE TELEMETRY // ACTIVE", cardX + 34.0f, cardY + 39.0f, 0.62f, COL_EMERALD);

        // Center Segmented Progress Pills
        float centerX = cardX + cardW * 0.55f;
        float pipW = Math.min(24.0f, 176.0f / Math.max(1, totalCount));
        float pipGap = 5.0f;
        float totalPipsW = totalCount * pipW + (totalCount - 1) * pipGap;
        float pipStartX = centerX - totalPipsW * 0.5f;
        for (int i = 0; i < totalCount; i++) {
            boolean done = i < currentIdx;
            boolean active = i == currentIdx;
            float[] fill = done ? COL_EMERALD : (active ? accent : new float[]{0.14f, 0.20f, 0.30f, 0.85f});
            float[] border = active ? COL_TEXT_BRIGHT : fill;
            drawRoundedBox(pipStartX + i * (pipW + pipGap), cardY + 18.0f, pipW, 9.0f, 4.0f, active ? 1.2f : 0.0f, active ? 5.0f : 0.0f, 0.0f,
                    fill, fill, border, new float[]{accent[0], accent[1], accent[2], 0.35f});
        }
        String stepTxt = (currentIdx >= totalCount) ? "REPORT READY" : ("ITEM " + (currentIdx + 1) + " OF " + totalCount);
        drawTextCentered(monoFont, monoTextVerts, stepTxt, centerX, cardY + 35.0f, 0.68f, COL_TEXT_BODY);

        // Right: Streak Badge + Score
        String streakTxt = "STREAK: " + streak;
        float[] stCol = (streak >= 2) ? COL_EMERALD : COL_CYAN;
        float stW = monoFont.measure(streakTxt, 0.68f) + 20.0f;

        String scoreTxt = "SCORE: " + score + " PTS";
        float scW = displayFont.measure(scoreTxt, 0.62f);

        float rightEdge = cardX + cardW - 20.0f;
        drawText(displayFont, displayTextVerts, scoreTxt, rightEdge - scW, cardY + 18.0f, 0.62f, COL_AMBER);

        float stX = rightEdge - scW - stW - 14.0f;
        drawRoundedBox(stX, cardY + 17.0f, stW, 26.0f, 13.0f, 1.2f, 4.0f, 0.0f,
                new float[]{stCol[0] * 0.22f, stCol[1] * 0.22f, stCol[2] * 0.22f, 0.92f},
                COL_INSET_BOT, stCol, COL_SHADOW_DARK);
        drawTextCentered(monoFont, monoTextVerts, streakTxt, stX + stW * 0.5f, cardY + 21.0f, 0.68f, stCol);
    }

    private void drawMiniProgressGauge(float x, float y, float w, String label, float ratio, float[] accent, String valueTxt) {
        drawText(monoFont, monoTextVerts, label, x, y, 0.68f, COL_TEXT_MUTED);
        float vw = monoFont.measure(valueTxt, 0.68f);
        drawText(monoFont, monoTextVerts, valueTxt, x + w - vw, y, 0.68f, accent);

        float barY = y + 20.0f;
        drawRoundedBox(x, barY, w, 12.0f, 6.0f, 1.0f, 0.0f, 0.0f,
                new float[]{0.03f, 0.05f, 0.09f, 0.95f}, COL_INSET_BOT, new float[]{0.2f, 0.3f, 0.45f, 0.6f}, COL_SHADOW_DARK);
        float clamped = Math.max(0.0f, Math.min(1.0f, ratio));
        if (clamped > 0.01f) {
            float fillW = Math.max(12.0f, (w - 4.0f) * clamped);
            drawRoundedBox(x + 2.0f, barY + 2.0f, fillW, 8.0f, 4.0f, 0.0f, 4.0f, 0.0f,
                    accent, accent, accent, new float[]{accent[0], accent[1], accent[2], 0.45f});
        }
        // 70% clearance threshold tick mark
        float markX = x + w * 0.70f;
        drawSolidBar(markX - 1.0f, barY - 2.0f, 2.0f, 16.0f, COL_TEXT_BRIGHT);
    }

    // ---------------------------------------------------------
    // LEVEL 1: PHISHING HUNTER WORKSTATION
    // ---------------------------------------------------------
    private void renderPhishingMission(float cardX, float cardY, float cardW, float cardH,
                                       MissionPanel panel, PhishingMission mission) {
        int idx = (mission.getState() == PhishingMission.State.SUMMARY) ? mission.getTotalCount() : mission.getCurrentIndex();
        renderForensicHeader(cardX, cardY, cardW, "SECTOR 01", "LEVEL 1 // PHISHING HUNTER",
                idx, mission.getTotalCount(), panel.getActiveStreak(), mission.getScore(), COL_CYAN);

        float cx = cardX + cardW * 0.5f;
        float boxX = cardX + 24.0f, boxY = cardY + 74.0f, boxW = cardW - 48.0f, boxH = cardH - 166.0f;

        switch (mission.getState()) {
            case INSPECTING -> {
                EmailChallenge ch = mission.getCurrentChallenge();
                float gap = 16.0f;
                float leftW = (boxW - gap) * 0.64f;
                float rightX = boxX + leftW + gap;
                float rightW = boxW - leftW - gap;

                // Left Primary Evidence Pane (with faint dot-grid + scanline sweep)
                drawRoundedBox(boxX, boxY, leftW, boxH, 12.0f, 1.5f, 8.0f, 2.0f,
                        COL_INSET_TOP, COL_INSET_BOT, new float[]{0.0f, 0.75f, 0.95f, 0.50f}, COL_SHADOW_DARK);

                // Envelope Header Rows
                float rx = boxX + 14.0f, rw = leftW - 28.0f;
                drawMetadataRow(rx, boxY + 12.0f, rw, "FROM", ch.getSenderDisplay() + " <" + ch.getSenderAddress() + ">", COL_CYAN, true);
                drawMetadataRow(rx, boxY + 46.0f, rw, "SUBJECT", ch.getSubject(), COL_AMBER, false);
                drawMetadataRow(rx, boxY + 80.0f, rw, "LINK/ATT", ch.getAttachmentOrLink(), COL_CRIMSON, true);

                // Message Body Box
                float bodyY = boxY + 118.0f;
                float bodyH = boxH - 174.0f;
                drawRoundedBox(rx, bodyY, rw, bodyH, 8.0f, 1.0f, 0.0f, 0.0f,
                        new float[]{0.025f, 0.038f, 0.072f, 0.95f}, COL_INSET_BOT, new float[]{0.15f, 0.35f, 0.55f, 0.55f}, COL_SHADOW_DARK);
                drawText(monoFont, monoTextVerts, "INTERCEPTED MESSAGE BODY:", rx + 14.0f, bodyY + 10.0f, 0.68f, COL_TEXT_MUTED);
                drawWrappedText(monoFont, monoTextVerts, ch.getBody(), rx + 14.0f, bodyY + 34.0f, rw - 28.0f, 0.78f, COL_TEXT_BRIGHT);

                // Bottom Call-to-Action / Payload Callout Strip
                float ctaY = boxY + boxH - 46.0f;
                drawRoundedBox(rx, ctaY, rw, 34.0f, 8.0f, 1.2f, 4.0f, 0.0f,
                        new float[]{0.24f, 0.12f, 0.06f, 0.88f}, new float[]{0.14f, 0.07f, 0.04f, 0.92f},
                        new float[]{0.96f, 0.62f, 0.04f, 0.65f}, COL_SHADOW_DARK);
                drawText(monoFont, monoTextVerts, "PAYLOAD / CTA: " + truncateText(ch.getAttachmentOrLink(), rw - 170.0f, 0.72f),
                        rx + 12.0f, ctaY + 9.0f, 0.72f, COL_AMBER);

                // Subtle vertical divider
                drawSolidBar(boxX + leftW + gap * 0.5f - 1.0f, boxY + 16.0f, 2.0f, boxH - 32.0f, new float[]{0.0f, 0.85f, 1.0f, 0.28f});

                // Right Forensic Telemetry Sidebar
                drawRoundedBox(rightX, boxY, rightW, boxH, 12.0f, 1.5f, 8.0f, 0.0f,
                        COL_INSET_TOP, COL_INSET_BOT, new float[]{0.0f, 0.75f, 0.95f, 0.45f}, COL_SHADOW_DARK);
                drawText(monoFont, monoTextVerts, "FORENSIC CHECKLIST", rightX + 16.0f, boxY + 14.0f, 0.82f, COL_CYAN);
                drawText(monoFont, monoTextVerts, "THREAT INDICATORS:", rightX + 16.0f, boxY + 36.0f, 0.66f, COL_TEXT_MUTED);

                String[][] checks = {
                        {"[01] SENDER DOMAIN AUTH", "Verify exact domain vs lookalike"},
                        {"[02] TLS / URL INTEGRITY", "Check HTTP vs valid corporate host"},
                        {"[03] URGENCY / COERCION", "24h freeze threats or CEO bypass"},
                        {"[04] CREDENTIAL REQUEST", "Login forms, macros or gift cards"}
                };
                float cy = boxY + 60.0f;
                float cStep = Math.min(62.0f, (boxH - 126.0f) / 4.0f);
                for (String[] chk : checks) {
                    drawChecklistItem(rightX + 14.0f, cy, rightW - 28.0f, cStep - 6.0f, chk[0], chk[1], COL_CYAN);
                    cy += cStep;
                }

                float ratio = (float) mission.getBaseScore() / 420.0f;
                drawMiniProgressGauge(rightX + 16.0f, boxY + boxH - 46.0f, rightW - 32.0f,
                        "CLEARANCE TARGET: 70%", ratio, COL_CYAN, mission.getBaseScore() + " / 420");

                // Decision Action Buttons
                float btnY = cardY + cardH - 78.0f;
                drawButton(BTN_MISSION_OPT_0, "[1] PHISHING (MALICIOUS)", cardX + cardW * 0.28f, btnY, 320.0f, 44.0f,
                        monoFont, 0.82f,
                        new float[]{0.44f, 0.11f, 0.14f, 0.96f}, new float[]{0.28f, 0.06f, 0.09f, 0.98f},
                        COL_CRIMSON, COL_TEXT_BRIGHT, GlyphIcon.ALERT);
                drawButton(BTN_MISSION_OPT_1, "[2] LEGITIMATE (AUTHENTIC)", cardX + cardW * 0.72f, btnY, 320.0f, 44.0f,
                        monoFont, 0.82f,
                        new float[]{0.08f, 0.38f, 0.24f, 0.96f}, new float[]{0.04f, 0.24f, 0.15f, 0.98f},
                        COL_EMERALD, COL_TEXT_BRIGHT, GlyphIcon.SHIELD);
                drawTextCentered(monoFont, monoTextVerts, "PRESS [1] OR [2], OR CLICK TO SUBMIT   |   [ESC] EXIT TERMINAL",
                        cx, cardY + cardH - 25.0f, 0.68f, COL_TEXT_MUTED);
            }
            case FEEDBACK -> {
                EmailChallenge ch = mission.getCurrentChallenge();
                boolean ok = mission.isLastAnswerCorrect();
                String yourChoice = (panel.getLastSelectedIndex() == 0) ? "[1] PHISHING (MALICIOUS)" : "[2] LEGITIMATE (AUTHENTIC)";
                String truth = ch.isPhishing() ? "PHISHING ATTACK" : "LEGITIMATE COMMUNICATION";
                renderVerdictOverlay(cardX, cardY, cardW, cardH, boxX, boxY, boxW, boxH,
                        ok, ok ? "+100 PTS // THREAT NEUTRALIZED" : "-25 PTS // SECURITY BREACH",
                        yourChoice, truth, ch.getExplanation(),
                        mission.getCorrectCount(), mission.getCurrentIndex() + 1,
                        mission.getBaseScore(), 420, panel.getActiveStreak(), COL_CYAN, "[SPACE / ENTER] NEXT EMAIL ->");
            }
            case SUMMARY -> {
                drawSummaryScreen(cardX, cardY, cardW, cardH, boxX, boxY, boxW, boxH,
                        mission.isPassed(),
                        mission.isPassed() ? "LEVEL 1 CLEARED - SERVER ROOM DOOR UNLOCKED!" : "MISSION FAILED (-1 LIFE, 70% REQUIRED)",
                        "CORRECT CLASSIFICATIONS:", mission.getCorrectCount() + " / " + mission.getTotalCount(),
                        "INCORRECT CLASSIFICATIONS:", mission.getIncorrectCount() + " / " + mission.getTotalCount(),
                        "BASE CHALLENGE SCORE:", mission.getBaseScore() + " / 600 PTS (" + mission.getPercentageScore() + "%)",
                        mission.getCompletionBonus(), mission.getFlawlessBonus(),
                        "REQUIREMENT: AT LEAST 420 PTS (5/6 CORRECT) TO PASS",
                        "FINAL LEVEL 1 SCORE: " + mission.getScore() + " PTS",
                        false, COL_CYAN, "[ESC] RETURN TO LAB");
            }
        }
    }

    // ---------------------------------------------------------
    // LEVEL 2: FIREWALL DEFENDER WORKSTATION
    // ---------------------------------------------------------
    private void renderFirewallMission(float cardX, float cardY, float cardW, float cardH,
                                       MissionPanel panel, FirewallMission mission) {
        int idx = (mission.getState() == FirewallMission.State.SUMMARY) ? mission.getTotalCount() : mission.getCurrentIndex();
        renderForensicHeader(cardX, cardY, cardW, "SECTOR 02", "LEVEL 2 // FIREWALL DEFENDER",
                idx, mission.getTotalCount(), panel.getActiveStreak(), mission.getScore(), COL_AMBER);

        float cx = cardX + cardW * 0.5f;
        float boxX = cardX + 24.0f, boxY = cardY + 74.0f, boxW = cardW - 48.0f, boxH = cardH - 166.0f;

        switch (mission.getState()) {
            case INSPECTING -> {
                NetworkPacketChallenge ch = mission.getCurrentChallenge();
                float gap = 16.0f;
                float leftW = (boxW - gap) * 0.64f;
                float rightX = boxX + leftW + gap;
                float rightW = boxW - leftW - gap;

                drawRoundedBox(boxX, boxY, leftW, boxH, 12.0f, 1.5f, 8.0f, 2.0f,
                        COL_INSET_TOP, COL_INSET_BOT, new float[]{0.96f, 0.62f, 0.04f, 0.50f}, COL_SHADOW_DARK);

                float rx = boxX + 14.0f, rw = leftW - 28.0f;
                drawMetadataRow(rx, boxY + 12.0f, rw, "SOURCE IP", ch.getSourceIp(), COL_AMBER, false);
                drawMetadataRow(rx, boxY + 46.0f, rw, "DEST / PORT", ch.getDestinationIp() + "  [" + ch.getProtocol() + " // PORT " + ch.getPort() + "]", COL_CYAN, true);
                String dirStr = inferPacketDirection(ch.getSourceIp(), ch.getDestinationIp());
                drawMetadataRow(rx, boxY + 80.0f, rw, "DIRECTION", dirStr, COL_VIOLET, false);

                float logY = boxY + 118.0f;
                float logH = boxH - 174.0f;
                drawRoundedBox(rx, logY, rw, logH, 8.0f, 1.0f, 0.0f, 0.0f,
                        new float[]{0.025f, 0.032f, 0.055f, 0.95f}, COL_INSET_BOT, new float[]{0.55f, 0.35f, 0.12f, 0.55f}, COL_SHADOW_DARK);
                drawText(monoFont, monoTextVerts, "PAYLOAD / ACTIVITY LOG (DEEP PACKET INSPECTION):", rx + 14.0f, logY + 10.0f, 0.68f, COL_AMBER);
                drawWrappedText(monoFont, monoTextVerts, "> " + ch.getActivitySummary(), rx + 14.0f, logY + 36.0f, rw - 28.0f, 0.78f, COL_TEXT_BRIGHT);

                float footY = boxY + boxH - 46.0f;
                drawRoundedBox(rx, footY, rw, 34.0f, 8.0f, 1.2f, 4.0f, 0.0f,
                        new float[]{0.22f, 0.11f, 0.05f, 0.88f}, new float[]{0.14f, 0.07f, 0.03f, 0.92f},
                        new float[]{0.96f, 0.62f, 0.04f, 0.65f}, COL_SHADOW_DARK);
                drawText(monoFont, monoTextVerts, "THREATS INTERCEPTED: " + mission.getMaliciousBlockedCount() + " / " + mission.getTotalMaliciousCount()
                        + "   |   PORT " + ch.getPort() + " ACTIVE", rx + 12.0f, footY + 9.0f, 0.72f, COL_AMBER);

                drawSolidBar(boxX + leftW + gap * 0.5f - 1.0f, boxY + 16.0f, 2.0f, boxH - 32.0f, new float[]{0.96f, 0.62f, 0.04f, 0.28f});

                // Right Policy Rules Sidebar
                drawRoundedBox(rightX, boxY, rightW, boxH, 12.0f, 1.5f, 8.0f, 0.0f,
                        COL_INSET_TOP, COL_INSET_BOT, new float[]{0.96f, 0.62f, 0.04f, 0.45f}, COL_SHADOW_DARK);
                drawText(monoFont, monoTextVerts, "SECURITY POLICY RULES", rightX + 16.0f, boxY + 14.0f, 0.80f, COL_AMBER);
                drawText(monoFont, monoTextVerts, "PERIMETER ACL REFERENCE:", rightX + 16.0f, boxY + 36.0f, 0.66f, COL_TEXT_MUTED);

                String[][] rules = {
                        {"[ALLOW] HTTPS/443 & TLS", "Internal verified API traffic"},
                        {"[ALLOW] NTP/123 & DB/5432", "NIST sync & intra-VLAN queries"},
                        {"[BLOCK] SSH/22 & RDP/3389", "Untrusted brute-force or public RDP"},
                        {"[BLOCK] C2/4444, SMB/445, DNS", "Reverse shells, sweeps & exfiltration"}
                };
                float cy = boxY + 60.0f;
                float cStep = Math.min(62.0f, (boxH - 126.0f) / 4.0f);
                for (int i = 0; i < rules.length; i++) {
                    drawChecklistItem(rightX + 14.0f, cy, rightW - 28.0f, cStep - 6.0f, rules[i][0], rules[i][1],
                            i < 2 ? COL_EMERALD : COL_CRIMSON);
                    cy += cStep;
                }

                float ratio = (float) mission.getCurrentIndex() / (float) mission.getTotalCount();
                drawMiniProgressGauge(rightX + 16.0f, boxY + boxH - 46.0f, rightW - 32.0f,
                        "PACKETS CLEARED (70% GATE)", ratio, COL_AMBER, mission.getCurrentIndex() + " / " + mission.getTotalCount());

                float btnY = cardY + cardH - 78.0f;
                drawButton(BTN_MISSION_OPT_0, "[1] ALLOW (PERMIT TRAFFIC)", cardX + cardW * 0.28f, btnY, 320.0f, 44.0f,
                        monoFont, 0.82f,
                        new float[]{0.08f, 0.38f, 0.24f, 0.96f}, new float[]{0.04f, 0.24f, 0.15f, 0.98f},
                        COL_EMERALD, COL_TEXT_BRIGHT, GlyphIcon.SHIELD);
                drawButton(BTN_MISSION_OPT_1, "[2] BLOCK (DROP PACKET)", cardX + cardW * 0.72f, btnY, 320.0f, 44.0f,
                        monoFont, 0.82f,
                        new float[]{0.44f, 0.11f, 0.14f, 0.96f}, new float[]{0.28f, 0.06f, 0.09f, 0.98f},
                        COL_CRIMSON, COL_TEXT_BRIGHT, GlyphIcon.ALERT);
                drawTextCentered(monoFont, monoTextVerts, "PRESS [1] ALLOW OR [2] BLOCK, OR CLICK TO SUBMIT   |   [ESC] EXIT",
                        cx, cardY + cardH - 25.0f, 0.68f, COL_TEXT_MUTED);
            }
            case FEEDBACK -> {
                NetworkPacketChallenge ch = mission.getCurrentChallenge();
                boolean ok = mission.isLastAnswerCorrect();
                String yourChoice = (panel.getLastSelectedIndex() == 0) ? "[1] ALLOW (PERMIT TRAFFIC)" : "[2] BLOCK (DROP PACKET)";
                String truth = ch.isMalicious() ? "BLOCK (MALICIOUS TRAFFIC)" : "ALLOW (LEGITIMATE SERVICE)";
                renderVerdictOverlay(cardX, cardY, cardW, cardH, boxX, boxY, boxW, boxH,
                        ok, ok ? "+100 PTS // THREAT NEUTRALIZED" : "-25 PTS // SECURITY BREACH",
                        yourChoice, truth, ch.getExplanation(),
                        mission.getCorrectCount(), mission.getCurrentIndex() + 1,
                        mission.getBaseScore(), 560, panel.getActiveStreak(), COL_AMBER, "[SPACE / ENTER] NEXT PACKET ->");
            }
            case SUMMARY -> {
                drawSummaryScreen(cardX, cardY, cardW, cardH, boxX, boxY, boxW, boxH,
                        mission.isPassed(),
                        mission.isPassed() ? "LEVEL 2 CLEARED - DIGITAL VAULT DOOR UNLOCKED!" : "DEFENSE BREACHED (-1 LIFE, 70% REQUIRED)",
                        "CORRECT POLICY DECISIONS:", mission.getCorrectCount() + " / " + mission.getTotalCount(),
                        "THREATS INTERCEPTED:", mission.getMaliciousBlockedCount() + " / " + mission.getTotalMaliciousCount(),
                        "BASE CHALLENGE SCORE:", mission.getBaseScore() + " / 800 PTS (" + mission.getPercentageScore() + "%)",
                        mission.getCompletionBonus(), mission.getFlawlessBonus(),
                        "REQUIREMENT: AT LEAST 560 PTS (7/8 CORRECT) TO PASS",
                        "FINAL LEVEL 2 SCORE: " + mission.getScore() + " PTS",
                        false, COL_AMBER, "[ESC] RETURN TO ROOM");
            }
        }
    }

    // ---------------------------------------------------------
    // LEVEL 3: ENCRYPTION MASTER WORKSTATION
    // ---------------------------------------------------------
    private void renderEncryptionMission(float cardX, float cardY, float cardW, float cardH,
                                         MissionPanel panel, EncryptionMission mission) {
        int idx = (mission.getState() == EncryptionMission.State.SUMMARY) ? mission.getTotalCount() : mission.getCurrentIndex();
        renderForensicHeader(cardX, cardY, cardW, "SECTOR 03", "LEVEL 3 // ENCRYPTION MASTER",
                idx, mission.getTotalCount(), panel.getActiveStreak(), mission.getScore(), COL_VIOLET);

        float cx = cardX + cardW * 0.5f;
        float boxX = cardX + 24.0f, boxY = cardY + 74.0f, boxW = cardW - 48.0f;

        switch (mission.getState()) {
            case INSPECTING -> {
                CryptoChallenge ch = mission.getCurrentChallenge();
                float topH = Math.max(222.0f, cardH - 344.0f);
                float gap = 16.0f;
                float leftW = (boxW - gap) * 0.64f;
                float rightX = boxX + leftW + gap;
                float rightW = boxW - leftW - gap;

                // Left Pane: Ciphertext Intercept + Key Clue + Plaintext Objective
                drawRoundedBox(boxX, boxY, leftW, topH, 12.0f, 1.5f, 8.0f, 2.0f,
                        COL_INSET_TOP, COL_INSET_BOT, new float[]{0.66f, 0.33f, 0.97f, 0.55f}, COL_SHADOW_DARK);

                float rx = boxX + 14.0f, rw = leftW - 28.0f;
                String typeBadge = ch.getType().name().replace('_', ' ');
                drawBadge(rx + 88.0f, boxY + 12.0f, typeBadge, COL_VIOLET);
                drawText(monoFont, monoTextVerts, truncateText(ch.getPromptHeader(), rw - 190.0f, 0.72f), rx + 186.0f, boxY + 16.0f, 0.72f, COL_CYAN);

                // Glowing CIPHERTEXT INTERCEPT banner box
                float cipherY = boxY + 44.0f;
                float cipherH = Math.max(72.0f, topH - 144.0f);
                drawRoundedBox(rx, cipherY, rw, cipherH, 8.0f, 1.2f, 6.0f, 0.0f,
                        new float[]{0.06f, 0.04f, 0.14f, 0.96f}, COL_INSET_BOT, new float[]{0.66f, 0.33f, 0.97f, 0.75f}, new float[]{0.66f, 0.33f, 0.97f, 0.25f});
                drawText(monoFont, monoTextVerts, "CIPHERTEXT INTERCEPT:", rx + 12.0f, cipherY + 8.0f, 0.66f, COL_VIOLET);
                drawWrappedText(monoFont, monoTextVerts, ch.getCiphertextOrScenario(), rx + 12.0f, cipherY + 30.0f, rw - 24.0f, 0.80f, COL_AMBER);

                // CIPHER PARAMETERS / KEY CLUE pill strip
                float clueY = cipherY + cipherH + 8.0f;
                drawRoundedBox(rx, clueY, rw, 44.0f, 8.0f, 1.0f, 0.0f, 0.0f,
                        COL_ROW_TINT, COL_INSET_BOT, new float[]{0.0f, 0.85f, 1.0f, 0.50f}, COL_SHADOW_DARK);
                drawWrappedText(monoFont, monoTextVerts, ch.getClueOrKey(), rx + 12.0f, clueY + 10.0f, rw - 24.0f, 0.72f, COL_CYAN);

                // PLAIN-TEXT OBJECTIVE prompt
                drawText(monoFont, monoTextVerts, "PLAIN-TEXT OBJECTIVE: SELECT DECRYPTED TOKEN OR PROTOCOL [1-3]", rx, boxY + topH - 26.0f, 0.66f, COL_EMERALD);

                // Vertical divider
                drawSolidBar(boxX + leftW + gap * 0.5f - 1.0f, boxY + 14.0f, 2.0f, topH - 28.0f, new float[]{0.66f, 0.33f, 0.97f, 0.30f});

                // Right Cryptographic Reference Sidebar
                drawRoundedBox(rightX, boxY, rightW, topH, 12.0f, 1.5f, 8.0f, 0.0f,
                        COL_INSET_TOP, COL_INSET_BOT, new float[]{0.66f, 0.33f, 0.97f, 0.50f}, COL_SHADOW_DARK);
                drawText(monoFont, monoTextVerts, "CRYPTOGRAPHIC REFERENCE", rightX + 14.0f, boxY + 14.0f, 0.78f, COL_VIOLET);

                float refY = boxY + 42.0f;
                float refH = topH - 102.0f;
                drawRoundedBox(rightX + 12.0f, refY, rightW - 24.0f, refH, 8.0f, 1.0f, 0.0f, 0.0f,
                        new float[]{0.025f, 0.032f, 0.068f, 0.95f}, COL_INSET_BOT, new float[]{0.45f, 0.25f, 0.75f, 0.5f}, COL_SHADOW_DARK);
                drawText(monoFont, monoTextVerts, "CAESAR INDEX TABLE (0..25):", rightX + 20.0f, refY + 8.0f, 0.64f, COL_CYAN);
                drawText(monoFont, monoTextVerts, "A=0  B=1  C=2  D=3  E=4  F=5  G=6", rightX + 20.0f, refY + 28.0f, 0.64f, COL_TEXT_BODY);
                drawText(monoFont, monoTextVerts, "H=7  I=8  J=9  K=10 L=11 M=12 N=13", rightX + 20.0f, refY + 46.0f, 0.64f, COL_TEXT_BODY);
                drawText(monoFont, monoTextVerts, "O=14 P=15 Q=16 R=17 S=18 T=19 U=20", rightX + 20.0f, refY + 64.0f, 0.64f, COL_TEXT_BODY);
                drawText(monoFont, monoTextVerts, "V=21 W=22 X=23 Y=24 Z=25", rightX + 20.0f, refY + 82.0f, 0.64f, COL_TEXT_BODY);
                if (refH >= 122.0f) {
                    drawText(monoFont, monoTextVerts, "ATBASH: A<->Z | KEY: E=3 A=@ S=$", rightX + 20.0f, refY + 102.0f, 0.62f, COL_AMBER);
                }

                float ratio = (float) mission.getBaseScore() / 420.0f;
                drawMiniProgressGauge(rightX + 14.0f, boxY + topH - 46.0f, rightW - 28.0f,
                        "VAULT LOCK PROGRESS (70%)", ratio, COL_VIOLET, mission.getBaseScore() + " / 420");

                // 3 Wide Tactile Action Buttons
                String[] options = ch.getOptions();
                String[] optIds = {BTN_MISSION_OPT_0, BTN_MISSION_OPT_1, BTN_MISSION_OPT_2};
                float optStartY = boxY + topH + 16.0f;
                float optStepY = 56.0f;
                for (int i = 0; i < 3; i++) {
                    drawButton(optIds[i], "[" + (i + 1) + "] " + options[i], cx, optStartY + i * optStepY, boxW - 12.0f, 44.0f,
                            monoFont, 0.80f,
                            new float[]{0.11f, 0.09f, 0.24f, 0.96f}, new float[]{0.07f, 0.05f, 0.16f, 0.98f},
                            COL_VIOLET, COL_TEXT_BRIGHT, GlyphIcon.KEY);
                }

                drawTextCentered(monoFont, monoTextVerts, "PRESS [1-3] OR CLICK AN OPTION TO SUBMIT   |   [ESC] EXIT TERMINAL",
                        cx, cardY + cardH - 25.0f, 0.68f, COL_TEXT_MUTED);
            }
            case FEEDBACK -> {
                CryptoChallenge ch = mission.getCurrentChallenge();
                boolean ok = mission.isLastAnswerCorrect();
                int sel = panel.getLastSelectedIndex();
                String yourChoice = (sel >= 0 && sel < 3) ? ("[" + (sel + 1) + "] " + ch.getOptions()[sel]) : "SUBMITTED OPTION";
                int cIdx = ch.getCorrectOptionIndex();
                String truth = "[" + (cIdx + 1) + "] " + ch.getOptions()[cIdx];
                float boxH = cardH - 166.0f;

                renderVerdictOverlay(cardX, cardY, cardW, cardH, boxX, boxY, boxW, boxH,
                        ok, ok ? "+100 PTS // CIPHER DECRYPTED" : "-25 PTS // DECRYPTION FAILED",
                        yourChoice, truth, ch.getExplanation(),
                        mission.getCorrectCount(), mission.getCurrentIndex() + 1,
                        mission.getBaseScore(), 420, panel.getActiveStreak(), COL_VIOLET, "[SPACE / ENTER] NEXT PUZZLE ->");
            }
            case SUMMARY -> {
                float boxH = cardH - 166.0f;
                drawSummaryScreen(cardX, cardY, cardW, cardH, boxX, boxY, boxW, boxH,
                        mission.isVaultUnlocked(),
                        mission.isVaultUnlocked() ? "DIGITAL VAULT UNLOCKED - ALL MISSIONS COMPLETE!" : "VAULT LOCKED (-1 LIFE, MINIMUM 70% REQUIRED)",
                        "CORRECT PUZZLES:", mission.getCorrectCount() + " / " + mission.getTotalCount(),
                        "INCORRECT PUZZLES:", mission.getIncorrectCount() + " / " + mission.getTotalCount(),
                        "BASE CIPHER SCORE:", mission.getBaseScore() + " / 600 PTS (" + mission.getPercentageScore() + "%)",
                        mission.getCompletionBonus(), mission.getFlawlessBonus(),
                        "REQUIREMENT: AT LEAST 420 PTS (5/6 CORRECT) TO UNLOCK VAULT",
                        "FINAL LEVEL 3 SCORE: " + mission.getScore() + " PTS",
                        mission.isVaultUnlocked(), COL_VIOLET, "[ESC] RETURN TO ROOM");
            }
        }
    }

    // ---------------------------------------------------------
    // SHARED WORKSTATION SUB-COMPONENTS (ROWS, SIDEBAR, VERDICT)
    // ---------------------------------------------------------
    private void drawMetadataRow(float x, float y, float w, String chip, String value, float[] chipCol, boolean highlightPill) {
        drawRoundedBox(x, y, w, 28.0f, 6.0f, 1.0f, 0.0f, 0.0f,
                COL_ROW_TINT, new float[]{0.045f, 0.070f, 0.125f, 0.94f},
                new float[]{chipCol[0], chipCol[1], chipCol[2], 0.35f}, COL_SHADOW_DARK);

        float chipW = 92.0f;
        drawRoundedBox(x + 4.0f, y + 4.0f, chipW, 20.0f, 4.0f, 1.0f, 0.0f, 0.0f,
                new float[]{chipCol[0] * 0.25f, chipCol[1] * 0.25f, chipCol[2] * 0.25f, 0.95f},
                COL_INSET_BOT, chipCol, COL_SHADOW_DARK);
        drawTextCentered(monoFont, monoTextVerts, chip, x + 4.0f + chipW * 0.5f, y + 6.0f, 0.66f, chipCol);

        float valX = x + chipW + 14.0f;
        float maxValW = w - chipW - 24.0f;
        String clipped = truncateText(value, maxValW, 0.74f);
        if (highlightPill) {
            float pillW = Math.min(maxValW, monoFont.measure(clipped, 0.74f) + 14.0f);
            drawRoundedBox(valX - 4.0f, y + 4.0f, pillW, 20.0f, 4.0f, 1.0f, 2.0f, 0.0f,
                    new float[]{chipCol[0] * 0.14f, chipCol[1] * 0.14f, chipCol[2] * 0.14f, 0.90f},
                    COL_INSET_BOT, new float[]{chipCol[0], chipCol[1], chipCol[2], 0.65f}, COL_SHADOW_DARK);
        }
        drawText(monoFont, monoTextVerts, clipped, valX + 2.0f, y + 6.0f, 0.74f, highlightPill ? chipCol : COL_TEXT_BRIGHT);
    }

    private void drawChecklistItem(float x, float y, float w, float h, String title, String subtitle, float[] accent) {
        drawRoundedBox(x, y, w, h, 8.0f, 1.0f, 2.0f, 0.0f,
                COL_ROW_TINT, COL_INSET_BOT, new float[]{accent[0], accent[1], accent[2], 0.40f}, COL_SHADOW_DARK);
        drawRoundedBox(x + 10.0f, y + 11.0f, 8.0f, 8.0f, 4.0f, 0.0f, 4.0f, 0.0f, accent, accent, accent, COL_SHADOW_DARK);
        drawText(monoFont, monoTextVerts, truncateText(title, w - 34.0f, 0.70f), x + 24.0f, y + 7.0f, 0.70f, COL_TEXT_BRIGHT);
        if (h >= 44.0f) {
            drawText(monoFont, monoTextVerts, truncateText(subtitle, w - 34.0f, 0.62f), x + 24.0f, y + 26.0f, 0.62f, COL_TEXT_MUTED);
        }
    }

    private void renderVerdictOverlay(float cardX, float cardY, float cardW, float cardH,
                                      float boxX, float boxY, float boxW, float boxH,
                                      boolean correct, String bannerMsg,
                                      String yourVerdict, String groundTruth, String explanation,
                                      int correctSoFar, int answeredSoFar, int baseScore, int passThreshold,
                                      int streak, float[] levelAccent, String nextBtnLabel) {
        float cx = cardX + cardW * 0.5f;
        float gap = 16.0f;
        float leftW = (boxW - gap) * 0.66f;
        float rightX = boxX + leftW + gap;
        float rightW = boxW - leftW - gap;

        float[] verdictCol = correct ? COL_EMERALD : COL_CRIMSON;
        float pulse = 0.80f + 0.20f * (float) Math.sin(currentTime * 6.0f);
        float[] bannerBorder = {verdictCol[0], verdictCol[1], verdictCol[2], pulse};

        // Left Verdict & Analyst Debrief Card
        drawRoundedBox(boxX, boxY, leftW, boxH, 12.0f, 1.8f, 10.0f, 2.0f,
                COL_INSET_TOP, COL_INSET_BOT, bannerBorder, new float[]{verdictCol[0], verdictCol[1], verdictCol[2], 0.25f});

        drawBanner(boxX + 14.0f, boxY + 14.0f, leftW - 28.0f, bannerMsg, verdictCol);

        drawMetadataRow(boxX + 14.0f, boxY + 74.0f, leftW - 28.0f, "SUBMITTED", yourVerdict, verdictCol, true);
        drawMetadataRow(boxX + 14.0f, boxY + 108.0f, leftW - 28.0f, "VERIFIED", groundTruth, COL_CYAN, true);

        float debY = boxY + 146.0f;
        float debH = boxH - 160.0f;
        drawRoundedBox(boxX + 14.0f, debY, leftW - 28.0f, debH, 8.0f, 1.2f, 0.0f, 0.0f,
                new float[]{0.028f, 0.042f, 0.080f, 0.95f}, COL_INSET_BOT, new float[]{levelAccent[0], levelAccent[1], levelAccent[2], 0.50f}, COL_SHADOW_DARK);
        drawText(monoFont, monoTextVerts, "ANALYST DEBRIEF:", boxX + 28.0f, debY + 12.0f, 0.74f, levelAccent);
        drawWrappedText(monoFont, monoTextVerts, explanation, boxX + 28.0f, debY + 38.0f, leftW - 56.0f, 0.78f, COL_TEXT_BRIGHT);

        // Right Accuracy & Clearance Telemetry Breakdown
        drawRoundedBox(rightX, boxY, rightW, boxH, 12.0f, 1.5f, 8.0f, 0.0f,
                COL_INSET_TOP, COL_INSET_BOT, new float[]{levelAccent[0], levelAccent[1], levelAccent[2], 0.45f}, COL_SHADOW_DARK);
        drawText(monoFont, monoTextVerts, "SESSION TELEMETRY", rightX + 16.0f, boxY + 16.0f, 0.80f, levelAccent);

        int accPct = answeredSoFar > 0 ? Math.round((correctSoFar * 100.0f) / answeredSoFar) : 0;
        drawMiniProgressGauge(rightX + 16.0f, boxY + 56.0f, rightW - 32.0f,
                "ACCURACY RATE", accPct / 100.0f, accPct >= 70 ? COL_EMERALD : COL_AMBER, accPct + "%");

        drawMiniProgressGauge(rightX + 16.0f, boxY + 116.0f, rightW - 32.0f,
                "CLEARANCE PROGRESS", (float) baseScore / (float) passThreshold, levelAccent, baseScore + " / " + passThreshold);

        drawChecklistItem(rightX + 16.0f, boxY + 182.0f, rightW - 32.0f, 54.0f,
                "ACTIVE STREAK: " + streak, streak >= 2 ? "HIGH ACCURACY MOMENTUM" : "BUILD CONSECUTIVE VERDICTS",
                streak >= 2 ? COL_EMERALD : COL_CYAN);

        drawChecklistItem(rightX + 16.0f, boxY + 246.0f, rightW - 32.0f, 54.0f,
                "SCORE DELTA: " + (correct ? "+100 PTS" : "-25 PTS"),
                correct ? "Verified mitigation logged" : "Review forensic indicators", verdictCol);

        drawButton(BTN_MISSION_NEXT, nextBtnLabel, cx, cardY + cardH - 78.0f, 340.0f, 44.0f,
                monoFont, 0.84f,
                new float[]{0.08f, 0.30f, 0.45f, 0.96f}, new float[]{0.05f, 0.20f, 0.32f, 0.98f},
                levelAccent, COL_TEXT_BRIGHT, GlyphIcon.SHIELD);
        drawTextCentered(monoFont, monoTextVerts, "PRESS [SPACE / ENTER] OR CLICK TO ADVANCE   |   [ESC] EXIT TERMINAL",
                cx, cardY + cardH - 25.0f, 0.68f, COL_TEXT_MUTED);
    }

    private void drawSummaryScreen(float cardX, float cardY, float cardW, float cardH,
                                   float boxX, float boxY, float boxW, float boxH,
                                   boolean passed, String bannerText,
                                   String k1, String v1, String k2, String v2, String k3, String v3,
                                   int completionBonus, int flawlessBonus, String failReq, String finalLabel,
                                   boolean showResultsBtn, float[] accent, String returnLabel) {
        float cx = cardX + cardW * 0.5f;
        drawRoundedBox(boxX, boxY, boxW, boxH, 12.0f, 1.5f, 8.0f, 2.0f,
                COL_INSET_TOP, COL_INSET_BOT, new float[]{accent[0], accent[1], accent[2], 0.50f}, COL_SHADOW_DARK);

        drawBanner(boxX + 16.0f, boxY + 16.0f, boxW - 32.0f, bannerText, passed ? COL_EMERALD : COL_CRIMSON);

        float ty = boxY + 86.0f;
        drawMetadataRow(boxX + 24.0f, ty, boxW - 48.0f, "METRICS", k1 + "  " + v1 + "   |   " + k2 + "  " + v2, COL_EMERALD, false);
        drawMetadataRow(boxX + 24.0f, ty + 36.0f, boxW - 48.0f, "CHALLENGE", k3 + "  " + v3, COL_CYAN, true);

        if (passed) {
            String bonusStr = "COMPLETION BONUS: +" + completionBonus + " PTS"
                    + (flawlessBonus > 0 ? ("   |   FLAWLESS BONUS: +" + flawlessBonus + " PTS") : "");
            drawMetadataRow(boxX + 24.0f, ty + 72.0f, boxW - 48.0f, "BONUSES", bonusStr, COL_AMBER, true);
        } else {
            drawMetadataRow(boxX + 24.0f, ty + 72.0f, boxW - 48.0f, "TARGET", failReq, COL_CRIMSON, true);
        }

        drawTextCentered(displayFont, displayTextVerts, finalLabel, cx, boxY + boxH - 58.0f, 0.88f, COL_TEXT_BRIGHT);

        float btnY = cardY + cardH - 78.0f;
        if (showResultsBtn) {
            drawButton(BTN_MISSION_RETRY, "[R] RETRY", cardX + cardW * 0.19f, btnY, 190.0f, 44.0f,
                    monoFont, 0.82f, new float[]{0.40f, 0.24f, 0.08f, 0.96f}, new float[]{0.26f, 0.14f, 0.04f, 0.98f},
                    COL_AMBER, COL_TEXT_BRIGHT, GlyphIcon.KEY);
            drawButton(BTN_MISSION_RESULTS, "[V / ENTER] FINAL RESULTS", cardX + cardW * 0.50f, btnY, 270.0f, 44.0f,
                    monoFont, 0.84f, new float[]{0.08f, 0.40f, 0.24f, 0.98f}, new float[]{0.04f, 0.26f, 0.15f, 0.98f},
                    COL_EMERALD, COL_TEXT_BRIGHT, GlyphIcon.SHIELD);
            drawButton(BTN_MISSION_RETURN, "[ESC] ROOM", cardX + cardW * 0.81f, btnY, 190.0f, 44.0f,
                    monoFont, 0.82f, new float[]{0.22f, 0.14f, 0.42f, 0.96f}, new float[]{0.14f, 0.08f, 0.28f, 0.98f},
                    accent, COL_TEXT_BRIGHT, GlyphIcon.NONE);
        } else {
            drawButton(BTN_MISSION_RETRY, "[R] RETRY MISSION", cardX + cardW * 0.27f, btnY, 270.0f, 44.0f,
                    monoFont, 0.84f, new float[]{0.40f, 0.24f, 0.08f, 0.96f}, new float[]{0.26f, 0.14f, 0.04f, 0.98f},
                    COL_AMBER, COL_TEXT_BRIGHT, GlyphIcon.ALERT);
            drawButton(BTN_MISSION_RETURN, returnLabel, cardX + cardW * 0.73f, btnY, 270.0f, 44.0f,
                    monoFont, 0.84f, new float[]{0.08f, 0.28f, 0.42f, 0.96f}, new float[]{0.05f, 0.18f, 0.28f, 0.98f},
                    accent, COL_TEXT_BRIGHT, GlyphIcon.SHIELD);
        }
        drawTextCentered(monoFont, monoTextVerts, "PRESS [R] TO RETRY OR [ESC] TO RETURN TO 3D FACILITY",
                cx, cardY + cardH - 25.0f, 0.68f, COL_TEXT_MUTED);
    }

    private static String inferPacketDirection(String src, String dst) {
        boolean srcInternal = src != null && src.startsWith("10.");
        boolean dstInternal = dst != null && dst.startsWith("10.");
        if (!srcInternal && dstInternal) return "EXTERNAL INGRESS -> INTERNAL HOST";
        if (srcInternal && !dstInternal) return "INTERNAL WORKSTATION -> EXTERNAL";
        return "INTERNAL EAST-WEST SUBNET TRAFFIC";
    }

    private String truncateText(String text, float maxPx, float scale) {
        if (text == null) return "";
        if (monoFont.measure(text, scale) <= maxPx) return text;
        String ellipsis = "...";
        float ellW = monoFont.measure(ellipsis, scale);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            sb.append(text.charAt(i));
            if (monoFont.measure(sb.toString(), scale) + ellW > maxPx) {
                if (sb.length() > 0) sb.deleteCharAt(sb.length() - 1);
                break;
            }
        }
        return sb + ellipsis;
    }

    // ---------------------------------------------------------
    // 5. PAUSE MENU
    // ---------------------------------------------------------
    private void renderPauseMenu(int winW, int winH, GameManager gm) {
        drawRoundedBox(0, 0, winW, winH, 0.0f, 0.0f, 0.0f, 0.0f,
                new float[]{0.015f, 0.025f, 0.055f, 0.78f}, new float[]{0.01f, 0.015f, 0.04f, 0.84f},
                new float[]{0, 0, 0, 0}, COL_SHADOW_DARK);

        float panelW = 520.0f;
        float panelH = 420.0f;
        float px = (winW - panelW) * 0.5f;
        float py = (winH - panelH) * 0.5f;
        float cx = winW * 0.5f;

        drawRoundedBox(px, py, panelW, panelH, 16.0f, 2.0f, 24.0f, 0.0f,
                COL_PANEL_TOP, COL_PANEL_BOT, COL_CYAN, COL_SHADOW_DARK);

        drawRoundedBox(px + 4.0f, py + 4.0f, panelW - 8.0f, 54.0f, 12.0f, 1.0f, 0.0f, 1.0f,
                new float[]{0.08f, 0.16f, 0.28f, 0.98f}, new float[]{0.05f, 0.10f, 0.20f, 0.98f},
                new float[]{0.0f, 0.85f, 1.0f, 0.5f}, COL_SHADOW_DARK);
        drawTextCentered(displayFont, displayTextVerts, "SYSTEM PAUSED", cx, py + 12.0f, 0.86f, COL_CYAN);

        String stats = "SCORE: " + gm.getTotalScore() + " PTS   |   CLEARED: " + gm.getCompletedCount() + "/3   |   LIVES: " + gm.getLives();
        drawRoundedBox(px + 28.0f, py + 72.0f, panelW - 56.0f, 34.0f, 8.0f, 1.0f, 0.0f, 0.0f,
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
                    monoFont, 0.86f, topFills[i], botFills[i], borders[i], COL_TEXT_BRIGHT, GlyphIcon.NONE);
        }

        flushLayer();
    }

    // ---------------------------------------------------------
    // 6. FINAL RESULTS EXECUTIVE DEBRIEF
    // ---------------------------------------------------------
    private void renderFinalResults(int winW, int winH, GameManager gm) {
        drawRoundedBox(0, 0, winW, winH, 0.0f, 0.0f, 0.0f, 0.0f,
                new float[]{0.03f, 0.05f, 0.095f, 1.0f}, new float[]{0.015f, 0.025f, 0.05f, 1.0f},
                new float[]{0, 0, 0, 0}, COL_SHADOW_DARK);

        float cardW = getMissionCardWidth(winW);
        float cardH = getMissionCardHeight(winH);
        float cardX = (winW - cardW) * 0.5f;
        float cardY = (winH - cardH) * 0.5f;
        float cx = winW * 0.5f;

        drawRoundedBox(cardX, cardY, cardW, cardH, 16.0f, 2.0f, 22.0f, 0.0f,
                COL_PANEL_TOP, COL_PANEL_BOT, COL_EMERALD, COL_SHADOW_DARK);

        drawRoundedBox(cardX + 4.0f, cardY + 4.0f, cardW - 8.0f, 54.0f, 12.0f, 1.0f, 0.0f, 1.0f,
                new float[]{0.08f, 0.16f, 0.28f, 0.98f}, new float[]{0.05f, 0.10f, 0.20f, 0.98f},
                new float[]{0.06f, 0.72f, 0.50f, 0.55f}, COL_SHADOW_DARK);
        drawTextCentered(displayFont, displayTextVerts, "CYBER QUEST // EXECUTIVE MISSION DEBRIEF", cx, cardY + 13.0f, 0.82f, COL_EMERALD);

        float padX = cardX + 28.0f;
        float innerW = cardW - 56.0f;

        GameManager.Rank rank = gm.evaluateRank();
        float[] rankAccent = switch (rank) {
            case CYBER_GUARDIAN -> COL_EMERALD;
            case SECURITY_DEFENDER -> COL_CYAN;
            case CYBER_EXPLORER -> COL_AMBER;
            default -> COL_CRIMSON;
        };
        drawRoundedBox(padX, cardY + 72.0f, innerW, 74.0f, 12.0f, 2.0f, 10.0f, 0.0f,
                new float[]{rankAccent[0] * 0.24f, rankAccent[1] * 0.24f, rankAccent[2] * 0.24f, 0.95f},
                new float[]{rankAccent[0] * 0.12f, rankAccent[1] * 0.12f, rankAccent[2] * 0.12f, 0.98f},
                rankAccent, new float[]{rankAccent[0], rankAccent[1], rankAccent[2], 0.35f});
        drawTextCentered(displayFont, displayTextVerts, "ACHIEVEMENT RANK: " + gm.getRankDisplayName(), cx, cardY + 80.0f, 0.84f, COL_TEXT_BRIGHT);
        drawTextCentered(monoFont, monoTextVerts, gm.getRankDescription(), cx, cardY + 118.0f, 0.76f, COL_TEXT_BODY);

        float kpiY = cardY + 162.0f;
        float gap = 16.0f;
        float kpiW = (innerW - gap * 2.0f) / 3.0f;
        drawKpiCard(padX, kpiY, kpiW, 88.0f, "TOTAL VALIDATED SCORE", gm.getTotalScore() + " / 2900", COL_AMBER);
        drawKpiCard(padX + kpiW + gap, kpiY, kpiW, 88.0f, "CHALLENGE ACCURACY", gm.getTotalCorrect() + " OK  |  " + gm.getTotalIncorrect() + " ERR", COL_CYAN);
        drawKpiCard(padX + (kpiW + gap) * 2.0f, kpiY, kpiW, 88.0f, "REMAINING LIVES", gm.getLives() + " / 3 SHIELDS", gm.getLives() > 0 ? COL_EMERALD : COL_CRIMSON);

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
                monoFont, 0.86f, new float[]{0.08f, 0.38f, 0.24f, 0.96f}, new float[]{0.04f, 0.24f, 0.15f, 0.98f}, COL_EMERALD, COL_TEXT_BRIGHT, GlyphIcon.SHIELD);
        drawButton(BTN_FINAL_EXIT, "[ESC] EXIT APPLICATION", cardX + cardW * 0.72f, btnY, 270.0f, 46.0f,
                monoFont, 0.86f, new float[]{0.44f, 0.11f, 0.14f, 0.96f}, new float[]{0.28f, 0.06f, 0.09f, 0.98f}, COL_CRIMSON, COL_TEXT_BRIGHT, GlyphIcon.NONE);

        flushLayer();
    }

    private void drawKpiCard(float x, float y, float w, float h, String title, String value, float[] accent) {
        drawRoundedBox(x, y, w, h, 10.0f, 1.5f, 6.0f, 0.0f,
                COL_INSET_TOP, COL_INSET_BOT, new float[]{accent[0], accent[1], accent[2], 0.55f}, COL_SHADOW_DARK);
        drawTextCentered(monoFont, monoTextVerts, title, x + w * 0.5f, y + 14.0f, 0.72f, COL_TEXT_MUTED);
        drawTextCentered(displayFont, displayTextVerts, value, x + w * 0.5f, y + 40.0f, 0.74f, accent);
    }

    private void drawLevelSummaryCard(float x, float y, float w, float h,
                                      String levelTag, String title, boolean cleared, int score, float[] accent) {
        float[] border = cleared ? COL_EMERALD : new float[]{0.35f, 0.20f, 0.22f, 0.65f};
        drawRoundedBox(x, y, w, h, 10.0f, 1.5f, 6.0f, 0.0f,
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
        drawRoundedBox(bx, y, bw, 26.0f, 13.0f, 1.2f, 4.0f, 0.0f,
                new float[]{accent[0] * 0.20f, accent[1] * 0.20f, accent[2] * 0.20f, 0.90f},
                new float[]{accent[0] * 0.10f, accent[1] * 0.10f, accent[2] * 0.10f, 0.95f},
                new float[]{accent[0], accent[1], accent[2], 0.80f}, COL_SHADOW_DARK);
        drawTextCentered(monoFont, monoTextVerts, text, centerX, y + 4.0f, 0.72f, accent);
    }

    private void drawBanner(float x, float y, float w, String text, float[] accent) {
        drawRoundedBox(x, y, w, 48.0f, 10.0f, 1.5f, 8.0f, 0.0f,
                new float[]{accent[0] * 0.30f, accent[1] * 0.30f, accent[2] * 0.30f, 0.94f},
                new float[]{accent[0] * 0.16f, accent[1] * 0.16f, accent[2] * 0.16f, 0.96f},
                accent, new float[]{accent[0], accent[1], accent[2], 0.35f});
        drawTextCentered(displayFont, displayTextVerts, text, x + w * 0.5f, y + 10.0f, 0.70f, COL_TEXT_BRIGHT);
    }

    private void drawButton(String id, String label,
                            float centerX, float y, float minWidth, float height,
                            FontAtlas font, float scale,
                            float[] topCol, float[] botCol, float[] borderCol, float[] textCol,
                            GlyphIcon icon) {
        float textW = font.measure(label, scale);
        float extraIconW = (icon != GlyphIcon.NONE) ? 26.0f : 0.0f;
        float actualW = Math.max(minWidth, textW + 60.0f + extraIconW);
        float x = centerX - actualW * 0.5f;

        float[] rect = {x, y, actualW, height};
        buttonBounds.put(id, rect);

        boolean hovered = hoverEnabled
                && liveMouseX >= x && liveMouseX <= x + actualW
                && liveMouseY >= y && liveMouseY <= y + height;

        float[] drawTop = hovered ? brighten(topCol, 0.13f) : topCol;
        float[] drawBot = hovered ? brighten(botCol, 0.10f) : botCol;
        float[] drawBorder = hovered ? brighten(borderCol, 0.25f) : new float[]{borderCol[0], borderCol[1], borderCol[2], 0.85f};
        float[] drawShadow = hovered ? new float[]{borderCol[0], borderCol[1], borderCol[2], 0.50f} : COL_SHADOW_DARK;

        drawRoundedBox(x, y, actualW, height, 10.0f, hovered ? 2.5f : 1.5f, hovered ? 16.0f : 8.0f, 0.0f,
                drawTop, drawBot, drawBorder, drawShadow);

        if (icon != GlyphIcon.NONE) {
            drawVectorIcon(icon, x + 22.0f, y + height * 0.5f, drawBorder);
        }

        List<Float> targetVerts = (font == displayFont) ? displayTextVerts : monoTextVerts;
        float textY = y + (height - font.lineHeight * scale) * 0.5f;
        if (hovered) {
            drawText(font, targetVerts, ">", x + (icon != GlyphIcon.NONE ? 38.0f : 14.0f), textY, scale, drawBorder);
        }
        drawTextCentered(font, targetVerts, label, centerX + (icon != GlyphIcon.NONE ? 8.0f : 0.0f), textY, scale, textCol);
    }

    private void drawVectorIcon(GlyphIcon icon, float cx, float cy, float[] col) {
        switch (icon) {
            case SHIELD -> {
                drawRoundedBox(cx - 7.0f, cy - 8.0f, 14.0f, 16.0f, 4.0f, 1.5f, 2.0f, 0.0f,
                        new float[]{col[0] * 0.25f, col[1] * 0.25f, col[2] * 0.25f, 0.9f}, COL_INSET_BOT, col, COL_SHADOW_DARK);
                drawRoundedBox(cx - 2.0f, cy - 4.0f, 4.0f, 8.0f, 1.0f, 0.0f, 0.0f, 0.0f, col, col, col, COL_SHADOW_DARK);
            }
            case ALERT -> {
                drawRoundedBox(cx - 7.0f, cy - 7.0f, 14.0f, 14.0f, 7.0f, 1.5f, 2.0f, 0.0f,
                        new float[]{col[0] * 0.30f, col[1] * 0.30f, col[2] * 0.30f, 0.9f}, COL_INSET_BOT, col, COL_SHADOW_DARK);
                drawRoundedBox(cx - 1.5f, cy - 4.5f, 3.0f, 5.5f, 1.0f, 0.0f, 0.0f, 0.0f, col, col, col, COL_SHADOW_DARK);
                drawRoundedBox(cx - 1.5f, cy + 2.5f, 3.0f, 2.5f, 1.0f, 0.0f, 0.0f, 0.0f, col, col, col, COL_SHADOW_DARK);
            }
            case KEY -> {
                drawRoundedBox(cx - 7.0f, cy - 4.5f, 8.0f, 9.0f, 4.5f, 1.6f, 2.0f, 0.0f,
                        new float[]{col[0] * 0.20f, col[1] * 0.20f, col[2] * 0.20f, 0.9f}, COL_INSET_BOT, col, COL_SHADOW_DARK);
                drawRoundedBox(cx + 1.0f, cy - 1.5f, 8.0f, 3.0f, 1.0f, 0.0f, 0.0f, 0.0f, col, col, col, COL_SHADOW_DARK);
                drawRoundedBox(cx + 5.5f, cy + 1.5f, 2.5f, 3.5f, 0.5f, 0.0f, 0.0f, 0.0f, col, col, col, COL_SHADOW_DARK);
            }
            default -> {}
        }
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
                                float cornerRadius, float borderWidth, float shadowBlur, float scanlineMode,
                                float[] topCol, float[] botCol, float[] borderCol, float[] shadowCol) {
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
        glUniform1f(sdfScanlineLoc, scanlineMode);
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
        float stepY = font.lineHeight * scale + 5.0f * scale;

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
        float lineAdvance = font.lineHeight * scale + 5.0f * scale;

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

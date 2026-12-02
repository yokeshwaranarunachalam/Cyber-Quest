package com.cyberquest.android.graphics;

import android.opengl.GLES30;
import android.util.Log;

import com.cyberquest.android.world.Room;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.List;

import static android.opengl.GLES30.*;

/**
 * OpenGL ES 3.0 (#version 300 es) 3D world renderer featuring:
 * - Multi-point-light illumination (directional + up to 8 colored room lights)
 * - Procedural floor grid/corner trim & wall panel shading
 * - Dedicated opaque, dynamic animated (rotating holograms & blinking LEDs), and translucent glass passes
 */
public class SceneRenderer {
    private static final String TAG = "CyberQuestScene";
    public static final int MAX_POINT_LIGHTS = 8;
    private static final int FLOATS_PER_VERTEX = 11; // pos(3) + normal(3) + rgba(4) + emissive(1)

    private static final String WORLD_VS =
            "#version 300 es\n" +
            "precision highp float;\n" +
            "layout (location = 0) in vec3 aPos;\n" +
            "layout (location = 1) in vec3 aNormal;\n" +
            "layout (location = 2) in vec4 aColor;\n" +
            "layout (location = 3) in float aEmissive;\n" +
            "uniform mat4 uMVP;\n" +
            "out vec3 vWorldPos;\n" +
            "out vec3 vNormal;\n" +
            "out vec4 vColor;\n" +
            "out float vEmissive;\n" +
            "void main() {\n" +
            "    vWorldPos = aPos;\n" +
            "    vNormal = aNormal;\n" +
            "    vColor = aColor;\n" +
            "    vEmissive = aEmissive;\n" +
            "    gl_Position = uMVP * vec4(aPos, 1.0);\n" +
            "}\n";

    private static final String WORLD_FS =
            "#version 300 es\n" +
            "precision highp float;\n" +
            "precision highp int;\n" +
            "#define MAX_LIGHTS 8\n" +
            "in vec3 vWorldPos;\n" +
            "in vec3 vNormal;\n" +
            "in vec4 vColor;\n" +
            "in float vEmissive;\n" +
            "uniform vec3 uCamPos;\n" +
            "uniform int uNumLights;\n" +
            "uniform vec3 uLightPos[MAX_LIGHTS];\n" +
            "uniform vec3 uLightColor[MAX_LIGHTS];\n" +
            "uniform float uLightIntensity[MAX_LIGHTS];\n" +
            "out vec4 FragColor;\n" +
            "void main() {\n" +
            "    if (vEmissive > 0.5) {\n" +
            "        FragColor = vec4(clamp(vColor.rgb * 1.18, 0.0, 1.0), vColor.a);\n" +
            "        return;\n" +
            "    }\n" +
            "    vec3 N = normalize(vNormal);\n" +
            "    vec3 baseColor = vColor.rgb;\n" +
            "    if (N.y > 0.85 && vWorldPos.y < 0.08) {\n" +
            "        vec2 grid = abs(fract(vWorldPos.xz * 0.5 - 0.5) - 0.5) / 0.5;\n" +
            "        float edge = step(0.955, max(grid.x, grid.y));\n" +
            "        vec2 checker = floor(vWorldPos.xz * 0.5);\n" +
            "        float alt = mod(checker.x + checker.y, 2.0);\n" +
            "        baseColor *= (0.93 + 0.09 * alt);\n" +
            "        baseColor = mix(baseColor, baseColor * 0.55, edge);\n" +
            "    } else if (abs(N.y) < 0.35 && vWorldPos.y > 0.15) {\n" +
            "        float hLine = step(0.965, 1.0 - abs(fract(vWorldPos.y * 0.5) - 0.5) * 2.0);\n" +
            "        float vCoord = abs(N.x) > 0.5 ? vWorldPos.z : vWorldPos.x;\n" +
            "        float vLine = step(0.972, 1.0 - abs(fract(vCoord * 0.5) - 0.5) * 2.0);\n" +
            "        baseColor = mix(baseColor, baseColor * 0.68, max(hLine, vLine) * 0.65);\n" +
            "    }\n" +
            "    vec3 V = normalize(uCamPos - vWorldPos);\n" +
            "    vec3 dirL = normalize(vec3(0.28, 0.90, 0.34));\n" +
            "    float dirDiff = max(dot(N, dirL), 0.0);\n" +
            "    vec3 dirH = normalize(dirL + V);\n" +
            "    float dirSpec = pow(max(dot(N, dirH), 0.0), 28.0) * 0.16;\n" +
            "    vec3 lit = baseColor * (0.24 + 0.58 * dirDiff) + vec3(dirSpec);\n" +
            "    for (int i = 0; i < MAX_LIGHTS; i++) {\n" +
            "        if (i >= uNumLights) break;\n" +
            "        vec3 toLight = uLightPos[i] - vWorldPos;\n" +
            "        float dist = length(toLight);\n" +
            "        vec3 L = toLight / max(dist, 0.001);\n" +
            "        float diff = max(dot(N, L), 0.0);\n" +
            "        vec3 H = normalize(L + V);\n" +
            "        float spec = pow(max(dot(N, H), 0.0), 32.0) * 0.18;\n" +
            "        float atten = 1.0 / (1.0 + 0.22 * dist + 0.11 * dist * dist);\n" +
            "        lit += (baseColor * diff + vec3(spec)) * uLightColor[i] * (atten * uLightIntensity[i]);\n" +
            "    }\n" +
            "    FragColor = vec4(clamp(lit, 0.0, 1.0), vColor.a);\n" +
            "}\n";

    private final int shaderProgram;
    private final int uMVPLoc;
    private final int uCamPosLoc;
    private final int uNumLightsLoc;
    private final int[] uLightPosLoc = new int[MAX_POINT_LIGHTS];
    private final int[] uLightColorLoc = new int[MAX_POINT_LIGHTS];
    private final int[] uLightIntensityLoc = new int[MAX_POINT_LIGHTS];

    private final int opaqueVao, opaqueVbo;
    private int opaqueVertCount = 0;

    private final int dynamicVao, dynamicVbo;
    private int dynamicVertCount = 0;

    private final int transVao, transVbo;
    private int transVertCount = 0;

    private FloatBuffer uploadBuffer;

    public SceneRenderer() {
        int vs = compileShader(GL_VERTEX_SHADER, WORLD_VS);
        int fs = compileShader(GL_FRAGMENT_SHADER, WORLD_FS);

        shaderProgram = glCreateProgram();
        glAttachShader(shaderProgram, vs);
        glAttachShader(shaderProgram, fs);
        glLinkProgram(shaderProgram);

        int[] linkStatus = new int[1];
        glGetProgramiv(shaderProgram, GL_LINK_STATUS, linkStatus, 0);
        if (linkStatus[0] == GL_FALSE) {
            Log.e(TAG, "Program link error: " + glGetProgramInfoLog(shaderProgram));
        }

        glDeleteShader(vs);
        glDeleteShader(fs);

        uMVPLoc = glGetUniformLocation(shaderProgram, "uMVP");
        uCamPosLoc = glGetUniformLocation(shaderProgram, "uCamPos");
        uNumLightsLoc = glGetUniformLocation(shaderProgram, "uNumLights");
        for (int i = 0; i < MAX_POINT_LIGHTS; i++) {
            uLightPosLoc[i] = glGetUniformLocation(shaderProgram, "uLightPos[" + i + "]");
            uLightColorLoc[i] = glGetUniformLocation(shaderProgram, "uLightColor[" + i + "]");
            uLightIntensityLoc[i] = glGetUniformLocation(shaderProgram, "uLightIntensity[" + i + "]");
        }

        int[] vaos = new int[3];
        int[] vbos = new int[3];
        glGenVertexArrays(3, vaos, 0);
        glGenBuffers(3, vbos, 0);

        opaqueVao = vaos[0];
        opaqueVbo = vbos[0];
        setupVertexAttributes(opaqueVao, opaqueVbo);

        dynamicVao = vaos[1];
        dynamicVbo = vbos[1];
        setupVertexAttributes(dynamicVao, dynamicVbo);

        transVao = vaos[2];
        transVbo = vbos[2];
        setupVertexAttributes(transVao, transVbo);
    }

    private static int compileShader(int type, String src) {
        int shader = glCreateShader(type);
        glShaderSource(shader, src);
        glCompileShader(shader);
        int[] status = new int[1];
        glGetShaderiv(shader, GL_COMPILE_STATUS, status, 0);
        if (status[0] == GL_FALSE) {
            Log.e(TAG, "Shader compile error: " + glGetShaderInfoLog(shader));
        }
        return shader;
    }

    private static void setupVertexAttributes(int vao, int vbo) {
        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        int stride = FLOATS_PER_VERTEX * Float.BYTES;
        glVertexAttribPointer(0, 3, GL_FLOAT, false, stride, 0);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(1, 3, GL_FLOAT, false, stride, 3 * Float.BYTES);
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(2, 4, GL_FLOAT, false, stride, 6 * Float.BYTES);
        glEnableVertexAttribArray(2);
        glVertexAttribPointer(3, 1, GL_FLOAT, false, stride, 10 * Float.BYTES);
        glEnableVertexAttribArray(3);
        glBindVertexArray(0);
    }

    private FloatBuffer prepareFloatBuffer(float[] data) {
        if (uploadBuffer == null || uploadBuffer.capacity() < data.length) {
            int cap = Math.max(data.length, uploadBuffer == null ? 4096 : uploadBuffer.capacity() * 2);
            ByteBuffer bb = ByteBuffer.allocateDirect(cap * Float.BYTES);
            bb.order(ByteOrder.nativeOrder());
            uploadBuffer = bb.asFloatBuffer();
        }
        uploadBuffer.clear();
        uploadBuffer.put(data);
        uploadBuffer.flip();
        return uploadBuffer;
    }

    public void uploadRoom(Room room) {
        if (room == null) return;
        float[] opaqueGeo = room.buildGeometry();
        glBindBuffer(GL_ARRAY_BUFFER, opaqueVbo);
        glBufferData(GL_ARRAY_BUFFER, opaqueGeo.length * Float.BYTES, prepareFloatBuffer(opaqueGeo), GL_DYNAMIC_DRAW);
        opaqueVertCount = opaqueGeo.length / FLOATS_PER_VERTEX;

        float[] transGeo = room.buildTransparentGeometry();
        glBindBuffer(GL_ARRAY_BUFFER, transVbo);
        glBufferData(GL_ARRAY_BUFFER, transGeo.length * Float.BYTES, prepareFloatBuffer(transGeo), GL_DYNAMIC_DRAW);
        transVertCount = transGeo.length / FLOATS_PER_VERTEX;
        glBindBuffer(GL_ARRAY_BUFFER, 0);
    }

    public void render(float[] mvp, float camX, float camY, float camZ, Room room, float timeSec) {
        if (room == null) return;

        float[] dynGeo = room.buildAnimatedGeometry(timeSec);
        if (dynGeo.length > 0) {
            glBindBuffer(GL_ARRAY_BUFFER, dynamicVbo);
            glBufferData(GL_ARRAY_BUFFER, dynGeo.length * Float.BYTES, prepareFloatBuffer(dynGeo), GL_STREAM_DRAW);
            glBindBuffer(GL_ARRAY_BUFFER, 0);
            dynamicVertCount = dynGeo.length / FLOATS_PER_VERTEX;
        } else {
            dynamicVertCount = 0;
        }

        glUseProgram(shaderProgram);
        glUniformMatrix4fv(uMVPLoc, 1, false, mvp, 0);
        glUniform3f(uCamPosLoc, camX, camY, camZ);

        List<Room.PointLight> lights = room.getActivePointLights();
        int count = Math.min(MAX_POINT_LIGHTS, lights.size());
        glUniform1i(uNumLightsLoc, count);
        for (int i = 0; i < count; i++) {
            Room.PointLight l = lights.get(i);
            glUniform3f(uLightPosLoc[i], l.x, l.y, l.z);
            glUniform3f(uLightColorLoc[i], l.r, l.g, l.b);
            glUniform1f(uLightIntensityLoc[i], l.intensity);
        }

        if (opaqueVertCount > 0) {
            glBindVertexArray(opaqueVao);
            glDrawArrays(GL_TRIANGLES, 0, opaqueVertCount);
        }
        if (dynamicVertCount > 0) {
            glBindVertexArray(dynamicVao);
            glDrawArrays(GL_TRIANGLES, 0, dynamicVertCount);
        }

        if (transVertCount > 0) {
            glEnable(GL_BLEND);
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            glDepthMask(false);
            glBindVertexArray(transVao);
            glDrawArrays(GL_TRIANGLES, 0, transVertCount);
            glDepthMask(true);
            glDisable(GL_BLEND);
        }
        glBindVertexArray(0);
    }

    public void cleanup() {
        glDeleteProgram(shaderProgram);
        glDeleteVertexArrays(3, new int[]{opaqueVao, dynamicVao, transVao}, 0);
        glDeleteBuffers(3, new int[]{opaqueVbo, dynamicVbo, transVbo}, 0);
    }
}

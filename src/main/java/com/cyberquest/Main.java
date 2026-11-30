package com.cyberquest;

import com.cyberquest.engine.Camera;
import com.cyberquest.engine.GameManager;
import com.cyberquest.engine.Input;
import com.cyberquest.graphics.SceneRenderer;
import com.cyberquest.interaction.InteractionSystem;
import com.cyberquest.interaction.MissionStation;
import com.cyberquest.missions.EncryptionMission;
import com.cyberquest.missions.FirewallMission;
import com.cyberquest.missions.PhishingMission;
import com.cyberquest.ui.HudRenderer;
import com.cyberquest.ui.MissionPanel;
import com.cyberquest.world.Room;
import com.cyberquest.world.SecurityDoor;
import com.cyberquest.world.WorldManager;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;

import java.nio.IntBuffer;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryUtil.NULL;

public class Main {
    public static void main(String[] args) {
        if (!glfwInit()) {
            System.err.println("Failed to initialize GLFW");
            System.exit(1);
        }

        long window = NULL;
        try {
            glfwDefaultWindowHints();
            glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
            glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
            glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
            glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);

            window = glfwCreateWindow(1280, 720, "CYBER QUEST", NULL, NULL);
            if (window == NULL) {
                System.err.println("Failed to create GLFW window");
                System.exit(1);
            }

            Input input = new Input();
            input.init(window);

            glfwMakeContextCurrent(window);
            GL.createCapabilities();
            glfwSwapInterval(1);
            glEnable(GL_DEPTH_TEST);

            PhishingMission phishingMission = new PhishingMission();
            FirewallMission firewallMission = new FirewallMission();
            EncryptionMission encryptionMission = new EncryptionMission();
            MissionPanel missionPanel = new MissionPanel(phishingMission, firewallMission, encryptionMission);
            GameManager gameManager = new GameManager(phishingMission, firewallMission, encryptionMission, missionPanel);

            WorldManager worldManager = new WorldManager();
            InteractionSystem interactionSystem = new InteractionSystem();
            interactionSystem.registerRoom(worldManager.getActiveRoom());
            worldManager.syncProgression(gameManager);

            SceneRenderer sceneRenderer = new SceneRenderer();
            sceneRenderer.uploadRoom(worldManager.getActiveRoom());
            HudRenderer hudRenderer = new HudRenderer();

            Camera camera = new Camera(0.0f, 1.6f, 3.5f);
            worldManager.spawnCameraAtActiveRoom(camera);

            double lastTime = glfwGetTime();
            float[] mvp = new float[16];
            float[] view = new float[16];
            float[] proj = new float[16];

            MissionStation lastCandidate = null;
            SecurityDoor lastDoor = null;

            glClearColor(0.04f, 0.06f, 0.10f, 1.0f);

            while (!glfwWindowShouldClose(window)) {
                double currentTime = glfwGetTime();
                float deltaTime = (float) (currentTime - lastTime);
                lastTime = currentTime;
                if (deltaTime > 0.05f) deltaTime = 0.05f;

                int curWinW = 1280;
                int curWinH = 720;
                try (MemoryStack stack = MemoryStack.stackPush()) {
                    IntBuffer w = stack.mallocInt(1);
                    IntBuffer h = stack.mallocInt(1);
                    glfwGetFramebufferSize(window, w, h);
                    curWinW = Math.max(w.get(0), 1);
                    curWinH = Math.max(h.get(0), 1);
                }

                GameManager.GameState state = gameManager.getCurrentState();
                input.setCursorCaptured(window, state == GameManager.GameState.EXPLORING);

                switch (state) {
                    case START_MENU -> {
                        boolean clicked = input.consumeMouseLeftClick();
                        float mx = input.getMouseX();
                        float my = input.getMouseY();
                        boolean hitStart = clicked && hudRenderer.hitButton(HudRenderer.BTN_START, mx, my);
                        boolean hitExit = clicked && hudRenderer.hitButton(HudRenderer.BTN_START_EXIT, mx, my);

                        if (input.consumeConfirmKeyPress() || hitStart) {
                            gameManager.startNewGame();
                            worldManager.resetToStartRoom();
                            worldManager.spawnCameraAtActiveRoom(camera);
                            interactionSystem.registerRoom(worldManager.getActiveRoom());
                            worldManager.syncProgression(gameManager);
                            sceneRenderer.uploadRoom(worldManager.getActiveRoom());
                            lastCandidate = null;
                            lastDoor = null;
                            input.clearTransientInputs();
                        } else if (input.consumeKeyPress(GLFW_KEY_ESCAPE) || hitExit) {
                            glfwSetWindowShouldClose(window, true);
                        }
                    }
                    case BRIEFING -> {
                        boolean clicked = input.consumeMouseLeftClick();
                        float mx = input.getMouseX();
                        float my = input.getMouseY();
                        boolean hitEnter = clicked && hudRenderer.hitButton(HudRenderer.BTN_BRIEFING_ENTER, mx, my);

                        if (input.consumeConfirmKeyPress() || hitEnter) {
                            gameManager.beginExploration();
                            input.clearTransientInputs();
                        } else if (input.consumeKeyPress(GLFW_KEY_ESCAPE)) {
                            gameManager.togglePause();
                            input.clearTransientInputs();
                        }
                    }
                    case EXPLORING -> {
                        camera.applyMouseDelta(input.consumeMouseDx(), input.consumeMouseDy());

                        float[] fwd = camera.getForward();
                        float[] rgt = camera.getRight();
                        float hfx = fwd[0], hfz = fwd[2];
                        float hfLen = (float) Math.sqrt(hfx * hfx + hfz * hfz);
                        if (hfLen > 0.0001f) {
                            hfx /= hfLen;
                            hfz /= hfLen;
                        }

                        float moveX = 0.0f;
                        float moveZ = 0.0f;
                        if (input.isForwardDown())    { moveX += hfx;    moveZ += hfz; }
                        if (input.isBackwardDown())   { moveX -= hfx;    moveZ -= hfz; }
                        if (input.isStrafeRightDown()){ moveX += rgt[0]; moveZ += rgt[2]; }
                        if (input.isStrafeLeftDown()) { moveX -= rgt[0]; moveZ -= rgt[2]; }

                        float moveLen = (float) Math.sqrt(moveX * moveX + moveZ * moveZ);
                        if (moveLen > 1.0f) {
                            moveX /= moveLen;
                            moveZ /= moveLen;
                        }
                        float speed = 3.2f * deltaTime;
                        moveX *= speed;
                        moveZ *= speed;

                        Room activeRoom = worldManager.getActiveRoom();
                        float footY = camera.y - 1.6f;
                        float[] resolved = activeRoom.resolveMovement(camera.x, footY, camera.z, moveX, moveZ, 0.35f, 1.8f);
                        camera.x = resolved[0];
                        camera.z = resolved[2];

                        interactionSystem.update(camera.x, camera.z, hfx, hfz);
                        MissionStation candidate = interactionSystem.getActiveCandidate();
                        SecurityDoor candidateDoor = interactionSystem.getActiveDoor();

                        if (input.consumeKeyPress(GLFW_KEY_SPACE)) {
                            if (candidate != null) {
                                if (gameManager.openStation(candidate)) {
                                    input.clearTransientInputs();
                                }
                            } else if (candidateDoor != null && candidateDoor.isUnlocked()) {
                                if (worldManager.transitionThroughDoor(candidateDoor, camera, interactionSystem)) {
                                    worldManager.syncProgression(gameManager);
                                    sceneRenderer.uploadRoom(worldManager.getActiveRoom());
                                    lastCandidate = null;
                                    lastDoor = null;
                                    input.clearTransientInputs();
                                }
                            }
                        } else if (gameManager.areAllLevelsCompleted() && input.consumeKeyPress(GLFW_KEY_F)) {
                            gameManager.finishGame();
                            input.clearTransientInputs();
                        } else if (input.consumeKeyPress(GLFW_KEY_ESCAPE)) {
                            gameManager.togglePause();
                            input.clearTransientInputs();
                        }
                    }
                    case MISSION_PANEL -> {
                        missionPanel.updateInput(input, hudRenderer);
                        gameManager.evaluateActiveMissionOutcome();
                        if (missionPanel.consumeFinalResultsRequested()) {
                            gameManager.finishGame();
                            input.clearTransientInputs();
                        } else if (!missionPanel.isOpen()) {
                            gameManager.closeMissionPanel();
                            input.clearTransientInputs();
                        }
                    }
                    case PAUSED -> {
                        boolean clicked = input.consumeMouseLeftClick();
                        float mx = input.getMouseX();
                        float my = input.getMouseY();
                        boolean hitResume = clicked && hudRenderer.hitButton(HudRenderer.BTN_PAUSE_RESUME, mx, my);
                        boolean hitBriefing = clicked && hudRenderer.hitButton(HudRenderer.BTN_PAUSE_BRIEFING, mx, my);
                        boolean hitRestart = clicked && hudRenderer.hitButton(HudRenderer.BTN_PAUSE_RESTART, mx, my);
                        boolean hitExit = clicked && hudRenderer.hitButton(HudRenderer.BTN_PAUSE_EXIT, mx, my);

                        if (input.consumeKeyPress(GLFW_KEY_ESCAPE) || input.consumeOptionKeyPress(GLFW_KEY_1, GLFW_KEY_KP_1) || hitResume) {
                            gameManager.beginExploration();
                            input.clearTransientInputs();
                        } else if (input.consumeOptionKeyPress(GLFW_KEY_2, GLFW_KEY_KP_2) || hitBriefing) {
                            gameManager.enterBriefing();
                            input.clearTransientInputs();
                        } else if (input.consumeOptionKeyPress(GLFW_KEY_3, GLFW_KEY_KP_3) || hitRestart) {
                            gameManager.startNewGame();
                            worldManager.resetToStartRoom();
                            worldManager.spawnCameraAtActiveRoom(camera);
                            interactionSystem.registerRoom(worldManager.getActiveRoom());
                            worldManager.syncProgression(gameManager);
                            sceneRenderer.uploadRoom(worldManager.getActiveRoom());
                            lastCandidate = null;
                            lastDoor = null;
                            input.clearTransientInputs();
                        } else if (input.consumeOptionKeyPress(GLFW_KEY_4, GLFW_KEY_KP_4) || hitExit) {
                            glfwSetWindowShouldClose(window, true);
                        }
                    }
                    case FINAL_RESULTS -> {
                        boolean clicked = input.consumeMouseLeftClick();
                        float mx = input.getMouseX();
                        float my = input.getMouseY();
                        boolean hitRetry = clicked && hudRenderer.hitButton(HudRenderer.BTN_FINAL_RETRY, mx, my);
                        boolean hitExit = clicked && hudRenderer.hitButton(HudRenderer.BTN_FINAL_EXIT, mx, my);

                        if (input.consumeKeyPress(GLFW_KEY_R) || hitRetry) {
                            gameManager.startNewGame();
                            worldManager.resetToStartRoom();
                            worldManager.spawnCameraAtActiveRoom(camera);
                            interactionSystem.registerRoom(worldManager.getActiveRoom());
                            worldManager.syncProgression(gameManager);
                            sceneRenderer.uploadRoom(worldManager.getActiveRoom());
                            lastCandidate = null;
                            lastDoor = null;
                            input.clearTransientInputs();
                        } else if (input.consumeKeyPress(GLFW_KEY_ESCAPE) || hitExit) {
                            glfwSetWindowShouldClose(window, true);
                        }
                    }
                }

                boolean progressionChanged = worldManager.syncProgression(gameManager);
                MissionStation activeCandidate = interactionSystem.getActiveCandidate();
                SecurityDoor activeDoor = interactionSystem.getActiveDoor();
                if (activeCandidate != lastCandidate
                        || activeDoor != lastDoor
                        || progressionChanged
                        || gameManager.consumeRoomDirty()) {
                    sceneRenderer.uploadRoom(worldManager.getActiveRoom());
                    lastCandidate = activeCandidate;
                    lastDoor = activeDoor;
                }

                glViewport(0, 0, curWinW, curWinH);
                glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

                setPerspective(proj, 70.0f, (float) curWinW / (float) curWinH, 0.1f, 100.0f);
                setView(view, camera);
                multiplyMatrices(mvp, proj, view);

                GameManager.GameState renderState = gameManager.getCurrentState();
                Room activeRoom = worldManager.getActiveRoom();
                if (renderState == GameManager.GameState.EXPLORING
                        || renderState == GameManager.GameState.MISSION_PANEL
                        || renderState == GameManager.GameState.PAUSED) {
                    sceneRenderer.render(mvp, camera.x, camera.y, camera.z, activeRoom, (float) currentTime);
                }

                hudRenderer.render(curWinW, curWinH, gameManager, interactionSystem, activeRoom,
                        camera, mvp, input.getMouseX(), input.getMouseY());

                glfwSwapBuffers(window);
                glfwPollEvents();
            }

            hudRenderer.cleanup();
            sceneRenderer.cleanup();
        } finally {
            if (window != NULL) {
                glfwDestroyWindow(window);
            }
            glfwTerminate();
        }
    }

    private static void setPerspective(float[] m, float fovDeg, float aspect, float near, float far) {
        float tanHalfFov = (float) Math.tan(Math.toRadians(fovDeg * 0.5f));
        java.util.Arrays.fill(m, 0.0f);
        m[0] = 1.0f / (aspect * tanHalfFov);
        m[5] = 1.0f / tanHalfFov;
        m[10] = -(far + near) / (far - near);
        m[11] = -1.0f;
        m[14] = -(2.0f * far * near) / (far - near);
    }

    private static void setView(float[] m, Camera camera) {
        float[] fwd = camera.getForward();
        float[] rgt = camera.getRight();

        float upX = rgt[1] * fwd[2] - rgt[2] * fwd[1];
        float upY = rgt[2] * fwd[0] - rgt[0] * fwd[2];
        float upZ = rgt[0] * fwd[1] - rgt[1] * fwd[0];

        m[0] = rgt[0];   m[4] = rgt[1];   m[8] = rgt[2];    m[12] = -(rgt[0] * camera.x + rgt[1] * camera.y + rgt[2] * camera.z);
        m[1] = upX;      m[5] = upY;      m[9] = upZ;       m[13] = -(upX * camera.x + upY * camera.y + upZ * camera.z);
        m[2] = -fwd[0];  m[6] = -fwd[1];  m[10] = -fwd[2];  m[14] = (fwd[0] * camera.x + fwd[1] * camera.y + fwd[2] * camera.z);
        m[3] = 0.0f;     m[7] = 0.0f;     m[11] = 0.0f;     m[15] = 1.0f;
    }

    private static void multiplyMatrices(float[] dest, float[] a, float[] b) {
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                dest[col * 4 + row] =
                        a[row] * b[col * 4] +
                        a[4 + row] * b[col * 4 + 1] +
                        a[8 + row] * b[col * 4 + 2] +
                        a[12 + row] * b[col * 4 + 3];
            }
        }
    }
}

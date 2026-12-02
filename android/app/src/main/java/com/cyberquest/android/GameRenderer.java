package com.cyberquest.android;

import android.opengl.GLSurfaceView;

import com.cyberquest.android.engine.Camera;
import com.cyberquest.android.engine.GameManager;
import com.cyberquest.android.engine.TouchController;
import com.cyberquest.android.graphics.SceneRenderer;
import com.cyberquest.android.interaction.InteractionSystem;
import com.cyberquest.android.interaction.MissionStation;
import com.cyberquest.android.missions.EncryptionMission;
import com.cyberquest.android.missions.FirewallMission;
import com.cyberquest.android.missions.PhishingMission;
import com.cyberquest.android.ui.HudRenderer;
import com.cyberquest.android.ui.MissionPanel;
import com.cyberquest.android.world.Room;
import com.cyberquest.android.world.SecurityDoor;
import com.cyberquest.android.world.WorldManager;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

import static android.opengl.GLES30.*;

public class GameRenderer implements GLSurfaceView.Renderer {
    private final TouchController touchController;
    private final Runnable onExitRequested;

    private final PhishingMission phishingMission;
    private final FirewallMission firewallMission;
    private final EncryptionMission encryptionMission;
    private final MissionPanel missionPanel;
    private final GameManager gameManager;
    private final WorldManager worldManager;
    private final InteractionSystem interactionSystem;
    private final Camera camera;

    private SceneRenderer sceneRenderer;
    private HudRenderer hudRenderer;

    private int surfaceWidth = 1280;
    private int surfaceHeight = 720;

    private long startTimeNs = 0L;
    private long lastTimeNs = 0L;

    private final float[] mvp = new float[16];
    private final float[] view = new float[16];
    private final float[] proj = new float[16];
    private final float[] tapPos = new float[2];

    private MissionStation lastCandidate = null;
    private SecurityDoor lastDoor = null;

    public GameRenderer(TouchController touchController, Runnable onExitRequested) {
        this.touchController = touchController;
        this.onExitRequested = onExitRequested;

        this.phishingMission = new PhishingMission();
        this.firewallMission = new FirewallMission();
        this.encryptionMission = new EncryptionMission();
        this.missionPanel = new MissionPanel(phishingMission, firewallMission, encryptionMission);
        this.gameManager = new GameManager(phishingMission, firewallMission, encryptionMission, missionPanel);

        this.worldManager = new WorldManager();
        this.interactionSystem = new InteractionSystem();
        this.interactionSystem.registerRoom(worldManager.getActiveRoom());
        this.worldManager.syncProgression(gameManager);

        this.camera = new Camera(0.0f, 1.6f, 3.5f);
        this.worldManager.spawnCameraAtActiveRoom(camera);
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        glEnable(GL_DEPTH_TEST);
        glClearColor(0.04f, 0.06f, 0.10f, 1.0f);

        sceneRenderer = new SceneRenderer();
        sceneRenderer.uploadRoom(worldManager.getActiveRoom());
        hudRenderer = new HudRenderer();

        lastCandidate = null;
        lastDoor = null;
        lastTimeNs = System.nanoTime();
        if (startTimeNs == 0L) {
            startTimeNs = lastTimeNs;
        }
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        surfaceWidth = Math.max(1, width);
        surfaceHeight = Math.max(1, height);
        glViewport(0, 0, surfaceWidth, surfaceHeight);
        touchController.setSurfaceSize(surfaceWidth, surfaceHeight);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        if (sceneRenderer == null || hudRenderer == null) return;

        long nowNs = System.nanoTime();
        float deltaTime = (nowNs - lastTimeNs) / 1_000_000_000.0f;
        lastTimeNs = nowNs;
        if (deltaTime < 0.0f) deltaTime = 0.0f;
        if (deltaTime > 0.05f) deltaTime = 0.05f;
        float elapsedSec = (nowNs - startTimeNs) / 1_000_000_000.0f;

        GameManager.GameState state = gameManager.getCurrentState();
        touchController.setExploringMode(state == GameManager.GameState.EXPLORING);

        switch (state) {
            case START_MENU:
                if (touchController.consumeTap(tapPos)) {
                    if (hudRenderer.hitButton(HudRenderer.BTN_START, tapPos[0], tapPos[1])) {
                        restartSimulation();
                        touchController.clearTransientInputs();
                    } else if (hudRenderer.hitButton(HudRenderer.BTN_START_EXIT, tapPos[0], tapPos[1])) {
                        triggerExit();
                    }
                }
                break;

            case BRIEFING:
                if (touchController.consumeTap(tapPos)) {
                    if (hudRenderer.hitButton(HudRenderer.BTN_BRIEFING_ENTER, tapPos[0], tapPos[1])) {
                        gameManager.beginExploration();
                        touchController.clearTransientInputs();
                    }
                }
                break;

            case EXPLORING: {
                camera.applyTouchLook(touchController.consumeLookDx(), touchController.consumeLookDy());

                float[] fwd = camera.getForward();
                float[] rgt = camera.getRight();
                float hfx = fwd[0], hfz = fwd[2];
                float hfLen = (float) Math.sqrt(hfx * hfx + hfz * hfz);
                if (hfLen > 0.0001f) {
                    hfx /= hfLen;
                    hfz /= hfLen;
                }

                float joyFwd = touchController.getMoveForward();
                float joyStrafe = touchController.getMoveStrafe();
                float moveX = hfx * joyFwd + rgt[0] * joyStrafe;
                float moveZ = hfz * joyFwd + rgt[2] * joyStrafe;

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

                if (touchController.consumeInteractTap()) {
                    if (candidate != null) {
                        if (gameManager.openStation(candidate)) {
                            touchController.clearTransientInputs();
                        }
                    } else if (candidateDoor != null && candidateDoor.isUnlocked()) {
                        if (worldManager.transitionThroughDoor(candidateDoor, camera, interactionSystem)) {
                            worldManager.syncProgression(gameManager);
                            sceneRenderer.uploadRoom(worldManager.getActiveRoom());
                            lastCandidate = null;
                            lastDoor = null;
                            touchController.clearTransientInputs();
                        }
                    }
                } else if (gameManager.areAllLevelsCompleted() && touchController.consumeResultsTap()) {
                    gameManager.finishGame();
                    touchController.clearTransientInputs();
                } else if (touchController.consumePauseTap()) {
                    gameManager.togglePause();
                    touchController.clearTransientInputs();
                }
                break;
            }

            case MISSION_PANEL:
                missionPanel.updateInput(touchController, hudRenderer);
                gameManager.evaluateActiveMissionOutcome();
                if (missionPanel.consumeFinalResultsRequested()) {
                    gameManager.finishGame();
                    touchController.clearTransientInputs();
                } else if (!missionPanel.isOpen()) {
                    gameManager.closeMissionPanel();
                    touchController.clearTransientInputs();
                }
                break;

            case PAUSED:
                if (touchController.consumeTap(tapPos)) {
                    float tx = tapPos[0], ty = tapPos[1];
                    if (hudRenderer.hitButton(HudRenderer.BTN_PAUSE_RESUME, tx, ty)) {
                        gameManager.beginExploration();
                        touchController.clearTransientInputs();
                    } else if (hudRenderer.hitButton(HudRenderer.BTN_PAUSE_BRIEFING, tx, ty)) {
                        gameManager.enterBriefing();
                        touchController.clearTransientInputs();
                    } else if (hudRenderer.hitButton(HudRenderer.BTN_PAUSE_RESTART, tx, ty)) {
                        restartSimulation();
                        touchController.clearTransientInputs();
                    } else if (hudRenderer.hitButton(HudRenderer.BTN_PAUSE_EXIT, tx, ty)) {
                        triggerExit();
                    }
                }
                break;

            case FINAL_RESULTS:
                if (touchController.consumeTap(tapPos)) {
                    float tx = tapPos[0], ty = tapPos[1];
                    if (hudRenderer.hitButton(HudRenderer.BTN_FINAL_RETRY, tx, ty)) {
                        restartSimulation();
                        touchController.clearTransientInputs();
                    } else if (hudRenderer.hitButton(HudRenderer.BTN_FINAL_EXIT, tx, ty)) {
                        triggerExit();
                    }
                }
                break;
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

        glViewport(0, 0, surfaceWidth, surfaceHeight);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

        setPerspective(proj, 70.0f, (float) surfaceWidth / (float) surfaceHeight, 0.1f, 100.0f);
        setView(view, camera);
        multiplyMatrices(mvp, proj, view);

        GameManager.GameState renderState = gameManager.getCurrentState();
        Room activeRoom = worldManager.getActiveRoom();
        if (renderState == GameManager.GameState.EXPLORING
                || renderState == GameManager.GameState.MISSION_PANEL
                || renderState == GameManager.GameState.PAUSED) {
            sceneRenderer.render(mvp, camera.x, camera.y, camera.z, activeRoom, elapsedSec);
        }

        hudRenderer.render(surfaceWidth, surfaceHeight, gameManager, interactionSystem, activeRoom,
                camera, mvp, touchController, elapsedSec);
    }

    public void onSystemBackPressed() {
        switch (gameManager.getCurrentState()) {
            case MISSION_PANEL:
                gameManager.closeMissionPanel();
                touchController.clearTransientInputs();
                break;
            case EXPLORING:
            case PAUSED:
                gameManager.togglePause();
                touchController.clearTransientInputs();
                break;
            case BRIEFING:
                gameManager.returnToStartMenu();
                touchController.clearTransientInputs();
                break;
            case START_MENU:
            case FINAL_RESULTS:
                triggerExit();
                break;
        }
    }

    private void restartSimulation() {
        gameManager.startNewGame();
        worldManager.resetToStartRoom();
        worldManager.spawnCameraAtActiveRoom(camera);
        interactionSystem.registerRoom(worldManager.getActiveRoom());
        worldManager.syncProgression(gameManager);
        if (sceneRenderer != null) {
            sceneRenderer.uploadRoom(worldManager.getActiveRoom());
        }
        lastCandidate = null;
        lastDoor = null;
    }

    private void triggerExit() {
        if (onExitRequested != null) {
            onExitRequested.run();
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

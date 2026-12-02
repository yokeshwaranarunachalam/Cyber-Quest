package com.cyberquest.android.engine;

import android.view.MotionEvent;

/**
 * Thread-safe mobile multi-touch controller translating physical screen touches
 * into virtual UI coordinates (normalized to 720p reference height):
 * - EXPLORING: bottom-left analog virtual joystick, right-half camera drag look,
 *   floating INTERACT, top-right PAUSE, and post-clear RESULTS buttons.
 * - Menu / Briefing / Mission Panel / Pause / Results: single-tap hit-testing & press highlight.
 */
public class TouchController {
    public static final float JOYSTICK_RADIUS = 74.0f;
    public static final float JOYSTICK_KNOB_RADIUS = 28.0f;
    private static final float JOYSTICK_DEADZONE = 7.0f;

    private int physWidth = 1280;
    private int physHeight = 720;
    private float uiScale = 1.0f;
    private float uiWidth = 1280.0f;
    private float uiHeight = 720.0f;

    private boolean exploringMode = false;

    // Virtual joystick state
    private int joystickPointerId = -1;
    private float restCenterX = 136.0f;
    private float restCenterY = 590.0f;
    private float joyOriginX = 136.0f;
    private float joyOriginY = 590.0f;
    private float joyKnobX = 136.0f;
    private float joyKnobY = 590.0f;
    private float moveForward = 0.0f;
    private float moveStrafe = 0.0f;

    // Camera look drag state
    private int lookPointerId = -1;
    private float lastLookX = 0.0f;
    private float lastLookY = 0.0f;
    private float lookDx = 0.0f;
    private float lookDy = 0.0f;

    // Exploring floating HUD buttons (virtual UI coordinates: x, y, w, h)
    private final float[] interactBounds = {1090.0f, 578.0f, 160.0f, 70.0f};
    private final float[] pauseBounds = {1126.0f, 76.0f, 134.0f, 44.0f};
    private final float[] resultsBounds = {982.0f, 76.0f, 134.0f, 44.0f};
    private boolean resultsButtonVisible = false;

    private int interactPointerId = -1;
    private int pausePointerId = -1;
    private int resultsPointerId = -1;
    private boolean interactTapped = false;
    private boolean pauseTapped = false;
    private boolean resultsTapped = false;

    // UI modal / menu single-tap state
    private int uiPointerId = -1;
    private boolean uiPointerDown = false;
    private float uiPointerX = 0.0f;
    private float uiPointerY = 0.0f;
    private boolean pendingTap = false;
    private float tapX = 0.0f;
    private float tapY = 0.0f;

    public synchronized void setSurfaceSize(int width, int height) {
        this.physWidth = Math.max(1, width);
        this.physHeight = Math.max(1, height);
        this.uiScale = Math.min(this.physHeight / 720.0f, this.physWidth / 960.0f);
        this.uiWidth = this.physWidth / this.uiScale;
        this.uiHeight = this.physHeight / this.uiScale;

        this.restCenterX = 136.0f;
        this.restCenterY = this.uiHeight - 130.0f;
        if (joystickPointerId == -1) {
            resetJoystickToRest();
        }
        updateDefaultExploringBounds();
    }

    private void updateDefaultExploringBounds() {
        interactBounds[0] = uiWidth - 190.0f;
        interactBounds[1] = uiHeight - 142.0f;
        interactBounds[2] = 160.0f;
        interactBounds[3] = 70.0f;

        pauseBounds[0] = uiWidth - 154.0f;
        pauseBounds[1] = 76.0f;
        pauseBounds[2] = 134.0f;
        pauseBounds[3] = 44.0f;

        resultsBounds[0] = uiWidth - 298.0f;
        resultsBounds[1] = 76.0f;
        resultsBounds[2] = 134.0f;
        resultsBounds[3] = 44.0f;
    }

    public synchronized void setExploringButtons(float[] interact, float[] pause, float[] results, boolean showResults) {
        if (interact != null && interact.length == 4) {
            System.arraycopy(interact, 0, interactBounds, 0, 4);
        }
        if (pause != null && pause.length == 4) {
            System.arraycopy(pause, 0, pauseBounds, 0, 4);
        }
        if (results != null && results.length == 4) {
            System.arraycopy(results, 0, resultsBounds, 0, 4);
        }
        this.resultsButtonVisible = showResults;
    }

    public synchronized void setExploringMode(boolean exploring) {
        if (this.exploringMode == exploring) {
            return;
        }
        this.exploringMode = exploring;
        resetAllPointers();
    }

    private void resetAllPointers() {
        joystickPointerId = -1;
        lookPointerId = -1;
        interactPointerId = -1;
        pausePointerId = -1;
        resultsPointerId = -1;
        uiPointerId = -1;
        uiPointerDown = false;
        lookDx = 0.0f;
        lookDy = 0.0f;
        resetJoystickToRest();
    }

    private void resetJoystickToRest() {
        joyOriginX = restCenterX;
        joyOriginY = restCenterY;
        joyKnobX = restCenterX;
        joyKnobY = restCenterY;
        moveForward = 0.0f;
        moveStrafe = 0.0f;
    }

    public synchronized void clearTransientInputs() {
        pendingTap = false;
        interactTapped = false;
        pauseTapped = false;
        resultsTapped = false;
        lookDx = 0.0f;
        lookDy = 0.0f;
    }

    public synchronized void onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int actionIndex = event.getActionIndex();

        if (!exploringMode) {
            handleUiTouch(event, action, actionIndex);
            return;
        }

        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                int pid = event.getPointerId(actionIndex);
                float ux = event.getX(actionIndex) / uiScale;
                float uy = event.getY(actionIndex) / uiScale;

                if (pausePointerId == -1 && hitRectPadded(pauseBounds, ux, uy, 12.0f)) {
                    pausePointerId = pid;
                } else if (resultsButtonVisible && resultsPointerId == -1 && hitRectPadded(resultsBounds, ux, uy, 12.0f)) {
                    resultsPointerId = pid;
                } else if (interactPointerId == -1 && hitRectPadded(interactBounds, ux, uy, 16.0f)) {
                    interactPointerId = pid;
                } else if (joystickPointerId == -1 && ux < uiWidth * 0.46f && uy > 116.0f) {
                    joystickPointerId = pid;
                    float dxRest = ux - restCenterX;
                    float dyRest = uy - restCenterY;
                    if (dxRest * dxRest + dyRest * dyRest <= 105.0f * 105.0f) {
                        joyOriginX = restCenterX;
                        joyOriginY = restCenterY;
                    } else {
                        joyOriginX = clamp(ux, 88.0f, uiWidth * 0.36f);
                        joyOriginY = clamp(uy, 200.0f, uiHeight - 88.0f);
                    }
                    updateJoystickFromPoint(ux, uy);
                } else if (lookPointerId == -1 && ux >= uiWidth * 0.42f) {
                    lookPointerId = pid;
                    lastLookX = ux;
                    lastLookY = uy;
                }
                break;
            }
            case MotionEvent.ACTION_MOVE: {
                int count = event.getPointerCount();
                for (int i = 0; i < count; i++) {
                    int pid = event.getPointerId(i);
                    float ux = event.getX(i) / uiScale;
                    float uy = event.getY(i) / uiScale;
                    if (pid == joystickPointerId) {
                        updateJoystickFromPoint(ux, uy);
                    } else if (pid == lookPointerId) {
                        lookDx += (ux - lastLookX);
                        lookDy += (uy - lastLookY);
                        lastLookX = ux;
                        lastLookY = uy;
                    }
                }
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP: {
                int pid = event.getPointerId(actionIndex);
                float ux = event.getX(actionIndex) / uiScale;
                float uy = event.getY(actionIndex) / uiScale;

                if (pid == joystickPointerId) {
                    joystickPointerId = -1;
                    resetJoystickToRest();
                } else if (pid == lookPointerId) {
                    lookPointerId = -1;
                } else if (pid == interactPointerId) {
                    if (hitRectPadded(interactBounds, ux, uy, 24.0f)) {
                        interactTapped = true;
                    }
                    interactPointerId = -1;
                } else if (pid == pausePointerId) {
                    if (hitRectPadded(pauseBounds, ux, uy, 22.0f)) {
                        pauseTapped = true;
                    }
                    pausePointerId = -1;
                } else if (pid == resultsPointerId) {
                    if (resultsButtonVisible && hitRectPadded(resultsBounds, ux, uy, 22.0f)) {
                        resultsTapped = true;
                    }
                    resultsPointerId = -1;
                }
                break;
            }
            case MotionEvent.ACTION_CANCEL:
                resetAllPointers();
                break;
        }
    }

    private void handleUiTouch(MotionEvent event, int action, int actionIndex) {
        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                if (uiPointerId == -1) {
                    uiPointerId = event.getPointerId(actionIndex);
                    uiPointerDown = true;
                    uiPointerX = event.getX(actionIndex) / uiScale;
                    uiPointerY = event.getY(actionIndex) / uiScale;
                }
                break;
            }
            case MotionEvent.ACTION_MOVE: {
                if (uiPointerId != -1) {
                    int idx = event.findPointerIndex(uiPointerId);
                    if (idx >= 0) {
                        uiPointerX = event.getX(idx) / uiScale;
                        uiPointerY = event.getY(idx) / uiScale;
                    }
                }
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP: {
                int pid = event.getPointerId(actionIndex);
                if (pid == uiPointerId) {
                    float ux = event.getX(actionIndex) / uiScale;
                    float uy = event.getY(actionIndex) / uiScale;
                    uiPointerX = ux;
                    uiPointerY = uy;
                    uiPointerDown = false;
                    uiPointerId = -1;
                    pendingTap = true;
                    tapX = ux;
                    tapY = uy;
                }
                break;
            }
            case MotionEvent.ACTION_CANCEL:
                uiPointerDown = false;
                uiPointerId = -1;
                break;
        }
    }

    private void updateJoystickFromPoint(float ux, float uy) {
        float dx = ux - joyOriginX;
        float dy = uy - joyOriginY;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        if (dist > JOYSTICK_RADIUS && dist > 0.0001f) {
            dx = (dx / dist) * JOYSTICK_RADIUS;
            dy = (dy / dist) * JOYSTICK_RADIUS;
            dist = JOYSTICK_RADIUS;
        }
        joyKnobX = joyOriginX + dx;
        joyKnobY = joyOriginY + dy;

        if (dist < JOYSTICK_DEADZONE) {
            moveStrafe = 0.0f;
            moveForward = 0.0f;
        } else {
            float effective = (dist - JOYSTICK_DEADZONE) / (JOYSTICK_RADIUS - JOYSTICK_DEADZONE);
            float nx = dx / dist;
            float ny = dy / dist;
            moveStrafe = nx * effective;
            moveForward = -ny * effective; // Screen Y down -> Forward is negative screen Y
        }
    }

    private static boolean hitRectPadded(float[] r, float x, float y, float pad) {
        return x >= r[0] - pad && x <= r[0] + r[2] + pad
                && y >= r[1] - pad && y <= r[1] + r[3] + pad;
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    public synchronized boolean consumeTap(float[] outUiXY) {
        if (pendingTap) {
            pendingTap = false;
            if (outUiXY != null && outUiXY.length >= 2) {
                outUiXY[0] = tapX;
                outUiXY[1] = tapY;
            }
            return true;
        }
        return false;
    }

    public synchronized boolean consumeInteractTap() {
        if (interactTapped) {
            interactTapped = false;
            return true;
        }
        return false;
    }

    public synchronized boolean consumePauseTap() {
        if (pauseTapped) {
            pauseTapped = false;
            return true;
        }
        return false;
    }

    public synchronized boolean consumeResultsTap() {
        if (resultsTapped) {
            resultsTapped = false;
            return true;
        }
        return false;
    }

    public synchronized float consumeLookDx() {
        float dx = lookDx;
        lookDx = 0.0f;
        return dx;
    }

    public synchronized float consumeLookDy() {
        float dy = lookDy;
        lookDy = 0.0f;
        return dy;
    }

    public synchronized float getUiWidth() { return uiWidth; }
    public synchronized float getUiHeight() { return uiHeight; }
    public synchronized float getUiScale() { return uiScale; }

    public synchronized float getMoveForward() { return moveForward; }
    public synchronized float getMoveStrafe() { return moveStrafe; }

    public synchronized boolean isJoystickActive() { return joystickPointerId != -1; }
    public synchronized float getJoystickOriginX() { return joyOriginX; }
    public synchronized float getJoystickOriginY() { return joyOriginY; }
    public synchronized float getJoystickKnobX() { return joyKnobX; }
    public synchronized float getJoystickKnobY() { return joyKnobY; }

    public synchronized boolean isInteractPressed() { return interactPointerId != -1; }
    public synchronized boolean isPausePressed() { return pausePointerId != -1; }
    public synchronized boolean isResultsPressed() { return resultsPointerId != -1; }

    public synchronized boolean isUiPointerDown() { return uiPointerDown; }
    public synchronized float getUiPointerX() { return uiPointerX; }
    public synchronized float getUiPointerY() { return uiPointerY; }
}

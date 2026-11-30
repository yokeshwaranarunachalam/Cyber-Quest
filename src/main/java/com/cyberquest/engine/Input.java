package com.cyberquest.engine;

import static org.lwjgl.glfw.GLFW.*;

public class Input {
    private final boolean[] keys = new boolean[GLFW_KEY_LAST + 1];
    private final boolean[] keyJustPressed = new boolean[GLFW_KEY_LAST + 1];
    private float mouseDx = 0.0f;
    private float mouseDy = 0.0f;
    private float mouseX = 0.0f;
    private float mouseY = 0.0f;
    private double lastX = 0.0;
    private double lastY = 0.0;
    private boolean firstMouse = true;
    private boolean cursorCaptured = false;
    private boolean mouseLeftClicked = false;

    public void init(long window) {
        glfwSetKeyCallback(window, (win, key, scancode, action, mods) -> {
            if (key >= 0 && key < keys.length) {
                if (action == GLFW_PRESS) {
                    keys[key] = true;
                    keyJustPressed[key] = true;
                } else if (action == GLFW_RELEASE) {
                    keys[key] = false;
                    keyJustPressed[key] = false;
                }
            }
        });

        glfwSetCursorPosCallback(window, (win, xpos, ypos) -> {
            mouseX = (float) xpos;
            mouseY = (float) ypos;
            if (cursorCaptured) {
                if (firstMouse) {
                    lastX = xpos;
                    lastY = ypos;
                    firstMouse = false;
                }
                mouseDx += (float) (xpos - lastX);
                mouseDy += (float) (ypos - lastY);
                lastX = xpos;
                lastY = ypos;
            }
        });

        glfwSetMouseButtonCallback(window, (win, button, action, mods) -> {
            if (button == GLFW_MOUSE_BUTTON_LEFT && action == GLFW_PRESS) {
                mouseLeftClicked = true;
            }
        });
    }

    public boolean isKeyDown(int key) {
        return key >= 0 && key < keys.length && keys[key];
    }

    // Combined WASD + Arrow-key 3D movement queries
    public boolean isForwardDown() {
        return isKeyDown(GLFW_KEY_W) || isKeyDown(GLFW_KEY_UP);
    }

    public boolean isBackwardDown() {
        return isKeyDown(GLFW_KEY_S) || isKeyDown(GLFW_KEY_DOWN);
    }

    public boolean isStrafeLeftDown() {
        return isKeyDown(GLFW_KEY_A) || isKeyDown(GLFW_KEY_LEFT);
    }

    public boolean isStrafeRightDown() {
        return isKeyDown(GLFW_KEY_D) || isKeyDown(GLFW_KEY_RIGHT);
    }

    public boolean consumeKeyPress(int key) {
        if (key >= 0 && key < keyJustPressed.length && keyJustPressed[key]) {
            keyJustPressed[key] = false;
            return true;
        }
        return false;
    }

    public boolean consumeOptionKeyPress(int primaryKey, int numpadKey) {
        return consumeKeyPress(primaryKey) || consumeKeyPress(numpadKey);
    }

    public boolean consumeEnterKeyPress() {
        return consumeKeyPress(GLFW_KEY_ENTER) || consumeKeyPress(GLFW_KEY_KP_ENTER);
    }

    public boolean consumeConfirmKeyPress() {
        return consumeKeyPress(GLFW_KEY_SPACE) || consumeEnterKeyPress();
    }

    public boolean consumeMouseLeftClick() {
        if (mouseLeftClicked) {
            mouseLeftClicked = false;
            return true;
        }
        return false;
    }

    public void clearTransientInputs() {
        java.util.Arrays.fill(keyJustPressed, false);
        mouseLeftClicked = false;
        mouseDx = 0.0f;
        mouseDy = 0.0f;
    }

    public float consumeMouseDx() {
        float dx = mouseDx;
        mouseDx = 0.0f;
        return dx;
    }

    public float consumeMouseDy() {
        float dy = mouseDy;
        mouseDy = 0.0f;
        return dy;
    }

    public float getMouseX() { return mouseX; }
    public float getMouseY() { return mouseY; }

    public boolean isCursorCaptured() {
        return cursorCaptured;
    }

    public void setCursorCaptured(long window, boolean captured) {
        if (this.cursorCaptured == captured) {
            return;
        }
        this.cursorCaptured = captured;
        glfwSetInputMode(window, GLFW_CURSOR, captured ? GLFW_CURSOR_DISABLED : GLFW_CURSOR_NORMAL);
        if (captured) {
            this.firstMouse = true;
        }
    }
}

package com.cyberquest.android.engine;

public class Camera {
    public static final float SENS = 0.1f;
    public static final float TOUCH_SENS = 0.25f;

    public float x;
    public float y;
    public float z;
    public float yaw;
    public float pitch;

    public Camera(float startX, float startY, float startZ) {
        this.x = startX;
        this.y = startY;
        this.z = startZ;
        this.yaw = -90.0f;
        this.pitch = 0.0f;
    }

    public void applyMouseDelta(float dx, float dy) {
        yaw += dx * SENS;
        pitch -= dy * SENS;
        clampPitch();
    }

    public void applyTouchLook(float dx, float dy) {
        yaw += dx * TOUCH_SENS;
        pitch -= dy * TOUCH_SENS;
        clampPitch();
    }

    private void clampPitch() {
        if (pitch > 89.0f) pitch = 89.0f;
        if (pitch < -89.0f) pitch = -89.0f;
    }

    public float[] getForward() {
        float radYaw = (float) Math.toRadians(yaw);
        float radPitch = (float) Math.toRadians(pitch);
        float cosPitch = (float) Math.cos(radPitch);
        float fx = cosPitch * (float) Math.cos(radYaw);
        float fy = (float) Math.sin(radPitch);
        float fz = cosPitch * (float) Math.sin(radYaw);
        float len = (float) Math.sqrt(fx * fx + fy * fy + fz * fz);
        return new float[]{fx / len, fy / len, fz / len};
    }

    public float[] getRight() {
        float rad = (float) Math.toRadians(yaw + 90.0f);
        return new float[]{(float) Math.cos(rad), 0.0f, (float) Math.sin(rad)};
    }

    public void moveForward(float distance) {
        float rad = (float) Math.toRadians(yaw);
        x += (float) Math.cos(rad) * distance;
        z += (float) Math.sin(rad) * distance;
    }

    public void moveBack(float distance) {
        moveForward(-distance);
    }

    public void moveRight(float distance) {
        float rad = (float) Math.toRadians(yaw + 90.0f);
        x += (float) Math.cos(rad) * distance;
        z += (float) Math.sin(rad) * distance;
    }

    public void moveLeft(float distance) {
        moveRight(-distance);
    }
}

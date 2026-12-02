package com.cyberquest.android.interaction;

import com.cyberquest.android.world.AABB;

public class MissionStation {
    private final String id;
    private final String title;
    private final int requiredLevel;
    private final float x;
    private final float y;
    private final float z;
    private final float interactionRadius;
    private final AABB collider;
    private boolean beaconActive;
    private boolean locked;
    private boolean completed;

    public MissionStation(String id, String title, float x, float y, float z, float interactionRadius) {
        this(id, title, 1, x, y, z, 0.6f, 0.4f, 1.8f, interactionRadius);
    }

    public MissionStation(String id, String title, float x, float y, float z,
                          float halfWidthX, float halfWidthZ, float height, float interactionRadius) {
        this(id, title, 1, x, y, z, halfWidthX, halfWidthZ, height, interactionRadius);
    }

    public MissionStation(String id, String title, int requiredLevel, float x, float y, float z,
                          float halfWidthX, float halfWidthZ, float height, float interactionRadius) {
        this.id = id;
        this.title = title;
        this.requiredLevel = requiredLevel;
        this.x = x;
        this.y = y;
        this.z = z;
        this.interactionRadius = interactionRadius;
        this.collider = new AABB(
                x - halfWidthX, y, z - halfWidthZ,
                x + halfWidthX, y + height, z + halfWidthZ
        );
        this.beaconActive = false;
        this.locked = (requiredLevel > 1);
        this.completed = false;
    }

    public boolean isPlayerInRange(float playerX, float playerZ) {
        float dx = playerX - x;
        float dz = playerZ - z;
        return (dx * dx + dz * dz) <= (interactionRadius * interactionRadius);
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public int getRequiredLevel() { return requiredLevel; }
    public int getMissionLevel() { return requiredLevel; }
    public float getX() { return x; }
    public float getY() { return y; }
    public float getZ() { return z; }
    public float getInteractionRadius() { return interactionRadius; }
    public AABB getCollider() { return collider; }
    public boolean isBeaconActive() { return beaconActive; }
    public void setBeaconActive(boolean active) { this.beaconActive = active; }
    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; }
    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }
}

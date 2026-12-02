package com.cyberquest.android.world;

/**
 * Physical bulkhead security door mounted on a room perimeter wall
 * that links two rooms and unlocks based on mission completion progression.
 */
public class SecurityDoor {
    private static final float INTERACTION_RADIUS = 2.4f;

    private final String id;
    private final String label;
    private final String targetRoomId;
    private final String targetDisplayName;
    private final int requiredClearedLevel;
    private final float x;
    private final float y;
    private final float z;
    private final float spawnX;
    private final float spawnY;
    private final float spawnZ;
    private final float spawnYaw;
    private final AABB collider;
    private final boolean northWallDoor;

    private boolean unlocked = false;
    private boolean highlighted = false;

    public SecurityDoor(String id,
                        String label,
                        String targetRoomId,
                        String targetDisplayName,
                        int requiredClearedLevel,
                        float x, float y, float z,
                        float halfWidthX, float halfWidthZ, float height,
                        boolean northWallDoor,
                        float spawnX, float spawnY, float spawnZ, float spawnYaw) {
        this.id = id;
        this.label = label;
        this.targetRoomId = targetRoomId;
        this.targetDisplayName = targetDisplayName;
        this.requiredClearedLevel = requiredClearedLevel;
        this.x = x;
        this.y = y;
        this.z = z;
        this.northWallDoor = northWallDoor;
        this.spawnX = spawnX;
        this.spawnY = spawnY;
        this.spawnZ = spawnZ;
        this.spawnYaw = spawnYaw;
        this.collider = new AABB(
                x - halfWidthX, y, z - halfWidthZ,
                x + halfWidthX, y + height, z + halfWidthZ
        );
    }

    public boolean isPlayerInRange(float playerX, float playerZ) {
        float dx = playerX - x;
        float dz = playerZ - z;
        return (dx * dx + dz * dz) <= (INTERACTION_RADIUS * INTERACTION_RADIUS);
    }

    public String getId() { return id; }
    public String getLabel() { return label; }
    public String getTargetRoomId() { return targetRoomId; }
    public String getTargetDisplayName() { return targetDisplayName; }
    public int getRequiredClearedLevel() { return requiredClearedLevel; }
    public float getX() { return x; }
    public float getY() { return y; }
    public float getZ() { return z; }
    public float getSpawnX() { return spawnX; }
    public float getSpawnY() { return spawnY; }
    public float getSpawnZ() { return spawnZ; }
    public float getSpawnYaw() { return spawnYaw; }
    public AABB getCollider() { return collider; }
    public boolean isNorthWallDoor() { return northWallDoor; }
    public boolean isUnlocked() { return unlocked; }
    public void setUnlocked(boolean unlocked) { this.unlocked = unlocked; }
    public boolean isHighlighted() { return highlighted; }
    public void setHighlighted(boolean highlighted) { this.highlighted = highlighted; }
}

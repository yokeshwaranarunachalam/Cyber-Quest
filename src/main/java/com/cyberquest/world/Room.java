package com.cyberquest.world;

import com.cyberquest.interaction.MissionStation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Self-contained 3D facility room holding architecture geometry (with normals, alpha, and emissive flags),
 * solid AABB colliders, point lights, animated prop hooks, a MissionStation, and SecurityDoor portals.
 */
public class Room {
    public interface AnimatedGeometryProvider {
        void emit(List<Float> vertices, float timeSec);
    }

    public static final class PointLight {
        public final float x, y, z, r, g, b, intensity;

        public PointLight(float x, float y, float z, float r, float g, float b, float intensity) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.r = r;
            this.g = g;
            this.b = b;
            this.intensity = intensity;
        }
    }

    public enum StationFacing {
        SOUTH_PLUS_Z,
        WEST_MINUS_X
    }

    private final String roomId;
    private final String displayName;
    private final float spawnX;
    private final float spawnY;
    private final float spawnZ;
    private final float spawnYaw;

    private final List<AABB> colliders = new ArrayList<>();
    private final List<Float> staticOpaqueVerts = new ArrayList<>();
    private final List<Float> staticTransVerts = new ArrayList<>();
    private final List<PointLight> roomLights = new ArrayList<>();
    private final List<SecurityDoor> doors = new ArrayList<>();
    private final List<AnimatedGeometryProvider> animatedProviders = new ArrayList<>();

    private MissionStation missionStation;
    private StationFacing stationFacing = StationFacing.SOUTH_PLUS_Z;

    public Room(String roomId, String displayName,
                float spawnX, float spawnY, float spawnZ, float spawnYaw) {
        this.roomId = roomId;
        this.displayName = displayName;
        this.spawnX = spawnX;
        this.spawnY = spawnY;
        this.spawnZ = spawnZ;
        this.spawnYaw = spawnYaw;
    }

    public List<Float> getOpaqueVertexList() { return staticOpaqueVerts; }
    public List<Float> getTransparentVertexList() { return staticTransVerts; }

    public void addCollider(AABB box) {
        colliders.add(box);
    }

    public void addPointLight(float x, float y, float z, float r, float g, float b, float intensity) {
        roomLights.add(new PointLight(x, y, z, r, g, b, intensity));
    }

    public void addAnimatedProvider(AnimatedGeometryProvider provider) {
        if (provider != null) {
            animatedProviders.add(provider);
        }
    }

    public void addBox(float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
                       float r, float g, float b, boolean emissive) {
        CyberPropBuilder.emitBox(staticOpaqueVerts, minX, minY, minZ, maxX, maxY, maxZ,
                r, g, b, 1.0f, emissive ? 1.0f : 0.0f);
    }

    public void addTransparentBox(float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
                                  float r, float g, float b, float alpha, boolean emissive) {
        CyberPropBuilder.emitBox(staticTransVerts, minX, minY, minZ, maxX, maxY, maxZ,
                r, g, b, alpha, emissive ? 1.0f : 0.0f);
    }

    public void addSolidProp(float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
                             float r, float g, float b) {
        addBox(minX, minY, minZ, maxX, maxY, maxZ, r, g, b, false);
        colliders.add(new AABB(minX, minY, minZ, maxX, maxY, maxZ));
    }

    public void setMissionStation(MissionStation station, StationFacing facing) {
        this.missionStation = station;
        this.stationFacing = facing;
        if (station != null) {
            colliders.add(station.getCollider());
        }
    }

    public void addSecurityDoor(SecurityDoor door) {
        doors.add(door);
        colliders.add(door.getCollider());
    }

    public boolean collides(AABB box) {
        for (AABB c : colliders) {
            if (box.intersects(c)) return true;
        }
        return false;
    }

    public float[] resolveMovement(float curX, float curY, float curZ, float dx, float dz, float halfWidth, float height) {
        float newX = curX + dx;
        AABB boxX = AABB.fromFoot(newX, curY, curZ, halfWidth, height);
        if (collides(boxX)) {
            newX = curX;
        }

        float newZ = curZ + dz;
        AABB boxZ = AABB.fromFoot(newX, curY, newZ, halfWidth, height);
        if (collides(boxZ)) {
            newZ = curZ;
        }

        return new float[]{newX, curY, newZ};
    }

    /**
     * Emits static room architecture + stateful MissionStation & SecurityDoor meshes.
     * Vertex format (11 floats): [posX, posY, posZ, normX, normY, normZ, r, g, b, alpha, emissive]
     */
    public float[] buildGeometry() {
        List<Float> list = new ArrayList<>(staticOpaqueVerts);

        if (missionStation != null) {
            CyberPropBuilder.emitDetailedStation(list, missionStation, stationFacing);
        }
        for (SecurityDoor door : doors) {
            CyberPropBuilder.emitDetailedSecurityDoor(list, door);
        }

        return toFloatArray(list);
    }

    public float[] buildTransparentGeometry() {
        return toFloatArray(staticTransVerts);
    }

    public float[] buildAnimatedGeometry(float timeSec) {
        if (animatedProviders.isEmpty()) {
            return new float[0];
        }
        List<Float> dyn = new ArrayList<>();
        for (AnimatedGeometryProvider provider : animatedProviders) {
            provider.emit(dyn, timeSec);
        }
        return toFloatArray(dyn);
    }

    public List<PointLight> getActivePointLights() {
        List<PointLight> active = new ArrayList<>();
        if (missionStation != null) {
            float[] c = getBeaconLightColor();
            float intensity = missionStation.isBeaconActive() ? 1.55f : 0.95f;
            active.add(new PointLight(missionStation.getX(), missionStation.getY() + 2.0f, missionStation.getZ(),
                    c[0], c[1], c[2], intensity));
        }
        for (SecurityDoor door : doors) {
            if (door.isNorthWallDoor()) {
                float[] dc = door.isUnlocked()
                        ? new float[]{0.15f, 0.95f, 0.45f}
                        : new float[]{0.95f, 0.18f, 0.18f};
                active.add(new PointLight(door.getX(), 2.4f, door.getZ() + 0.55f, dc[0], dc[1], dc[2], 0.70f));
            }
        }
        active.addAll(roomLights);
        return active;
    }

    public float[] getBeaconLightColor() {
        if (missionStation == null) return new float[]{0.2f, 0.8f, 1.0f};
        if (missionStation.isLocked()) return new float[]{0.95f, 0.22f, 0.18f};
        if (missionStation.isCompleted()) return new float[]{0.18f, 0.95f, 0.42f};
        return switch (missionStation.getRequiredLevel()) {
            case 2 -> new float[]{1.0f, 0.58f, 0.14f};
            case 3 -> new float[]{0.75f, 0.42f, 1.0f};
            default -> new float[]{0.12f, 0.88f, 1.0f};
        };
    }

    private static float[] toFloatArray(List<Float> list) {
        float[] arr = new float[list.size()];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = list.get(i);
        }
        return arr;
    }

    public String getRoomId() { return roomId; }
    public String getDisplayName() { return displayName; }
    public float getSpawnX() { return spawnX; }
    public float getSpawnY() { return spawnY; }
    public float getSpawnZ() { return spawnZ; }
    public float getSpawnYaw() { return spawnYaw; }
    public MissionStation getMissionStation() { return missionStation; }
    public List<SecurityDoor> getDoors() { return Collections.unmodifiableList(doors); }
    public List<AABB> getColliders() { return Collections.unmodifiableList(colliders); }
}

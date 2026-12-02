package com.cyberquest.world;

import com.cyberquest.engine.Camera;
import com.cyberquest.engine.GameManager;
import com.cyberquest.interaction.InteractionSystem;
import com.cyberquest.interaction.MissionStation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Constructs and manages the three distinct navigable 3D Cyber Quest rooms
 * (CYBER_LAB, SERVER_ROOM, DIGITAL_VAULT), populating each with atmospheric
 * cyberpunk architecture, props, point lighting, and progression-locked bulkhead doors.
 */
public class WorldManager {
    public static final String ROOM_CYBER_LAB = "CYBER_LAB";
    public static final String ROOM_SERVER_ROOM = "SERVER_ROOM";
    public static final String ROOM_DIGITAL_VAULT = "DIGITAL_VAULT";

    private final Map<String, Room> rooms = new LinkedHashMap<>();
    private Room activeRoom;

    public WorldManager() {
        buildCyberLab();
        buildServerRoom();
        buildDigitalVault();
        resetToStartRoom();
    }

    public void resetToStartRoom() {
        activeRoom = rooms.get(ROOM_CYBER_LAB);
    }

    public void spawnCameraAtActiveRoom(Camera camera) {
        camera.x = activeRoom.getSpawnX();
        camera.y = activeRoom.getSpawnY();
        camera.z = activeRoom.getSpawnZ();
        camera.yaw = activeRoom.getSpawnYaw();
        camera.pitch = 0.0f;
    }

    // ---------------------------------------------------------
    // SECTOR 01: CYBER LAB (CYAN THEME)
    // ---------------------------------------------------------
    private void buildCyberLab() {
        Room lab = new Room(ROOM_CYBER_LAB, "CYBER LAB", 0.0f, 1.6f, 3.5f, -90.0f);
        float[] cyan = {0.06f, 0.88f, 1.00f};
        float[] trimDark = {0.09f, 0.12f, 0.17f};

        buildShell(lab, 6.0f, 6.0f, 4.0f,
                new float[]{0.11f, 0.16f, 0.22f}, // cool slate floor
                new float[]{0.07f, 0.09f, 0.14f}, // ceiling
                new float[]{0.18f, 0.25f, 0.34f}, // walls
                cyan
        );

        // Room & Ceiling Architecture: wall pillars, dado trim, ceiling trusses & parallel conduits
        CyberPropBuilder.emitWallPillarsAndPanels(lab, 6.0f, 6.0f, 4.0f, trimDark, cyan);
        CyberPropBuilder.emitCeilingTrussesAndPipes(lab, 6.0f, 6.0f, 4.0f, 3.45f, cyan);

        // Left-Side Counter (X in [-5.2, -3.4], Z in [-1.6, 1.6]):
        // Beveled frame + Transparent Glass Containment Tank with rotating glowing cyan cube + Diagnostic Tablets
        CyberPropBuilder.emitFramedDesk(lab, -5.2f, -3.4f, -1.6f, 1.6f, 0.86f,
                new float[]{0.13f, 0.18f, 0.25f}, cyan);
        lab.addCollider(new AABB(-5.24f, 0.0f, -1.64f, -3.36f, 2.05f, 1.64f));

        CyberPropBuilder.emitContainmentTankWithArtifact(lab, -4.30f, 0.86f, 0.0f, cyan);
        List<Float> labOpaque = lab.getOpaqueVertexList();
        CyberPropBuilder.emitDiagnosticTablet(labOpaque, -4.10f, 0.865f, 1.05f, -65.0f, cyan);
        CyberPropBuilder.emitDiagnosticTablet(labOpaque, -4.45f, 0.865f, -1.02f, -110.0f, cyan);
        lab.addPointLight(-3.8f, 1.75f, 0.0f, 0.10f, 0.88f, 1.00f, 0.90f);

        // Right-Side Counter (X in [3.6, 5.2], Z in [-0.8, 2.4]):
        // Dual angled wireframe monitors, keyboard control pad, specimen/data-core vial rack & desktop hologram projector
        CyberPropBuilder.emitFramedDesk(lab, 3.6f, 5.2f, -0.8f, 2.4f, 0.86f,
                new float[]{0.13f, 0.18f, 0.25f}, cyan);
        lab.addCollider(new AABB(3.56f, 0.0f, -0.84f, 5.24f, 1.85f, 2.44f));

        CyberPropBuilder.emitMonitorWithWireframe(labOpaque, 4.48f, 1.24f, 0.42f, -74.0f, 0.0f, 0.26f, 0.17f, cyan);
        CyberPropBuilder.emitMonitorWithWireframe(labOpaque, 4.48f, 1.24f, 1.02f, -106.0f, 0.0f, 0.26f, 0.17f, cyan);
        CyberPropBuilder.emitKeyboardConsole(labOpaque, 3.96f, 0.88f, 0.72f, -90.0f, 10.0f, 0.30f, 0.12f, cyan);
        CyberPropBuilder.emitVialDataCoreRack(labOpaque, 4.45f, 0.865f, -0.36f, cyan);
        CyberPropBuilder.emitDesktopHologramProjector(lab, 4.25f, 0.865f, 1.92f, cyan);
        lab.addPointLight(3.7f, 1.65f, 0.8f, 0.10f, 0.86f, 1.00f, 0.85f);

        // Storage Cabinet (North-West Corner)
        lab.addSolidProp(-5.55f, 0.0f, -5.55f, -4.15f, 2.25f, -4.35f, 0.13f, 0.17f, 0.24f);
        lab.addBox(-5.57f, 2.20f, -5.57f, -4.13f, 2.28f, -4.33f, 0.07f, 0.09f, 0.13f, false);
        lab.addBox(-4.20f, 0.40f, -4.34f, -4.14f, 1.95f, -4.31f, cyan[0], cyan[1], cyan[2], true);

        // Mission Station 1: Phishing Hunter
        MissionStation phishingTerminal = new MissionStation(
                "CYBER_LAB_TERMINAL",
                "CYBER LAB TERMINAL — PHISHING HUNTER",
                1,
                -2.3f, 0.0f, -3.0f,
                0.6f, 0.4f, 1.8f,
                2.5f
        );
        lab.setMissionStation(phishingTerminal, Room.StationFacing.SOUTH_PLUS_Z);

        // North Bulkhead Exit Door -> SERVER ROOM
        lab.addSecurityDoor(new SecurityDoor(
                "DOOR_LAB_TO_SERVER",
                "SECURITY DOOR -> SERVER ROOM",
                ROOM_SERVER_ROOM,
                "SERVER ROOM",
                1,
                0.0f, 0.0f, -5.84f,
                1.35f, 0.25f, 3.10f,
                true,
                0.0f, 1.6f, 6.0f, -90.0f
        ));

        rooms.put(ROOM_CYBER_LAB, lab);
    }

    // ---------------------------------------------------------
    // SECTOR 02: SERVER ROOM (ORANGE / AMBER THEME)
    // ---------------------------------------------------------
    private void buildServerRoom() {
        Room srv = new Room(ROOM_SERVER_ROOM, "SERVER ROOM", 0.0f, 1.6f, 6.0f, -90.0f);
        float[] amber = {1.00f, 0.56f, 0.12f};
        float[] trimDark = {0.09f, 0.10f, 0.14f};

        buildShell(srv, 7.0f, 8.0f, 4.0f,
                new float[]{0.09f, 0.10f, 0.14f}, // industrial charcoal floor
                new float[]{0.06f, 0.07f, 0.10f}, // ceiling
                new float[]{0.14f, 0.16f, 0.22f}, // metallic walls
                amber
        );

        // Structural pillars, wall bevel trim, ceiling trusses, HVAC vents & pipes
        CyberPropBuilder.emitWallPillarsAndPanels(srv, 7.0f, 8.0f, 4.0f, trimDark, amber);
        CyberPropBuilder.emitCeilingTrussesAndPipes(srv, 7.0f, 8.0f, 4.0f, 1.45f, amber);

        // 4 Detailed Dark-Metallic Server Rack Cabinets with Blade LEDs, Vents & Blinking Indicators
        float[] zPairs = {-5.6f, -2.0f, 1.2f, 4.8f};
        int rackIdx = 0;
        for (int i = 0; i < zPairs.length; i += 2) {
            float zMin = zPairs[i];
            float zMax = zPairs[i + 1];

            // West Server Rack Row
            srv.addCollider(new AABB(-5.25f, 0.0f, zMin - 0.04f, -3.55f, 2.98f, zMax + 0.04f));
            CyberPropBuilder.emitServerRackBank(srv, -5.2f, -3.6f, zMin, zMax, true, rackIdx++);

            // East Server Rack Row
            srv.addCollider(new AABB(3.55f, 0.0f, zMin - 0.04f, 5.25f, 2.98f, zMax + 0.04f));
            CyberPropBuilder.emitServerRackBank(srv, 3.6f, 5.2f, zMin, zMax, false, rackIdx++);
        }

        // Warm amber reflections from West and East server aisles
        srv.addPointLight(-3.1f, 1.8f, -3.8f, 1.0f, 0.54f, 0.12f, 0.85f);
        srv.addPointLight(-3.1f, 1.8f,  3.0f, 1.0f, 0.54f, 0.12f, 0.75f);
        srv.addPointLight( 3.1f, 1.8f,  3.0f, 1.0f, 0.54f, 0.12f, 0.75f);

        // Floor Cable Conduits leading from Server Racks toward Firewall Station Terminal (2.2, 0, -0.4)
        CyberPropBuilder.emitFloorCableTray(srv, -3.6f, -3.4f, 0.8f, -3.4f, 0.11f, amber);
        CyberPropBuilder.emitFloorCableTray(srv,  0.8f, -3.4f, 0.8f, -0.4f, 0.11f, amber);
        CyberPropBuilder.emitFloorCableTray(srv,  0.8f, -0.4f, 1.8f, -0.4f, 0.11f, amber);
        CyberPropBuilder.emitFloorCableTray(srv,  3.6f, -3.2f, 2.4f, -3.2f, 0.11f, amber);
        CyberPropBuilder.emitFloorCableTray(srv,  2.4f, -3.2f, 2.4f, -0.4f, 0.11f, amber);
        CyberPropBuilder.emitFloorCableTray(srv,  3.6f,  2.4f, 2.4f,  2.4f, 0.11f, amber);
        CyberPropBuilder.emitFloorCableTray(srv,  2.4f, -0.4f, 2.4f,  2.4f, 0.11f, amber);

        // Surrounding Amber Floor Safety Border around Firewall Control Station
        float sx = 2.2f, sz = -0.4f;
        srv.addBox(sx - 0.82f, 0.005f, sz - 1.02f, sx + 0.72f, 0.020f, sz - 0.94f, amber[0], amber[1], amber[2], true);
        srv.addBox(sx - 0.82f, 0.005f, sz + 0.94f, sx + 0.72f, 0.020f, sz + 1.02f, amber[0], amber[1], amber[2], true);
        srv.addBox(sx - 0.82f, 0.005f, sz - 1.02f, sx - 0.74f, 0.020f, sz + 1.02f, amber[0], amber[1], amber[2], true);
        srv.addBox(sx + 0.64f, 0.005f, sz - 1.02f, sx + 0.72f, 0.020f, sz + 1.02f, amber[0], amber[1], amber[2], true);

        // Mission Station 2: Dual-Screen Curved Firewall Control Console + Floating Holographic Shield Icon
        MissionStation firewallTerminal = new MissionStation(
                "FIREWALL_CONTROL_STATION",
                "FIREWALL CONTROL STATION — FIREWALL DEFENDER",
                2,
                sx, 0.0f, sz,
                0.45f, 0.65f, 1.85f,
                2.5f
        );
        srv.setMissionStation(firewallTerminal, Room.StationFacing.WEST_MINUS_X);
        srv.addAnimatedProvider((verts, t) ->
                CyberPropBuilder.emitFirewallHoloShield(verts, sx - 0.05f, 2.30f, sz, t));

        // South Return Security Door -> CYBER LAB
        srv.addSecurityDoor(new SecurityDoor(
                "DOOR_SERVER_TO_LAB",
                "SECURITY DOOR -> CYBER LAB",
                ROOM_CYBER_LAB,
                "CYBER LAB",
                1,
                0.0f, 0.0f, 7.84f,
                1.35f, 0.25f, 3.10f,
                false,
                0.0f, 1.6f, -4.0f, 90.0f
        ));

        // North Security Door -> DIGITAL VAULT
        srv.addSecurityDoor(new SecurityDoor(
                "DOOR_SERVER_TO_VAULT",
                "SECURITY DOOR -> DIGITAL VAULT",
                ROOM_DIGITAL_VAULT,
                "DIGITAL VAULT",
                2,
                0.0f, 0.0f, -7.84f,
                1.35f, 0.25f, 3.10f,
                true,
                0.0f, 1.6f, 5.0f, -90.0f
        ));

        rooms.put(ROOM_SERVER_ROOM, srv);
    }

    // ---------------------------------------------------------
    // SECTOR 03: DIGITAL VAULT (OBSIDIAN / GOLD / VIOLET THEME)
    // ---------------------------------------------------------
    private void buildDigitalVault() {
        Room vault = new Room(ROOM_DIGITAL_VAULT, "DIGITAL VAULT", 0.0f, 1.6f, 5.0f, -90.0f);
        float[] gold = {0.92f, 0.74f, 0.22f};
        float[] violet = {0.78f, 0.35f, 1.00f};

        buildShell(vault, 7.0f, 7.0f, 4.5f,
                new float[]{0.10f, 0.09f, 0.15f},
                new float[]{0.06f, 0.05f, 0.10f},
                new float[]{0.15f, 0.13f, 0.22f},
                gold
        );

        CyberPropBuilder.emitWallPillarsAndPanels(vault, 7.0f, 7.0f, 4.5f, new float[]{0.10f, 0.09f, 0.16f}, violet);
        CyberPropBuilder.emitCeilingTrussesAndPipes(vault, 7.0f, 7.0f, 4.5f, 2.85f, violet);

        // Four structural obsidian + gold security pillars
        float[][] pillarCoords = {
                {-4.2f, -4.2f}, {4.2f, -4.2f},
                {-4.2f,  3.8f}, {4.2f,  3.8f}
        };
        for (float[] p : pillarCoords) {
            float px = p[0], pz = p[1];
            vault.addSolidProp(px - 0.5f, 0.0f, pz - 0.5f, px + 0.5f, 4.5f, pz + 0.5f, 0.13f, 0.12f, 0.19f);
            vault.addBox(px - 0.55f, 0.28f, pz - 0.55f, px + 0.55f, 0.44f, pz + 0.55f, gold[0], gold[1], gold[2], true);
            vault.addBox(px - 0.55f, 4.05f, pz - 0.55f, px + 0.55f, 4.22f, pz + 0.55f, violet[0], violet[1], violet[2], true);
        }

        // Raised Central Vault Dais & Rear Vault Wall
        vault.addBox(-2.0f, 0.0f, -3.2f, 2.0f, 0.18f, -0.6f, 0.18f, 0.15f, 0.28f, false);
        vault.addBox(-2.03f, 0.16f, -3.23f, 2.03f, 0.21f, -0.57f, gold[0], gold[1], gold[2], true);
        vault.addSolidProp(-1.8f, 0.0f, -3.6f, 1.8f, 2.8f, -2.9f, 0.12f, 0.10f, 0.20f);
        vault.addPointLight(-2.6f, 2.4f, 0.0f, violet[0], violet[1], violet[2], 0.75f);
        vault.addPointLight( 2.6f, 2.4f, 0.0f, violet[0], violet[1], violet[2], 0.75f);

        MissionStation vaultTerminal = new MissionStation(
                "DIGITAL_VAULT_TERMINAL",
                "DIGITAL VAULT TERMINAL — ENCRYPTION MASTER",
                3,
                0.0f, 0.0f, -1.6f,
                0.6f, 0.4f, 1.8f,
                2.5f
        );
        vault.setMissionStation(vaultTerminal, Room.StationFacing.SOUTH_PLUS_Z);

        // South Return Security Door -> SERVER ROOM
        vault.addSecurityDoor(new SecurityDoor(
                "DOOR_VAULT_TO_SERVER",
                "SECURITY DOOR -> SERVER ROOM",
                ROOM_SERVER_ROOM,
                "SERVER ROOM",
                2,
                0.0f, 0.0f, 6.84f,
                1.35f, 0.25f, 3.10f,
                false,
                0.0f, 1.6f, -5.8f, 90.0f
        ));

        rooms.put(ROOM_DIGITAL_VAULT, vault);
    }

    private static void buildShell(Room room, float hw, float hd, float height,
                                   float[] floorRgb, float[] ceilRgb, float[] wallRgb, float[] trimRgb) {
        room.addBox(-hw, -0.2f, -hd, hw, 0.0f, hd, floorRgb[0], floorRgb[1], floorRgb[2], false);
        room.addBox(-hw, height, -hd, hw, height + 0.2f, hd, ceilRgb[0], ceilRgb[1], ceilRgb[2], false);

        room.addSolidProp(-hw - 0.5f, 0.0f, -hd - 0.5f, hw + 0.5f, height, -hd, wallRgb[0], wallRgb[1], wallRgb[2]);
        room.addSolidProp(-hw - 0.5f, 0.0f, hd, hw + 0.5f, height, hd + 0.5f, wallRgb[0], wallRgb[1], wallRgb[2]);
        room.addSolidProp(-hw - 0.5f, 0.0f, -hd, -hw, height, hd, wallRgb[0] * 0.92f, wallRgb[1] * 0.92f, wallRgb[2] * 0.92f);
        room.addSolidProp(hw, 0.0f, -hd, hw + 0.5f, height, hd, wallRgb[0] * 0.96f, wallRgb[1] * 0.96f, wallRgb[2] * 0.96f);

        // Emissive architectural baseboard trim
        room.addBox(-hw + 0.02f, 0.04f, -hd + 0.01f, hw - 0.02f, 0.10f, -hd + 0.03f, trimRgb[0], trimRgb[1], trimRgb[2], true);
        room.addBox(-hw + 0.02f, 0.04f,  hd - 0.03f, hw - 0.02f, 0.10f,  hd - 0.01f, trimRgb[0], trimRgb[1], trimRgb[2], true);
        room.addBox(-hw + 0.01f, 0.04f, -hd + 0.02f, -hw + 0.03f, 0.10f, hd - 0.02f, trimRgb[0], trimRgb[1], trimRgb[2], true);
        room.addBox( hw - 0.03f, 0.04f, -hd + 0.02f,  hw - 0.01f, 0.10f, hd - 0.02f, trimRgb[0], trimRgb[1], trimRgb[2], true);
    }

    public boolean syncProgression(GameManager gm) {
        boolean changed = false;
        for (Room room : rooms.values()) {
            MissionStation st = room.getMissionStation();
            if (st != null) {
                boolean locked = !gm.canAccessStation(st.getId());
                boolean completed = gm.isStationCompleted(st.getId());
                if (st.isLocked() != locked || st.isCompleted() != completed) {
                    st.setLocked(locked);
                    st.setCompleted(completed);
                    if (room == activeRoom) changed = true;
                }
            }
            for (SecurityDoor door : room.getDoors()) {
                boolean doorUnlocked = isLevelCleared(gm, door.getRequiredClearedLevel());
                if (door.isUnlocked() != doorUnlocked) {
                    door.setUnlocked(doorUnlocked);
                    if (room == activeRoom) changed = true;
                }
            }
        }
        return changed;
    }

    private static boolean isLevelCleared(GameManager gm, int level) {
        return switch (level) {
            case 1 -> gm.isLevel1Completed();
            case 2 -> gm.isLevel2Completed();
            case 3 -> gm.isLevel3Completed();
            default -> false;
        };
    }

    public boolean transitionThroughDoor(SecurityDoor door, Camera camera, InteractionSystem interactionSystem) {
        if (door == null || !door.isUnlocked()) {
            return false;
        }
        Room nextRoom = rooms.get(door.getTargetRoomId());
        if (nextRoom == null) {
            return false;
        }
        activeRoom = nextRoom;
        camera.x = door.getSpawnX();
        camera.y = door.getSpawnY();
        camera.z = door.getSpawnZ();
        camera.yaw = door.getSpawnYaw();
        camera.pitch = 0.0f;
        interactionSystem.registerRoom(activeRoom);
        return true;
    }

    public Room getActiveRoom() { return activeRoom; }
    public Room getRoom(String roomId) { return rooms.get(roomId); }
}

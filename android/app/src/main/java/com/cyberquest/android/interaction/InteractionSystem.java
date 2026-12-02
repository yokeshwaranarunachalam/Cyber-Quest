package com.cyberquest.android.interaction;

import com.cyberquest.android.world.Room;
import com.cyberquest.android.world.SecurityDoor;

import java.util.ArrayList;
import java.util.List;

/**
 * Unified proximity + view-cone interaction solver handling both MissionStations
 * and SecurityDoor transitions inside the currently active 3D room.
 */
public class InteractionSystem {
    private final List<MissionStation> stations = new ArrayList<>();
    private final List<SecurityDoor> doors = new ArrayList<>();

    private MissionStation activeCandidate = null;
    private SecurityDoor activeDoor = null;

    public void register(MissionStation station) {
        if (station != null) {
            stations.add(station);
        }
    }

    public void registerRoom(Room room) {
        stations.clear();
        doors.clear();
        activeCandidate = null;
        activeDoor = null;

        if (room != null) {
            if (room.getMissionStation() != null) {
                stations.add(room.getMissionStation());
            }
            doors.addAll(room.getDoors());
        }
    }

    public List<MissionStation> getStations() {
        return stations;
    }

    public List<SecurityDoor> getDoors() {
        return doors;
    }

    public void update(float playerX, float playerZ, float fwdX, float fwdZ) {
        MissionStation bestStation = null;
        SecurityDoor bestDoor = null;
        float bestDistSq = Float.MAX_VALUE;

        for (MissionStation station : stations) {
            if (station.isPlayerInRange(playerX, playerZ)) {
                float toX = station.getX() - playerX;
                float toZ = station.getZ() - playerZ;
                float distSq = toX * toX + toZ * toZ;
                float dist = (float) Math.sqrt(distSq);

                float dot = (dist > 0.0001f) ? (fwdX * (toX / dist)) + (fwdZ * (toZ / dist)) : 1.0f;
                if (dot > 0.3f && distSq < bestDistSq) {
                    bestDistSq = distSq;
                    bestStation = station;
                    bestDoor = null;
                }
            }
        }

        for (SecurityDoor door : doors) {
            if (door.isPlayerInRange(playerX, playerZ)) {
                float toX = door.getX() - playerX;
                float toZ = door.getZ() - playerZ;
                float distSq = toX * toX + toZ * toZ;
                float dist = (float) Math.sqrt(distSq);

                float dot = (dist > 0.0001f) ? (fwdX * (toX / dist)) + (fwdZ * (toZ / dist)) : 1.0f;
                if (dot > 0.3f && distSq < bestDistSq) {
                    bestDistSq = distSq;
                    bestStation = null;
                    bestDoor = door;
                }
            }
        }

        activeCandidate = bestStation;
        activeDoor = bestDoor;

        for (MissionStation st : stations) {
            st.setBeaconActive(st == activeCandidate);
        }
        for (SecurityDoor d : doors) {
            d.setHighlighted(d == activeDoor);
        }
    }

    public String getPromptText(MissionStation station) {
        if (station == null) {
            return "";
        }
        if (station.isLocked()) {
            int prerequisite = Math.max(1, station.getRequiredLevel() - 1);
            return "[LOCKED] COMPLETE LEVEL " + prerequisite + " TO UNLOCK";
        }
        if (station.isCompleted()) {
            return "[TAP INTERACT] REPLAY: " + station.getTitle() + " (CLEARED)";
        }
        return "[TAP INTERACT] " + station.getTitle();
    }

    public String getDoorPromptText(SecurityDoor door) {
        if (door == null) {
            return "";
        }
        if (!door.isUnlocked()) {
            return "[LOCKED] COMPLETE LEVEL " + door.getRequiredClearedLevel() + " TO OPEN DOOR";
        }
        return "[TAP INTERACT] ENTER " + door.getTargetDisplayName();
    }

    public String getActivePromptText() {
        if (activeCandidate != null) {
            return getPromptText(activeCandidate);
        }
        if (activeDoor != null) {
            return getDoorPromptText(activeDoor);
        }
        return "";
    }

    public boolean isActiveTargetLocked() {
        if (activeCandidate != null) return activeCandidate.isLocked();
        if (activeDoor != null) return !activeDoor.isUnlocked();
        return false;
    }

    public boolean isActiveTargetPositive() {
        if (activeCandidate != null) return activeCandidate.isCompleted();
        if (activeDoor != null) return activeDoor.isUnlocked();
        return false;
    }

    public MissionStation getActiveCandidate() {
        return activeCandidate;
    }

    public SecurityDoor getActiveDoor() {
        return activeDoor;
    }
}

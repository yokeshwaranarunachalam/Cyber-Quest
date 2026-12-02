package com.cyberquest.android.engine;

import com.cyberquest.android.interaction.MissionStation;
import com.cyberquest.android.missions.EncryptionMission;
import com.cyberquest.android.missions.FirewallMission;
import com.cyberquest.android.missions.PhishingMission;
import com.cyberquest.android.ui.MissionPanel;

import java.util.List;

/**
 * Central session coordinator managing top-level GameState transitions,
 * sequential 70% unlock gating, session lives, anti-exploit score integrity,
 * and final achievement rank evaluation.
 */
public class GameManager {
    public enum GameState {
        START_MENU,
        BRIEFING,
        EXPLORING,
        MISSION_PANEL,
        PAUSED,
        FINAL_RESULTS
    }

    public enum Rank {
        RECRUIT,
        CYBER_EXPLORER,
        SECURITY_DEFENDER,
        CYBER_GUARDIAN
    }

    public static final int INITIAL_LIVES = 3;

    private GameState currentState = GameState.START_MENU;
    private final PhishingMission phishingMission;
    private final FirewallMission firewallMission;
    private final EncryptionMission encryptionMission;
    private final MissionPanel missionPanel;

    private int lives = INITIAL_LIVES;
    private boolean level1Unlocked = true;
    private boolean level2Unlocked = false;
    private boolean level3Unlocked = false;

    private boolean level1Completed = false;
    private boolean level2Completed = false;
    private boolean level3Completed = false;

    private int level1BestScore = 0;
    private int level2BestScore = 0;
    private int level3BestScore = 0;

    private int level1BestCorrect = 0;
    private int level1BestIncorrect = 0;
    private int level2BestCorrect = 0;
    private int level2BestIncorrect = 0;
    private int level3BestCorrect = 0;
    private int level3BestIncorrect = 0;

    private boolean level1AttemptProcessed = false;
    private boolean level2AttemptProcessed = false;
    private boolean level3AttemptProcessed = false;

    private boolean roomDirty = true;

    public GameManager(PhishingMission phishingMission,
                       FirewallMission firewallMission,
                       EncryptionMission encryptionMission,
                       MissionPanel missionPanel) {
        this.phishingMission = phishingMission;
        this.firewallMission = firewallMission;
        this.encryptionMission = encryptionMission;
        this.missionPanel = missionPanel;
    }

    public void startNewGame() {
        phishingMission.reset();
        firewallMission.reset();
        encryptionMission.reset();
        missionPanel.close();

        lives = INITIAL_LIVES;
        level1Unlocked = true;
        level2Unlocked = false;
        level3Unlocked = false;

        level1Completed = false;
        level2Completed = false;
        level3Completed = false;

        level1BestScore = 0;
        level2BestScore = 0;
        level3BestScore = 0;

        level1BestCorrect = 0;
        level1BestIncorrect = 0;
        level2BestCorrect = 0;
        level2BestIncorrect = 0;
        level3BestCorrect = 0;
        level3BestIncorrect = 0;

        level1AttemptProcessed = false;
        level2AttemptProcessed = false;
        level3AttemptProcessed = false;

        roomDirty = true;
        currentState = GameState.BRIEFING;
    }

    public void enterBriefing() {
        currentState = GameState.BRIEFING;
    }

    public void beginExploration() {
        currentState = GameState.EXPLORING;
    }

    public boolean openStation(MissionStation station) {
        if (station == null || !canAccessStation(station.getId())) {
            return false;
        }
        missionPanel.openFor(station);
        currentState = GameState.MISSION_PANEL;
        return true;
    }

    public void closeMissionPanel() {
        evaluateActiveMissionOutcome();
        missionPanel.close();
        currentState = GameState.EXPLORING;
    }

    public void togglePause() {
        if (currentState == GameState.EXPLORING) {
            currentState = GameState.PAUSED;
        } else if (currentState == GameState.PAUSED) {
            currentState = GameState.EXPLORING;
        }
    }

    public void finishGame() {
        evaluateActiveMissionOutcome();
        missionPanel.close();
        currentState = GameState.FINAL_RESULTS;
    }

    public void returnToStartMenu() {
        missionPanel.close();
        currentState = GameState.START_MENU;
    }

    public void evaluateActiveMissionOutcome() {
        if (phishingMission.getState() == PhishingMission.State.INSPECTING) {
            level1AttemptProcessed = false;
        } else if (phishingMission.getState() == PhishingMission.State.SUMMARY && !level1AttemptProcessed) {
            level1AttemptProcessed = true;
            if (phishingMission.isPassed()) {
                level1Completed = true;
                level2Unlocked = true;
                if (phishingMission.getScore() >= level1BestScore) {
                    level1BestScore = phishingMission.getScore();
                    level1BestCorrect = phishingMission.getCorrectCount();
                    level1BestIncorrect = phishingMission.getIncorrectCount();
                }
                roomDirty = true;
            } else {
                lives = Math.max(0, lives - 1);
                if (!level1Completed && level1BestCorrect == 0 && level1BestIncorrect == 0) {
                    level1BestCorrect = phishingMission.getCorrectCount();
                    level1BestIncorrect = phishingMission.getIncorrectCount();
                }
            }
        }

        if (firewallMission.getState() == FirewallMission.State.INSPECTING) {
            level2AttemptProcessed = false;
        } else if (firewallMission.getState() == FirewallMission.State.SUMMARY && !level2AttemptProcessed) {
            level2AttemptProcessed = true;
            if (firewallMission.isPassed()) {
                level2Completed = true;
                level3Unlocked = true;
                if (firewallMission.getScore() >= level2BestScore) {
                    level2BestScore = firewallMission.getScore();
                    level2BestCorrect = firewallMission.getCorrectCount();
                    level2BestIncorrect = firewallMission.getIncorrectCount();
                }
                roomDirty = true;
            } else {
                lives = Math.max(0, lives - 1);
                if (!level2Completed && level2BestCorrect == 0 && level2BestIncorrect == 0) {
                    level2BestCorrect = firewallMission.getCorrectCount();
                    level2BestIncorrect = firewallMission.getIncorrectCount();
                }
            }
        }

        if (encryptionMission.getState() == EncryptionMission.State.INSPECTING) {
            level3AttemptProcessed = false;
        } else if (encryptionMission.getState() == EncryptionMission.State.SUMMARY && !level3AttemptProcessed) {
            level3AttemptProcessed = true;
            if (encryptionMission.isPassed()) {
                level3Completed = true;
                if (encryptionMission.getScore() >= level3BestScore) {
                    level3BestScore = encryptionMission.getScore();
                    level3BestCorrect = encryptionMission.getCorrectCount();
                    level3BestIncorrect = encryptionMission.getIncorrectCount();
                }
                roomDirty = true;
            } else {
                lives = Math.max(0, lives - 1);
                if (!level3Completed && level3BestCorrect == 0 && level3BestIncorrect == 0) {
                    level3BestCorrect = encryptionMission.getCorrectCount();
                    level3BestIncorrect = encryptionMission.getIncorrectCount();
                }
            }
        }
    }

    public void syncStations(List<MissionStation> stations) {
        for (MissionStation st : stations) {
            boolean shouldLock = !canAccessStation(st.getId());
            boolean shouldComplete = isStationCompleted(st.getId());
            if (st.isLocked() != shouldLock || st.isCompleted() != shouldComplete) {
                st.setLocked(shouldLock);
                st.setCompleted(shouldComplete);
                roomDirty = true;
            }
        }
    }

    public boolean consumeRoomDirty() {
        if (roomDirty) {
            roomDirty = false;
            return true;
        }
        return false;
    }

    public boolean canAccessStation(String stationId) {
        switch (stationId) {
            case "CYBER_LAB_TERMINAL": return level1Unlocked;
            case "FIREWALL_CONTROL_STATION": return level2Unlocked;
            case "DIGITAL_VAULT_TERMINAL": return level3Unlocked;
            default: return false;
        }
    }

    public boolean isStationCompleted(String stationId) {
        switch (stationId) {
            case "CYBER_LAB_TERMINAL": return level1Completed;
            case "FIREWALL_CONTROL_STATION": return level2Completed;
            case "DIGITAL_VAULT_TERMINAL": return level3Completed;
            default: return false;
        }
    }

    public String getLockReason(String stationId) {
        if ("FIREWALL_CONTROL_STATION".equals(stationId) && !level2Unlocked) {
            return "[LOCKED] COMPLETE LEVEL 1 TO UNLOCK";
        }
        if ("DIGITAL_VAULT_TERMINAL".equals(stationId) && !level3Unlocked) {
            return "[LOCKED] COMPLETE LEVEL 2 TO UNLOCK";
        }
        return "";
    }

    public int getTotalScore() {
        return level1BestScore + level2BestScore + level3BestScore;
    }

    public int getTotalCorrect() {
        return level1BestCorrect + level2BestCorrect + level3BestCorrect;
    }

    public int getTotalIncorrect() {
        return level1BestIncorrect + level2BestIncorrect + level3BestIncorrect;
    }

    public int getCompletedCount() {
        int count = 0;
        if (level1Completed) count++;
        if (level2Completed) count++;
        if (level3Completed) count++;
        return count;
    }

    public boolean areAllLevelsCompleted() {
        return level1Completed && level2Completed && level3Completed;
    }

    public Rank evaluateRank() {
        if (areAllLevelsCompleted() && getTotalScore() >= 1800) {
            return Rank.CYBER_GUARDIAN;
        }
        if ((level1Completed && level2Completed) || areAllLevelsCompleted()) {
            return Rank.SECURITY_DEFENDER;
        }
        if (level1Completed) {
            return Rank.CYBER_EXPLORER;
        }
        return Rank.RECRUIT;
    }

    public String getRankDisplayName() {
        switch (evaluateRank()) {
            case CYBER_GUARDIAN: return "CYBER GUARDIAN";
            case SECURITY_DEFENDER: return "SECURITY DEFENDER";
            case CYBER_EXPLORER: return "CYBER EXPLORER";
            default: return "RECRUIT";
        }
    }

    public String getRankDescription() {
        switch (evaluateRank()) {
            case CYBER_GUARDIAN: return "ELITE DEFENDER! ALL 3 MISSIONS CLEARED WITH 1800+ VALIDATED POINTS.";
            case SECURITY_DEFENDER: return "STRONG SECURITY PERFORMANCE ACROSS PERIMETER AND LAB OPERATIONS.";
            case CYBER_EXPLORER: return "INITIAL CLEARANCE EARNED. CONTINUE SECURING REMAINING STATIONS.";
            default: return "PASS LEVEL 1 WITH AT LEAST 70% TO UNLOCK FACILITY PROGRESSION.";
        }
    }

    public GameState getCurrentState() { return currentState; }
    public int getLives() { return lives; }
    public boolean isLevel1Unlocked() { return level1Unlocked; }
    public boolean isLevel2Unlocked() { return level2Unlocked; }
    public boolean isLevel3Unlocked() { return level3Unlocked; }
    public boolean isLevel1Completed() { return level1Completed; }
    public boolean isLevel2Completed() { return level2Completed; }
    public boolean isLevel3Completed() { return level3Completed; }
    public int getLevel1BestScore() { return level1BestScore; }
    public int getLevel2BestScore() { return level2BestScore; }
    public int getLevel3BestScore() { return level3BestScore; }
    public PhishingMission getPhishingMission() { return phishingMission; }
    public FirewallMission getFirewallMission() { return firewallMission; }
    public EncryptionMission getEncryptionMission() { return encryptionMission; }
    public MissionPanel getMissionPanel() { return missionPanel; }
}

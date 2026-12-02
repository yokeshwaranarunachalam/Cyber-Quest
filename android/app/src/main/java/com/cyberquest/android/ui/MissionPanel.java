package com.cyberquest.android.ui;

import com.cyberquest.android.engine.TouchController;
import com.cyberquest.android.interaction.MissionStation;
import com.cyberquest.android.missions.EncryptionMission;
import com.cyberquest.android.missions.FirewallMission;
import com.cyberquest.android.missions.PhishingMission;

public class MissionPanel {
    public enum ActiveMission {
        LEVEL_1_PHISHING,
        LEVEL_2_FIREWALL,
        LEVEL_3_ENCRYPTION
    }

    private boolean open = false;
    private boolean finalResultsRequested = false;
    private ActiveMission activeMission = ActiveMission.LEVEL_1_PHISHING;
    private final PhishingMission phishingMission;
    private final FirewallMission firewallMission;
    private final EncryptionMission encryptionMission;
    private String stationTitle = "CYBER LAB TERMINAL";

    private int phishingStreak = 0;
    private int firewallStreak = 0;
    private int encryptionStreak = 0;
    private int lastSelectedIndex = -1;
    private final float[] tapPos = new float[2];

    public MissionPanel(PhishingMission phishingMission,
                        FirewallMission firewallMission,
                        EncryptionMission encryptionMission) {
        this.phishingMission = phishingMission;
        this.firewallMission = firewallMission;
        this.encryptionMission = encryptionMission;
    }

    public void openFor(MissionStation station) {
        this.open = true;
        this.finalResultsRequested = false;
        this.lastSelectedIndex = -1;
        this.stationTitle = station.getTitle();
        if ("FIREWALL_CONTROL_STATION".equals(station.getId())) {
            this.activeMission = ActiveMission.LEVEL_2_FIREWALL;
        } else if ("DIGITAL_VAULT_TERMINAL".equals(station.getId())) {
            this.activeMission = ActiveMission.LEVEL_3_ENCRYPTION;
        } else {
            this.activeMission = ActiveMission.LEVEL_1_PHISHING;
        }
    }

    public void close() {
        this.open = false;
    }

    public boolean isOpen() { return open; }
    public ActiveMission getActiveMission() { return activeMission; }
    public PhishingMission getPhishingMission() { return phishingMission; }
    public FirewallMission getFirewallMission() { return firewallMission; }
    public EncryptionMission getEncryptionMission() { return encryptionMission; }
    public String getStationTitle() { return stationTitle; }
    public int getLastSelectedIndex() { return lastSelectedIndex; }

    public int getActiveStreak() {
        switch (activeMission) {
            case LEVEL_1_PHISHING: return phishingStreak;
            case LEVEL_2_FIREWALL: return firewallStreak;
            case LEVEL_3_ENCRYPTION: return encryptionStreak;
            default: return 0;
        }
    }

    public boolean consumeFinalResultsRequested() {
        if (finalResultsRequested) {
            finalResultsRequested = false;
            return true;
        }
        return false;
    }

    public void updateInput(TouchController touch, HudRenderer hudRenderer) {
        if (!open) return;

        boolean tapped = touch.consumeTap(tapPos);
        if (!tapped) return;

        float tx = tapPos[0];
        float ty = tapPos[1];

        if (hudRenderer.hitButton(HudRenderer.BTN_MISSION_CLOSE, tx, ty)) {
            close();
            return;
        }

        switch (activeMission) {
            case LEVEL_1_PHISHING:
                updatePhishingTouch(hudRenderer, tx, ty);
                break;
            case LEVEL_2_FIREWALL:
                updateFirewallTouch(hudRenderer, tx, ty);
                break;
            case LEVEL_3_ENCRYPTION:
                updateEncryptionTouch(hudRenderer, tx, ty);
                break;
        }
    }

    private void updatePhishingTouch(HudRenderer hud, float tx, float ty) {
        switch (phishingMission.getState()) {
            case INSPECTING:
                if (hud.hitButton(HudRenderer.BTN_MISSION_OPT_0, tx, ty)) {
                    lastSelectedIndex = 0;
                    phishingMission.submitDecision(true);
                    phishingStreak = phishingMission.isLastAnswerCorrect() ? phishingStreak + 1 : 0;
                } else if (hud.hitButton(HudRenderer.BTN_MISSION_OPT_1, tx, ty)) {
                    lastSelectedIndex = 1;
                    phishingMission.submitDecision(false);
                    phishingStreak = phishingMission.isLastAnswerCorrect() ? phishingStreak + 1 : 0;
                }
                break;
            case FEEDBACK:
                if (hud.hitButton(HudRenderer.BTN_MISSION_NEXT, tx, ty)) {
                    phishingMission.advance();
                }
                break;
            case SUMMARY:
                if (hud.hitButton(HudRenderer.BTN_MISSION_RETRY, tx, ty)) {
                    phishingMission.reset();
                    phishingStreak = 0;
                    lastSelectedIndex = -1;
                } else if (hud.hitButton(HudRenderer.BTN_MISSION_RETURN, tx, ty)) {
                    close();
                }
                break;
        }
    }

    private void updateFirewallTouch(HudRenderer hud, float tx, float ty) {
        switch (firewallMission.getState()) {
            case INSPECTING:
                if (hud.hitButton(HudRenderer.BTN_MISSION_OPT_0, tx, ty)) {
                    lastSelectedIndex = 0;
                    firewallMission.submitDecision(false);
                    firewallStreak = firewallMission.isLastAnswerCorrect() ? firewallStreak + 1 : 0;
                } else if (hud.hitButton(HudRenderer.BTN_MISSION_OPT_1, tx, ty)) {
                    lastSelectedIndex = 1;
                    firewallMission.submitDecision(true);
                    firewallStreak = firewallMission.isLastAnswerCorrect() ? firewallStreak + 1 : 0;
                }
                break;
            case FEEDBACK:
                if (hud.hitButton(HudRenderer.BTN_MISSION_NEXT, tx, ty)) {
                    firewallMission.advance();
                }
                break;
            case SUMMARY:
                if (hud.hitButton(HudRenderer.BTN_MISSION_RETRY, tx, ty)) {
                    firewallMission.reset();
                    firewallStreak = 0;
                    lastSelectedIndex = -1;
                } else if (hud.hitButton(HudRenderer.BTN_MISSION_RETURN, tx, ty)) {
                    close();
                }
                break;
        }
    }

    private void updateEncryptionTouch(HudRenderer hud, float tx, float ty) {
        switch (encryptionMission.getState()) {
            case INSPECTING:
                if (hud.hitButton(HudRenderer.BTN_MISSION_OPT_0, tx, ty)) {
                    lastSelectedIndex = 0;
                    encryptionMission.submitOption(0);
                    encryptionStreak = encryptionMission.isLastAnswerCorrect() ? encryptionStreak + 1 : 0;
                } else if (hud.hitButton(HudRenderer.BTN_MISSION_OPT_1, tx, ty)) {
                    lastSelectedIndex = 1;
                    encryptionMission.submitOption(1);
                    encryptionStreak = encryptionMission.isLastAnswerCorrect() ? encryptionStreak + 1 : 0;
                } else if (hud.hitButton(HudRenderer.BTN_MISSION_OPT_2, tx, ty)) {
                    lastSelectedIndex = 2;
                    encryptionMission.submitOption(2);
                    encryptionStreak = encryptionMission.isLastAnswerCorrect() ? encryptionStreak + 1 : 0;
                }
                break;
            case FEEDBACK:
                if (hud.hitButton(HudRenderer.BTN_MISSION_NEXT, tx, ty)) {
                    encryptionMission.advance();
                }
                break;
            case SUMMARY:
                if (hud.hitButton(HudRenderer.BTN_MISSION_RETRY, tx, ty)) {
                    encryptionMission.reset();
                    encryptionStreak = 0;
                    lastSelectedIndex = -1;
                } else if (encryptionMission.isVaultUnlocked() && hud.hitButton(HudRenderer.BTN_MISSION_RESULTS, tx, ty)) {
                    finalResultsRequested = true;
                    close();
                } else if (hud.hitButton(HudRenderer.BTN_MISSION_RETURN, tx, ty)) {
                    close();
                }
                break;
        }
    }
}

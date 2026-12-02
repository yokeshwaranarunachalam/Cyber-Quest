package com.cyberquest.ui;

import com.cyberquest.engine.Input;
import com.cyberquest.interaction.MissionStation;
import com.cyberquest.missions.EncryptionMission;
import com.cyberquest.missions.FirewallMission;
import com.cyberquest.missions.PhishingMission;

import static org.lwjgl.glfw.GLFW.*;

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

    // UI telemetry helpers (streaks & last chosen button index without altering mission scoring rules)
    private int phishingStreak = 0;
    private int firewallStreak = 0;
    private int encryptionStreak = 0;
    private int lastSelectedIndex = -1;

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
        return switch (activeMission) {
            case LEVEL_1_PHISHING -> phishingStreak;
            case LEVEL_2_FIREWALL -> firewallStreak;
            case LEVEL_3_ENCRYPTION -> encryptionStreak;
        };
    }

    public boolean consumeFinalResultsRequested() {
        if (finalResultsRequested) {
            finalResultsRequested = false;
            return true;
        }
        return false;
    }

    public void updateInput(Input input, HudRenderer hudRenderer) {
        if (!open) return;

        boolean clicked = input.consumeMouseLeftClick();
        float mx = input.getMouseX();
        float my = input.getMouseY();

        switch (activeMission) {
            case LEVEL_1_PHISHING -> updatePhishingInput(input, hudRenderer, clicked, mx, my);
            case LEVEL_2_FIREWALL -> updateFirewallInput(input, hudRenderer, clicked, mx, my);
            case LEVEL_3_ENCRYPTION -> updateEncryptionInput(input, hudRenderer, clicked, mx, my);
        }
    }

    private void updatePhishingInput(Input input, HudRenderer hud, boolean clicked, float mx, float my) {
        switch (phishingMission.getState()) {
            case INSPECTING -> {
                boolean hitBtn1 = clicked && hud.hitButton(HudRenderer.BTN_MISSION_OPT_0, mx, my);
                boolean hitBtn2 = clicked && hud.hitButton(HudRenderer.BTN_MISSION_OPT_1, mx, my);

                if (input.consumeOptionKeyPress(GLFW_KEY_1, GLFW_KEY_KP_1) || hitBtn1) {
                    lastSelectedIndex = 0;
                    phishingMission.submitDecision(true);
                    phishingStreak = phishingMission.isLastAnswerCorrect() ? phishingStreak + 1 : 0;
                } else if (input.consumeOptionKeyPress(GLFW_KEY_2, GLFW_KEY_KP_2) || hitBtn2) {
                    lastSelectedIndex = 1;
                    phishingMission.submitDecision(false);
                    phishingStreak = phishingMission.isLastAnswerCorrect() ? phishingStreak + 1 : 0;
                } else if (input.consumeKeyPress(GLFW_KEY_ESCAPE)) {
                    close();
                }
            }
            case FEEDBACK -> {
                boolean hitNext = clicked && hud.hitButton(HudRenderer.BTN_MISSION_NEXT, mx, my);

                if (input.consumeConfirmKeyPress() || hitNext) {
                    phishingMission.advance();
                } else if (input.consumeKeyPress(GLFW_KEY_ESCAPE)) {
                    close();
                }
            }
            case SUMMARY -> {
                boolean hitRetry = clicked && hud.hitButton(HudRenderer.BTN_MISSION_RETRY, mx, my);
                boolean hitReturn = clicked && hud.hitButton(HudRenderer.BTN_MISSION_RETURN, mx, my);

                if (input.consumeKeyPress(GLFW_KEY_R) || hitRetry) {
                    phishingMission.reset();
                    phishingStreak = 0;
                    lastSelectedIndex = -1;
                } else if (input.consumeKeyPress(GLFW_KEY_ESCAPE) || hitReturn) {
                    close();
                }
            }
        }
    }

    private void updateFirewallInput(Input input, HudRenderer hud, boolean clicked, float mx, float my) {
        switch (firewallMission.getState()) {
            case INSPECTING -> {
                boolean hitAllow = clicked && hud.hitButton(HudRenderer.BTN_MISSION_OPT_0, mx, my);
                boolean hitBlock = clicked && hud.hitButton(HudRenderer.BTN_MISSION_OPT_1, mx, my);

                if (input.consumeOptionKeyPress(GLFW_KEY_1, GLFW_KEY_KP_1) || hitAllow) {
                    lastSelectedIndex = 0;
                    firewallMission.submitDecision(false);
                    firewallStreak = firewallMission.isLastAnswerCorrect() ? firewallStreak + 1 : 0;
                } else if (input.consumeOptionKeyPress(GLFW_KEY_2, GLFW_KEY_KP_2) || hitBlock) {
                    lastSelectedIndex = 1;
                    firewallMission.submitDecision(true);
                    firewallStreak = firewallMission.isLastAnswerCorrect() ? firewallStreak + 1 : 0;
                } else if (input.consumeKeyPress(GLFW_KEY_ESCAPE)) {
                    close();
                }
            }
            case FEEDBACK -> {
                boolean hitNext = clicked && hud.hitButton(HudRenderer.BTN_MISSION_NEXT, mx, my);

                if (input.consumeConfirmKeyPress() || hitNext) {
                    firewallMission.advance();
                } else if (input.consumeKeyPress(GLFW_KEY_ESCAPE)) {
                    close();
                }
            }
            case SUMMARY -> {
                boolean hitRetry = clicked && hud.hitButton(HudRenderer.BTN_MISSION_RETRY, mx, my);
                boolean hitReturn = clicked && hud.hitButton(HudRenderer.BTN_MISSION_RETURN, mx, my);

                if (input.consumeKeyPress(GLFW_KEY_R) || hitRetry) {
                    firewallMission.reset();
                    firewallStreak = 0;
                    lastSelectedIndex = -1;
                } else if (input.consumeKeyPress(GLFW_KEY_ESCAPE) || hitReturn) {
                    close();
                }
            }
        }
    }

    private void updateEncryptionInput(Input input, HudRenderer hud, boolean clicked, float mx, float my) {
        switch (encryptionMission.getState()) {
            case INSPECTING -> {
                boolean hit1 = clicked && hud.hitButton(HudRenderer.BTN_MISSION_OPT_0, mx, my);
                boolean hit2 = clicked && hud.hitButton(HudRenderer.BTN_MISSION_OPT_1, mx, my);
                boolean hit3 = clicked && hud.hitButton(HudRenderer.BTN_MISSION_OPT_2, mx, my);

                if (input.consumeOptionKeyPress(GLFW_KEY_1, GLFW_KEY_KP_1) || hit1) {
                    lastSelectedIndex = 0;
                    encryptionMission.submitOption(0);
                    encryptionStreak = encryptionMission.isLastAnswerCorrect() ? encryptionStreak + 1 : 0;
                } else if (input.consumeOptionKeyPress(GLFW_KEY_2, GLFW_KEY_KP_2) || hit2) {
                    lastSelectedIndex = 1;
                    encryptionMission.submitOption(1);
                    encryptionStreak = encryptionMission.isLastAnswerCorrect() ? encryptionStreak + 1 : 0;
                } else if (input.consumeOptionKeyPress(GLFW_KEY_3, GLFW_KEY_KP_3) || hit3) {
                    lastSelectedIndex = 2;
                    encryptionMission.submitOption(2);
                    encryptionStreak = encryptionMission.isLastAnswerCorrect() ? encryptionStreak + 1 : 0;
                } else if (input.consumeKeyPress(GLFW_KEY_ESCAPE)) {
                    close();
                }
            }
            case FEEDBACK -> {
                boolean hitNext = clicked && hud.hitButton(HudRenderer.BTN_MISSION_NEXT, mx, my);

                if (input.consumeConfirmKeyPress() || hitNext) {
                    encryptionMission.advance();
                } else if (input.consumeKeyPress(GLFW_KEY_ESCAPE)) {
                    close();
                }
            }
            case SUMMARY -> {
                boolean hitRetry = clicked && hud.hitButton(HudRenderer.BTN_MISSION_RETRY, mx, my);
                boolean hitReturn = clicked && hud.hitButton(HudRenderer.BTN_MISSION_RETURN, mx, my);

                if (encryptionMission.isVaultUnlocked()) {
                    boolean hitResults = clicked && hud.hitButton(HudRenderer.BTN_MISSION_RESULTS, mx, my);

                    if (input.consumeKeyPress(GLFW_KEY_R) || hitRetry) {
                        encryptionMission.reset();
                        encryptionStreak = 0;
                        lastSelectedIndex = -1;
                    } else if (input.consumeKeyPress(GLFW_KEY_V) || input.consumeEnterKeyPress() || hitResults) {
                        finalResultsRequested = true;
                        close();
                    } else if (input.consumeKeyPress(GLFW_KEY_ESCAPE) || hitReturn) {
                        close();
                    }
                } else {
                    if (input.consumeKeyPress(GLFW_KEY_R) || hitRetry) {
                        encryptionMission.reset();
                        encryptionStreak = 0;
                        lastSelectedIndex = -1;
                    } else if (input.consumeKeyPress(GLFW_KEY_ESCAPE) || hitReturn) {
                        close();
                    }
                }
            }
        }
    }
}

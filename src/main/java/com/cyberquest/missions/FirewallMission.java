package com.cyberquest.missions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class FirewallMission {
    public enum State {
        INSPECTING,
        FEEDBACK,
        SUMMARY
    }

    private final List<NetworkPacketChallenge> challenges = new ArrayList<>();
    private State state = State.INSPECTING;
    private int currentIndex = 0;
    private int score = 0;
    private int baseScore = 0;
    private int correctCount = 0;
    private int incorrectCount = 0;
    private int maliciousBlockedCount = 0;
    private final int totalMaliciousCount = 5;
    private boolean lastAnswerCorrect = false;
    private int completionBonus = 0;
    private int flawlessBonus = 0;

    public FirewallMission() {
        initChallenges();
    }

    private void initChallenges() {
        challenges.add(new NetworkPacketChallenge(
                "PKT_01",
                "185.220.101.44 (External Tor Relay)",
                "10.10.0.5 (Internal Auth Server)",
                22,
                "TCP / SSH",
                "47 failed root login attempts detected within 12 seconds from untrusted external ASN.",
                true,
                "MALICIOUS (PORT 22 SSH): Automated brute-force credential stuffing against administrative SSH. Rule: Block external ingress to management ports."
        ));

        challenges.add(new NetworkPacketChallenge(
                "PKT_02",
                "10.10.2.14 (Internal Workstation)",
                "10.10.0.8 (Microservices Gateway)",
                443,
                "TCP / HTTPS",
                "Standard encrypted REST API queries with verified corporate mutual-TLS certificates.",
                false,
                "LEGITIMATE (PORT 443 HTTPS): Routine encrypted internal business application traffic with valid corporate certificates. Rule: Allow authenticated TLS microservices."
        ));

        challenges.add(new NetworkPacketChallenge(
                "PKT_03",
                "91.214.124.88 (Unverified Public IP)",
                "10.10.1.20 (Database Host)",
                3389,
                "TCP / RDP",
                "Inbound Remote Desktop protocol connection attempt from foreign commercial hosting provider.",
                true,
                "MALICIOUS (PORT 3389 RDP): Direct public Remote Desktop access to mission-critical database host. Rule: Block public RDP exposure to prevent lateral compromise."
        ));

        challenges.add(new NetworkPacketChallenge(
                "PKT_04",
                "10.10.0.1 (Domain Controller)",
                "129.6.15.28 (time.nist.gov)",
                123,
                "UDP / NTP",
                "Periodic UDP clock synchronization query to authorized NIST Stratum-1 time tier.",
                false,
                "LEGITIMATE (PORT 123 NTP): Standard network time synchronization with authoritative time source. Rule: Allow outbound time synchronization."
        ));

        challenges.add(new NetworkPacketChallenge(
                "PKT_05",
                "10.10.2.88 (Finance Workstation)",
                "194.26.29.112 (Known C2 Node)",
                4444,
                "TCP / Reverse Shell",
                "High-frequency outbound TCP beaconing transmitting interactive command prompt strings.",
                true,
                "MALICIOUS (PORT 4444 METASPLOIT/C2): Outbound interactive reverse shell connection to adversary infrastructure. Rule: Block and isolate compromised endpoint."
        ));

        challenges.add(new NetworkPacketChallenge(
                "PKT_06",
                "10.10.1.15 (Web App Cluster)",
                "10.10.1.20 (PostgreSQL Primary)",
                5432,
                "TCP / PostgreSQL",
                "Authorized transactional SQL queries over segmented internal backend database VLAN.",
                false,
                "LEGITIMATE (PORT 5432 POSTGRES): Expected database transactions originating strictly from whitelisted application cluster. Rule: Permit intra-VLAN application traffic."
        ));

        challenges.add(new NetworkPacketChallenge(
                "PKT_07",
                "10.10.2.105 (Compromised Host)",
                "10.10.0.0/24 (Subnet Broadcast)",
                445,
                "TCP / SMB",
                "Rapid sequential SYN sweep on TCP 445 querying IPC$ administrative shares across all hosts.",
                true,
                "MALICIOUS (PORT 445 SMB): Internal worm propagation and lateral movement scanning for vulnerable SMB shares. Rule: Block workstation-to-workstation SMB."
        ));

        challenges.add(new NetworkPacketChallenge(
                "PKT_08",
                "10.10.2.40 (Engineering Host)",
                "8.8.8.8 (Public DNS)",
                53,
                "UDP / DNS",
                "Anomalous burst of 1,200 base64-encoded subdomains (e.g., dGVzdC4...exfil.xyz) in 5 seconds.",
                true,
                "MALICIOUS (PORT 53 DNS TUNNEL): High-entropy DNS exfiltration anomaly bypassing boundary inspection. Rule: Block unregistered dynamic DNS lookups."
        ));
    }

    public void reset() {
        state = State.INSPECTING;
        currentIndex = 0;
        score = 0;
        baseScore = 0;
        correctCount = 0;
        incorrectCount = 0;
        maliciousBlockedCount = 0;
        lastAnswerCorrect = false;
        completionBonus = 0;
        flawlessBonus = 0;
    }

    public void submitDecision(boolean playerChoseBlock) {
        if (state != State.INSPECTING) return;

        NetworkPacketChallenge challenge = getCurrentChallenge();
        boolean correct = (playerChoseBlock == challenge.isMalicious());
        lastAnswerCorrect = correct;

        if (correct) {
            correctCount++;
            baseScore += 100;
            if (challenge.isMalicious()) {
                maliciousBlockedCount++;
            }
        } else {
            incorrectCount++;
            baseScore = Math.max(0, baseScore - 25);
        }
        score = baseScore;
        state = State.FEEDBACK;
    }

    public void advance() {
        if (state != State.FEEDBACK) return;

        if (currentIndex + 1 < challenges.size()) {
            currentIndex++;
            state = State.INSPECTING;
        } else {
            // Mission complete: evaluate pass gate & bonuses
            state = State.SUMMARY;
            if (isPassed()) {
                completionBonus = 200;
                if (incorrectCount == 0) {
                    flawlessBonus = 100;
                }
                score = baseScore + completionBonus + flawlessBonus;
            }
        }
    }

    public boolean isPassed() {
        // 70% threshold of 800 max challenge points: 560 pts required (at least 7/8 correct)
        return baseScore >= 560;
    }

    public int getPercentageScore() {
        return Math.min(100, (int) Math.round(((double) baseScore / 800.0) * 100.0));
    }

    public NetworkPacketChallenge getCurrentChallenge() {
        return challenges.get(currentIndex);
    }

    public List<NetworkPacketChallenge> getChallenges() {
        return Collections.unmodifiableList(challenges);
    }

    public State getState() { return state; }
    public int getCurrentIndex() { return currentIndex; }
    public int getTotalCount() { return challenges.size(); }
    public int getScore() { return score; }
    public int getBaseScore() { return baseScore; }
    public int getCorrectCount() { return correctCount; }
    public int getIncorrectCount() { return incorrectCount; }
    public int getMaliciousBlockedCount() { return maliciousBlockedCount; }
    public int getTotalMaliciousCount() { return totalMaliciousCount; }
    public boolean isLastAnswerCorrect() { return lastAnswerCorrect; }
    public int getCompletionBonus() { return completionBonus; }
    public int getFlawlessBonus() { return flawlessBonus; }
}

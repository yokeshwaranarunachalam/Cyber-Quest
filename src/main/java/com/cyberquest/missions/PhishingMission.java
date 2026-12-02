package com.cyberquest.missions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PhishingMission {
    public enum State {
        INSPECTING,
        FEEDBACK,
        SUMMARY
    }

    private final List<EmailChallenge> challenges = new ArrayList<>();
    private State state = State.INSPECTING;
    private int currentIndex = 0;
    private int score = 0;
    private int baseScore = 0;
    private int correctCount = 0;
    private int incorrectCount = 0;
    private boolean lastAnswerCorrect = false;
    private int completionBonus = 0;
    private int flawlessBonus = 0;

    public PhishingMission() {
        initChallenges();
    }

    private void initChallenges() {
        challenges.add(new EmailChallenge(
                "EMAIL_01",
                "PayPal Security Alert",
                "security@paypa1-verify.com",
                "URGENT: Suspicious Account Login Detected",
                "http://paypa1-verify.com/login/auth",
                "Your account was logged in from an unauthorized location in Moscow. Click below immediately to verify your identity within 24 hours or your balance will be permanently frozen.",
                true,
                "PHISHING INDICATORS: Lookalike domain spoofing ('paypa1' uses the digit '1'), artificial coercive urgency ('24 hours'), and an insecure external login link."
        ));

        challenges.add(new EmailChallenge(
                "EMAIL_02",
                "CyberQuest IT Helpdesk",
                "it-helpdesk@cyberquest-corp.org",
                "Scheduled VPN Gateway Maintenance - Saturday 02:00 UTC",
                "None (Internal Knowledgebase KB-8041)",
                "Routine security certificate rotation will occur this Saturday at 02:00 UTC. VPN sessions may drop for up to 5 minutes. No action or credential verification is required from staff.",
                false,
                "LEGITIMATE INDICATORS: Sent from authentic corporate domain (@cyberquest-corp.org), demands zero credential entry or urgency, and references an official internal KB document."
        ));

        challenges.add(new EmailChallenge(
                "EMAIL_03",
                "Mark Vance - CEO Office",
                "ceo-office@cyberquest-exec.com",
                "Quick task before board meeting",
                "None",
                "Are you at your desk? I am stuck in an offsite executive meeting and need you to purchase 5 Apple gift cards ($200 each) for urgent client gifts. Email the redemption codes directly to this thread ASAP.",
                true,
                "PHISHING INDICATORS: Executive impersonation (CEO fraud/BEC), lookalike external domain (@cyberquest-exec.com), urgent bypass of standard procurement, and gift card request."
        ));

        challenges.add(new EmailChallenge(
                "EMAIL_04",
                "People Operations",
                "people-ops@cyberquest-corp.org",
                "Updated 2026 Workplace Guidelines & Holiday Schedule",
                "Intranet Employee Portal (Signed)",
                "The revised workplace guidelines and official holiday calendar for 2026 have been posted to the employee intranet. Please review the updated schedule at your convenience.",
                false,
                "LEGITIMATE INDICATORS: Verified corporate domain, informational non-coercive tone, no external credential harvester, and directs to standard internal portal."
        ));

        challenges.add(new EmailChallenge(
                "EMAIL_05",
                "Accounts Receivable",
                "billing@cloudhost-invoicing.net",
                "OVERDUE INVOICE #INV-92841 - Immediate Payment Required",
                "Invoice_92841_OVERDUE.docm (Macro-Enabled)",
                "Attached is overdue invoice #INV-92841 for corporate cloud services. Please open the document and click 'Enable Macros' to generate your payment voucher and avoid legal collections.",
                true,
                "PHISHING INDICATORS: Weaponized attachment (.docm macro-enabled document), third-party external domain, threatening legal collections, and request to bypass Office macro protection."
        ));

        challenges.add(new EmailChallenge(
                "EMAIL_06",
                "Microsoft 365 Cloud Security",
                "no-reply@sharepoint-access-portal.com",
                "Encrypted Document Shared: Confidential_Q4_Financials.pdf",
                "https://sharepoint-access-portal.com/auth/login.php",
                "A confidential financial audit has been shared with you via SharePoint Online. You must authenticate with your corporate Microsoft 365 credentials on the portal to decrypt and view.",
                true,
                "PHISHING INDICATORS: Generic cloud branding impersonation, suspicious non-Microsoft domain (@sharepoint-access-portal.com), and external credential harvester disguised as document viewer."
        ));
    }

    public void reset() {
        state = State.INSPECTING;
        currentIndex = 0;
        score = 0;
        baseScore = 0;
        correctCount = 0;
        incorrectCount = 0;
        lastAnswerCorrect = false;
        completionBonus = 0;
        flawlessBonus = 0;
    }

    public void submitDecision(boolean playerChosePhishing) {
        if (state != State.INSPECTING) return;

        EmailChallenge challenge = getCurrentChallenge();
        boolean correct = (playerChosePhishing == challenge.isPhishing());
        lastAnswerCorrect = correct;

        if (correct) {
            correctCount++;
            baseScore += 100;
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
            // Mission complete: calculate final scoring & bonuses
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
        // 70% threshold: 420 / 600 base challenge points required (at least 5/6 correct)
        return baseScore >= 420;
    }

    public int getPercentageScore() {
        return Math.min(100, (int) Math.round(((double) baseScore / 600.0) * 100.0));
    }

    public EmailChallenge getCurrentChallenge() {
        return challenges.get(currentIndex);
    }

    public List<EmailChallenge> getChallenges() {
        return Collections.unmodifiableList(challenges);
    }

    public State getState() { return state; }
    public int getCurrentIndex() { return currentIndex; }
    public int getTotalCount() { return challenges.size(); }
    public int getScore() { return score; }
    public int getBaseScore() { return baseScore; }
    public int getCorrectCount() { return correctCount; }
    public int getIncorrectCount() { return incorrectCount; }
    public boolean isLastAnswerCorrect() { return lastAnswerCorrect; }
    public int getCompletionBonus() { return completionBonus; }
    public int getFlawlessBonus() { return flawlessBonus; }
}

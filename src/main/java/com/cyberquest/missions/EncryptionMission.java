package com.cyberquest.missions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Level 3 Mission Controller — Encryption Master (DIGITAL_VAULT_TERMINAL).
 * Presents 6 cryptography puzzles (2 Caesar Shift, 2 Substitution Key, 2 Encryption Concepts)
 * with +100 / -25 scoring and a 70% (420/600) Digital Vault unlock threshold.
 */
public class EncryptionMission {
    public enum State {
        INSPECTING,
        FEEDBACK,
        SUMMARY
    }

    private static final int MAX_CHALLENGE_SCORE = 600;
    private static final int PASS_SCORE_THRESHOLD = 420; // 70% of 600 (requires >= 5/6 correct)
    private static final int COMPLETION_BONUS_POINTS = 200;
    private static final int FLAWLESS_BONUS_POINTS = 100;

    private final List<CryptoChallenge> challenges = new ArrayList<>();
    private State state = State.INSPECTING;
    private int currentIndex = 0;
    private int score = 0;
    private int baseScore = 0;
    private int correctCount = 0;
    private int incorrectCount = 0;
    private boolean lastAnswerCorrect = false;
    private int lastSelectedOptionIndex = -1;
    private boolean vaultUnlocked = false;
    private int completionBonus = 0;
    private int flawlessBonus = 0;

    public EncryptionMission() {
        initChallenges();
    }

    private void initChallenges() {
        // 1. CAESAR_SHIFT #1
        challenges.add(new CryptoChallenge(
                "CRYPTO_01",
                CryptoChallenge.PuzzleType.CAESAR_SHIFT,
                "CAESAR SHIFT CIPHER — INTERCEPTED KEYWORD",
                "CIPHERTEXT: FDW   (ENCRYPTED USING CAESAR SHIFT +3)",
                "KEY RULE: SHIFT EACH LETTER BACK 3 PLACES (-3) TO DECRYPT",
                new String[]{
                        "DOG",
                        "CAT",
                        "KEY"
                },
                1,
                "CAESAR (-3): F->C, D->A, W->T RECOVERS PLAINTEXT 'CAT'. CAESAR SHIFT IS A MONOALPHABETIC CIPHER EASILY BROKEN BY FREQUENCY OR EXHAUSTIVE 25-SHIFT SEARCH."
        ));

        // 2. CAESAR_SHIFT #2
        challenges.add(new CryptoChallenge(
                "CRYPTO_02",
                CryptoChallenge.PuzzleType.CAESAR_SHIFT,
                "CAESAR SHIFT CIPHER — VAULT DOOR CODE",
                "CIPHERTEXT: VDIH   (ENCRYPTED USING CAESAR SHIFT +3)",
                "KEY RULE: SHIFT BACK 3 LETTERS (-3)   (EXAMPLE: F->C, D->A, W->T)",
                new String[]{
                        "SAFE",
                        "LOCK",
                        "HACK"
                },
                0,
                "CAESAR (-3): V->S, D->A, I->F, H->E DECRYPTS TO 'SAFE'. NEVER RELY ON STATIC CAESAR OFFSETS TO PROTECT PRODUCTION SECRETS."
        ));

        // 3. SUBSTITUTION_KEY #1
        challenges.add(new CryptoChallenge(
                "CRYPTO_03",
                CryptoChallenge.PuzzleType.SUBSTITUTION_KEY,
                "SYMBOL SUBSTITUTION CIPHER — TOKEN RECOVERY",
                "ENCODED TOKEN: $3CUR3-V@ULT-0P$",
                "KEY TABLE: A=@   E=3   S=$   O=0",
                new String[]{
                        "SECURE-VAULT-OPS",
                        "SECRET-VAULT-OPS",
                        "SERVER-VALUE-OPS"
                },
                0,
                "SUBSTITUTION DECODE: $=$->S, 3->E, @->A, 0->O TURNS '$3CUR3-V@ULT-0P$' INTO 'SECURE-VAULT-OPS'. SIMPLE CHARACTER SUBSTITUTION STILL PRESERVES WORD PATTERNS."
        ));

        // 4. SUBSTITUTION_KEY #2
        challenges.add(new CryptoChallenge(
                "CRYPTO_04",
                CryptoChallenge.PuzzleType.SUBSTITUTION_KEY,
                "ATBASH REVERSE-ALPHABET SUBSTITUTION",
                "ENCODED PASSPHRASE: EZFOG",
                "ATBASH KEY: A<->Z  E<->V  F<->U  G<->T  L<->O",
                new String[]{
                        "GUARD",
                        "PROXY",
                        "VAULT"
                },
                2,
                "ATBASH REFLECTION: E->V, Z->A, F->U, O->L, G->T RECOVERS 'VAULT'. ATBASH MAPS THE N-TH LETTER FROM THE START TO THE N-TH LETTER FROM THE END."
        ));

        // 5. ENCRYPTION_CONCEPT #1
        challenges.add(new CryptoChallenge(
                "CRYPTO_05",
                CryptoChallenge.PuzzleType.ENCRYPTION_CONCEPT,
                "APPLIED CRYPTOGRAPHY — ASYMMETRIC CONFIDENTIALITY",
                "YOU MUST SEND A CONFIDENTIAL REPORT TO ALICE OVER AN UNTRUSTED NETWORK WITHOUT PRE-SHARING ANY SECRET KEY.",
                "CHOOSE THE SECURE ASYMMETRIC KEY PROTOCOL",
                new String[]{
                        "ENCRYPT WITH ALICE PUBLIC KEY (SHE USES PRIVATE)",
                        "ENCRYPT WITH YOUR PRIVATE KEY (ANYONE CAN READ)",
                        "ATTACH SYMMETRIC AES KEY IN PLAINTEXT HEADER"
                },
                0,
                "ASYMMETRIC CONFIDENTIALITY: DATA ENCRYPTED WITH ALICE'S PUBLIC KEY CAN ONLY BE DECRYPTED BY ALICE'S MATCHING PRIVATE KEY, SOLVING KEY DISTRIBUTION."
        ));

        // 6. ENCRYPTION_CONCEPT #2
        challenges.add(new CryptoChallenge(
                "CRYPTO_06",
                CryptoChallenge.PuzzleType.ENCRYPTION_CONCEPT,
                "APPLIED CRYPTOGRAPHY — CREDENTIAL STORAGE",
                "HOW SHOULD THE DIGITAL VAULT AUTHENTICATION SERVICE STORE USER PASSWORDS INSIDE ITS DATABASE?",
                "SELECT THE DEFENSE THAT PREVENTS PLAINTEXT RECOVERY",
                new String[]{
                        "SALTED ONE-WAY HASH (ARGON2 / BCRYPT)",
                        "CAESAR SHIFT WITH STATIC GLOBAL OFFSET",
                        "REVERSIBLE AES WITH SHARED STATIC KEY"
                },
                0,
                "HASHING VS ENCRYPTION: PASSWORDS MUST BE HASHED ONE-WAY WITH A UNIQUE RANDOM SALT (ARGON2/BCRYPT) SO STOLEN DATABASE DUMPS CANNOT BE DECRYPTED."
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
        lastSelectedOptionIndex = -1;
        vaultUnlocked = false;
        completionBonus = 0;
        flawlessBonus = 0;
    }

    public void submitOption(int optionIndex) {
        if (state != State.INSPECTING) return;
        if (optionIndex < 0 || optionIndex > 2) return;

        CryptoChallenge challenge = getCurrentChallenge();
        lastSelectedOptionIndex = optionIndex;
        boolean correct = (optionIndex == challenge.getCorrectOptionIndex());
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
            state = State.SUMMARY;
            if (isPassed()) {
                vaultUnlocked = true;
                completionBonus = COMPLETION_BONUS_POINTS;
                if (incorrectCount == 0) {
                    flawlessBonus = FLAWLESS_BONUS_POINTS;
                }
                score = baseScore + completionBonus + flawlessBonus;
            } else {
                vaultUnlocked = false;
            }
        }
    }

    public boolean isPassed() {
        return baseScore >= PASS_SCORE_THRESHOLD;
    }

    public boolean isVaultUnlocked() {
        return vaultUnlocked;
    }

    public int getPercentageScore() {
        return Math.min(100, (int) Math.round(((double) baseScore / MAX_CHALLENGE_SCORE) * 100.0));
    }

    public CryptoChallenge getCurrentChallenge() {
        return challenges.get(currentIndex);
    }

    public List<CryptoChallenge> getChallenges() {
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
    public int getLastSelectedOptionIndex() { return lastSelectedOptionIndex; }
    public int getCompletionBonus() { return completionBonus; }
    public int getFlawlessBonus() { return flawlessBonus; }
}

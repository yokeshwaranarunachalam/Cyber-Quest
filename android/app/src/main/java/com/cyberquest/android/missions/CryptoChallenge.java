package com.cyberquest.android.missions;

import java.util.Arrays;

/**
 * Immutable data class representing one cryptography puzzle in Level 3 (Encryption Master).
 */
public class CryptoChallenge {
    public enum PuzzleType {
        CAESAR_SHIFT,
        SUBSTITUTION_KEY,
        ENCRYPTION_CONCEPT
    }

    private final String id;
    private final PuzzleType type;
    private final String promptHeader;
    private final String ciphertextOrScenario;
    private final String clueOrKey;
    private final String[] options;
    private final int correctOptionIndex;
    private final String explanation;

    public CryptoChallenge(String id,
                           PuzzleType type,
                           String promptHeader,
                           String ciphertextOrScenario,
                           String clueOrKey,
                           String[] options,
                           int correctOptionIndex,
                           String explanation) {
        if (options == null || options.length != 3) {
            throw new IllegalArgumentException("CryptoChallenge requires exactly 3 options.");
        }
        if (correctOptionIndex < 0 || correctOptionIndex > 2) {
            throw new IllegalArgumentException("correctOptionIndex must be 0, 1, or 2.");
        }
        this.id = id;
        this.type = type;
        this.promptHeader = promptHeader;
        this.ciphertextOrScenario = ciphertextOrScenario;
        this.clueOrKey = clueOrKey;
        this.options = Arrays.copyOf(options, 3);
        this.correctOptionIndex = correctOptionIndex;
        this.explanation = explanation;
    }

    public String getId() { return id; }
    public PuzzleType getType() { return type; }
    public String getPromptHeader() { return promptHeader; }
    public String getCiphertextOrScenario() { return ciphertextOrScenario; }
    public String getClueOrKey() { return clueOrKey; }
    public String[] getOptions() { return Arrays.copyOf(options, options.length); }
    public int getCorrectOptionIndex() { return correctOptionIndex; }
    public String getExplanation() { return explanation; }
}

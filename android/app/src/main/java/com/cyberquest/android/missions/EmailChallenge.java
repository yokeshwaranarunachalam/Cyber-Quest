package com.cyberquest.android.missions;

public class EmailChallenge {
    private final String id;
    private final String senderDisplay;
    private final String senderAddress;
    private final String subject;
    private final String attachmentOrLink;
    private final String body;
    private final boolean phishing;
    private final String explanation;

    public EmailChallenge(String id, String senderDisplay, String senderAddress, String subject,
                          String attachmentOrLink, String body, boolean phishing, String explanation) {
        this.id = id;
        this.senderDisplay = senderDisplay;
        this.senderAddress = senderAddress;
        this.subject = subject;
        this.attachmentOrLink = attachmentOrLink;
        this.body = body;
        this.phishing = phishing;
        this.explanation = explanation;
    }

    public String getId() { return id; }
    public String getSenderDisplay() { return senderDisplay; }
    public String getSenderAddress() { return senderAddress; }
    public String getSubject() { return subject; }
    public String getAttachmentOrLink() { return attachmentOrLink; }
    public String getBody() { return body; }
    public boolean isPhishing() { return phishing; }
    public String getExplanation() { return explanation; }
}

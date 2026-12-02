package com.cyberquest.android.missions;

public class NetworkPacketChallenge {
    private final String id;
    private final String sourceIp;
    private final String destinationIp;
    private final int port;
    private final String protocol;
    private final String activitySummary;
    private final boolean malicious;
    private final String explanation;

    public NetworkPacketChallenge(String id, String sourceIp, String destinationIp, int port,
                                  String protocol, String activitySummary, boolean malicious, String explanation) {
        this.id = id;
        this.sourceIp = sourceIp;
        this.destinationIp = destinationIp;
        this.port = port;
        this.protocol = protocol;
        this.activitySummary = activitySummary;
        this.malicious = malicious;
        this.explanation = explanation;
    }

    public String getId() { return id; }
    public String getSourceIp() { return sourceIp; }
    public String getDestinationIp() { return destinationIp; }
    public int getPort() { return port; }
    public String getProtocol() { return protocol; }
    public String getActivitySummary() { return activitySummary; }
    public boolean isMalicious() { return malicious; }
    public String getExplanation() { return explanation; }
}

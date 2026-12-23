package pt.henrique.bettermotds.ping;

public record VersionAdvice(boolean enabled, int minimumProtocol, int maximumProtocol, String message) {
    public boolean appliesTo(int clientProtocol) {
        return enabled && clientProtocol >= minimumProtocol && clientProtocol <= maximumProtocol;
    }
}

package io.refactor.hybridAuth.models;

import profile.AuthResult;

public record VelocityLoginDecision(
        Type type,
        AuthResult profile,
        String denyReason
) {
    public enum Type {
        ONLINE,
        OFFLINE,
        DENY
    }

    public static VelocityLoginDecision forceOnline(String username, Object statuses) {
        return new VelocityLoginDecision(Type.ONLINE, null, null);
    }

    public static VelocityLoginDecision forceOffline(AuthResult profile) {
        return new VelocityLoginDecision(Type.OFFLINE, profile, null);
    }

    public static VelocityLoginDecision deny(String denyReason) {
        return new VelocityLoginDecision(Type.DENY, null, denyReason);
    }
}

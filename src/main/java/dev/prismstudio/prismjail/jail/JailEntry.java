package dev.prismstudio.prismjail.jail;

import java.util.UUID;

public final class JailEntry {
    private final UUID uuid;
    private final String name;
    private final String reason;
    private final String jailedBy;
    private final long jailedAt;
    private final long expiresAt;

    public JailEntry(UUID uuid, String name, String reason, String jailedBy, long jailedAt, long expiresAt) {
        this.uuid = uuid;
        this.name = name;
        this.reason = reason;
        this.jailedBy = jailedBy;
        this.jailedAt = jailedAt;
        this.expiresAt = expiresAt;
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public String reason() {
        return reason;
    }

    public String jailedBy() {
        return jailedBy;
    }

    public long jailedAt() {
        return jailedAt;
    }

    public long expiresAt() {
        return expiresAt;
    }

    public long remaining(long now) {
        return Math.max(0L, expiresAt - now);
    }

    public boolean expired(long now) {
        return expiresAt <= now;
    }
}

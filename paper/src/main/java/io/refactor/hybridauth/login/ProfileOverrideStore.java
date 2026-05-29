package io.refactor.hybridauth.login;

import profile.AuthResult;

import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class ProfileOverrideStore {
    private final ConcurrentMap<String, AuthResult> profiles = new ConcurrentHashMap<>();

    public void put(AuthResult result) {
        profiles.put(key(result.username()), result);
    }

    public Optional<AuthResult> consume(String username) {
        return Optional.ofNullable(profiles.remove(key(username)));
    }

    private static String key(String username) {
        return username.toLowerCase(Locale.ROOT);
    }
}

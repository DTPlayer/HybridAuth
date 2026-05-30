package io.refactor.hybridauth.login;

import org.bukkit.plugin.java.JavaPlugin;
import profile.SessionProfileService;

import java.util.Set;

public interface LoginInjectorProvider {
    Set<String> supportedMinecraftVersions();

    LoginInjector create(
            JavaPlugin plugin,
            SessionProfileService profileService,
            ProfileOverrideStore profileOverrideStore
    );

    default boolean supports(String minecraftVersion) {
        return supportedMinecraftVersions().contains(minecraftVersion);
    }
}

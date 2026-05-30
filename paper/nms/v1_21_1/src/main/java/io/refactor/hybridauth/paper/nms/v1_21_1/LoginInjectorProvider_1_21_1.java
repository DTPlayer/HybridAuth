package io.refactor.hybridauth.paper.nms.v1_21_1;

import io.refactor.hybridauth.login.LoginInjector;
import io.refactor.hybridauth.login.LoginInjectorProvider;
import io.refactor.hybridauth.login.ProfileOverrideStore;
import org.bukkit.plugin.java.JavaPlugin;
import profile.SessionProfileService;

import java.util.Set;

public final class LoginInjectorProvider_1_21_1 implements LoginInjectorProvider {
    private static final Set<String> SUPPORTED_MINECRAFT_VERSIONS = Set.of(
            "1.21",
            "1.21.1",
            "1.21.2",
            "1.21.3"
    );

    @Override
    public Set<String> supportedMinecraftVersions() {
        return SUPPORTED_MINECRAFT_VERSIONS;
    }

    @Override
    public LoginInjector create(
            JavaPlugin plugin,
            SessionProfileService profileService,
            ProfileOverrideStore profileOverrideStore
    ) {
        return new LoginChannelInjector_1_21_1(plugin, profileService, profileOverrideStore);
    }
}

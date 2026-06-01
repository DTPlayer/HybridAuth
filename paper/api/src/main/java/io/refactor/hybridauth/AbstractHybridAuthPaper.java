package io.refactor.hybridauth;

import io.refactor.hybridauth.login.LoginInjector;
import io.refactor.hybridauth.login.LoginInjectorProvider;
import io.refactor.hybridauth.login.LoginProfileListener;
import io.refactor.hybridauth.login.ProfileOverrideStore;
import org.bukkit.plugin.java.JavaPlugin;
import profile.SessionProfileService;

import java.util.List;
import java.util.logging.Logger;

public abstract class AbstractHybridAuthPaper extends JavaPlugin {
    private static Logger logger;
    private LoginInjector loginInjector;

    public AbstractHybridAuthPaper() {
        logger = getLogger();
    }

    @Override
    public void onEnable() {
        logger.info("HybridAuth starting...");
        SessionProfileService profileService = new SessionProfileService();
        ProfileOverrideStore profileOverrideStore = new ProfileOverrideStore();
        getServer().getPluginManager().registerEvents(new LoginProfileListener(this, profileOverrideStore), this);

        try {
            loginInjector = createLoginInjector(profileService, profileOverrideStore);
            loginInjector.inject();
            logger.info("HybridAuth started!");
        } catch (Exception exception) {
            logger.severe("Failed to start login injector: " + exception.getMessage());

            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (loginInjector != null) {
            loginInjector.close();
            loginInjector = null;
        }
        logger.info("HybridAuth shutdown completed!");
    }

    protected abstract List<LoginInjectorProvider> loginInjectorProviders();

    private LoginInjector createLoginInjector(
            SessionProfileService profileService,
            ProfileOverrideStore profileOverrideStore
    ) {
        String minecraftVersion = getServer().getMinecraftVersion();

        for (LoginInjectorProvider provider : loginInjectorProviders()) {
            if (provider.supports(minecraftVersion)) {
                return provider.create(this, profileService, profileOverrideStore);
            }
        }

        throw new IllegalStateException("Unsupported Minecraft version: " + minecraftVersion);
    }
}

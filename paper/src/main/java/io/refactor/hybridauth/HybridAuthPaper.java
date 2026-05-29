package io.refactor.hybridauth;

import io.refactor.hybridauth.login.LoginChannelInjector;
import io.refactor.hybridauth.login.LoginProfileListener;
import io.refactor.hybridauth.login.ProfileOverrideStore;
import org.bukkit.plugin.java.JavaPlugin;
import profile.SessionProfileService;

import java.util.logging.Logger;

public final class HybridAuthPaper extends JavaPlugin {
    private static Logger logger;
    private LoginChannelInjector loginChannelInjector;

    public HybridAuthPaper() {
        logger = getLogger();
    }

    @Override
    public void onEnable() {
        logger.info("HybridAuth starting...");
        SessionProfileService profileService = new SessionProfileService();
        ProfileOverrideStore profileOverrideStore = new ProfileOverrideStore();
        loginChannelInjector = new LoginChannelInjector(this, profileService, profileOverrideStore);
        getServer().getPluginManager().registerEvents(new LoginProfileListener(this, profileOverrideStore), this);

        try {
            this.loginChannelInjector.inject();
            logger.info("HybridAuth started!");
        } catch (Exception exception) {
            logger.severe("Failed to inject login channel handler.");

            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (loginChannelInjector != null) {
            loginChannelInjector.close();
            loginChannelInjector = null;
        }
        logger.info("HybridAuth shutdown completed!");
    }
}

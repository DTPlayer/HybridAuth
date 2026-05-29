package io.refactor.hybridauth.login;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.plugin.java.JavaPlugin;
import profile.AuthResult;
import profile.TextureProperty;

public final class LoginProfileListener implements Listener {
    private final JavaPlugin plugin;
    private final ProfileOverrideStore profileOverrideStore;

    public LoginProfileListener(JavaPlugin plugin, ProfileOverrideStore profileOverrideStore) {
        this.plugin = plugin;
        this.profileOverrideStore = profileOverrideStore;
    }

    @EventHandler
    public void onAsyncPlayerPreLogin(AsyncPlayerPreLoginEvent event) {
        profileOverrideStore.consume(event.getName()).ifPresent(result -> {
            event.setPlayerProfile(createProfile(result));
            plugin.getLogger().info("Applied " + result.status() + " profile for "
                    + result.username() + ", textures=" + result.textures().size());
        });
    }

    private PlayerProfile createProfile(AuthResult result) {
        PlayerProfile profile = Bukkit.createProfileExact(result.uuid(), result.username());

        for (TextureProperty texture : result.textures()) {
            profile.setProperty(new ProfileProperty(texture.name(), texture.value(), texture.signature()));
        }

        return profile;
    }
}

package io.refactor.hybridAuth;

import com.google.inject.Inject;
import com.velocitypowered.api.event.EventTask;
import com.velocitypowered.api.event.player.GameProfileRequestEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PreLoginEvent;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.util.GameProfile;
import io.refactor.hybridAuth.models.VelocityLoginDecision;
import io.refactor.hybridAuth.services.VelocityLoginService;
import net.kyori.adventure.text.Component;
import org.bstats.velocity.Metrics;
import org.slf4j.Logger;
import profile.ProfileStore;

import java.io.IOException;
import java.nio.file.Path;

public class HybridAuth {

    private final ProxyServer server;
    private final Logger logger;
    private final Metrics.Factory metricsFactory;
    private final Path dataDirectory;
    private final VelocityLoginService loginService;
    private final ProfileStore profileStore;

    private HybridAuthConfig config;
    private static final int BSTATS_PLUGIN_ID = 12345;

    @Inject
    public HybridAuth(
            ProxyServer server,
            Logger logger,
            Metrics.Factory metricsFactory,
            @DataDirectory Path dataDirectory
    ) {
        this.server = server;
        this.logger = logger;
        this.metricsFactory = metricsFactory;
        this.dataDirectory = dataDirectory;
        this.loginService = new VelocityLoginService();
        this.profileStore = new ProfileStore();
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        logger.info("Starting plugin...");

        config = HybridAuthConfig.load(dataDirectory);

        if (config.isNewInstance()) {
            logger.info("HybridAuth uses bStats metrics. To disable it, set metrics.enabled=false in config.properties.");
        }

        if (config.isMetricsEnabled()) {
            metricsFactory.make(this, BSTATS_PLUGIN_ID);
        }

        logger.info("Plugin startup completed!");
    }

    @Subscribe
    public EventTask onPreLogin(PreLoginEvent event) {
        return EventTask.async(() -> {
            VelocityLoginDecision decision;

            try {
                decision = loginService.check(event.getUsername(), config);
            } catch (IOException | InterruptedException exception) {
                event.setResult(PreLoginEvent.PreLoginComponentResult.denied(
                        Component.text("Authentication servers are unavailable.")
                ));

                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }

                return;
            }

            switch (decision.type()) {
                case ONLINE -> event.setResult(PreLoginEvent.PreLoginComponentResult.forceOnlineMode());
                case OFFLINE -> {
                    profileStore.put(decision.profile());
                    event.setResult(PreLoginEvent.PreLoginComponentResult.forceOfflineMode());
                }
                case DENY -> event.setResult(PreLoginEvent.PreLoginComponentResult.denied(
                        Component.text(decision.denyReason())
                ));
            }
        });
    }

    @Subscribe
    public void onGameProfileRequest(GameProfileRequestEvent event) {
        profileStore.consume(event.getUsername()).ifPresent(result -> {
            event.setGameProfile(new GameProfile(
                    result.uuid(),
                    result.username(),
                    result.textures().stream()
                            .map(texture -> new GameProfile.Property(
                                    texture.name(),
                                    texture.value(),
                                    texture.signature()
                            ))
                            .toList()
            ));

            logger.info(
                    "Applied {} profile for {}, textures={}",
                    result.status(),
                    result.username(),
                    result.textures().size()
            );
        });
    }
}

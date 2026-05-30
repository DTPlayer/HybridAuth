package io.refactor.hybridauth.paper.nms.v1_21_4;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelPipeline;
import io.papermc.paper.network.ChannelInitializeListenerHolder;
import io.refactor.hybridauth.login.LoginInjector;
import io.refactor.hybridauth.login.ProfileOverrideStore;
import net.kyori.adventure.key.Key;
import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerConnectionListener;
import org.bukkit.plugin.java.JavaPlugin;
import profile.SessionProfileService;

import java.util.List;

public final class LoginChannelInjector_1_21_4 implements LoginInjector {
    private static final String HANDLER_NAME = "hybridauth_login_handler";
    private static final Key LISTENER_KEY = Key.key("hybridauth", "login_channel_injector");

    private final JavaPlugin plugin;
    private final SessionProfileService profileService;
    private final ProfileOverrideStore profileOverrideStore;

    public LoginChannelInjector_1_21_4(
            JavaPlugin plugin,
            SessionProfileService profileService,
            ProfileOverrideStore profileOverrideStore
    ) {
        this.plugin = plugin;
        this.profileService = profileService;
        this.profileOverrideStore = profileOverrideStore;
    }

    @Override
    public void inject() {
        ChannelInitializeListenerHolder.addListener(LISTENER_KEY, this::injectChannel);

        int injected = injectExistingConnections();
        plugin.getLogger().info("Login injector registered. Existing connections injected: " + injected);
    }

    @Override
    public void close() {
        ChannelInitializeListenerHolder.removeListener(LISTENER_KEY);
        removeFromExistingConnections();
    }

    private int injectExistingConnections() {
        MinecraftServer server = MinecraftServer.getServer();
        ServerConnectionListener listener = server.getConnection();
        List<Connection> connections = listener.getConnections();

        int injected = 0;
        for (Connection connection : connections) {
            if (injectChannel(connection.channel)) {
                injected++;
            }
        }

        return injected;
    }

    private void removeFromExistingConnections() {
        MinecraftServer server = MinecraftServer.getServer();
        ServerConnectionListener listener = server.getConnection();

        for (Connection connection : listener.getConnections()) {
            removeFromChannel(connection.channel);
        }
    }

    private boolean injectChannel(Channel channel) {
        if (channel == null) {
            return false;
        }

        if (!channel.eventLoop().inEventLoop()) {
            channel.eventLoop().execute(() -> injectChannel(channel));
            return false;
        }

        ChannelPipeline pipeline = channel.pipeline();

        if (pipeline.get(HANDLER_NAME) != null) {
            return false;
        }

        ChannelHandler packetHandler = pipeline.get("packet_handler");
        if (packetHandler == null) {
            plugin.getLogger().warning("packet_handler not found in pipeline: " + pipeline.names());
            return false;
        }

        pipeline.addBefore("packet_handler", HANDLER_NAME,
                new LoginPacketHandler_1_21_4(plugin, profileService, profileOverrideStore));
        return true;
    }

    private void removeFromChannel(Channel channel) {
        if (channel == null) {
            return;
        }

        if (!channel.eventLoop().inEventLoop()) {
            channel.eventLoop().execute(() -> removeFromChannel(channel));
            return;
        }

        ChannelPipeline pipeline = channel.pipeline();

        if (pipeline.get(HANDLER_NAME) != null) {
            pipeline.remove(HANDLER_NAME);
        }
    }
}

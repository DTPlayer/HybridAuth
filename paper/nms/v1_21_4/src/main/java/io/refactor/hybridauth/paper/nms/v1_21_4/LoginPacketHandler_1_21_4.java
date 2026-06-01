package io.refactor.hybridauth.paper.nms.v1_21_4;

import com.google.common.primitives.Ints;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.refactor.hybridauth.login.ProfileOverrideStore;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundChatSessionUpdatePacket;
import net.minecraft.network.protocol.login.ClientboundHelloPacket;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import net.minecraft.network.protocol.login.ServerboundKeyPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Crypt;
import net.minecraft.util.CryptException;
import org.bukkit.plugin.java.JavaPlugin;
import profile.AuthResult;
import profile.PremiumStatus;
import profile.SessionProfileService;

import javax.crypto.SecretKey;
import java.math.BigInteger;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.EnumSet;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

public final class LoginPacketHandler_1_21_4 extends ChannelDuplexHandler {

    private final JavaPlugin plugin;
    private final SessionProfileService profileService;
    private final ProfileOverrideStore profileOverrideStore;
    private ChallengeState challengeState;
    private AuthResult authResult;

    public LoginPacketHandler_1_21_4(
            JavaPlugin plugin,
            SessionProfileService profileService,
            ProfileOverrideStore profileOverrideStore
    ) {
        this.plugin = plugin;
        this.profileService = profileService;
        this.profileOverrideStore = profileOverrideStore;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object packet) throws Exception {
        if (packet instanceof ServerboundHelloPacket hello) {
            handleHello(ctx, hello);
            return;
        }

        if (packet instanceof ServerboundKeyPacket keyPacket && challengeState != null) {
            handleKey(ctx, keyPacket);
            return;
        }

        if (packet instanceof ServerboundChatSessionUpdatePacket && authResult != null
                && authResult.status() != PremiumStatus.PREMIUM) {
            plugin.getLogger().fine("Dropped chat session update for " + authResult.status()
                    + " player " + authResult.username());
            return;
        }

        super.channelRead(ctx, packet);
    }

    private void handleHello(ChannelHandlerContext ctx, ServerboundHelloPacket hello) {
        String username = hello.name();

        CompletableFuture
                .supplyAsync(() -> findProtectedStatuses(username))
                .whenComplete((statuses, throwable) -> ctx.channel().eventLoop().execute(() -> {
                    if (throwable != null) {
                        disconnect(ctx, "Authentication servers are unavailable.");
                        plugin.getLogger().warning("Failed to lookup protected profile for "
                                + username + ": " + throwable.getMessage());
                        return;
                    }

                    if (statuses.isEmpty()) {
                        AuthResult offlined = profileService.offline(username);
                        authResult = offlined;
                        profileOverrideStore.put(offlined);
                        plugin.getLogger().info("Offline login allowed for " + username + " (" + offlined.uuid() + ")");
                        ctx.fireChannelRead(hello);
                        return;
                    }

                    startChallenge(ctx, hello, statuses);
                }));
    }

    private EnumSet<PremiumStatus> findProtectedStatuses(String username) {
        try {
            return profileService.findProtectedStatuses(username);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void startChallenge(ChannelHandlerContext ctx, ServerboundHelloPacket hello, EnumSet<PremiumStatus> statuses) {
        MinecraftServer server = MinecraftServer.getServer();
        PublicKey publicKey = server.getKeyPair().getPublic();
        byte[] challenge = Ints.toByteArray(ThreadLocalRandom.current().nextInt());

        challengeState = new ChallengeState(hello, statuses, challenge);

        getConnection(ctx).send(new ClientboundHelloPacket("", publicKey.getEncoded(), challenge, true));
        plugin.getLogger().info("Protected login challenge sent for " + hello.name() + " via " + statuses);
    }

    private void handleKey(ChannelHandlerContext ctx, ServerboundKeyPacket keyPacket) {
        ChallengeState state = challengeState;
        challengeState = null;

        MinecraftServer server = MinecraftServer.getServer();
        PrivateKey privateKey = server.getKeyPair().getPrivate();

        if (!keyPacket.isChallengeValid(state.challenge(), privateKey)) {
            disconnect(ctx, "Invalid login challenge.");
            return;
        }

        String serverHash;
        try {
            SecretKey secretKey = keyPacket.getSecretKey(privateKey);
            serverHash = new BigInteger(Crypt.digestData("", server.getKeyPair().getPublic(), secretKey)).toString(16);
            getConnection(ctx).setEncryptionKey(secretKey);
        } catch (CryptException exception) {
            disconnect(ctx, "Protocol error.");
            plugin.getLogger().warning("Failed to complete login encryption: " + exception.getMessage());
            return;
        }

        CompletableFuture
                .supplyAsync(() -> verifyJoined(state.hello().name(), serverHash, state.statuses()))
                .whenComplete((result, throwable) -> ctx.channel().eventLoop().execute(() -> {
                    if (throwable != null) {
                        disconnect(ctx, "Failed to verify username.");
                        plugin.getLogger().warning("Failed to verify session for "
                                + state.hello().name() + ": " + throwable.getMessage());
                        return;
                    }

                    if (result.isEmpty()) {
                        disconnect(ctx, "Invalid session.");
                        plugin.getLogger().warning("Protected username " + state.hello().name()
                                + " tried to join without a valid session.");
                        return;
                    }

                    AuthResult authResult = result.get();
                    this.authResult = authResult;
                    profileOverrideStore.put(authResult);
                    plugin.getLogger().info(authResult.status() + " login verified for "
                            + authResult.username() + " (" + authResult.uuid() + "), textures="
                            + authResult.textures().size());
                    ctx.fireChannelRead(state.hello());
                }));
    }

    private Optional<AuthResult> verifyJoined(String username, String serverHash, EnumSet<PremiumStatus> statuses) {
        try {
            return profileService.verifyJoined(username, serverHash, statuses);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private Connection getConnection(ChannelHandlerContext ctx) {
        return (Connection) ctx.pipeline().get("packet_handler");
    }

    private void disconnect(ChannelHandlerContext ctx, String message) {
        getConnection(ctx).disconnect(Component.literal(message));
    }

    private record ChallengeState(
            ServerboundHelloPacket hello,
            EnumSet<PremiumStatus> statuses,
            byte[] challenge
    ) {}
}

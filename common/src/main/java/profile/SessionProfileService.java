package profile;

import com.google.gson.Gson;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public final class SessionProfileService {
    private static final URI MOJANG_PROFILE_ENDPOINT = URI.create("https://api.mojang.com/users/profiles/minecraft/");
    private static final URI MOJANG_HAS_JOINED_ENDPOINT = URI.create("https://sessionserver.mojang.com/session/minecraft/hasJoined");
    private static final URI ELY_PROFILE_ENDPOINT = URI.create("https://authserver.ely.by/api/users/profiles/minecraft/");
    private static final URI ELY_HAS_JOINED_ENDPOINT = URI.create("https://authserver.ely.by/session/hasJoined");
    private static final URI ELY_TEXTURES_SIGNED_ENDPOINT = URI.create("https://skinsystem.ely.by/textures/signed/");
    private static final URI ELY_PROFILE_TEXTURES_ENDPOINT = URI.create("https://skinsystem.ely.by/profile/");
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(4);

    private final HttpClient httpClient;
    private final Gson gson;

    public SessionProfileService() {
        this(HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build(), new Gson());
    }

    SessionProfileService(HttpClient httpClient, Gson gson) {
        this.httpClient = httpClient;
        this.gson = gson;
    }

    public EnumSet<PremiumStatus> findProtectedStatuses(String username) throws IOException, InterruptedException {
        EnumSet<PremiumStatus> statuses = EnumSet.noneOf(PremiumStatus.class);

        if (findProfile(MOJANG_PROFILE_ENDPOINT.resolve(encodePath(username))).isPresent()) {
            statuses.add(PremiumStatus.PREMIUM);
        }

        if (findProfile(ELY_PROFILE_ENDPOINT.resolve(encodePath(username))).isPresent()) {
            statuses.add(PremiumStatus.ELYBY);
        }

        return statuses;
    }

    public Optional<AuthResult> verifyJoined(String username, String serverHash, EnumSet<PremiumStatus> allowedStatuses)
            throws IOException, InterruptedException {
        if (allowedStatuses.contains(PremiumStatus.PREMIUM)) {
            Optional<AuthResult> result = hasJoined(MOJANG_HAS_JOINED_ENDPOINT, username, serverHash, PremiumStatus.PREMIUM, true);
            if (result.isPresent()) {
                return result;
            }
        }

        if (allowedStatuses.contains(PremiumStatus.ELYBY)) {
            Optional<AuthResult> result = hasJoined(ELY_HAS_JOINED_ENDPOINT, username, serverHash, PremiumStatus.ELYBY, false);
            if (result.isPresent()) {
                return result;
            }
        }

        return Optional.empty();
    }

    public AuthResult cracked(String username) {
        return new AuthResult(username, OfflineUuidUtil.offlineUuid(username), PremiumStatus.CRACKED, List.of());
    }

    private Optional<AuthResult> hasJoined(URI endpoint, String username, String serverHash, PremiumStatus status, boolean requestTextures)
            throws IOException, InterruptedException {
        URI uri = URI.create(endpoint
                + "?username=" + encodeQuery(username)
                + "&serverId=" + encodeQuery(serverHash)
                + (requestTextures ? "&unsigned=false" : ""));
        Optional<ProfileResponse> response = findProfile(uri);

        if (response.isEmpty()) {
            return Optional.empty();
        }

        ProfileResponse profile = response.get();
        List<TextureProperty> textures = switch (status) {
            case PREMIUM -> textureProperties(profile.properties());
            case ELYBY -> findElyTextures(profile.name());
            case CRACKED -> List.of();
        };

        return Optional.of(new AuthResult(profile.name(), parseUuid(profile.id()), status, textures));
    }

    private List<TextureProperty> findElyTextures(String username) throws IOException, InterruptedException {
        Optional<ProfileResponse> signedTextures = findProfile(ELY_TEXTURES_SIGNED_ENDPOINT.resolve(
                encodePath(username) + "?proxy=true"));
        if (signedTextures.isPresent()) {
            List<TextureProperty> textures = textureProperties(signedTextures.get().properties());
            if (!textures.isEmpty()) {
                return textures;
            }
        }

        Optional<ProfileResponse> profileTextures = findProfile(ELY_PROFILE_TEXTURES_ENDPOINT.resolve(
                encodePath(username) + "?unsigned=false"));
        return profileTextures
                .map(profileResponse -> textureProperties(profileResponse.properties()))
                .orElseGet(List::of);

    }

    private List<TextureProperty> textureProperties(List<TextureProperty> properties) {
        if (properties == null) {
            return List.of();
        }

        return properties.stream()
                .filter(property -> "textures".equals(property.name()))
                .toList();
    }

    private Optional<ProfileResponse> findProfile(URI uri) throws IOException, InterruptedException {
        HttpResponse<String> response = sendGet(uri);

        if (response.statusCode() == 204 || response.statusCode() == 404) {
            return Optional.empty();
        }

        requireSuccessful(response, uri);
        return Optional.of(gson.fromJson(response.body(), ProfileResponse.class));
    }

    private HttpResponse<String> sendGet(URI uri) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(REQUEST_TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();

        return httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private void requireSuccessful(HttpResponse<?> response, URI uri) throws IOException {
        int status = response.statusCode();
        if (status < 200 || status >= 300) {
            throw new IOException("Unexpected response " + status + " from " + uri);
        }
    }

    private static UUID parseUuid(String value) {
        String compact = value.replace("-", "").toLowerCase(Locale.ROOT);
        if (compact.length() != 32) {
            throw new IllegalArgumentException("Invalid UUID: " + value);
        }

        String dashed = compact.substring(0, 8)
                + "-"
                + compact.substring(8, 12)
                + "-"
                + compact.substring(12, 16)
                + "-"
                + compact.substring(16, 20)
                + "-"
                + compact.substring(20);

        return UUID.fromString(dashed);
    }

    private static String encodePath(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String encodeQuery(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private record ProfileResponse(
            String id,
            String name,
            List<TextureProperty> properties
    ) {}
}

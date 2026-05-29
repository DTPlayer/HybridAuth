package profile;

import java.util.List;
import java.util.UUID;

public record AuthResult(
        String username,
        UUID uuid,
        PremiumStatus status,
        List<TextureProperty> textures
) {}

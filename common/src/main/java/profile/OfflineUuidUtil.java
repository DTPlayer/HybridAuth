package profile;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class OfflineUuidUtil {
    public static UUID offlineUuid(String name) {
        return UUID.nameUUIDFromBytes(
                ("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8)
        );
    }
}

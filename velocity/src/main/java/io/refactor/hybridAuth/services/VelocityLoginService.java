package io.refactor.hybridAuth.services;

import io.refactor.hybridAuth.HybridAuthConfig;
import io.refactor.hybridAuth.models.VelocityLoginDecision;
import profile.PremiumStatus;
import profile.SessionProfileService;

import java.io.IOException;

public class VelocityLoginService {
    private final SessionProfileService profileService;

    public VelocityLoginService() {
        this.profileService = new SessionProfileService();
    }

    public VelocityLoginDecision check(String username, HybridAuthConfig config) throws IOException, InterruptedException {
        var statuses = profileService.findProtectedStatuses(username);

        if (statuses.contains(PremiumStatus.PREMIUM)) {
            return VelocityLoginDecision.forceOnline(username, statuses);
        }

        if (statuses.contains(PremiumStatus.ELYBY)) {
            return VelocityLoginDecision.forceOffline(profileService.offline(username));
        }

        if (config.isFullOfflineSupport()) {
            return VelocityLoginDecision.forceOffline(profileService.offline(username));
        }

        return VelocityLoginDecision.deny("This username is not registered.");
    }
}

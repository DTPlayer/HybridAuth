package io.refactor.hybridauth;

import io.refactor.hybridauth.login.LoginInjectorProvider;
import io.refactor.hybridauth.paper.nms.v1_21_1.LoginInjectorProvider_1_21_1;
import io.refactor.hybridauth.paper.nms.v1_21_4.LoginInjectorProvider_1_21_4;

import java.util.List;

public final class HybridAuthPaper extends AbstractHybridAuthPaper {
    private static final List<LoginInjectorProvider> LOGIN_INJECTOR_PROVIDERS = List.of(
            new LoginInjectorProvider_1_21_1(),
            new LoginInjectorProvider_1_21_4()
    );

    @Override
    protected List<LoginInjectorProvider> loginInjectorProviders() {
        return LOGIN_INJECTOR_PROVIDERS;
    }
}

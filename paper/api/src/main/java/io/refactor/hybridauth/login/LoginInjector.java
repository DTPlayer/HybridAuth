package io.refactor.hybridauth.login;

public interface LoginInjector extends AutoCloseable {
    void inject();

    @Override
    void close();
}

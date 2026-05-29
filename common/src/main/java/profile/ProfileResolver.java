package profile;

public interface ProfileResolver {
    AuthResult resolve(String username) throws Exception;
}

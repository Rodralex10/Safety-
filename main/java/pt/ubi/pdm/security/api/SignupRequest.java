package pt.ubi.pdm.security.api;

public class SignupRequest {
    private final String email;
    private final String password;

    public SignupRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }
}

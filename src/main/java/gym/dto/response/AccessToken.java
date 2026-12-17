package gym.dto.response;

public record AccessToken(String accessToken, String tokenType, long expiresIn) {
}

package gym.dto.request;

public record ChangePassword(
        long id,
        String newPassword) {
}

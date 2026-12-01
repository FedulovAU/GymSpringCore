package gym.dto.request;

public record ChangePassword(
        long userId,
        String newPassword) {
}

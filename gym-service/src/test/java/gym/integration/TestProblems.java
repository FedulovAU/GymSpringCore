package gym.integration;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.net.URI;

public final class TestProblems {
    public static final String TRACE_ID = "5130ce0d-9d30-47c3-9296-312f816c8792";
    private static final URI TYPE_BASE_URI = URI.create("http://localhost:8080/problems/");

    private TestProblems() {
    }

    public static ProblemDetail problem(HttpStatus status, String type, String title, String detail, String path) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(TYPE_BASE_URI.resolve(type));
        problem.setTitle(title);
        problem.setInstance(URI.create(path));
        problem.setProperty("traceId", TRACE_ID);
        return problem;
    }

    public static ProblemDetail validationFailed(String detail, String path) {
        return problem(HttpStatus.BAD_REQUEST, "validation-failed", "Validation Failed", detail, path);
    }

    public static ProblemDetail incorrectCurrentPassword(String path) {
        var title = "Incorrect Current Password";
        var detail = "Current password is incorrect.";
        return problem(HttpStatus.BAD_REQUEST, "incorrect-current-password", title, detail, path);
    }

    public static ProblemDetail authenticationRequired(String path) {
        var title = "Authentication Required";
        var detail = "A valid access token is required.";
        return problem(HttpStatus.UNAUTHORIZED, "authentication-required", title, detail, path);
    }

    public static ProblemDetail accessDenied(String path) {
        return problem(HttpStatus.FORBIDDEN, "access-denied", "Access Denied", "Access Denied", path);
    }

    public static ProblemDetail notProfileOwner(String path) {
        var detail = "Only the owner can change or delete this profile.";
        return problem(HttpStatus.FORBIDDEN, "not-profile-owner", "Not Profile Owner", detail, path);
    }

    public static ProblemDetail profileNotFound(String detail, String path) {
        return problem(HttpStatus.NOT_FOUND, "profile-not-found", "Profile Not Found", detail, path);
    }

    public static ProblemDetail trainingCannotBeScheduled(String detail, String path) {
        var title = "Training Cannot Be Scheduled";
        return problem(HttpStatus.CONFLICT, "training-cannot-be-scheduled", title, detail, path);
    }
}

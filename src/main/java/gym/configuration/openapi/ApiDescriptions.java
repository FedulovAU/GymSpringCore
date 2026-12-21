package gym.configuration.openapi;

public final class ApiDescriptions {
    public static final String FIRST_NAME = "User's first name. Letters only.";
    public static final String LAST_NAME = "User's last name. Letters only.";
    public static final String FIRST_OR_LAST_NAME = "User's first or last name. Letters only.";
    public static final String USERNAME = "String in a format '{firstname}_{lastname}_{postfix}', " +
            "where '_{postfix}' is optional, and postfix is positive integer.";

    public static final String ADDRESS = "User's residential address. Not blank when present.";

    public static final String TRAINING_DATE_TIME = "Local date and time, without a time zone.";
    public static final String FROM_DATE = "Training start date in ISO-8601 format (YYYY-MM-DD). " +
            "Inclusive. Must not be after `toDate`.";
    public static final String TO_DATE = "Training end date in ISO-8601 format (YYYY-MM-DD).";

    public static final String BIRTH_DATE = "User's date of birth in ISO-8601 format (YYYY-MM-DD).";

    public static final String PASSWORD = "Must be no less than 10 characters, contain at least one uppercase letter," +
            " one lowercase letter, one digit and one special character.";
    public static final String NEW_PASSWORD = PASSWORD + " Must be different from the old one.";
    public static final String CURRENT_PASSWORD = "User's current password.";

    public static final String TRAINING_ID = "References a training session.";
    public static final String TRAINEE_ID = "Must reference an active trainee.";
    public static final String TRAINER_ID = "Must reference an active trainer.";
    public static final String TRAINING_TYPE_ID = "References a category of the training session.";
    public static final String TRAINER_IDS = "Array of ids, that reference active trainers. Comma-separated.";

    public static final String TRAINING_TYPE = "Category of the training session.";
    public static final String TRAINING_TYPES = "List of training types.";
    public static final String TRAINING_NAME = "Training name, must be short and explicit.";
    public static final String TRAINING_DURATION = "Training duration in minutes.";

    public static final String TRAINEE = "Trainee who attends the training.";
    public static final String TRAINER = "Trainer who leads the training.";

    public static final String ASSIGNED_TRAINERS = "Null when the trainee is part of another response.";
    public static final String ASSIGNED_TRAINEES = "Null when the trainer is part of another response.";

    public static final String TRAINERS = "List of trainers.";
    public static final String TRAININGS = "List of trainings.";

    public static final String ACCESS_TOKEN = "JWT to send in the `Authorization` header.";
    public static final String TOKEN_TYPE = "Authentication scheme of the token.";
    public static final String EXPIRES_IN = "Token lifetime in seconds.";

    public static final String PROBLEM = "Error details, as defined by RFC 9457.";
    public static final String PROBLEM_TYPE = "URI that identifies the kind of error.";
    public static final String PROBLEM_TITLE = "Short summary of the kind of error.";
    public static final String PROBLEM_STATUS = "HTTP status code.";
    public static final String PROBLEM_DETAIL = "What went wrong. Lists all violations when validation fails.";
    public static final String PROBLEM_INSTANCE = "Path of the request that failed.";
    public static final String TRACE_ID = "Trace id of the request, from the `X-Request-Id` header or generated.";

    public static final String RESPONSE_BAD_REQUEST = "The request is malformed or fails validation.";
    public static final String RESPONSE_UNAUTHORIZED = "The token is missing, invalid, expired or revoked.";
    public static final String RESPONSE_FORBIDDEN_ROLE = "The token has the wrong role.";
    public static final String RESPONSE_FORBIDDEN_OWNER =
            "The token has the wrong role, or belongs to another profile.";
    public static final String RESPONSE_BAD_CREDENTIALS =
            "The username or password is wrong, or the user is inactive.";
    public static final String RESPONSE_TOO_MANY_LOGIN_ATTEMPTS =
            "The user is locked after too many wrong passwords. Try again later.";
    public static final String RESPONSE_REGISTRATION_CONFLICT =
            "Simultaneous registrations with the same name. Try again.";
    public static final String RESPONSE_TRAINEE_NOT_FOUND = "The trainee does not exist.";
    public static final String RESPONSE_BAD_REQUEST_OR_PASSWORD =
            "The request is malformed or fails validation, or the current password is incorrect.";
    public static final String RESPONSE_TRAINEE_OR_TRAINERS_NOT_FOUND =
            "The trainee or one of the trainers does not exist.";
    public static final String RESPONSE_TRAINER_NOT_FOUND = "The trainer does not exist.";
    public static final String RESPONSE_TRAINEE_OR_TRAINER_NOT_FOUND = "The trainee or trainer does not exist.";
    public static final String RESPONSE_TRAINING_CONFLICT = """
            The trainee or trainer is inactive, the trainer is not assigned to the trainee,
            or either of them already has a training at an overlapping time.""";

    public static final String OPERATION_LOG_IN = """
            Returns an access token. `expiresIn` is its lifetime in seconds.

            After ${security.max-failed-attempts} wrong passwords, each within ${security.attempt-window} of the
            previous one, all tokens of the user stop working and the user cannot log in for
            ${security.lock-duration}.""";

    public static final String OPERATION_LOG_OUT =
            "Stops all tokens of the user, so it logs the user out on every device. Any valid token works.";

    public static final String OPERATION_CREATE_TRAINEE = """
            Trainee automatically assigned a username that follows pattern: `FirstName_LastName`, 
            with a numeric suffix if it is taken (`John_Smith_1`).
            A random password is generated.
            The trainee must be at least ${validation.min-trainee-age} years old when `dateOfBirth` is present.""";

    public static final String OPERATION_GET_TRAINEE =
            "Returns the trainee with the assigned trainers. Any trainee token works.";

    public static final String OPERATION_UPDATE_TRAINEE = """
            Needs the token of this trainee. `dateOfBirth` and `address` keep their old values when omitted.
            The username does not change.

            The trainee must be at least ${validation.min-trainee-age} years old when `dateOfBirth` is present.""";

    public static final String OPERATION_DELETE_TRAINEE =
            "Needs the token of this trainee. Also deletes its trainings and trainer assignments.";

    public static final String OPERATION_CHANGE_TRAINEE_PASSWORD = """
            Needs the token of this trainee. All its tokens stop working, so log in again afterwards.

            The new password must be ${validation.password-min-length} to ${validation.password-max-length} characters
            long, contain an uppercase letter, a lowercase letter, a digit and a special character,
            and differ from the old one.""";

    public static final String OPERATION_UPDATE_ASSIGNED_TRAINERS = """
            Needs the token of this trainee. Replaces the assigned trainers with `trainerIds`.
            An empty list removes all trainers. Returns the updated trainee.""";

    public static final String OPERATION_SWITCH_TRAINEE_ACTIVE = """
            Needs the token of this trainee. Toggles the active flag.
            An inactive trainee cannot log in or get new trainings, and its tokens stop working.""";

    public static final String OPERATION_GET_TRAINEE_TRAININGS =
            "Any trainee token works. Only `traineeUsername` is required; other fields narrow the result.";

    public static final String OPERATION_CREATE_TRAINER = """
            The username is `FirstName_LastName`, with a numeric suffix if it is taken (`Anna_Lee_1`).
            A random password is generated, but only its hash is stored and the response does not contain it,
            so a newly registered user cannot log in yet.""";

    public static final String OPERATION_GET_TRAINER =
            "Returns the trainer with the trainees assigned to it. Any trainer token works.";

    public static final String OPERATION_UPDATE_TRAINER = """
            Needs the token of this trainer. `specialization` keeps its old value when omitted.
            The username does not change.""";

    public static final String OPERATION_CHANGE_TRAINER_PASSWORD = """
            Needs the token of this trainer. All its tokens stop working, so log in again afterwards.

            The new password must be ${validation.password-min-length} to ${validation.password-max-length} characters
            long, contain an uppercase letter, a lowercase letter, a digit and a special character,
            and differ from the old one.""";

    public static final String OPERATION_SWITCH_TRAINER_ACTIVE = """
            Needs the token of this trainer. Toggles the active flag. An inactive trainer cannot log in or get
            new trainings, is not listed as available, and its tokens stop working.""";

    public static final String OPERATION_GET_NOT_ASSIGNED_TRAINERS =
            "Returns the active trainers that are not assigned to the trainee. Any trainer token works.";

    public static final String OPERATION_GET_TRAINER_TRAININGS =
            "Any trainer token works. Only `trainerUsername` is required; other fields narrow the result.";

    public static final String OPERATION_ADD_TRAINING = """
            Any trainer token works. The training type is the trainer's specialization.

            The training must start at least ${validation.schedule-gap-minutes-min} minutes from now and last
            at least ${validation.training-duration-minutes-min} minutes.""";

    public static final String OPERATION_GET_TRAINING_TYPES = "Any trainee token works.";

    public static final String TRAINEE_EXAMPLE = """
            {"id": 1, "username": "John_Smith", "firstName": "John", "lastName": "Smith",
             "dateOfBirth": "1990-05-17", "address": "12 Oak St", "trainers": null}""";
    public static final String TRAINER_EXAMPLE = """
            {"id": 2, "username": "Anna_Lee", "firstName": "Anna", "lastName": "Lee",
             "specialization": "CROSSFIT", "trainees": null}""";
    public static final String TRAINEES_EXAMPLE = "[" + TRAINEE_EXAMPLE + "]";
    public static final String TRAINERS_EXAMPLE = "[" + TRAINER_EXAMPLE + "]";

    private ApiDescriptions() {
    }
}

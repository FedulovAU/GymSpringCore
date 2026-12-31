package gym.configuration.openapi.description;

public final class OperationDescriptions {
    public static final String LOG_IN = """
            Returns an access token. `expiresIn` is its lifetime in seconds.

            After ${security.max-failed-attempts} wrong passwords, each within ${security.attempt-window} of the
            previous one, all tokens of the user stop working and the user cannot log in for
            ${security.lock-duration}.""";

    public static final String CREATE_TRAINEE = """
            Trainee automatically assigned a username that follows pattern: `FirstName_LastName`,
            with a numeric suffix if it is taken (`John_Smith_1`).
            A random password is generated.
            The trainee must be at least ${validation.min-trainee-age} years old when `dateOfBirth` is present.""";

    public static final String UPDATE_TRAINEE = """
            Needs the token of this trainee. `dateOfBirth` and `address` keep their old values when omitted.
            The username does not change.

            The trainee must be at least ${validation.min-trainee-age} years old when `dateOfBirth` is present.""";

    public static final String CHANGE_TRAINEE_PASSWORD = """
            Needs the token of this trainee. All its tokens stop working, so log in again afterwards.

            The new password must be ${validation.password-min-length} to ${validation.password-max-length} characters
            long, contain an uppercase letter, a lowercase letter, a digit and a special character,
            and differ from the old one.""";

    public static final String UPDATE_ASSIGNED_TRAINERS = """
            Needs the token of this trainee. Replaces the assigned trainers with `trainerIds`.
            An empty list removes all trainers. Returns the updated trainee.""";

    public static final String SWITCH_TRAINEE_ACTIVE = """
            Needs the token of this trainee. Toggles the active flag.
            An inactive trainee cannot log in or get new trainings, and its tokens stop working.""";

    public static final String CREATE_TRAINER = """
            The username is `FirstName_LastName`, with a numeric suffix if it is taken (`Anna_Lee_1`).
            A random password is generated, but only its hash is stored and the response does not contain it,
            so a newly registered user cannot log in yet.""";

    public static final String UPDATE_TRAINER = """
            Needs the token of this trainer. `specialization` keeps its old value when omitted.
            The username does not change.""";

    public static final String CHANGE_TRAINER_PASSWORD = """
            Needs the token of this trainer. All its tokens stop working, so log in again afterwards.

            The new password must be ${validation.password-min-length} to ${validation.password-max-length} characters
            long, contain an uppercase letter, a lowercase letter, a digit and a special character,
            and differ from the old one.""";

    public static final String SWITCH_TRAINER_ACTIVE = """
            Needs the token of this trainer. Toggles the active flag. An inactive trainer cannot log in or get
            new trainings, is not listed as available, and its tokens stop working.""";

    public static final String ADD_TRAINING = """
            Any trainer token works. The training type is the trainer's specialization.

            The training must start at least ${validation.schedule-gap-minutes-min} minutes from now and last
            at least ${validation.training-duration-minutes-min} minutes.""";

    private OperationDescriptions() {
    }
}

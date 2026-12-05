package csc207.mcp.use_case.signup;

import csc207.mcp.entity.User;
import csc207.mcp.use_case.common.DataAccessException;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/** Validates registration, creates a User, saves it, then reports the confirmed result. */
public final class SignupInteractor implements SignupInputBoundary {
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    private final SignupDataAccessInterface dataAccess;
    private final SignupOutputBoundary presenter;
    private final PasswordHasher passwordHasher;
    private final Supplier<String> userIdGenerator;

    public SignupInteractor(SignupDataAccessInterface dataAccess, SignupOutputBoundary presenter,
                            PasswordHasher passwordHasher) {
        this(dataAccess, presenter, passwordHasher, () -> UUID.randomUUID().toString());
    }

    /** Injectable ID source makes the use case deterministic in tests. */
    public SignupInteractor(SignupDataAccessInterface dataAccess, SignupOutputBoundary presenter,
                            PasswordHasher passwordHasher, Supplier<String> userIdGenerator) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
        this.userIdGenerator = Objects.requireNonNull(userIdGenerator);
    }

    @Override
    public void execute(SignupInputData inputData) {
        SignupFailure validationFailure = validate(inputData);
        if (validationFailure != null) {
            presenter.prepareFailView(validationFailure);
            return;
        }
        // Normalize outer whitespace only; do not change case or alter passwords.
        String username = inputData.getUsername().strip();
        String email = inputData.getEmail().strip();
        User user;
        try {
            String passwordHash = passwordHasher.hash(inputData.getPassword());
            user = new User(userIdGenerator.get(), username, email, passwordHash);
        } catch (RuntimeException failure) {
            // Do not expose implementation errors or credential material to the UI.
            presenter.prepareFailView(SignupFailure.UNEXPECTED);
            return;
        }
        try {
            dataAccess.save(user);
        } catch (IllegalArgumentException conflict) {
            // The DAO must enforce uniqueness even if the earlier checks passed.
            presenter.prepareFailView(SignupFailure.ALREADY_REGISTERED);
            return;
        } catch (DataAccessException failure) {
            presenter.prepareFailView(SignupFailure.from(failure.kind()));
            return;
        } catch (IllegalStateException failure) {
            presenter.prepareFailView(SignupFailure.UNEXPECTED);
            return;
        }
        // Presentation errors must not be caught and mislabeled as storage failures.
        presenter.prepareSuccessView(new SignupOutputData(
                user.getUserId(), user.getUsername(), user.getEmail()));
    }

    private SignupFailure validate(SignupInputData input) {
        if (input == null || input.getUsername() == null || input.getUsername().isBlank()) {
            return SignupFailure.MISSING_USERNAME;
        }
        if (input.getEmail() == null || !EMAIL.matcher(input.getEmail().strip()).matches()) {
            return SignupFailure.INVALID_EMAIL;
        }
        if (input.getPassword() == null || input.getPassword().isBlank()) {
            return SignupFailure.MISSING_PASSWORD;
        }
        if (!input.getPassword().equals(input.getRepeatPassword())) {
            return SignupFailure.PASSWORDS_DO_NOT_MATCH;
        }
        return null;
    }
}

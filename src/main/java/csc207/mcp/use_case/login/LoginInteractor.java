package csc207.mcp.use_case.login;

import csc207.mcp.entity.User;
import csc207.mcp.use_case.common.DataAccessException;

/**
 * Authenticates users using the stored password hash.
 */
public class LoginInteractor implements LoginInputBoundary {
    private final LoginDataAccessInterface loginDataAccess;
    private final LoginOutputBoundary loginPresenter;
    private final PasswordVerifier passwordVerifier;

    public LoginInteractor(LoginDataAccessInterface loginDataAccess, LoginOutputBoundary loginPresenter,
                           PasswordVerifier passwordVerifier) {
        this.loginDataAccess = loginDataAccess;
        this.loginPresenter = loginPresenter;
        this.passwordVerifier = passwordVerifier;
    }
    @Override
    public void excute(LoginInputData data) {
        if (data.getIdentifier() == null || data.getIdentifier().isBlank()) {
            loginPresenter.prepareFailView(LoginFailure.MISSING_IDENTIFIER);
            return;
        }
        if (data.getPassword() == null || data.getPassword().isEmpty()) {
            loginPresenter.prepareFailView(LoginFailure.MISSING_PASSWORD);
            return;
        }
        User user;
        try {
            user = loginDataAccess.findByIdentifier(data.getIdentifier());
        } catch (DataAccessException e) {
            loginPresenter.prepareFailView(LoginFailure.from(e.kind()));
            return;
        }
        if(user == null) {
            loginPresenter.prepareFailView(LoginFailure.USER_NOT_FOUND);
        }
        else if(!passwordVerifier.matches(data.getPassword(), user.getPasswordHash())) {
            loginPresenter.prepareFailView(LoginFailure.WRONG_PASSWORD);
        }
        else {
            LoginOutputData outputData = new LoginOutputData(
                    user.getUserId(), user.getUsername(), user.getEmail());
            loginPresenter.prepareSuccessView(outputData);
        }
    }
}

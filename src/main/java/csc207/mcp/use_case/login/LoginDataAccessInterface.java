package csc207.mcp.use_case.login;

import csc207.mcp.entity.User;


/**
 * Data access boundary skeleton for Login.
 */
public interface LoginDataAccessInterface {
  /**
   * Finds the user whose username or email matches {@code identifier}.
   *
   * @param identifier the username or email the user typed
   * @return the matching user, or {@code null} if there is none
   */
  User findByIdentifier(String identifier);
}

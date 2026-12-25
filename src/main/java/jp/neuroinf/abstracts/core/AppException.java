package jp.neuroinf.abstracts.core;

import java.io.Serial;

import lombok.Getter;

/**
 * Tells why a request is refused or failed. The message is shown to the user, and the controllers turn the reason into
 * a status code, so that the services do not depend on HTTP.
 */
@Getter
public class AppException extends RuntimeException {

  public enum Reason {
    INVALID,
    LOGIN_REQUIRED,
    FORBIDDEN,
    NOT_FOUND,
    CONFLICT,
    TOO_MANY_REQUESTS,
    FAILED
  }

  public static final String MESSAGE_CONFLICT = "Someone else changed this in the meantime, so your changes were not saved. "
      + "Load the current version and try again.";

  @Serial
  private static final long serialVersionUID = 1L;

  private final Reason reason;

  public AppException(Reason reason, String message) {
    super(message);
    this.reason = reason;
  }

  public AppException(Reason reason, String message, Throwable cause) {
    super(message, cause);
    this.reason = reason;
  }

}

package jp.neuroinf.abstracts.core;

import java.time.ZonedDateTime;

import lombok.Data;

@Data
public class RestErrorResponseBody {

  public static final String MESSAGE_CONFLICT = "Someone else changed this in the meantime, so your changes were not saved. "
      + "Load the current version and try again.";

  private ZonedDateTime timestamp;
  private int code;
  private String message;
  private String path;
}

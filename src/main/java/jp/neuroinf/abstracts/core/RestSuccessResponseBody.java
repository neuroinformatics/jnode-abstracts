package jp.neuroinf.abstracts.core;

import lombok.Value;

@Value
public class RestSuccessResponseBody {

  public static final RestSuccessResponseBody SUCCESS = new RestSuccessResponseBody("success");

  private final String message;

}

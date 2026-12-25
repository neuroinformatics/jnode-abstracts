package jp.neuroinf.abstracts.controller;

import java.time.ZonedDateTime;

import org.hibernate.exception.SnapshotIsolationException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PessimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import jp.neuroinf.abstracts.core.RestErrorResponseBody;

@RestControllerAdvice
public class CustomControllerAdvice {

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ResponseEntity<RestErrorResponseBody> maxUploadSizeException(MaxUploadSizeExceededException e,
      HttpServletRequest request) {
    return errorResponse(HttpStatus.BAD_REQUEST, e.getMessage(), request);
  }

  /**
   * Two requests changed the same data at the same time, and this one was rolled back. Spring translates the exceptions
   * of the repositories, but neither those of the entity manager nor the one for the snapshot isolation of MariaDB 11.6
   * and later.
   */
  @ExceptionHandler({ConcurrencyFailureException.class, OptimisticLockException.class, PessimisticLockException.class,
      SnapshotIsolationException.class})
  public ResponseEntity<RestErrorResponseBody> concurrencyFailure(Exception e, HttpServletRequest request) {
    return errorResponse(HttpStatus.CONFLICT, RestErrorResponseBody.MESSAGE_CONFLICT, request);
  }

  private static ResponseEntity<RestErrorResponseBody> errorResponse(HttpStatus status, String message,
      HttpServletRequest request) {
    RestErrorResponseBody body = new RestErrorResponseBody();
    body.setTimestamp(ZonedDateTime.now());
    body.setCode(status.value());
    body.setMessage(message);
    body.setPath(request.getRequestURI());
    return new ResponseEntity<>(body, status);
  }
}

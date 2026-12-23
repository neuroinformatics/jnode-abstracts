package jp.neuroinf.abstracts.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import jp.neuroinf.abstracts.core.RestErrorResponseBody;

class CustomControllerAdviceTest {

  @Test
  void tooLargeUploadsAreAnsweredWithThePath() {
    ResponseEntity<RestErrorResponseBody> response = new CustomControllerAdvice().maxUploadSizeException(
        new MaxUploadSizeExceededException(1), new MockHttpServletRequest("POST", "/api/abstracts/uuid/figures"));
    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertEquals("/api/abstracts/uuid/figures", response.getBody().getPath());
  }

}

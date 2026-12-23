package jp.neuroinf.abstracts.utility;

import java.io.IOException;
import java.io.InputStream;
import java.util.HexFormat;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

public class ImageUtility {

  // the first bytes of JPEG, PNG, GIF87a and GIF89a files
  private static final List<String> SIGNATURES = List.of("ffd8ff", "89504e470d0a1a0a", "474946383761",
      "474946383961");
  private static final int MAX_SIGNATURE_LENGTH = 8;

  private ImageUtility() {
    throw new UnsupportedOperationException("Unsupported operation");
  }

  /**
   * Requires a JPEG, PNG or GIF image, told by the content of the file, as its declared type may be anything.
   */
  public static void requireImage(MultipartFile file) throws ResponseStatusException {
    final String head;
    try (InputStream inputStream = file.getInputStream()) {
      head = HexFormat.of().formatHex(inputStream.readNBytes(MAX_SIGNATURE_LENGTH));
    } catch (IOException e) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Failed to read the file", e);
    }
    if (SIGNATURES.stream().noneMatch(head::startsWith)) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only JPEG, PNG or GIF images are allowed");
    }
  }

}

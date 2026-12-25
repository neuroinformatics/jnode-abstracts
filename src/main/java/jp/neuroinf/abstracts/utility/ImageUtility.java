package jp.neuroinf.abstracts.utility;

import java.io.IOException;
import java.io.InputStream;
import java.util.HexFormat;
import java.util.List;

import org.springframework.core.io.InputStreamSource;

import jp.neuroinf.abstracts.core.AppException;
import jp.neuroinf.abstracts.core.AppException.Reason;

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
  public static void requireImage(InputStreamSource file) throws AppException {
    final String head;
    try (InputStream inputStream = file.getInputStream()) {
      head = HexFormat.of().formatHex(inputStream.readNBytes(MAX_SIGNATURE_LENGTH));
    } catch (IOException e) {
      throw new AppException(Reason.INVALID, "Failed to read the file", e);
    }
    if (SIGNATURES.stream().noneMatch(head::startsWith)) {
      throw new AppException(Reason.INVALID, "Only JPEG, PNG or GIF images are allowed");
    }
  }

}

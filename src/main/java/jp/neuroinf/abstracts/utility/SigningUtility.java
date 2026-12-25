package jp.neuroinf.abstracts.utility;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Signs messages with a secret key, which is also needed to verify them.
 */
public class SigningUtility {

  private static final String ALGORITHM = "HmacSHA256";

  private final SecretKeySpec key;

  public SigningUtility(byte[] key) {
    this.key = new SecretKeySpec(key, ALGORITHM);
  }

  public String sign(String message) {
    return StringUtility.b64encodeFromBytes(mac(message));
  }

  public boolean verify(String message, String signature) {
    try {
      return MessageDigest.isEqual(mac(message), StringUtility.b64decodeToBytes(signature));
    } catch (IllegalArgumentException e) {
      // not base64
      return false;
    }
  }

  private byte[] mac(String message) {
    try {
      final Mac mac = Mac.getInstance(ALGORITHM);
      mac.init(this.key);
      return mac.doFinal(StringUtility.toBytes(message));
    } catch (GeneralSecurityException e) {
      // every Java platform supports the algorithm
      throw new IllegalStateException(e);
    }
  }

}

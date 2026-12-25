package jp.neuroinf.abstracts.component;

import java.security.SecureRandom;
import java.util.Date;

import org.springframework.stereotype.Component;

import jp.neuroinf.abstracts.core.AppProperties;
import jp.neuroinf.abstracts.utility.SigningUtility;
import jp.neuroinf.abstracts.utility.StringUtility;

@Component
public class TimestampSigner {

  private static final String SEPARATOR = ":";
  private static final int MIN_KEY_LENGTH = 32;

  private final SigningUtility signingUtility;

  public TimestampSigner(AppProperties appProperties) {
    this.signingUtility = new SigningUtility(getKey(appProperties.getSigningKey()));
  }

  /**
   * Without a key in the settings, a random one is used until the application stops.
   */
  private static byte[] getKey(String signingKey) {
    if (signingKey == null || signingKey.isBlank()) {
      final byte[] key = new byte[MIN_KEY_LENGTH];
      new SecureRandom().nextBytes(key);
      return key;
    }
    if (signingKey.strip().length() < MIN_KEY_LENGTH) {
      throw new IllegalStateException(
          String.format("app.signing-key must have at least %d characters", MIN_KEY_LENGTH));
    }
    return StringUtility.toBytes(signingKey.strip());
  }

  public String sign(String message) {
    String value = String.format("%s%s%d", message, SEPARATOR, now());
    return StringUtility.b64encode(String.format("%s%s%s", value, SEPARATOR, this.signingUtility.sign(value)));
  }

  public String unSign(String token, long duration) {
    String signedValue;
    try {
      signedValue = StringUtility.b64decode(token);
    } catch (IllegalArgumentException e) {
      // not base64, e.g. a link broken in a mail
      return null;
    }
    String[] valueSignature = StringUtility.rSplit(SEPARATOR, signedValue);
    if (valueSignature.length != 2) {
      return null;
    }
    if (!this.signingUtility.verify(valueSignature[0], valueSignature[1])) {
      return null;
    }
    String[] messageTimestamp = StringUtility.rSplit(SEPARATOR, valueSignature[0]);
    if (messageTimestamp.length != 2) {
      return null;
    }
    try {
      long now = now();
      long maxAge = Long.parseLong(messageTimestamp[1]) + duration;
      if (now > maxAge) {
        return null;
      }
    } catch (NumberFormatException e) {
      return null;
    }
    return messageTimestamp[0];
  }

  private static long now() {
    return new Date().getTime() / 1000;
  }

}

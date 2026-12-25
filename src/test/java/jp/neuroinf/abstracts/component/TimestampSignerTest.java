package jp.neuroinf.abstracts.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import jp.neuroinf.abstracts.core.AppProperties;
import jp.neuroinf.abstracts.utility.StringUtility;

class TimestampSignerTest {

  private static final String KEY = "0123456789abcdef0123456789abcdef";

  private static TimestampSigner createSigner(String key) {
    AppProperties appProperties = new AppProperties();
    appProperties.setSigningKey(key);
    return new TimestampSigner(appProperties);
  }

  @Test
  void signedMessageIsRestored() {
    TimestampSigner signer = createSigner("");
    assertEquals("user@example.com", signer.unSign(signer.sign("user@example.com"), 60));
    // the separator may also appear in the message
    assertEquals("a:b", signer.unSign(signer.sign("a:b"), 60));
  }

  @Test
  void expiredTokenIsRejected() {
    TimestampSigner signer = createSigner("");
    assertNull(signer.unSign(signer.sign("user@example.com"), -1));
  }

  @Test
  void tamperedOrForeignTokensAreRejected() {
    TimestampSigner signer = createSigner("");
    String token = signer.sign("user@example.com");
    String decoded = StringUtility.b64decode(token);
    String tampered = StringUtility.b64encode(decoded.replace("user@", "admin@"));
    assertNull(signer.unSign(tampered, 60));
    // without a key in the settings, tokens of another instance (e.g. before a restart) do not verify
    assertNull(createSigner("").unSign(token, 60));
  }

  @Test
  void malformedTokensAreRejected() {
    TimestampSigner signer = createSigner("");
    assertNull(signer.unSign(StringUtility.b64encode("no separator"), 60));
    assertNull(signer.unSign("not base64!", 60));
  }

  @Test
  void tokensStayValidWithTheKeyOfTheSettings() {
    String token = createSigner(KEY).sign("user@example.com");
    assertEquals("user@example.com", createSigner(KEY).unSign(token, 60));
    assertNull(createSigner(KEY.replace('0', '1')).unSign(token, 60));
  }

  @Test
  void shortKeyIsRefused() {
    assertThrows(IllegalStateException.class, () -> createSigner(KEY.substring(1)));
  }

}

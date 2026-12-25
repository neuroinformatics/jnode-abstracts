package jp.neuroinf.abstracts.utility;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SigningUtilityTest {

  @Test
  void signatureVerifiesOnlyTheSignedMessage() {
    SigningUtility signer = new SigningUtility(StringUtility.toBytes("key"));
    String signature = signer.sign("message");
    assertTrue(signer.verify("message", signature));
    assertFalse(signer.verify("massage", signature));
    assertFalse(signer.verify("message", "not base64!"));
    // a signature by another key does not verify
    assertFalse(new SigningUtility(StringUtility.toBytes("other key")).verify("message", signature));
  }

}

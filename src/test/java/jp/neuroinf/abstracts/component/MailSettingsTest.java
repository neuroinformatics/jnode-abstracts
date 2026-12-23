package jp.neuroinf.abstracts.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.TestPropertySource;

import jp.neuroinf.abstracts.support.IntegrationTest;

/**
 * The mail sender uses the SMTP server of the spring.mail settings.
 */
@IntegrationTest
@TestPropertySource(properties = {
    "spring.mail.host=smtp.example.com",
    "spring.mail.port=587",
    "spring.mail.username=abstracts",
    "spring.mail.properties.mail.smtp.starttls.enable=true",
})
class MailSettingsTest {

  @Autowired
  private JavaMailSender javaMailSender;

  @Test
  void mailSenderUsesTheMailSettings() {
    JavaMailSenderImpl sender = assertInstanceOf(JavaMailSenderImpl.class, this.javaMailSender);
    assertEquals("smtp.example.com", sender.getHost());
    assertEquals(587, sender.getPort());
    assertEquals("abstracts", sender.getUsername());
    assertEquals("true", sender.getJavaMailProperties().getProperty("mail.smtp.starttls.enable"));
  }

}

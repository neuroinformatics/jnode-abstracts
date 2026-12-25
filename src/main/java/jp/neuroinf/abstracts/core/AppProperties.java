package jp.neuroinf.abstracts.core;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Data;
import lombok.ToString;

@Component
@ConfigurationProperties("app")
@Data
public class AppProperties {

  @Value("${app.url:http://localhost:8080}")
  private String url;

  // no default, as whoever registered a default address would become an admin
  @Value("${app.admins:}")
  private List<String> admins;

  // only site admins can log in, so that everyone else just reads the published information
  @Value("${app.read-only:false}")
  private Boolean readOnly;

  // signs the links in mails, a random key by default, which makes them invalid when the application restarts
  @ToString.Exclude
  @Value("${app.signing-key:}")
  private String signingKey;

  @Value("${app.path.banners:./banners}")
  private String pathBanners;

  @Value("${app.path.figures:./figures}")
  private String pathFigures;

  // off by default, as the log would hold the passwords and links in the mails
  @Value("${app.mail.mock:false}")
  private Boolean mailMock;

  @Value("${app.mail.from.address:abstracts@example.com}")
  private String mailFromAddress;

  @Value("${app.mail.from.name:The J-Node Abstract System}")
  private String mailFromName;

}

package jp.neuroinf.abstracts.controller;

import static jp.neuroinf.abstracts.support.TestData.login;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import jp.neuroinf.abstracts.component.MailLimiter;
import jp.neuroinf.abstracts.component.TimestampSigner;
import jp.neuroinf.abstracts.entity.Account;
import jp.neuroinf.abstracts.repository.AccountRepository;
import jp.neuroinf.abstracts.support.IntegrationTest;
import jp.neuroinf.abstracts.support.TestData;

@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class UsersApiTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private TestData testData;

  @Autowired
  private AccountRepository accountRepository;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Autowired
  private TimestampSigner timestampSigner;

  private boolean hasPassword(Account account, String password) {
    return this.passwordEncoder.matches(password,
        this.accountRepository.findFirstByUuid(account.getUuid()).getPassword());
  }

  @Test
  void currentUser() throws Exception {
    Account account = this.testData.account("user@example.com");
    Account admin = this.testData.admin();
    this.mockMvc.perform(get("/api/users/current"))
        .andExpect(status().isUnauthorized());
    this.mockMvc.perform(get("/api/users/current").with(login(account)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.mail").value("user@example.com"))
        .andExpect(jsonPath("$.isAdmin").value(false))
        .andExpect(jsonPath("$.password").doesNotExist());
    this.mockMvc.perform(get("/api/users/current").with(login(admin)))
        .andExpect(jsonPath("$.isAdmin").value(true));
  }

  @Test
  void existsRequiresLogin() throws Exception {
    Account account = this.testData.account("user@example.com");
    this.mockMvc.perform(get("/api/users/exists").param("email", "user@example.com"))
        .andExpect(status().isUnauthorized());
    this.mockMvc.perform(get("/api/users/exists").param("email", "user@example.com").with(login(account)))
        .andExpect(status().isOk());
    this.mockMvc.perform(get("/api/users/exists").param("email", "nobody@example.com").with(login(account)))
        .andExpect(status().isNotFound());
  }

  private String requestResetToken(String email, CapturedOutput output) throws Exception {
    int offset = output.getOut().length();
    this.mockMvc.perform(post("/api/users/password/reset/request").param("email", email).with(csrf()))
        .andExpect(status().isOk());
    Matcher matcher = Pattern.compile("/resetpassword\\?token=(\\S+)").matcher(output.getOut().substring(offset));
    assertTrue(matcher.find(), "no reset link mailed");
    return matcher.group(1);
  }

  @Test
  void passwordResetRequestAnswersTheSameForUnknownAddresses(CapturedOutput output) throws Exception {
    this.mockMvc.perform(post("/api/users/password/reset/request").param("email", "nobody@example.com")
        .with(csrf()))
        .andExpect(status().isOk());
    assertFalse(output.getOut().contains("Request to reset password"));
  }

  @Test
  void passwordResetMailsAreLimited(CapturedOutput output) throws Exception {
    this.testData.account("user@example.com");
    for (int i = 0; i < MailLimiter.MAX_MAILS; i++) {
      requestResetToken("user@example.com", output);
    }
    // the answer does not tell about the limit
    int offset = output.getOut().length();
    this.mockMvc.perform(post("/api/users/password/reset/request").param("email", "user@example.com").with(csrf()))
        .andExpect(status().isOk());
    assertFalse(output.getOut().substring(offset).contains("/resetpassword?token="));
  }

  @Test
  void passwordResetSetsTheChosenPasswordOnce(CapturedOutput output) throws Exception {
    Account account = this.testData.account("user@example.com");
    String token = requestResetToken("user@example.com", output);
    this.mockMvc.perform(post("/api/users/password/reset").param("token", token).param("newPassword", "short")
        .with(csrf()))
        .andExpect(status().isBadRequest());
    this.mockMvc.perform(post("/api/users/password/reset").param("token", token)
        .param("newPassword", "new-password-123").with(csrf()))
        .andExpect(status().isOk());
    assertTrue(hasPassword(account, "new-password-123"));
    // the token is bound to the old password
    this.mockMvc.perform(post("/api/users/password/reset").param("token", token)
        .param("newPassword", "other-password-456").with(csrf()))
        .andExpect(status().isBadRequest());
    assertTrue(hasPassword(account, "new-password-123"));
  }

  @Test
  void passwordResetRejectsInvalidTokens() throws Exception {
    this.testData.account("user@example.com");
    for (String token : new String[]{"not a token", this.timestampSigner.sign("user@example.com"),
        this.timestampSigner.sign("user@example.com:forged"), this.timestampSigner.sign("nobody@example.com:x")}) {
      this.mockMvc.perform(post("/api/users/password/reset").param("token", token)
          .param("newPassword", "new-password-123").with(csrf()))
          .andExpect(status().isBadRequest());
    }
  }

  @Test
  void passwordChangesEndOtherSessions() throws Exception {
    Account account = this.testData.account("user@example.com");
    Account admin = this.testData.admin();
    // a session that logged in with the current password
    RequestPostProcessor oldSession = login(account);
    MvcResult result = this.mockMvc.perform(put("/api/users/{uuid}/password", account.getUuid())
        .param("oldPassword", "password").param("newPassword", "new-password-123")
        .with(login(account)).with(csrf()))
        .andExpect(status().isOk())
        .andReturn();
    this.mockMvc.perform(get("/api/users/current").with(oldSession))
        .andExpect(status().isUnauthorized());
    // the session that changed the password goes on
    MockHttpSession session = (MockHttpSession) result.getRequest().getSession();
    this.mockMvc.perform(get("/api/users/current").session(session))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.mail").value("user@example.com"));
    // also when an admin sets the password
    RequestPostProcessor userSession = login(this.accountRepository.findFirstByUuid(account.getUuid()));
    this.mockMvc.perform(put("/api/users/{uuid}/password", account.getUuid())
        .param("oldPassword", "").param("newPassword", "admin-set-123")
        .with(login(admin)).with(csrf()))
        .andExpect(status().isOk());
    this.mockMvc.perform(get("/api/users/current").with(userSession))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void changeOwnPassword() throws Exception {
    Account account = this.testData.account("user@example.com");
    this.mockMvc.perform(put("/api/users/{uuid}/password", account.getUuid())
        .param("oldPassword", "wrong").param("newPassword", "new-password-123")
        .with(login(account)).with(csrf()))
        .andExpect(status().isBadRequest());
    this.mockMvc.perform(put("/api/users/{uuid}/password", account.getUuid())
        .param("oldPassword", "password").param("newPassword", "short")
        .with(login(account)).with(csrf()))
        .andExpect(status().isBadRequest());
    this.mockMvc.perform(put("/api/users/{uuid}/password", account.getUuid())
        .param("oldPassword", "password").param("newPassword", "new-password-123")
        .with(login(account)).with(csrf()))
        .andExpect(status().isOk());
    assertTrue(hasPassword(account, "new-password-123"));
  }

  @Test
  void passwordOfOthersIsChangedByAdminsOnly() throws Exception {
    Account account = this.testData.account("user@example.com");
    Account other = this.testData.account("other@example.com");
    Account admin = this.testData.admin();
    this.mockMvc.perform(put("/api/users/{uuid}/password", other.getUuid())
        .param("oldPassword", "password").param("newPassword", "new-password-123")
        .with(login(account)).with(csrf()))
        .andExpect(status().isForbidden());
    // admins need not know the old password
    this.mockMvc.perform(put("/api/users/{uuid}/password", other.getUuid())
        .param("oldPassword", "").param("newPassword", "new-password-123")
        .with(login(admin)).with(csrf()))
        .andExpect(status().isOk());
    assertTrue(hasPassword(other, "new-password-123"));
    this.mockMvc.perform(put("/api/users/{uuid}/password", other.getUuid())
        .param("oldPassword", "password").param("newPassword", "new-password-123").with(csrf()))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void changeOwnEmail(CapturedOutput output) throws Exception {
    Account account = this.testData.account("user@example.com");
    this.testData.account("taken@example.com");
    this.mockMvc.perform(put("/api/users/{uuid}/email", account.getUuid())
        .param("email", "new@example.com").param("password", "wrong")
        .with(login(account)).with(csrf()))
        .andExpect(status().isBadRequest());
    this.mockMvc.perform(put("/api/users/{uuid}/email", account.getUuid())
        .param("email", "not an email").param("password", "password")
        .with(login(account)).with(csrf()))
        .andExpect(status().isBadRequest());
    this.mockMvc.perform(put("/api/users/{uuid}/email", account.getUuid())
        .param("email", "taken@example.com").param("password", "password")
        .with(login(account)).with(csrf()))
        .andExpect(status().isBadRequest())
        .andExpect(status().reason(containsString("already taken")));
    this.mockMvc.perform(put("/api/users/{uuid}/email", account.getUuid())
        .param("email", "new@example.com").param("password", "password")
        .with(login(account)).with(csrf()))
        .andExpect(status().isOk());
    // the address is changed by the link sent to it
    assertEquals("user@example.com", mailOf(account));
    assertTrue(output.getOut().contains("To: new@example.com"));
    String token = confirmationToken(output);
    confirmEmail(token).andExpect(status().isOk());
    assertEquals("new@example.com", mailOf(account));
    // only once
    confirmEmail(token).andExpect(status().isBadRequest());
  }

  private String mailOf(Account account) {
    return this.accountRepository.findFirstByUuid(account.getUuid()).getMail();
  }

  private static String confirmationToken(CapturedOutput output) {
    Matcher matcher = Pattern.compile("/confirmemail\\?token=(\\S+)").matcher(output.getOut());
    assertTrue(matcher.find(), "no confirmation link mailed");
    return URLDecoder.decode(matcher.group(1), StandardCharsets.UTF_8);
  }

  private ResultActions confirmEmail(String token) throws Exception {
    return this.mockMvc.perform(post("/api/users/email/confirm").param("token", token).with(csrf()));
  }

  @Test
  void emailConfirmationChecksTheAccountAgain(CapturedOutput output) throws Exception {
    Account account = this.testData.account("user@example.com");
    this.mockMvc.perform(put("/api/users/{uuid}/email", account.getUuid())
        .param("email", "new@example.com").param("password", "password")
        .with(login(account)).with(csrf()))
        .andExpect(status().isOk());
    String token = confirmationToken(output);
    // tokens are for a single purpose
    confirmEmail("not a token").andExpect(status().isBadRequest());
    confirmEmail(requestResetToken("user@example.com", output)).andExpect(status().isBadRequest());
    this.mockMvc.perform(post("/api/users/password/reset").param("token", token)
        .param("newPassword", "new-password-123").with(csrf()))
        .andExpect(status().isBadRequest());
    account.setIsActive(false);
    this.accountRepository.saveAndFlush(account);
    confirmEmail(token).andExpect(status().isBadRequest());
    account.setIsActive(true);
    this.accountRepository.saveAndFlush(account);
    // taken since the link was sent
    this.testData.account("new@example.com");
    confirmEmail(token).andExpect(status().isBadRequest())
        .andExpect(status().reason(containsString("already taken")));
    assertEquals("user@example.com", mailOf(account));
  }

  @Test
  void confirmationMailsAreLimited() throws Exception {
    Account account = this.testData.account("user@example.com");
    for (int i = 0; i <= MailLimiter.MAX_MAILS; i++) {
      this.mockMvc.perform(put("/api/users/{uuid}/email", account.getUuid())
          .param("email", "new" + i + "@example.com").param("password", "password")
          .with(login(account)).with(csrf()))
          .andExpect(i < MailLimiter.MAX_MAILS ? status().isOk() : status().isTooManyRequests());
    }
  }

  @Test
  void emailOfOthersIsChangedByAdminsOnly() throws Exception {
    Account account = this.testData.account("user@example.com");
    Account other = this.testData.account("other@example.com");
    this.mockMvc.perform(put("/api/users/{uuid}/email", other.getUuid())
        .param("email", "new@example.com").param("password", "password")
        .with(login(account)).with(csrf()))
        .andExpect(status().isForbidden());
    // at once, as the admin may not have access to the address
    this.mockMvc.perform(put("/api/users/{uuid}/email", other.getUuid())
        .param("email", "new@example.com").param("password", "")
        .with(login(this.testData.admin())).with(csrf()))
        .andExpect(status().isOk());
    assertEquals("new@example.com", mailOf(other));
  }

  @Test
  void adminAddressesCannotBeTakenByChangingTheEmail() throws Exception {
    // no account has the admin address yet
    Account account = this.testData.account("user@example.com");
    for (String email : new String[]{TestData.ADMIN_MAIL, TestData.ADMIN_MAIL.toUpperCase()}) {
      this.mockMvc.perform(put("/api/users/{uuid}/email", account.getUuid())
          .param("email", email).param("password", "password")
          .with(login(account)).with(csrf()))
          .andExpect(status().isBadRequest());
    }
    this.mockMvc.perform(get("/api/users/current").with(login(account)))
        .andExpect(jsonPath("$.mail").value("user@example.com"))
        .andExpect(jsonPath("$.isAdmin").value(false));
  }

}

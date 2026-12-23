package jp.neuroinf.abstracts.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import jakarta.transaction.Transactional;
import jp.neuroinf.abstracts.component.EmailTemplateSender;
import jp.neuroinf.abstracts.component.MailLimiter;
import jp.neuroinf.abstracts.component.TimestampSigner;
import jp.neuroinf.abstracts.core.AccountDetails;
import jp.neuroinf.abstracts.core.AppProperties;
import jp.neuroinf.abstracts.core.LoginRestrictedException;
import jp.neuroinf.abstracts.core.RestSuccessResponseBody;
import jp.neuroinf.abstracts.dto.AccountDto;
import jp.neuroinf.abstracts.entity.Account;
import jp.neuroinf.abstracts.form.UsersChangeEmailForm;
import jp.neuroinf.abstracts.form.UsersChangePasswordForm;
import jp.neuroinf.abstracts.form.UsersConfirmEmailForm;
import jp.neuroinf.abstracts.form.UsersCreateForm;
import jp.neuroinf.abstracts.form.UsersExistsForm;
import jp.neuroinf.abstracts.form.UsersRequestPasswordResetForm;
import jp.neuroinf.abstracts.form.UsersResetPasswordForm;
import jp.neuroinf.abstracts.form.UsersUpdateForm;
import jp.neuroinf.abstracts.repository.AccountRepository;
import jp.neuroinf.abstracts.utility.PasswordGenerator;
import jp.neuroinf.abstracts.utility.StringUtility;
import jp.neuroinf.abstracts.utility.PasswordGenerator.PasswordGeneratorBuilder;

@Service
public class AccountService implements UserDetailsService {

  private static final Logger LOGGER = LoggerFactory.getLogger(AccountService.class);

  private static final String RESPONSE_MESSAGE_MAIL_TAKEN = "This email is already taken. Try another email.";
  private static final String RESPONSE_MESSAGE_INVALID_TOKEN = "Token is invalid or already expired";
  private static final String RESET_TOKEN_SEPARATOR = ":";
  private static final long RESET_TOKEN_DURATION_SECONDS = 86400; // 24 hours
  // tells the tokens from those to reset passwords
  private static final String EMAIL_TOKEN_PREFIX = "change-email";
  private static final String EMAIL_TOKEN_SEPARATOR = ":";
  private static final long EMAIL_TOKEN_DURATION_SECONDS = 86400; // 24 hours

  private final AccountRepository accountRepository;
  private final PasswordEncoder passwordEncoder;
  private final TimestampSigner timestampSigner;
  private final EmailTemplateSender emailTemplateSender;
  private final MailLimiter mailLimiter;
  private final TaskExecutor taskExecutor;
  private final PermissionService permissionService;
  private final AppProperties appProperties;

  public AccountService(
      AccountRepository accountRepository,
      PasswordEncoder passwordEncoder,
      TimestampSigner timestampSigner,
      EmailTemplateSender emailTemplateSender,
      MailLimiter mailLimiter,
      @Qualifier("applicationTaskExecutor") TaskExecutor taskExecutor,
      PermissionService permissionService,
      AppProperties appProperties) {
    this.accountRepository = accountRepository;
    this.passwordEncoder = passwordEncoder;
    this.timestampSigner = timestampSigner;
    this.emailTemplateSender = emailTemplateSender;
    this.mailLimiter = mailLimiter;
    this.taskExecutor = taskExecutor;
    this.permissionService = permissionService;
    this.appProperties = appProperties;
  }

  @Override
  public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
    Account account = this.accountRepository.findFirstByMail(email);
    if (account == null) {
      throw new UsernameNotFoundException("User not found");
    }
    return new AccountDetails(account);
  }

  public AccountDto getCurrentUser(AccountDetails user) throws ResponseStatusException {
    Account account = this.permissionService.requireAccount(user);
    return AccountDto.of(account, this.permissionService.isAdmin(account));
  }

  public RestSuccessResponseBody exists(AccountDetails user, UsersExistsForm form) throws ResponseStatusException {
    this.permissionService.requireAccount(user);
    Account account = this.accountRepository.findFirstByMail(form.getEmail());
    if (account == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Account with this email does not exist");
    }
    return new RestSuccessResponseBody("found");
  }

  /**
   * Mails a link to set a new password. The answer is the same whether the account exists or not, and does not wait
   * for the mail, so that neither the answer nor its time tells which addresses have accounts.
   */
  public RestSuccessResponseBody requestPasswordReset(UsersRequestPasswordResetForm form)
      throws ResponseStatusException {
    final String email = form.getEmail();
    requireLoginAllowed(email);
    this.taskExecutor.execute(() -> mailResetLink(email));
    return new RestSuccessResponseBody("success");
  }

  private void mailResetLink(String email) {
    final Account account = this.accountRepository.findFirstByMail(email);
    if (account == null) {
      return;
    }
    if (!this.mailLimiter.tryAcquire("passwordReset", account.getUuid())) {
      LOGGER.warn("Too many password resets requested for account {}", account.getUuid());
      return;
    }
    final String token = this.timestampSigner.sign(email + RESET_TOKEN_SEPARATOR + passwordFingerprint(account));
    final Map<String, Object> variables = new HashMap<>();
    variables.put("firstName", account.getFirstName());
    variables.put("resetUrl", String.format("%s/resetpassword?token=%s", this.appProperties.getUrl(), token));
    if (!this.emailTemplateSender.send(account.getMail(), "Request to reset password", "requestPasswordReset",
        variables)) {
      LOGGER.error("Failed to mail the password reset link of account {}", account.getUuid());
    }
  }

  /**
   * Sets the new password chosen by the user. The token holds a fingerprint of the password, so that it can be used
   * only until the password changes.
   */
  public RestSuccessResponseBody resetPassword(UsersResetPasswordForm form) throws ResponseStatusException {
    final String message = this.timestampSigner.unSign(form.getToken(), RESET_TOKEN_DURATION_SECONDS);
    final String[] emailFingerprint = message != null
        ? StringUtility.rSplit(RESET_TOKEN_SEPARATOR, message)
        : new String[0];
    if (emailFingerprint.length != 2) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, RESPONSE_MESSAGE_INVALID_TOKEN);
    }
    requireLoginAllowed(emailFingerprint[0]);
    final Account account = this.accountRepository.findFirstByMail(emailFingerprint[0]);
    if (account == null || !passwordFingerprint(account).equals(emailFingerprint[1])) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, RESPONSE_MESSAGE_INVALID_TOKEN);
    }
    account.setPassword(this.passwordEncoder.encode(form.getNewPassword()));
    this.accountRepository.save(account);
    return new RestSuccessResponseBody("success");
  }

  public RestSuccessResponseBody changePassword(AccountDetails user, String uuid, UsersChangePasswordForm form)
      throws ResponseStatusException {
    Account currentUser = this.permissionService.requireAccount(user);
    boolean isAdmin = this.permissionService.isAdmin(currentUser);
    Account account = this.accountRepository.findFirstByUuid(uuid);
    if (account == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid user id");
    }
    if (!account.getUuid().equals(currentUser.getUuid()) && !isAdmin) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You don't have privileges");
    }
    if (!this.passwordEncoder.matches(form.getOldPassword(), account.getPassword()) && !isAdmin) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password mismatched");
    }
    account.setPassword(this.passwordEncoder.encode(form.getNewPassword()));
    this.accountRepository.save(account);
    return new RestSuccessResponseBody("success");
  }

  /**
   * Changes the mail address of an account. Users get a link at the new address and keep the old one until they visit
   * it, so that the account does not end up with a mistyped address or one of someone else. Admins change the address
   * of other accounts at once.
   */
  public RestSuccessResponseBody changeEmail(AccountDetails user, String uuid, UsersChangeEmailForm form)
      throws ResponseStatusException {
    Account currentUser = this.permissionService.requireAccount(user);
    boolean isAdmin = this.permissionService.isAdmin(currentUser);
    Account account = this.accountRepository.findFirstByUuid(uuid);
    if (account == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid user id");
    }
    if (!account.getUuid().equals(currentUser.getUuid()) && !isAdmin) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You don't have privileges");
    }
    if (!this.passwordEncoder.matches(form.getPassword(), account.getPassword()) && !isAdmin) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password mismatched");
    }
    requireMailAvailable(account, form.getEmail(), isAdmin);
    if (account.getUuid().equals(currentUser.getUuid())) {
      mailConfirmationLink(account, form.getEmail());
    } else {
      saveMail(account, form.getEmail());
    }
    return new RestSuccessResponseBody("success");
  }

  private void mailConfirmationLink(Account account, String email) throws ResponseStatusException {
    if (!this.mailLimiter.tryAcquire("confirmEmail", account.getUuid())) {
      throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
          "Too many mails requested. Please try again later.");
    }
    final String token = this.timestampSigner.sign(String.join(EMAIL_TOKEN_SEPARATOR, EMAIL_TOKEN_PREFIX,
        account.getUuid(), emailFingerprint(account), email));
    final Map<String, Object> variables = new HashMap<>();
    variables.put("firstName", account.getFirstName());
    variables.put("confirmUrl", String.format("%s/confirmemail?token=%s", this.appProperties.getUrl(),
        URLEncoder.encode(token, StandardCharsets.UTF_8)));
    if (!this.emailTemplateSender.send(email, "Confirm your email address", "confirmEmail", variables)) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to send mail");
    }
  }

  /**
   * Sets the new mail address of the link sent to it. No login is required, as the link may be opened on another
   * device. The token holds a fingerprint of the account, so that it can be used only until the address or the
   * password changes.
   */
  public RestSuccessResponseBody confirmEmail(UsersConfirmEmailForm form) throws ResponseStatusException {
    final String message = this.timestampSigner.unSign(form.getToken(), EMAIL_TOKEN_DURATION_SECONDS);
    final String[] parts = message != null ? message.split(EMAIL_TOKEN_SEPARATOR, 4) : new String[0];
    if (parts.length != 4 || !EMAIL_TOKEN_PREFIX.equals(parts[0])) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, RESPONSE_MESSAGE_INVALID_TOKEN);
    }
    final Account account = this.accountRepository.findFirstByUuid(parts[1]);
    if (account == null || !account.getIsActive() || !emailFingerprint(account).equals(parts[2])) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, RESPONSE_MESSAGE_INVALID_TOKEN);
    }
    requireLoginAllowed(account.getMail());
    // the address may have been taken since the link was sent
    requireMailAvailable(account, parts[3], this.permissionService.isAdmin(account));
    saveMail(account, parts[3]);
    return new RestSuccessResponseBody("success");
  }

  private void requireMailAvailable(Account account, String email, boolean isAdmin) throws ResponseStatusException {
    final Account owner = this.accountRepository.findFirstByMail(email);
    if (owner != null && !owner.getUuid().equals(account.getUuid())) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, RESPONSE_MESSAGE_MAIL_TAKEN);
    }
    // site admins are identified by their mail, so only admins may give an account an admin address
    if (!isAdmin && isAdminMail(email)) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, RESPONSE_MESSAGE_MAIL_TAKEN);
    }
  }

  private void saveMail(Account account, String email) throws ResponseStatusException {
    account.setMail(email);
    try {
      this.accountRepository.saveAndFlush(account);
    } catch (DataIntegrityViolationException e) {
      // taken by someone else since the check
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, RESPONSE_MESSAGE_MAIL_TAKEN);
    }
  }

  public List<AccountDto> listAccounts(AccountDetails user) throws ResponseStatusException {
    this.permissionService.requireAdmin(user);
    return this.accountRepository.findAll(Sort.by("lastName", "firstName", "mail")).stream()
        .map(a -> AccountDto.of(a, this.permissionService.isAdmin(a))).toList();
  }

  /**
   * Creates an active account with a generated password, and sends the password to the new user. Not transactional
   * on purpose: the account is committed before the mail goes out, so that no mail is sent for an account that was
   * not saved.
   */
  public AccountDto createAccount(AccountDetails user, UsersCreateForm form) throws ResponseStatusException {
    this.permissionService.requireAdmin(user);
    final String email = form.getEmail().trim();
    if (this.accountRepository.findFirstByMail(email) != null) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, RESPONSE_MESSAGE_MAIL_TAKEN);
    }
    final String password = generatePassword();
    final Account account = new Account();
    account.setMail(email);
    account.setPassword(this.passwordEncoder.encode(password));
    account.setFirstName(form.getFirstName().trim());
    account.setLastName(form.getLastName().trim());
    account.setIsActive(true);
    final Account saved;
    try {
      saved = this.accountRepository.saveAndFlush(account);
    } catch (DataIntegrityViolationException e) {
      // created by someone else since the check above
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, RESPONSE_MESSAGE_MAIL_TAKEN);
    }
    final Map<String, Object> variables = new HashMap<>();
    variables.put("firstName", saved.getFirstName());
    variables.put("mail", saved.getMail());
    variables.put("password", password);
    variables.put("loginUrl", String.format("%s/login", this.appProperties.getUrl()));
    if (!this.emailTemplateSender.send(saved.getMail(), "Your account", "createAccount", variables)) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
          "The account was created, but the mail with the password could not be sent."
              + " Ask the user to reset the password with 'Forgot password'.");
    }
    return AccountDto.of(saved, this.permissionService.isAdmin(saved));
  }

  @Transactional
  public AccountDto updateAccount(AccountDetails user, String uuid, UsersUpdateForm form)
      throws ResponseStatusException {
    final Account currentUser = this.permissionService.requireAdmin(user);
    final Account account = this.accountRepository.findFirstByUuid(uuid);
    if (account == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid user id");
    }
    if (account.getUuid().equals(currentUser.getUuid()) && !form.getIsActive()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot deactivate your own account");
    }
    account.setFirstName(form.getFirstName().trim());
    account.setLastName(form.getLastName().trim());
    account.setIsActive(form.getIsActive());
    final Account saved = this.accountRepository.saveAndFlush(account);
    return AccountDto.of(saved, this.permissionService.isAdmin(saved));
  }

  /**
   * Password resets are refused to users who cannot log in while the site is read-only.
   */
  private void requireLoginAllowed(String email) throws ResponseStatusException {
    if (this.appProperties.getReadOnly() && !this.appProperties.getAdmins().contains(email)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, LoginRestrictedException.MESSAGE);
    }
  }

  /**
   * Loads the authentication values of an account, e.g. to update the session after the password changed.
   */
  public AccountDetails findAccountDetails(String uuid) {
    final Account account = this.accountRepository.findFirstByUuid(uuid);
    return account != null ? new AccountDetails(account) : null;
  }

  /**
   * A value derived from the password hash, which changes whenever the password is set, as the hash is salted.
   */
  private static String passwordFingerprint(Account account) {
    return fingerprint(account.getPassword());
  }

  /**
   * Changes with the mail address, and with the password.
   */
  private static String emailFingerprint(Account account) {
    return fingerprint(account.getPassword() + '\n' + account.getMail());
  }

  private static String fingerprint(String value) {
    try {
      final byte[] digest = MessageDigest.getInstance("SHA-256").digest(StringUtility.toBytes(value));
      return Base64.getUrlEncoder().withoutPadding().encodeToString(digest).substring(0, 16);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  private boolean isAdminMail(String email) {
    return this.appProperties.getAdmins().stream().anyMatch(a -> a.equalsIgnoreCase(email.strip()));
  }

  private String generatePassword() {
    final PasswordGeneratorBuilder builder = new PasswordGenerator.PasswordGeneratorBuilder();
    final PasswordGenerator generator = builder.useLower(true).useUpper(true).useDigit(true).usePunct(true).build();
    return generator.generate(16);
  }

  /**
   * Finds the accounts of the given mail addresses, which are compared ignoring case like the database does.
   */
  public List<Account> findAccountsByMail(List<String> mails) throws ResponseStatusException {
    final List<String> distinctMails = mails.stream().map(String::strip).map(m -> m.toLowerCase(Locale.ROOT))
        .distinct().toList();
    final List<Account> accounts = this.accountRepository.findByLowerCaseMailIn(distinctMails);
    if (accounts.size() != distinctMails.size()) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Some users not found");
    }
    return accounts;
  }

}

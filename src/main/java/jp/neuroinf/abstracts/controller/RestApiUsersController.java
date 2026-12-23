package jp.neuroinf.abstracts.controller;

import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jp.neuroinf.abstracts.core.AccountDetails;
import jp.neuroinf.abstracts.core.RestSuccessResponseBody;
import jp.neuroinf.abstracts.dto.AbstractDto;
import jp.neuroinf.abstracts.dto.AbstractSimpleDto;
import jp.neuroinf.abstracts.dto.AccountDto;
import jp.neuroinf.abstracts.form.UsersChangeEmailForm;
import jp.neuroinf.abstracts.form.UsersChangePasswordForm;
import jp.neuroinf.abstracts.form.UsersConfirmEmailForm;
import jp.neuroinf.abstracts.form.UsersCreateForm;
import jp.neuroinf.abstracts.form.UsersExistsForm;
import jp.neuroinf.abstracts.form.UsersRequestPasswordResetForm;
import jp.neuroinf.abstracts.form.UsersResetPasswordForm;
import jp.neuroinf.abstracts.form.UsersUpdateForm;
import jp.neuroinf.abstracts.service.AbstractService;
import jp.neuroinf.abstracts.service.AccountService;
import jp.neuroinf.abstracts.service.FavoriteService;

@RestController
@RequestMapping("/api/users")
public class RestApiUsersController {

  private final AccountService accountService;
  private final AbstractService abstractService;
  private final FavoriteService favoriteService;
  private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

  public RestApiUsersController(AccountService accountService, AbstractService abstractService,
      FavoriteService favoriteService) {
    this.accountService = accountService;
    this.abstractService = abstractService;
    this.favoriteService = favoriteService;
  }

  @GetMapping("")
  public List<AccountDto> listUsers(@AuthenticationPrincipal AccountDetails user) throws ResponseStatusException {
    return this.accountService.listAccounts(user);
  }

  @PostMapping("")
  public AccountDto createUser(@AuthenticationPrincipal AccountDetails user, @Valid UsersCreateForm form)
      throws ResponseStatusException {
    return this.accountService.createAccount(user, form);
  }

  @GetMapping("/current")
  public AccountDto getCurrentUser(@AuthenticationPrincipal AccountDetails user) throws ResponseStatusException {
    return this.accountService.getCurrentUser(user);
  }

  @GetMapping("/current/abstracts")
  public List<AbstractDto> listCurrentUserAbstracts(@AuthenticationPrincipal AccountDetails user)
      throws ResponseStatusException {
    return this.abstractService.getOwnAbstracts(user);
  }

  @GetMapping("/current/favorites")
  public List<AbstractSimpleDto> listCurrentUserFavorites(@AuthenticationPrincipal AccountDetails user)
      throws ResponseStatusException {
    return this.favoriteService.getFavorites(user);
  }

  @GetMapping("/exists")
  public RestSuccessResponseBody userExists(@AuthenticationPrincipal AccountDetails user,
      @Valid UsersExistsForm form) throws ResponseStatusException {
    return this.accountService.exists(user, form);
  }

  @PostMapping("/password/reset/request")
  public RestSuccessResponseBody requestPasswordReset(@Valid UsersRequestPasswordResetForm form)
      throws ResponseStatusException {
    return this.accountService.requestPasswordReset(form);
  }

  @PostMapping("/password/reset")
  public RestSuccessResponseBody resetPassword(@Valid UsersResetPasswordForm form) throws ResponseStatusException {
    return this.accountService.resetPassword(form);
  }

  @PostMapping("/email/confirm")
  public RestSuccessResponseBody confirmEmail(@Valid UsersConfirmEmailForm form) throws ResponseStatusException {
    return this.accountService.confirmEmail(form);
  }

  @PutMapping("/{uuid}")
  public AccountDto updateUser(@AuthenticationPrincipal AccountDetails user, @PathVariable("uuid") String uuid,
      @Valid UsersUpdateForm form) throws ResponseStatusException {
    return this.accountService.updateAccount(user, uuid, form);
  }

  @PutMapping("/{uuid}/password")
  public RestSuccessResponseBody changePassword(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid, @Valid UsersChangePasswordForm form, HttpServletRequest request,
      HttpServletResponse response) throws ResponseStatusException {
    final RestSuccessResponseBody body = this.accountService.changePassword(user, uuid, form);
    if (user.getUuid().equals(uuid)) {
      // sessions with the old password lose their access, so keep the current one with the new password
      final AccountDetails details = this.accountService.findAccountDetails(uuid);
      final SecurityContext context = SecurityContextHolder.createEmptyContext();
      context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(details, null,
          details.getAuthorities()));
      SecurityContextHolder.setContext(context);
      this.securityContextRepository.saveContext(context, request, response);
    }
    return body;
  }

  @PutMapping("/{uuid}/email")
  public RestSuccessResponseBody changeEmail(@AuthenticationPrincipal AccountDetails user,
      @PathVariable("uuid") String uuid, @Valid UsersChangeEmailForm form) throws ResponseStatusException {
    return this.accountService.changeEmail(user, uuid, form);
  }

}

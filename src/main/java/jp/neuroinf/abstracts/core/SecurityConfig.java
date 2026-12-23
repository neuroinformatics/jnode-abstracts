package jp.neuroinf.abstracts.core;

import java.io.IOException;
import java.time.ZonedDateTime;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpOutputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jp.neuroinf.abstracts.component.LoginAttemptLimiter;
import jp.neuroinf.abstracts.service.PermissionService;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableWebSecurity
public class SecurityConfig
    implements
    AuthenticationSuccessHandler,
    AuthenticationFailureHandler,
    AuthenticationEntryPoint,
    LogoutSuccessHandler {

  private static final String LOGIN_API_URL = "/api/login";
  private static final String LOGOUT_API_URL = "/api/logout";
  private static final String LOGIN_PAGE_URL = "/login";

  private static final String[] PUBLIC_GET_API_URLS = {"/api/config", "/api/conferences", "/api/conferences/*",
      "/api/conferences/*/abstracts", "/api/abstracts/*", "/api/figures/*", "/api/figures/*/image", "/api/banners/*",
      "/api/banners/*/image"};
  private static final String[] PUBLIC_POST_API_URLS = {"/api/users/password/reset/request",
      "/api/users/password/reset", "/api/users/email/confirm"};

  // reported in the browser console only for now: the json schemas of the dashboard are compiled to code when the
  // scripts load, which needs 'unsafe-eval'
  private static final String CONTENT_SECURITY_POLICY = String.join("; ",
      "default-src 'self'",
      // set by the user interface, MathJax and the scheduler
      "style-src 'self' 'unsafe-inline'",
      // map tiles, and images linked by conferences
      "img-src 'self' data: blob: http: https:",
      // the scheduler loads its font from Google
      "font-src 'self' data: https://fonts.gstatic.com",
      "worker-src 'self' blob:",
      "object-src 'none'",
      "base-uri 'self'",
      "form-action 'self'",
      "frame-ancestors 'none'");

  private final JacksonJsonHttpMessageConverter httpMessageConverter;
  private final LoginAttemptLimiter loginAttemptLimiter;

  public SecurityConfig(JsonMapper jsonMapper, LoginAttemptLimiter loginAttemptLimiter) {
    this.httpMessageConverter = new JacksonJsonHttpMessageConverter(jsonMapper);
    this.loginAttemptLimiter = loginAttemptLimiter;
  }

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public AuthenticationManager authenticationManager(UserDetailsService userDetailsService,
      PasswordEncoder passwordEncoder, AppProperties appProperties) {
    final DaoAuthenticationProvider passwordProvider = new DaoAuthenticationProvider(userDetailsService);
    passwordProvider.setPasswordEncoder(passwordEncoder);
    // the login policy decides before the password is checked
    return new ProviderManager(new LoginPolicyAuthenticationProvider(appProperties, this.loginAttemptLimiter),
        passwordProvider);
  }

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http, AuthenticationManager authenticationManager)
      throws Exception {
    http.authenticationManager(authenticationManager)
        .csrf((csrf) -> csrf.spa())
        .headers((headers) -> headers
            .contentSecurityPolicy((csp) -> csp.policyDirectives(CONTENT_SECURITY_POLICY).reportOnly()))
        // the services decide on the access to the data; the api requires a login unless listed here, so that a
        // missing check does not make an endpoint public
        .authorizeHttpRequests((authorize) -> authorize
            .requestMatchers(HttpMethod.GET, PUBLIC_GET_API_URLS).permitAll()
            .requestMatchers(HttpMethod.POST, PUBLIC_POST_API_URLS).permitAll()
            .requestMatchers("/api/**").authenticated()
            .anyRequest().permitAll())
        .exceptionHandling((exceptions) -> exceptions.authenticationEntryPoint(this))
        // requests refused for a missing login are not repeated after it
        .requestCache((cache) -> cache.disable())
        .formLogin((login) -> login
            .loginPage(LOGIN_PAGE_URL)
            .loginProcessingUrl(LOGIN_API_URL).permitAll()
            .usernameParameter("username")
            .passwordParameter("password")
            .successHandler(this)
            .failureHandler(this))
        .logout((logout) -> logout
            .logoutUrl(LOGOUT_API_URL)
            .logoutSuccessHandler(this));
    return http.build();
  }

  @Override
  public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
      Authentication authentication) throws IOException, ServletException {
    this.loginAttemptLimiter.loginSucceeded(authentication.getName(), request.getRemoteAddr());
    RestSuccessResponseBody body = new RestSuccessResponseBody("success");
    HttpOutputMessage outputMessage = new ServletServerHttpResponse(response);
    response.setStatus(HttpStatus.OK.value());
    httpMessageConverter.write(body, MediaType.APPLICATION_JSON, outputMessage);
  }

  @Override
  public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
      AuthenticationException exception) throws IOException, ServletException {
    HttpStatus status = HttpStatus.UNAUTHORIZED;
    String message = status.getReasonPhrase();
    if (exception instanceof LoginRestrictedException) {
      message = LoginRestrictedException.MESSAGE;
    } else if (exception instanceof LoginBlockedException) {
      status = HttpStatus.TOO_MANY_REQUESTS;
      message = LoginBlockedException.MESSAGE;
    } else {
      this.loginAttemptLimiter.loginFailed(request.getParameter("username"), request.getRemoteAddr());
    }
    writeError(response, status, message, LOGIN_API_URL);
  }

  @Override
  public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
      throws IOException, ServletException {
    writeError(response, HttpStatus.UNAUTHORIZED, PermissionService.RESPONSE_MESSAGE_LOGIN_REQUIRED,
        request.getRequestURI());
  }

  private void writeError(HttpServletResponse response, HttpStatus status, String message, String path)
      throws IOException {
    RestErrorResponseBody body = new RestErrorResponseBody();
    body.setTimestamp(ZonedDateTime.now());
    body.setCode(status.value());
    body.setMessage(message);
    body.setPath(path);
    response.setStatus(status.value());
    httpMessageConverter.write(body, MediaType.APPLICATION_JSON, new ServletServerHttpResponse(response));
  }

  @Override
  public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
      throws IOException {
    RestSuccessResponseBody body = new RestSuccessResponseBody("success");
    HttpOutputMessage outputMessage = new ServletServerHttpResponse(response);
    response.setStatus(HttpStatus.OK.value());
    httpMessageConverter.write(body, MediaType.APPLICATION_JSON, outputMessage);
  }

}

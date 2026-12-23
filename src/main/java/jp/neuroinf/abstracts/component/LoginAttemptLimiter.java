package jp.neuroinf.abstracts.component;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.text.Normalizer;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Blocks logins to an account for a while after repeated failures, against guessing passwords. A few failures block
 * the account for the address of the client only, so that others cannot lock out its user. Many failures from any
 * addresses block it for all.
 *
 * Behind a reverse proxy, all clients have the address of the proxy unless the application is configured to use the
 * forwarded headers. The few failures then block the account for all, too.
 */
@Component
public class LoginAttemptLimiter {

  public static final int MAX_FAILURES = 5;
  public static final int MAX_ACCOUNT_FAILURES = 100;
  public static final Duration BLOCK_DURATION = Duration.ofMinutes(15);

  // entries are pruned when the map grows beyond this, e.g. by failures for many unknown accounts
  private static final int PRUNE_THRESHOLD = 10000;

  // longer than the mail addresses of accounts, to limit the size of the entries
  private static final int MAX_NAME_LENGTH = 255;

  // the address is null for the attempts from any address
  private record Key(String username, String address) {
  }

  private record Attempts(int failures, Instant lastFailure) {
  }

  private final Map<Key, Attempts> attempts = new ConcurrentHashMap<>();
  private final Clock clock;

  public LoginAttemptLimiter() {
    this(Clock.systemUTC());
  }

  LoginAttemptLimiter(Clock clock) {
    this.clock = clock;
  }

  public boolean isBlocked(String username, String address) {
    return isReached(clientKey(username, address), MAX_FAILURES)
        || isReached(accountKey(username), MAX_ACCOUNT_FAILURES);
  }

  public void loginFailed(String username, String address) {
    if (this.attempts.size() > PRUNE_THRESHOLD) {
      this.attempts.values().removeIf(this::isExpired);
    }
    count(clientKey(username, address));
    count(accountKey(username));
  }

  /**
   * Forgets the failures from the address. Those from any address are kept until they expire, as others may still be
   * guessing.
   */
  public void loginSucceeded(String username, String address) {
    this.attempts.remove(clientKey(username, address));
  }

  private boolean isReached(Key key, int limit) {
    final Attempts current = this.attempts.get(key);
    return current != null && current.failures() >= limit && !isExpired(current);
  }

  private void count(Key key) {
    final Instant now = this.clock.instant();
    this.attempts.merge(key, new Attempts(1, now),
        (old, added) -> isExpired(old) ? added : new Attempts(old.failures() + 1, now));
  }

  private boolean isExpired(Attempts attempts) {
    return attempts.lastFailure().plus(BLOCK_DURATION).isBefore(this.clock.instant());
  }

  private static Key clientKey(String username, String address) {
    return new Key(normalizeName(username), normalizeAddress(address));
  }

  private static Key accountKey(String username) {
    return new Key(normalizeName(username), null);
  }

  /**
   * Names the database may take for the same account have the same key: it may ignore case, accents and spaces.
   */
  private static String normalizeName(String username) {
    if (username == null) {
      return "";
    }
    final String name = username.strip();
    return Normalizer.normalize(name.substring(0, Math.min(name.length(), MAX_NAME_LENGTH)), Normalizer.Form.NFKD)
        .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
  }

  /**
   * Clients usually have a whole /64 network of IPv6 addresses, so these count as one.
   */
  private static String normalizeAddress(String address) {
    if (address == null) {
      return "";
    }
    if (!address.contains(":")) {
      return address;
    }
    try {
      // not a host name because of the colon, so nothing is looked up
      final InetAddress parsed = InetAddress.getByName(address);
      return parsed instanceof Inet6Address
          ? HexFormat.of().formatHex(parsed.getAddress(), 0, 8)
          : parsed.getHostAddress();
    } catch (UnknownHostException e) {
      return address;
    }
  }

}

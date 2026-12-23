package jp.neuroinf.abstracts.component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Limits the mails users can request for an account, by kind of mail, so that nobody can flood a mailbox.
 */
@Component
public class MailLimiter {

  public static final int MAX_MAILS = 5;
  public static final Duration WINDOW = Duration.ofHours(1);

  private record Sent(int count, Instant since) {
  }

  private final Map<String, Sent> sent = new ConcurrentHashMap<>();
  private final Clock clock;

  public MailLimiter() {
    this(Clock.systemUTC());
  }

  MailLimiter(Clock clock) {
    this.clock = clock;
  }

  /**
   * Counts a mail requested for the account.
   *
   * @param kind
   *          the kind of the mail, as each has its own limit
   * @param accountUuid
   *          the account the mail is requested for
   *
   * @return whether it may be sent
   */
  public boolean tryAcquire(String kind, String accountUuid) {
    final Instant now = this.clock.instant();
    // the entries are few, as there is at most one for each account and kind
    this.sent.values().removeIf(s -> !s.since().plus(WINDOW).isAfter(now));
    return this.sent
        .merge(kind + ':' + accountUuid, new Sent(1, now), (old, added) -> new Sent(old.count() + 1, old.since()))
        .count() <= MAX_MAILS;
  }

}

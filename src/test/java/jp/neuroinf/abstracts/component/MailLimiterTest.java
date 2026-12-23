package jp.neuroinf.abstracts.component;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;

import org.junit.jupiter.api.Test;

class MailLimiterTest {

  @Test
  void limitsTheMailsOfAnAccountForAWhile() {
    Instant start = Instant.parse("2026-10-07T00:00:00Z");
    Clock clock = mock(Clock.class);
    when(clock.instant()).thenReturn(start);
    MailLimiter limiter = new MailLimiter(clock);
    for (int i = 0; i < MailLimiter.MAX_MAILS; i++) {
      assertTrue(limiter.tryAcquire("reset", "a"));
    }
    assertFalse(limiter.tryAcquire("reset", "a"));
    assertTrue(limiter.tryAcquire("reset", "b"));
    assertTrue(limiter.tryAcquire("email", "a"));
    when(clock.instant()).thenReturn(start.plus(MailLimiter.WINDOW));
    assertTrue(limiter.tryAcquire("reset", "a"));
  }

}

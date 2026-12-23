package jp.neuroinf.abstracts.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;

/**
 * Runs background tasks at once, as other threads do not see the data of the test transaction.
 */
@TestConfiguration
public class SynchronousTasks {

  @Bean
  public TaskExecutor applicationTaskExecutor() {
    return new SyncTaskExecutor();
  }

}

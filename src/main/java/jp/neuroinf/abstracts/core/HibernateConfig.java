package jp.neuroinf.abstracts.core;

import org.hibernate.cfg.AvailableSettings;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HibernateConfig {

  private static final int BATCH_FETCH_SIZE = 100;

  /**
   * Loads the details of many entities with one statement instead of one for each entity. Set here rather than in
   * application.properties, as every installation has its own.
   */
  @Bean
  public HibernatePropertiesCustomizer batchFetchCustomizer() {
    return (properties) -> properties.putIfAbsent(AvailableSettings.DEFAULT_BATCH_FETCH_SIZE, BATCH_FETCH_SIZE);
  }

}

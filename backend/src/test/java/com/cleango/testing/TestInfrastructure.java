package com.cleango.testing;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.containers.PostgreSQLContainer;

/** A real PostgreSQL in Docker, a movable clock and recording SMS and mail gateways. */
@TestConfiguration(proxyBeanMethods = false)
public class TestInfrastructure {

  @Bean
  @ServiceConnection
  PostgreSQLContainer<?> postgres() {
    return new PostgreSQLContainer<>("postgres:16-alpine");
  }

  @Bean
  @Primary
  MutableClock testClock() {
    return new MutableClock();
  }

  @Bean
  @Primary
  RecordingSmsGateway recordingSmsGateway() {
    return new RecordingSmsGateway();
  }

  @Bean
  @Primary
  RecordingMailGateway recordingMailGateway() {
    return new RecordingMailGateway();
  }
}

package com.cleango;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Entry point of the cleanGo platform. */
@SpringBootApplication
@EnableScheduling
@ConfigurationPropertiesScan
public class CleanGoApplication {

  public static void main(String[] args) {
    SpringApplication.run(CleanGoApplication.class, args);
  }
}

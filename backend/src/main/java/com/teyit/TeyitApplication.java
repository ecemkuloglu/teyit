package com.teyit;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TeyitApplication {

    public static void main(String[] args) {
        SpringApplication.run(TeyitApplication.class, args);
    }

    /** "Bugün" her yerde Türkiye saatine göre hesaplanır; testlerde sabit saatle değiştirilir. */
    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("Europe/Istanbul"));
    }
}

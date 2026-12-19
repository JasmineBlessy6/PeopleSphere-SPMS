package com.peoplesphere.spms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class AppConfig {
    /** Single time source for server-side timestamps (attendance, leave, audit). */
    @Bean
    public Clock clock() { return Clock.systemDefaultZone(); }
}

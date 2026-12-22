package com.stockwise.inventory.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Provides the single clock used for dates.
 *
 * <p>Cloud servers usually run in UTC. Without a fixed time zone, a batch could look
 * expired (or not) several hours early or late, so all code asks this clock.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(AppProperties properties) {
        return Clock.system(ZoneId.of(properties.timezone()));
    }
}

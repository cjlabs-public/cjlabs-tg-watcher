package com.cjlabs.tgwatcher;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TgWatcherApplication {

    public static void main(String[] args) {
        SpringApplication.run(TgWatcherApplication.class, args);
    }
}

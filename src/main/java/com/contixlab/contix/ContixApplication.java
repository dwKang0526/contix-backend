package com.contixlab.contix;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling  // SlackSyncJob(@Scheduled) 활성화
public class ContixApplication {

    public static void main(String[] args) {
        SpringApplication.run(ContixApplication.class, args);
    }
}

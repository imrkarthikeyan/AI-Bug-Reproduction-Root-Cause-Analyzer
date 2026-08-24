package com.bugai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class AiBugAnalyzerApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiBugAnalyzerApplication.class, args);
    }
}

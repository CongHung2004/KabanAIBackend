package com.example.kanbanai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class KanbanaiApplication {

    public static void main(String[] args) {
        SpringApplication.run(KanbanaiApplication.class, args);
    }
}
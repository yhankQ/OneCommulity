package com.onecommunity.property;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class PropertySystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(PropertySystemApplication.class, args);
    }
}

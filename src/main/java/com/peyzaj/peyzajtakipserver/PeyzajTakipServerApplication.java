package com.peyzaj.peyzajtakipserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PeyzajTakipServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(PeyzajTakipServerApplication.class, args);
    }

}

package com.rassini.poliza;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PolizaElectronicaApplication {

    public static void main(String[] args) {
        SpringApplication.run(PolizaElectronicaApplication.class, args);
    }
}

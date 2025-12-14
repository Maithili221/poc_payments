package com.bank.fcs;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.bank.fcs", "com.bank.common"})
public class FraudCheckApplication {

    public static void main(String[] args) {
        SpringApplication.run(FraudCheckApplication.class, args);
    }
}

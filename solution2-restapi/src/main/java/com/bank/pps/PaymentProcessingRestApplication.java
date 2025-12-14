package com.bank.pps;

import org.apache.camel.spring.boot.CamelSpringBootApplicationController;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.bank.pps", "com.bank.common"})
public class PaymentProcessingRestApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentProcessingRestApplication.class, args);
    }
}

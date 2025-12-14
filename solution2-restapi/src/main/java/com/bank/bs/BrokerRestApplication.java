package com.bank.bs;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.bank.bs", "com.bank.common"})
public class BrokerRestApplication {

    public static void main(String[] args) {
        SpringApplication.run(BrokerRestApplication.class, args);
    }
}

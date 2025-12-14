package com.bank.pps.routes;

import com.bank.common.logging.AuditLogger;
import com.bank.common.model.FraudCheckResult;
import com.bank.common.model.Payment;
import com.bank.common.util.ValidationUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.apache.camel.Exchange;
import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.component.kafka.KafkaConstants;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

@Component
public class PpsRouteBuilder extends RouteBuilder {

    private static final Logger LOGGER = LoggerFactory.getLogger(PpsRouteBuilder.class);
    private static final AuditLogger AUDIT_LOGGER = new AuditLogger(PpsRouteBuilder.class);

    private final Validator validator;
    private final ObjectMapper objectMapper;

    public PpsRouteBuilder() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        this.validator = factory.getValidator();
        this.objectMapper = new ObjectMapper();
        this.objectMapper.findAndRegisterModules();
    }

    @Override
    public void configure() throws Exception {

        onException(Exception.class)
                .log(LoggingLevel.ERROR, "Error in PPS Route: ${exception.message}")
                .handled(true);

        // Receive payment JSON message from Kafka topic pps.payments.in
        from("kafka:{{pps.payments.in}}?brokers={{kafka.bootstrap.servers}}&groupId=pps-group")
                .routeId("pps-payment-receive-route")
                .log(LoggingLevel.INFO, "Received payment message from Kafka")
                .convertBodyTo(String.class)
                .process(this::validatePayment)
                .choice()
                    .when(header("validationFailed").isEqualTo(true))
                        .log(LoggingLevel.WARN, "Payment validation failed. Rejecting payment.")
                        .process(exchange -> {
                            Payment payment = exchange.getIn().getBody(Payment.class);
                            AUDIT_LOGGER.log(payment.getTransactionId().toString(), "PAYMENT_REJECTED", "Validation failed");
                        })
                        .stop()
                    .otherwise()
                        .process(exchange -> {
                            Payment payment = exchange.getIn().getBody(Payment.class);
                            AUDIT_LOGGER.log(payment.getTransactionId().toString(), "PAYMENT_VALIDATED", "Payment validated successfully");
                        })
                        .marshal().json(JsonLibrary.Jackson)
                        .to("kafka:{{bs.fraud.request}}?brokers={{kafka.bootstrap.servers}}")
                        .log(LoggingLevel.INFO, "Sent fraud check request to Broker System")
                .end();

        // Receive fraud check results in JSON from Broker System
        from("kafka:{{bs.fraud.response}}?brokers={{kafka.bootstrap.servers}}&groupId=pps-fraud-response-group")
                .routeId("pps-fraud-response-route")
                .log(LoggingLevel.INFO, "Received fraud check response from Broker System")
                .unmarshal().json(FraudCheckResult.class)
                .process(exchange -> {
                    FraudCheckResult result = exchange.getIn().getBody(FraudCheckResult.class);
                    String txId = result.getTransactionId();
                    AUDIT_LOGGER.log(txId, "FRAUD_CHECK_RESPONSE_RECEIVED", "ApprovalStatus=" + result.getApprovalStatus() + ", Message=" + result.getMessage());

                    // Process result: approve or reject payment
                    if (FraudCheckResult.ApprovalStatus.APPROVED.equals(result.getApprovalStatus())) {
                        AUDIT_LOGGER.log(txId, "PAYMENT_PROCESSED", "Payment approved and processed");
                        LOGGER.info("Payment {} approved and processed", txId);
                    } else {
                        AUDIT_LOGGER.log(txId, "PAYMENT_REJECTED", "Payment rejected due to fraud check: " + result.getMessage());
                        LOGGER.info("Payment {} rejected due to fraud check: {}", txId, result.getMessage());
                    }
                });
    }

    private void validatePayment(Exchange exchange) throws Exception {
        String json = exchange.getIn().getBody(String.class);
        Payment payment;
        try {
            payment = objectMapper.readValue(json, Payment.class);
        } catch (Exception e) {
            exchange.getIn().setHeader("validationFailed", true);
            LOGGER.warn("Invalid payment JSON format", e);
            return;
        }

        // Validate bean constraints
        Set<ConstraintViolation<Payment>> violations = validator.validate(payment);
        if (!violations.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (ConstraintViolation<Payment> v : violations) {
                sb.append(v.getPropertyPath()).append(": ").append(v.getMessage()).append("; ");
            }
            LOGGER.warn("Validation errors: {}", sb.toString());
            exchange.getIn().setHeader("validationFailed", true);
            return;
        }

        // Additional validations
        if (!ValidationUtil.isValidUUID(payment.getTransactionId().toString())) {
            LOGGER.warn("Invalid UUID format for transactionId");
            exchange.getIn().setHeader("validationFailed", true);
            return;
        }

        if (!ValidationUtil.isValidISOCountryCode(payment.getPayerCountryCode())) {
            LOGGER.warn("Invalid ISO country code for payerCountryCode");
            exchange.getIn().setHeader("validationFailed", true);
            return;
        }

        if (!ValidationUtil.isValidISOCountryCode(payment.getPayeeCountryCode())) {
            LOGGER.warn("Invalid ISO country code for payeeCountryCode");
            exchange.getIn().setHeader("validationFailed", true);
            return;
        }

        if (!ValidationUtil.isValidISOCurrencyCode(payment.getCurrency())) {
            LOGGER.warn("Invalid ISO currency code");
            exchange.getIn().setHeader("validationFailed", true);
            return;
        }

        // All validations passed
        exchange.getIn().setBody(payment);
        exchange.getIn().setHeader("validationFailed", false);
    }
}

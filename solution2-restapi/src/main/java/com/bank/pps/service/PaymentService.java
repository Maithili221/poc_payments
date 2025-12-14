package com.bank.pps.service;

import com.bank.common.logging.AuditLogger;
import com.bank.common.model.FraudCheckResult;
import com.bank.common.model.Payment;
import com.bank.common.util.ValidationUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.apache.camel.CamelContext;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.component.kafka.KafkaConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PaymentService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PaymentService.class);
    private static final AuditLogger AUDIT_LOGGER = new AuditLogger(PaymentService.class);

    private final ProducerTemplate producerTemplate;
    private final ObjectMapper objectMapper;
    private Validator validator;

    // In-memory storage for fraud check results keyed by transactionId
    private final Map<String, FraudCheckResult> fraudCheckResults = new ConcurrentHashMap<>();

    public PaymentService(CamelContext camelContext) {
        this.producerTemplate = camelContext.createProducerTemplate();
        this.objectMapper = new ObjectMapper();
        this.objectMapper.findAndRegisterModules();
    }

    @PostConstruct
    public void init() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        this.validator = factory.getValidator();
    }

    public void validatePayment(Payment payment) {
        Set<ConstraintViolation<Payment>> violations = validator.validate(payment);
        if (!violations.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (ConstraintViolation<Payment> v : violations) {
                sb.append(v.getPropertyPath()).append(": ").append(v.getMessage()).append("; ");
            }
            throw new IllegalArgumentException("Validation errors: " + sb.toString());
        }

        // Additional validations for UUID and ISO codes
        if (!ValidationUtil.isValidUUID(payment.getTransactionId().toString())) {
            throw new IllegalArgumentException("Invalid UUID format for transactionId");
        }
        if (!ValidationUtil.isValidISOCountryCode(payment.getPayerCountryCode())) {
            throw new IllegalArgumentException("Invalid ISO country code for payerCountryCode");
        }
        if (!ValidationUtil.isValidISOCountryCode(payment.getPayeeCountryCode())) {
            throw new IllegalArgumentException("Invalid ISO country code for payeeCountryCode");
        }
        if (!ValidationUtil.isValidISOCurrencyCode(payment.getCurrency())) {
            throw new IllegalArgumentException("Invalid ISO currency code");
        }
    }

    /**
     * Send fraud check request to Broker System via Kafka topic bs.fraud.request
     *
     * @param payment Payment object
     */
    public void sendFraudCheckRequest(Payment payment) throws Exception {
        String json = objectMapper.writeValueAsString(payment);
        producerTemplate.sendBodyAndHeader("kafka:bs.fraud.request?brokers=localhost:9092",
                json, KafkaConstants.KEY, payment.getTransactionId().toString());
        AUDIT_LOGGER.log(payment.getTransactionId().toString(), "FRAUD_CHECK_REQUEST_SENT", "Sent fraud check request to Broker System");
    }

    /**
     * Callback method invoked by the Camel route to update the fraud check result in memory
     *
     * @param result FraudCheckResult object
     */
    public void updateFraudCheckResult(FraudCheckResult result) {
        fraudCheckResults.put(result.getTransactionId(), result);
        AUDIT_LOGGER.log(result.getTransactionId(), "FRAUD_CHECK_RESULT_RECEIVED", "Stored fraud check result in memory");
    }

    public FraudCheckResult getFraudCheckResult(String transactionId) {
        return fraudCheckResults.get(transactionId);
    }

    public boolean isValidUUID(String uuid) {
        return ValidationUtil.isValidUUID(uuid);
    }
}

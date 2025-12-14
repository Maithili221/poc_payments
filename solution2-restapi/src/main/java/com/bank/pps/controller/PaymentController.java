package com.bank.pps.controller;

import com.bank.common.logging.AuditLogger;
import com.bank.common.model.FraudCheckResult;
import com.bank.common.model.Payment;
import com.bank.pps.service.PaymentService;
import jakarta.validation.Valid;
import org.apache.camel.CamelContext;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.component.kafka.KafkaConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    private static final Logger LOGGER = LoggerFactory.getLogger(PaymentController.class);
    private static final AuditLogger AUDIT_LOGGER = new AuditLogger(PaymentController.class);

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /**
     * POST /payments - receive payment JSON payload, validate and send fraud check request.
     *
     * @param payment Payment JSON payload
     * @param bindingResult validation binding result
     * @return ResponseEntity with status and message
     */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> submitPayment(@Valid @RequestBody Payment payment, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest().body(bindingResult.getAllErrors());
        }

        try {
            // Validate UUID and ISO codes
            String txId = payment.getTransactionId().toString();
            AUDIT_LOGGER.log(txId, "PAYMENT_RECEIVED", "Received payment via REST API");

            paymentService.validatePayment(payment);

            AUDIT_LOGGER.log(txId, "PAYMENT_VALIDATED", "Payment validated successfully");

            paymentService.sendFraudCheckRequest(payment);

            return ResponseEntity.accepted().body("Payment accepted and fraud check initiated.");
        } catch (IllegalArgumentException iae) {
            LOGGER.warn("Validation failed: {}", iae.getMessage());
            return ResponseEntity.badRequest().body(iae.getMessage());
        } catch (Exception e) {
            LOGGER.error("Error processing payment", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Processing error: " + e.getMessage());
        }
    }

    /**
     * GET /payments/{transactionId} - retrieve fraud check result for given transaction
     *
     * @param transactionId UUID string
     * @return FraudCheckResult or 404 not found
     */
    @GetMapping(value = "/{transactionId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> getPaymentStatus(@PathVariable String transactionId) {
        if (!paymentService.isValidUUID(transactionId)) {
            return ResponseEntity.badRequest().body("Invalid transactionId format");
        }
        FraudCheckResult result = paymentService.getFraudCheckResult(transactionId);
        if (result == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Payment status not found or not processed yet");
        }
        return ResponseEntity.ok(result);
    }
}

package com.bank.common.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

public final class AuditLogger {

    private final Logger logger;

    public AuditLogger(Class<?> clazz) {
        this.logger = LoggerFactory.getLogger(clazz);
    }

    /**
     * Log audit event.
     *
     * @param transactionId transaction id UUID string
     * @param eventType     event type string (e.g. PAYMENT_RECEIVED, FRAUD_CHECK_REQUEST_SENT)
     * @param message       descriptive message
     */
    public void log(String transactionId, String eventType, String message) {
        String timestamp = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        String logEntry = String.format("[AUDIT] [%s] [TX:%s] [%s] %s", timestamp, transactionId, eventType, message);
        logger.info(logEntry);
    }
}

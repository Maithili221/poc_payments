package com.bank.pps.routes;

import com.bank.common.logging.AuditLogger;
import com.bank.common.model.FraudCheckResult;
import com.bank.common.model.Payment;
import com.bank.pps.service.PaymentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Marshaller;
import jakarta.xml.bind.Unmarshaller;
import org.apache.camel.Exchange;
import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.component.kafka.KafkaConstants;
import org.apache.camel.model.rest.RestBindingMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class PpsRestRouteBuilder extends RouteBuilder {

    private static final Logger LOGGER = LoggerFactory.getLogger(PpsRestRouteBuilder.class);
    private static final AuditLogger AUDIT_LOGGER = new AuditLogger(PpsRestRouteBuilder.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final PaymentService paymentService;

    private JAXBContext fraudResultJaxbContext;

    public PpsRestRouteBuilder(PaymentService paymentService) throws Exception {
        this.paymentService = paymentService;
        objectMapper.findAndRegisterModules();
        fraudResultJaxbContext = JAXBContext.newInstance(FraudCheckResult.class);
    }

    @Override
    public void configure() throws Exception {

        onException(Exception.class)
                .log(LoggingLevel.ERROR, "Exception in PPS REST Routes: ${exception.message}")
                .handled(true);

        restConfiguration()
                .component("servlet")
                .bindingMode(RestBindingMode.json)
                .enableCORS(true)
                .dataFormatProperty("prettyPrint", "true")
                .apiContextPath("/api-doc")
                .apiProperty("api.title", "Payment Processing System REST API")
                .apiProperty("api.version", "1.0");

        // Consumer: REST API POST /payments handled by PaymentController

        // Kafka consumer route to receive fraud check results from Broker System
        from("kafka:{{bs.fraud.response}}?brokers={{kafka.bootstrap.servers}}&groupId=pps-fraud-response-group")
                .routeId("pps-fraud-response-kafka-route")
                .log(LoggingLevel.INFO, "Received fraud check result from Broker System")
                .convertBodyTo(String.class)
                .process(exchange -> {
                    String json = exchange.getIn().getBody(String.class);
                    FraudCheckResult result = objectMapper.readValue(json, FraudCheckResult.class);
                    AUDIT_LOGGER.log(result.getTransactionId(), "FRAUD_CHECK_RESPONSE_RECEIVED", "ApprovalStatus=" + result.getApprovalStatus() + ", Message=" + result.getMessage());

                    paymentService.updateFraudCheckResult(result);
                });
    }
}

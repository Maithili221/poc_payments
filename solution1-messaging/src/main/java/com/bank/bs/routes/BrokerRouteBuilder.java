package com.bank.bs.routes;

import com.bank.common.logging.AuditLogger;
import com.bank.common.model.FraudCheckResult;
import com.bank.common.model.Payment;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Marshaller;
import jakarta.xml.bind.Unmarshaller;
import org.apache.camel.Exchange;
import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.component.kafka.KafkaConstants;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.apache.camel.spi.DataFormat;
import org.apache.camel.support.builder.Namespaces;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.StringReader;
import java.io.StringWriter;
import java.time.OffsetDateTime;

@Component
public class BrokerRouteBuilder extends RouteBuilder {

    private static final Logger LOGGER = LoggerFactory.getLogger(BrokerRouteBuilder.class);
    private static final AuditLogger AUDIT_LOGGER = new AuditLogger(BrokerRouteBuilder.class);

    private final ObjectMapper objectMapper = new ObjectMapper();

    private JAXBContext paymentJaxbContext;
    private JAXBContext fraudResultJaxbContext;

    public BrokerRouteBuilder() throws Exception {
        objectMapper.findAndRegisterModules();
        paymentJaxbContext = JAXBContext.newInstance(Payment.class);
        fraudResultJaxbContext = JAXBContext.newInstance(FraudCheckResult.class);
    }

    @Override
    public void configure() throws Exception {

        onException(Exception.class)
                .log(LoggingLevel.ERROR, "Error in Broker Route: ${exception.message}")
                .handled(true);

        // Receive fraud check request from PPS in JSON via Kafka, convert to XML, send to FCS queue Kafka
        from("kafka:{{bs.fraud.request}}?brokers={{kafka.bootstrap.servers}}&groupId=bs-fraud-request-group")
                .routeId("bs-fraud-request-route")
                .log(LoggingLevel.INFO, "Received fraud check request from PPS")
                .convertBodyTo(String.class)
                .process(exchange -> {
                    String json = exchange.getIn().getBody(String.class);
                    Payment payment = objectMapper.readValue(json, Payment.class);
                    AUDIT_LOGGER.log(payment.getTransactionId().toString(), "FRAUD_CHECK_REQUEST_RECEIVED", "Request received from PPS");

                    // Convert Payment Java obj to XML String
                    Marshaller marshaller = paymentJaxbContext.createMarshaller();
                    marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.FALSE);
                    StringWriter sw = new StringWriter();
                    marshaller.marshal(payment, sw);
                    String xml = sw.toString();

                    exchange.getIn().setBody(xml);
                })
                .to("kafka:{{fcs.fraud.request}}?brokers={{kafka.bootstrap.servers}}")
                .log(LoggingLevel.INFO, "Sent fraud check request to Fraud Check System");

        // Receive fraud check result in XML from FCS, convert to JSON, send to PPS via Kafka
        from("kafka:{{fcs.fraud.response}}?brokers={{kafka.bootstrap.servers}}&groupId=bs-fraud-response-group")
                .routeId("bs-fraud-response-route")
                .log(LoggingLevel.INFO, "Received fraud check result from Fraud Check System")
                .convertBodyTo(String.class)
                .process(exchange -> {
                    String xml = exchange.getIn().getBody(String.class);

                    Unmarshaller unmarshaller = fraudResultJaxbContext.createUnmarshaller();
                    FraudCheckResult result = (FraudCheckResult) unmarshaller.unmarshal(new StringReader(xml));
                    AUDIT_LOGGER.log(result.getTransactionId(), "FRAUD_CHECK_RESULT_RECEIVED", "Result received from FCS: " + result.getApprovalStatus());

                    String json = objectMapper.writeValueAsString(result);
                    exchange.getIn().setBody(json);
                })
                .to("kafka:{{bs.fraud.response}}?brokers={{kafka.bootstrap.servers}}")
                .log(LoggingLevel.INFO, "Sent fraud check result to PPS");
    }
}

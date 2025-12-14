package com.bank.fcs.routes;

import com.bank.common.logging.AuditLogger;
import com.bank.common.model.FraudCheckResult;
import com.bank.common.model.Payment;
import org.apache.camel.Exchange;
import org.apache.camel.LoggingLevel;
import org.apache.camel.Processor;
import org.apache.camel.builder.RouteBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Unmarshaller;
import jakarta.xml.bind.Marshaller;

import java.io.StringReader;
import java.io.StringWriter;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@Component
public class FraudCheckRouteBuilder extends RouteBuilder {

    private static final Logger LOGGER = LoggerFactory.getLogger(FraudCheckRouteBuilder.class);
    private static final AuditLogger AUDIT_LOGGER = new AuditLogger(FraudCheckRouteBuilder.class);

    private JAXBContext paymentJaxbContext;
    private JAXBContext fraudResultJaxbContext;

    private Set<String> blacklistNames;
    private Set<String> blacklistCountries;
    private Set<String> blacklistBanks;
    private Set<String> blacklistInstructions;

    @Value("${blacklist.names}")
    private String blacklistNamesConfig;

    @Value("${blacklist.countries}")
    private String blacklistCountriesConfig;

    @Value("${blacklist.banks}")
    private String blacklistBanksConfig;

    @Value("${blacklist.instructions}")
    private String blacklistInstructionsConfig;

    @PostConstruct
    public void init() throws Exception {
        paymentJaxbContext = JAXBContext.newInstance(Payment.class);
        fraudResultJaxbContext = JAXBContext.newInstance(FraudCheckResult.class);

        blacklistNames = toSet(blacklistNamesConfig);
        blacklistCountries = toSet(blacklistCountriesConfig);
        blacklistBanks = toSet(blacklistBanksConfig);
        blacklistInstructions = toSet(blacklistInstructionsConfig);
    }

    private Set<String> toSet(String csv) {
        if (csv == null || csv.trim().isEmpty()) {
            return new HashSet<>();
        }
        String[] items = csv.split(",");
        Set<String> set = new HashSet<>();
        for (String s : items) {
            set.add(s.trim().toUpperCase());
        }
        return set;
    }

    @Override
    public void configure() throws Exception {

        onException(Exception.class)
                .log(LoggingLevel.ERROR, "Error in FraudCheck Route: ${exception.message}")
                .handled(true);

        // Consume fraud check request from Broker System in XML from Kafka
        from("kafka:{{fcs.fraud.request}}?brokers={{kafka.bootstrap.servers}}&groupId=fcs-fraud-request-group")
                .routeId("fcs-fraud-check-route")
                .log(LoggingLevel.INFO, "Received fraud check request from Broker System")
                .convertBodyTo(String.class)
                .process(this::processFraudCheckRequest)
                .to("kafka:{{fcs.fraud.response}}?brokers={{kafka.bootstrap.servers}}")
                .log(LoggingLevel.INFO, "Sent fraud check result to Broker System");
    }

    private void processFraudCheckRequest(Exchange exchange) throws Exception {
        String xml = exchange.getIn().getBody(String.class);

        Unmarshaller unmarshaller = paymentJaxbContext.createUnmarshaller();
        Payment payment = (Payment) unmarshaller.unmarshal(new StringReader(xml));

        AUDIT_LOGGER.log(payment.getTransactionId().toString(), "FRAUD_CHECK_STARTED", "Starting fraud check");

        boolean suspicious = isSuspicious(payment);

        FraudCheckResult result = new FraudCheckResult();
        result.setTransactionId(payment.getTransactionId().toString());
        if (suspicious) {
            result.setApprovalStatus(FraudCheckResult.ApprovalStatus.REJECTED);
            result.setMessage("Suspicious payment");
        } else {
            result.setApprovalStatus(FraudCheckResult.ApprovalStatus.APPROVED);
            result.setMessage("Nothing found, all okay");
        }
        result.setTimestamp(OffsetDateTime.now());

        AUDIT_LOGGER.log(payment.getTransactionId().toString(), "FRAUD_CHECK_COMPLETED", "Result: " + result.getApprovalStatus());

        Marshaller marshaller = fraudResultJaxbContext.createMarshaller();
        marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.FALSE);
        StringWriter sw = new StringWriter();
        marshaller.marshal(result, sw);
        String outXml = sw.toString();

        exchange.getIn().setBody(outXml);
    }

    private boolean isSuspicious(Payment payment) {
        if (blacklistNames.contains(payment.getPayerName().toUpperCase())) return true;
        if (blacklistNames.contains(payment.getPayeeName().toUpperCase())) return true;
        if (blacklistCountries.contains(payment.getPayerCountryCode().toUpperCase())) return true;
        if (blacklistCountries.contains(payment.getPayeeCountryCode().toUpperCase())) return true;
        if (blacklistBanks.contains(payment.getPayerBank().toUpperCase())) return true;
        if (blacklistBanks.contains(payment.getPayeeBank().toUpperCase())) return true;
        if (blacklistInstructions.contains(payment.getPaymentInstruction().toUpperCase())) return true;
        return false;
    }
}

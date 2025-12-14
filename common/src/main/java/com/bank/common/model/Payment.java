package com.bank.common.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import jakarta.validation.constraints.*;
import jakarta.xml.bind.annotation.*;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@XmlRootElement(name = "Payment")
@XmlAccessorType(XmlAccessType.FIELD)
@JsonPropertyOrder({
        "transactionId", "payerName", "payerBank", "payerCountryCode", "payerAccount",
        "payeeName", "payeeBank", "payeeCountryCode", "payeeAccount",
        "paymentInstruction", "executionDate", "amount", "currency", "creationTimestamp"
})
public class Payment {

    @XmlElement(name = "TransactionId", required = true)
    @JsonProperty("transactionId")
    @NotNull(message = "TransactionId is mandatory")
    private UUID transactionId;

    @XmlElement(name = "PayerName", required = true)
    @JsonProperty("payerName")
    @NotBlank(message = "PayerName is mandatory")
    private String payerName;

    @XmlElement(name = "PayerBank", required = true)
    @JsonProperty("payerBank")
    @NotBlank(message = "PayerBank is mandatory")
    private String payerBank;

    @XmlElement(name = "PayerCountryCode", required = true)
    @JsonProperty("payerCountryCode")
    @NotBlank(message = "PayerCountryCode is mandatory")
    @Size(min=3, max=3)
    private String payerCountryCode;

    @XmlElement(name = "PayerAccount", required = true)
    @JsonProperty("payerAccount")
    @NotBlank(message = "PayerAccount is mandatory")
    private String payerAccount;

    @XmlElement(name = "PayeeName", required = true)
    @JsonProperty("payeeName")
    @NotBlank(message = "PayeeName is mandatory")
    private String payeeName;

    @XmlElement(name = "PayeeBank", required = true)
    @JsonProperty("payeeBank")
    @NotBlank(message = "PayeeBank is mandatory")
    private String payeeBank;

    @XmlElement(name = "PayeeCountryCode", required = true)
    @JsonProperty("payeeCountryCode")
    @NotBlank(message = "PayeeCountryCode is mandatory")
    @Size(min=3, max=3)
    private String payeeCountryCode;

    @XmlElement(name = "PayeeAccount", required = true)
    @JsonProperty("payeeAccount")
    @NotBlank(message = "PayeeAccount is mandatory")
    private String payeeAccount;

    @XmlElement(name = "PaymentInstruction", required = true)
    @JsonProperty("paymentInstruction")
    @NotBlank(message = "PaymentInstruction is mandatory")
    private String paymentInstruction;

    @XmlElement(name = "ExecutionDate", required = false)
    @JsonProperty("executionDate")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate executionDate;

    @XmlElement(name = "Amount", required = true)
    @JsonProperty("amount")
    @NotNull(message = "Amount is mandatory")
    @Digits(integer = 15, fraction = 2, message = "Amount must have 2 decimal places")
    @DecimalMin(value = "0.0", inclusive = false, message = "Amount must be positive")
    private BigDecimal amount;

    @XmlElement(name = "Currency", required = true)
    @JsonProperty("currency")
    @NotBlank(message = "Currency is mandatory")
    @Size(min=3, max=3)
    private String currency;

    @XmlElement(name = "CreationTimestamp", required = true)
    @JsonProperty("creationTimestamp")
    @NotNull(message = "CreationTimestamp is mandatory")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
    private OffsetDateTime creationTimestamp;

    public Payment() {
        // Default constructor required by JAXB and Jackson
    }

    // Getters and setters

    public UUID getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(UUID transactionId) {
        this.transactionId = transactionId;
    }

    public String getPayerName() {
        return payerName;
    }

    public void setPayerName(String payerName) {
        this.payerName = payerName;
    }

    public String getPayerBank() {
        return payerBank;
    }

    public void setPayerBank(String payerBank) {
        this.payerBank = payerBank;
    }

    public String getPayerCountryCode() {
        return payerCountryCode;
    }

    public void setPayerCountryCode(String payerCountryCode) {
        this.payerCountryCode = payerCountryCode;
    }

    public String getPayerAccount() {
        return payerAccount;
    }

    public void setPayerAccount(String payerAccount) {
        this.payerAccount = payerAccount;
    }

    public String getPayeeName() {
        return payeeName;
    }

    public void setPayeeName(String payeeName) {
        this.payeeName = payeeName;
    }

    public String getPayeeBank() {
        return payeeBank;
    }

    public void setPayeeBank(String payeeBank) {
        this.payeeBank = payeeBank;
    }

    public String getPayeeCountryCode() {
        return payeeCountryCode;
    }

    public void setPayeeCountryCode(String payeeCountryCode) {
        this.payeeCountryCode = payeeCountryCode;
    }

    public String getPayeeAccount() {
        return payeeAccount;
    }

    public void setPayeeAccount(String payeeAccount) {
        this.payeeAccount = payeeAccount;
    }

    public String getPaymentInstruction() {
        return paymentInstruction;
    }

    public void setPaymentInstruction(String paymentInstruction) {
        this.paymentInstruction = paymentInstruction;
    }

    public LocalDate getExecutionDate() {
        return executionDate;
    }

    public void setExecutionDate(LocalDate executionDate) {
        this.executionDate = executionDate;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public OffsetDateTime getCreationTimestamp() {
        return creationTimestamp;
    }

    public void setCreationTimestamp(OffsetDateTime creationTimestamp) {
        this.creationTimestamp = creationTimestamp;
    }
}

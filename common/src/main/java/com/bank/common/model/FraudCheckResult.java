package com.bank.common.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import jakarta.xml.bind.annotation.*;

import java.time.OffsetDateTime;

@XmlRootElement(name = "FraudCheckResult")
@XmlAccessorType(XmlAccessType.FIELD)
@JsonPropertyOrder({"transactionId", "approvalStatus", "message", "timestamp"})
public class FraudCheckResult {

    public enum ApprovalStatus {
        APPROVED, REJECTED
    }

    @XmlElement(name = "TransactionId", required = true)
    @JsonProperty("transactionId")
    private String transactionId;

    @XmlElement(name = "ApprovalStatus", required = true)
    @JsonProperty("approvalStatus")
    private ApprovalStatus approvalStatus;

    @XmlElement(name = "Message", required = true)
    @JsonProperty("message")
    private String message;

    @XmlElement(name = "Timestamp", required = true)
    @JsonProperty("timestamp")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
    private OffsetDateTime timestamp;

    public FraudCheckResult() {
        // Default constructor for JAXB and Jackson
    }

    public FraudCheckResult(String transactionId, ApprovalStatus approvalStatus, String message, OffsetDateTime timestamp) {
        this.transactionId = transactionId;
        this.approvalStatus = approvalStatus;
        this.message = message;
        this.timestamp = timestamp;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public ApprovalStatus getApprovalStatus() {
        return approvalStatus;
    }

    public void setApprovalStatus(ApprovalStatus approvalStatus) {
        this.approvalStatus = approvalStatus;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public OffsetDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(OffsetDateTime timestamp) {
        this.timestamp = timestamp;
    }
}

# Payment Fraud Check PoC

## Project Description

This Proof of Concept (PoC) implements a Payment Fraud Check system for a banking payment processing scenario. The system ensures payments are validated and checked against fraud blacklists before honoring the payment.

There are three main systems:

- **Payment Processing System (PPS)**: Receives payment requests, performs validation, and initiates fraud checks.
- **Broker System (BS)**: Acts as an intermediary between PPS and the Fraud Check System, converting between JSON and XML message formats.
- **Fraud Check System (FCS)**: Receives XML messages for fraud checks, evaluates payments against blacklists, and returns approval or rejection.

---

## Solutions

### Solution 1: Messaging-Based Interface Between PPS and BS

- Communication between PPS and BS is done via Kafka messaging with JSON payloads.
- Communication between BS and FCS is done via Kafka messaging with XML payloads.
- Internal component communication uses messaging.
- PPS listens to Kafka topic `pps.payments.in` for incoming payments.
- Fraud check results are returned asynchronously via Kafka topic `bs.fraud.response`.

### Solution 2: REST API-Based Interface Between PPS and BS

- Communication between PPS and BS is via REST API with JSON payloads.
- Communication between BS and FCS remains Kafka messaging with XML payloads.
- PPS exposes REST endpoints for payment submission and status retrieval.
- Fraud check results are asynchronously received by PPS from Kafka topics.

---

## Features

- Validation of payment fields including UUID transaction ID, ISO country and currency codes, and mandatory fields.
- Fraud check against blacklists of names, countries, banks, and payment instructions.
- Audit logging for all significant events across all components.
- JSON and XML payload transformations handled via Apache Camel.
- Kafka used as open-source messaging middleware.
- Apache Camel routes implement the integration workflows.
- Containerized Docker images per component.
- Kubernetes/OpenShift deployment descriptors included.
- Designed using industry best practices, design patterns, and validation mechanisms.

---

## Prerequisites

- Java 11 or later
- Maven 3.6+
- Apache Kafka cluster running locally or accessible remotely (default expects localhost:9092)
- Docker (for container builds)
- Kubernetes or OpenShift cluster (optional for deployment)
- Internet access to download dependencies

---

## Installation and Setup

1. **Clone the repository**

   
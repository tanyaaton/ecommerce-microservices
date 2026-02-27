# E-commerce Microservices with Saga Pattern

![Version](https://img.shields.io/badge/version-1.0.0-blue.svg)
![Java](https://img.shields.io/badge/Java-17-orange.svg)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.12-green.svg)
![Last Updated](https://img.shields.io/badge/last%20updated-2025--05--26-brightgreen.svg)

A professional implementation of an e-commerce system using microservice architecture with Saga pattern for distributed transaction management.

*Created by: hacisimsek*  
*Last Updated: 2025-05-26 18:40:03*

## Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Microservices](#microservices)
- [Technologies](#technologies)
- [Saga Pattern Implementation](#saga-pattern-implementation)
- [Project Structure](#project-structure)
- [Setup Instructions](#setup-instructions)
- [API Documentation](#api-documentation)
- [Testing](#testing)
- [Contributing](#contributing)

## Overview

This project implements a robust e-commerce system using a microservices architecture. The system handles order processing, inventory management, payment processing, shipping logistics, and customer notifications while maintaining data consistency across distributed services through the Saga pattern.

## Architecture

### High-Level System Architecture

```mermaid
graph TB
    subgraph "Client Layer"
        Client[Web/Mobile Clients]
        Frontend[MVP Frontend<br/>Port 3000]
    end
    
    subgraph "API Gateway Layer"
        Gateway[API Gateway<br/>Port 8080<br/>Spring Cloud Gateway]
    end
    
    subgraph "Service Discovery"
        Eureka[Service Registry<br/>Port 8761<br/>Netflix Eureka]
    end
    
    subgraph "Microservices Layer"
        OrderSvc[Order Service<br/>Port 8081]
        InventorySvc[Inventory Service<br/>Port 8082]
        PaymentSvc[Payment Service<br/>Port 8083]
        NotificationSvc[Notification Service<br/>Port 8084]
        ShippingSvc[Shipping Service<br/>Port 8085]
    end
    
    subgraph "Event Streaming"
        Kafka[Apache Kafka<br/>Port 9092]
        Zookeeper[Zookeeper<br/>Port 2181]
    end
    
    subgraph "Data Layer"
        PostgreSQL[(PostgreSQL<br/>Port 5432<br/>Order, Payment, Shipping)]
        MongoDB[(MongoDB<br/>Port 27017<br/>Inventory, Notification)]
        Redis[(Redis<br/>Port 6379<br/>Cache)]
    end
    
    Client --> Frontend
    Frontend --> Gateway
    Client --> Gateway
    
    Gateway --> OrderSvc
    Gateway --> InventorySvc
    Gateway --> PaymentSvc
    Gateway --> NotificationSvc
    Gateway --> ShippingSvc
    
    OrderSvc -.->|Register| Eureka
    InventorySvc -.->|Register| Eureka
    PaymentSvc -.->|Register| Eureka
    NotificationSvc -.->|Register| Eureka
    ShippingSvc -.->|Register| Eureka
    Gateway -.->|Discover| Eureka
    
    OrderSvc -->|Publish/Subscribe| Kafka
    InventorySvc -->|Publish/Subscribe| Kafka
    PaymentSvc -->|Publish/Subscribe| Kafka
    NotificationSvc -->|Subscribe| Kafka
    ShippingSvc -->|Publish/Subscribe| Kafka
    
    Kafka --> Zookeeper
    
    OrderSvc --> PostgreSQL
    PaymentSvc --> PostgreSQL
    ShippingSvc --> PostgreSQL
    InventorySvc --> MongoDB
    NotificationSvc --> MongoDB
    NotificationSvc --> Redis
    
    style Gateway fill:#4CAF50
    style Eureka fill:#2196F3
    style Kafka fill:#FF9800
    style PostgreSQL fill:#336791
    style MongoDB fill:#47A248
    style Redis fill:#DC382D
```

### Microservices Communication Pattern

```mermaid
graph LR
    subgraph "Synchronous Communication"
        Client[Client] -->|HTTP/REST| Gateway[API Gateway]
        Gateway -->|HTTP/REST| Services[Microservices]
    end
    
    subgraph "Asynchronous Communication"
        Services -->|Events| Kafka[Kafka Topics]
        Kafka -->|Events| Services
    end
    
    subgraph "Service Discovery"
        Services -.->|Register/Heartbeat| Eureka[Eureka Server]
        Gateway -.->|Service Lookup| Eureka
    end
    
    style Gateway fill:#4CAF50
    style Kafka fill:#FF9800
    style Eureka fill:#2196F3
```

## Microservices

1. **Order Service**:
    - Manages order creation and lifecycle
    - Initiates the order saga process
    - Tracks order status throughout the saga

2. **Inventory Service**:
    - Manages product inventory
    - Handles inventory reservation during order processing
    - Provides inventory availability checks

3. **Payment Service**:
    - Processes customer payments
    - Manages payment refunds for compensation transactions
    - Tracks payment status

4. **Shipping Service**:
    - Creates shipments for orders
    - Generates tracking information
    - Manages delivery status

5. **Notification Service**:
    - Sends notifications to customers
    - Supports multiple notification channels
    - Tracks notification delivery status

6. **Infrastructure Services**:
    - **Service Registry**: Service discovery with Eureka
    - **API Gateway**: Routing and cross-cutting concerns

## Technologies

- **Java 17**: Core programming language
- **Spring Boot 3.2.12**: Application framework
- **Spring Cloud**: Microservices toolkit
- **Apache Kafka**: Event streaming platform for service communication
- **Databases**:
    - **PostgreSQL**: For Order, Payment, and Shipping services
    - **MongoDB**: For Inventory and Notification services
    - **Redis**: For caching and temporary data storage
- **Docker & Docker Compose**: Containerization and orchestration
- **Maven**: Build and dependency management

## Saga Pattern Implementation

This project implements the **Choreography-based Saga Pattern** for distributed transaction management across microservices.

### Saga Pattern Overview

```mermaid
graph LR
    subgraph "Choreography-based Saga"
        A[Service A] -->|Event| B[Event Bus]
        B -->|Event| C[Service B]
        C -->|Event| B
        B -->|Event| D[Service C]
        D -->|Event| B
        B -->|Event| A
    end
    
    style B fill:#FF9800
```

### Complete Order Processing Saga Flow

```mermaid
sequenceDiagram
    participant Client
    participant API Gateway
    participant Order Service
    participant Kafka
    participant Inventory Service
    participant Payment Service
    participant Shipping Service
    participant Notification Service
    
    Client->>API Gateway: POST /api/orders
    API Gateway->>Order Service: Create Order
    
    activate Order Service
    Order Service->>Order Service: Create Order (PENDING)
    Order Service->>Kafka: Publish OrderCreatedEvent
    deactivate Order Service
    
    Order Service-->>API Gateway: Order Created Response
    API Gateway-->>Client: 201 Created
    
    Kafka->>Inventory Service: OrderCreatedEvent
    activate Inventory Service
    Inventory Service->>Inventory Service: Check Availability
    alt Inventory Available
        Inventory Service->>Inventory Service: Reserve Inventory
        Inventory Service->>Kafka: Publish InventoryReservedEvent
    else Inventory Not Available
        Inventory Service->>Kafka: Publish InventoryReservationFailedEvent
    end
    deactivate Inventory Service
    
    Kafka->>Order Service: InventoryReservedEvent
    Order Service->>Order Service: Update Status (INVENTORY_RESERVED)
    
    Kafka->>Notification Service: OrderCreatedEvent
    Notification Service->>Notification Service: Send Order Confirmation
    
    Kafka->>Payment Service: InventoryReservedEvent
    activate Payment Service
    Payment Service->>Payment Service: Process Payment
    alt Payment Success
        Payment Service->>Kafka: Publish PaymentProcessedEvent
    else Payment Failed
        Payment Service->>Kafka: Publish PaymentFailedEvent
    end
    deactivate Payment Service
    
    Kafka->>Order Service: PaymentProcessedEvent
    Order Service->>Order Service: Update Status (PAYMENT_COMPLETED)
    
    Kafka->>Notification Service: PaymentProcessedEvent
    Notification Service->>Notification Service: Send Payment Confirmation
    
    Kafka->>Shipping Service: PaymentProcessedEvent
    activate Shipping Service
    Shipping Service->>Shipping Service: Create Shipment
    alt Shipping Success
        Shipping Service->>Kafka: Publish ShipmentProcessedEvent
    else Shipping Failed
        Shipping Service->>Kafka: Publish ShipmentFailedEvent
    end
    deactivate Shipping Service
    
    Kafka->>Order Service: ShipmentProcessedEvent
    Order Service->>Order Service: Update Status (SHIPPED)
    
    Kafka->>Notification Service: ShipmentProcessedEvent
    Notification Service->>Notification Service: Send Shipping Notification
```

### Saga Compensation Flow (Failure Scenario)

```mermaid
sequenceDiagram
    participant Order Service
    participant Kafka
    participant Inventory Service
    participant Payment Service
    participant Notification Service
    
    Note over Order Service,Notification Service: Happy Path Until Payment
    
    Order Service->>Kafka: OrderCreatedEvent
    Kafka->>Inventory Service: OrderCreatedEvent
    Inventory Service->>Inventory Service: Reserve Inventory ✓
    Inventory Service->>Kafka: InventoryReservedEvent
    
    Kafka->>Payment Service: InventoryReservedEvent
    Payment Service->>Payment Service: Process Payment ✗
    Payment Service->>Kafka: PaymentFailedEvent
    
    Note over Order Service,Notification Service: Compensation Begins
    
    Kafka->>Inventory Service: PaymentFailedEvent
    activate Inventory Service
    Inventory Service->>Inventory Service: Release Reserved Inventory
    Inventory Service->>Inventory Service: Rollback Compensation
    deactivate Inventory Service
    
    Kafka->>Order Service: PaymentFailedEvent
    Order Service->>Order Service: Update Status (FAILED)
    
    Kafka->>Notification Service: PaymentFailedEvent
    Notification Service->>Notification Service: Send Failure Notification
    
    Note over Order Service,Notification Service: Saga Compensated Successfully
```

### Order Status State Machine

```mermaid
stateDiagram-v2
    [*] --> PENDING: Order Created
    
    PENDING --> INVENTORY_RESERVED: Inventory Reserved
    PENDING --> CANCELLED: Inventory Failed
    
    INVENTORY_RESERVED --> PAYMENT_COMPLETED: Payment Success
    INVENTORY_RESERVED --> FAILED: Payment Failed
    
    PAYMENT_COMPLETED --> SHIPPED: Shipment Created
    PAYMENT_COMPLETED --> FAILED: Shipment Failed
    
    SHIPPED --> COMPLETED: Delivery Confirmed
    
    CANCELLED --> [*]
    FAILED --> [*]
    COMPLETED --> [*]
    
    note right of PENDING
        Initial state when
        order is created
    end note
    
    note right of FAILED
        Compensation transactions
        executed automatically
    end note
```

### Kafka Topics and Event Flow

```mermaid
graph TB
    subgraph "Event Publishers"
        OrderSvc[Order Service]
        InventorySvc[Inventory Service]
        PaymentSvc[Payment Service]
        ShippingSvc[Shipping Service]
    end
    
    subgraph "Kafka Topics"
        OrderTopic[order-events]
        InventoryTopic[inventory-events]
        PaymentTopic[payment-events]
        ShippingTopic[shipping-events]
    end
    
    subgraph "Event Subscribers"
        OrderSub[Order Service]
        InventorySub[Inventory Service]
        PaymentSub[Payment Service]
        NotificationSub[Notification Service]
    end
    
    OrderSvc -->|OrderCreatedEvent| OrderTopic
    InventorySvc -->|InventoryReservedEvent<br/>InventoryReservationFailedEvent| InventoryTopic
    PaymentSvc -->|PaymentProcessedEvent<br/>PaymentFailedEvent| PaymentTopic
    ShippingSvc -->|ShipmentProcessedEvent<br/>ShipmentFailedEvent| ShippingTopic
    
    OrderTopic -->|Subscribe| InventorySub
    OrderTopic -->|Subscribe| NotificationSub
    
    InventoryTopic -->|Subscribe| OrderSub
    InventoryTopic -->|Subscribe| PaymentSub
    
    PaymentTopic -->|Subscribe| OrderSub
    PaymentTopic -->|Subscribe| InventorySub
    PaymentTopic -->|Subscribe| NotificationSub
    
    ShippingTopic -->|Subscribe| OrderSub
    ShippingTopic -->|Subscribe| NotificationSub
    
    style OrderTopic fill:#FF6B6B
    style InventoryTopic fill:#4ECDC4
    style PaymentTopic fill:#45B7D1
    style ShippingTopic fill:#FFA07A
```

### Event-Driven Architecture Details

#### Event Types and Handlers

| Service | Publishes | Subscribes To | Compensation Action |
|---------|-----------|---------------|---------------------|
| **Order Service** | `OrderCreatedEvent` | `InventoryReservedEvent`<br/>`InventoryReservationFailedEvent`<br/>`PaymentProcessedEvent`<br/>`PaymentFailedEvent`<br/>`ShipmentProcessedEvent`<br/>`ShipmentFailedEvent` | Update order status |
| **Inventory Service** | `InventoryReservedEvent`<br/>`InventoryReservationFailedEvent` | `OrderCreatedEvent`<br/>`PaymentFailedEvent` | Release reserved inventory |
| **Payment Service** | `PaymentProcessedEvent`<br/>`PaymentFailedEvent` | `InventoryReservedEvent` | Refund payment (if needed) |
| **Shipping Service** | `ShipmentProcessedEvent`<br/>`ShipmentFailedEvent` | `PaymentProcessedEvent` | Cancel shipment |
| **Notification Service** | None | `OrderCreatedEvent`<br/>`PaymentProcessedEvent`<br/>`PaymentFailedEvent`<br/>`ShipmentProcessedEvent` | Send notifications |

### Saga Guarantees

1. **Atomicity**: Either all steps complete successfully, or compensating transactions restore the system to a consistent state
2. **Consistency**: Each service maintains its own data consistency
3. **Isolation**: Services operate independently without locking shared resources
4. **Durability**: Events are persisted in Kafka, ensuring no message loss

### Compensation Transaction Rules

- **Inventory Reservation Failure** → Order cancelled immediately
- **Payment Failure** → Inventory released, order marked as failed
- **Shipping Failure** → Payment refunded, inventory released, order marked as failed
- **All Failures** → Customer notified with appropriate message

## Project Structure

```
ecommerce-microservices/
├── pom.xml                          # Parent POM
├── common-library/                  # Shared code between services
├── service-registry/                # Eureka Service Discovery
├── api-gateway/                     # Spring Cloud Gateway
├── order-service/                   # Order management
├── inventory-service/               # Inventory management
├── payment-service/                 # Payment processing
├── notification-service/            # Notification handling
├── shipping-service/                # Shipping management
├── mvp-frontend/                    # Browser UI for MVP flow testing
└── docker-compose.yml               # Docker composition for all services
```

## Setup Instructions

### Prerequisites

- Java 17
- Maven 3.8+
- Podman with Compose support (or Docker)

#### Installing Java, Maven, and Gradle on Windows

**Using WinGet (Windows 11, recommended):**
```powershell
# Install Java (Eclipse Temurin)
winget install EclipseAdoptium.Temurin.21.JDK

# Install Maven
winget install Apache.Maven

# Install Gradle
winget install Gradle.Gradle

# Verify installations
java -version
mvn -version
gradle -version
```

**Using Scoop (Alternative):**
```powershell
# Install Scoop
Set-ExecutionPolicy RemoteSigned -Scope CurrentUser
irm get.scoop.sh | iex

# Add Java bucket
scoop bucket add java

# Install tools
scoop install temurin21-jdk
scoop install maven
scoop install gradle
```

**Using Chocolatey (Alternative):**
```powershell
# Install Chocolatey (as Administrator)
Set-ExecutionPolicy Bypass -Scope Process -Force
[System.Net.ServicePointManager]::SecurityProtocol = [System.Net.ServicePointManager]::SecurityProtocol -bor 3072
iex ((New-Object System.Net.WebClient).DownloadString('https://community.chocolatey.org/install.ps1'))

# Install tools
choco install temurin21
choco install maven
choco install gradle
```

### Installing Podman

#### macOS
```bash
# Install Podman
brew install podman

# Install Podman Desktop (GUI application)
brew install --cask podman-desktop

# Initialize and start Podman machine
podman machine init
podman machine start

# Verify installation
podman --version
podman compose version
```

#### Linux (Ubuntu/Debian)
```bash
# Install Podman
sudo apt-get update
sudo apt-get install -y podman

# Install Podman Compose
pip3 install podman-compose

# Verify installation
podman --version
podman-compose --version
```

#### Linux (Fedora/RHEL/CentOS)
```bash
# Install Podman (usually pre-installed)
sudo dnf install -y podman

# Install Podman Compose
pip3 install podman-compose

# Verify installation
podman --version
podman-compose --version
```

#### Windows
1. Download and install [Podman Desktop](https://podman-desktop.io/downloads)
2. Podman Desktop includes Podman and Compose support
3. Follow the installation wizard
4. Verify installation in PowerShell:
```powershell
podman --version
podman compose version
```

### Running the Application

#### Option 1: Using Podman Compose (Build from Source - Recommended)

This method builds all services from source code using Maven inside containers.

1. **Clone the repository**:
```bash
git clone https://github.com/hacisimsek/ecommerce-microservices.git
cd ecommerce-microservices
```

2. **Start all services** (builds and runs):
```bash
podman compose -f podman-compose.yml up --build -d
```

> This will:
> - Build all Maven projects from source inside containers
> - Create Docker images for each service
> - Start all infrastructure services (Kafka, PostgreSQL, MongoDB, Redis)
> - Start all microservices with proper dependencies
> - Start the frontend

3. **Check service status**:
```bash
podman compose -f podman-compose.yml ps
```

4. **View logs**:
```bash
# All services
podman compose -f podman-compose.yml logs -f

# Specific service
podman compose -f podman-compose.yml logs -f order-service
```

5. **Stop all services**:
```bash
podman compose -f podman-compose.yml down
```

6. **Stop and remove volumes**:
```bash
podman compose -f podman-compose.yml down -v
```

#### Option 2: Using Docker Compose (Pre-built JARs)

This method uses pre-built JAR files from your local Maven build.

1. **Clone the repository**:
```bash
git clone https://github.com/hacisimsek/ecommerce-microservices.git
cd ecommerce-microservices
```

2. **Build all jars**:
```bash
./mvnw -DskipTests clean package
```

3. **Start all services**:
```bash
docker compose up -d
```

> This uses the jar files generated by step 2 from each module's `target/` directory.

4. **Wait until the full stack is ready**:
```bash
./scripts/wait-for-stack-ready.sh
```

Expected success output:
```text
stack-ready
```

### Accessing Services

Once all services are running, you can access:

```bash
# Eureka Service Registry Dashboard
http://localhost:8761

# API Gateway Health Check
http://localhost:8080/actuator/health

# Kafka UI - Monitor Topics, Messages, and Consumers
http://localhost:8090

# pgAdmin - PostgreSQL Database Management
http://localhost:5050

# MVP Frontend Test Console
http://localhost:3000
```

### Kafka UI Features

The Kafka UI provides a web interface to monitor and manage Kafka:

- **Topics**: View all Kafka topics (order-events, inventory-events, payment-events, shipping-events)
- **Messages**: Browse and search messages in real-time
- **Consumers**: Monitor consumer groups and their lag
- **Brokers**: Check broker health and configuration
- **Schema Registry**: View message schemas (if configured)

**Useful for debugging:**
- See what events are being published
- Verify event payloads and structure
- Monitor consumer lag and processing
- Troubleshoot message delivery issues

### pgAdmin Features

pgAdmin provides a web-based PostgreSQL management interface with **automatic server configuration**:

**Login Credentials:**
- Email: `admin@admin.com`
- Password: `admin`

**Automatic Setup:**
The PostgreSQL server is **pre-configured automatically**! Just:
1. Access pgAdmin at `http://localhost:5050`
2. Login with the credentials above
3. Expand "Servers" → "Ecommerce PostgreSQL" in the left sidebar
4. The connection is already configured and password is saved!

**Available Databases:**
- `order_db` - Order Service data (orders, order_items)
- `payment_db` - Payment Service data (payments)
- `shipping_db` - Shipping Service data (shipments)

**Pre-configured Connection:**
- Host: `postgres`
- Port: `5432`
- Username: `postgres`
- Password: Automatically saved
- Maintenance DB: `postgres`

**Useful for debugging:**
- Query order data directly
- Check payment records
- Verify shipment creation
- Monitor database schema
- Execute SQL queries
- View table relationships
- No manual configuration needed!

### MVP Frontend Console

The project includes a lightweight frontend app for manual end-to-end testing:

- URL: `http://localhost:3000`
- Backend proxy: `http://localhost:3000/gateway/*` -> `api-gateway:8080`
- Main capabilities:
  - Create and list inventory items
  - Create an order using inventory product IDs
  - Track order/payment/shipping/notification records in one screen
  - Check inventory availability

## Development Workflow

### Making Changes to a Service

When you modify code in any service (e.g., inventory-service):

#### Quick Rebuild and Restart
```bash
# Rebuild only the changed service
podman compose -f podman-compose.yml up --build --force-recreate inventory-service -d

# View logs
podman compose -f podman-compose.yml logs -f inventory-service
```

#### Run Tests Before Building
```bash
# One-time setup: Create Maven repository volume and build common-library
podman volume create maven-repo
podman run --rm -v $(pwd):/app -v maven-repo:/root/.m2 -w /app maven:3.9-eclipse-temurin-17 \
  bash -c "mvn -N install && mvn -f common-library/pom.xml clean install -DskipTests"

# Run unit tests for a specific service
podman run --rm -v $(pwd):/app -v maven-repo:/root/.m2 -w /app maven:3.9-eclipse-temurin-17 \
  mvn -f inventory-service/pom.xml test

# Run all tests
podman run --rm -v $(pwd):/app -v maven-repo:/root/.m2 -w /app maven:3.9-eclipse-temurin-17 \
  mvn test
```

#### Complete Development Cycle
```bash
# 1. Run tests (assumes common-library is already built in maven-repo volume)
podman run --rm -v $(pwd):/app -v maven-repo:/root/.m2 -w /app maven:3.9-eclipse-temurin-17 \
  mvn -f inventory-service/pom.xml clean test

# 2. If tests pass, rebuild and restart
podman compose -f podman-compose.yml up --build --force-recreate inventory-service -d

# 3. Verify the service
curl http://localhost:8082/actuator/health
```

**Note**: The `maven-repo` volume persists the Maven local repository, so you only need to build common-library once unless you modify it.

### Common Development Commands

```bash
# Rebuild specific service
podman compose -f podman-compose.yml up --build --force-recreate <service-name> -d

# View logs
podman compose -f podman-compose.yml logs -f <service-name>

# Restart without rebuilding
podman compose -f podman-compose.yml restart <service-name>

# Execute command in container
podman compose -f podman-compose.yml exec <service-name> bash

# Run integration tests
podman run --rm -v $(pwd):/app -w /app maven:3.9-eclipse-temurin-17 \
  mvn verify -P integration-test
```

For detailed development workflows, debugging, and best practices, see [PODMAN-COMPOSE-README.md](PODMAN-COMPOSE-README.md).

## API Documentation

### Order Service

#### Create an Order
```
POST /api/orders
Content-Type: application/json

{
  "customerId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "items": [
    {
      "productId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
      "productName": "Smartphone",
      "quantity": 1,
      "price": 799.99
    }
  ]
}
```

#### Get Order by ID
```
GET /api/orders/{orderId}
```

#### Get All Customer Orders
```
GET /api/orders/customer/{customerId}
```

### Inventory Service

#### Create Inventory Item
```
POST /api/inventory
Content-Type: application/json

{
  "name": "Smartphone",
  "description": "Latest smartphone model",
  "quantity": 100
}
```

#### Check Product Availability
```
GET /api/inventory/check?productId={productId}&quantity={quantity}
```

### Payment Service

#### Get Payment by Order ID
```
GET /api/payments/order/{orderId}
```

### Shipping Service

#### Get Shipment by Order ID
```
GET /api/shipping/order/{orderId}
```

### Notification Service

#### Get Customer Notifications
```
GET /api/notifications/customer/{customerId}
```

## Testing

### Unit Tests
```bash
mvn test
```

### Integration Tests
```bash
mvn verify -P integration-test
```

### End-to-End Testing
Use the MVP frontend (`http://localhost:3000`), Postman, or curl to test the full order processing flow:

1. Create an inventory item
2. Create an order
3. Check order status
4. Verify payment creation
5. Verify shipment creation
6. Verify notifications

## Contributing

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add some amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Create a new Pull Request

---

*© 2025 hacisimsek. All rights reserved.*

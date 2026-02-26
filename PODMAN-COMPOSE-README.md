# Podman Compose Setup for E-Commerce Microservices

This guide explains how to build and run the e-commerce microservices using Podman Compose.

## Prerequisites

- Podman installed on your system
- Podman Compose installed (`pip install podman-compose`)
- At least 8GB of RAM available
- Sufficient disk space for building Maven projects and Docker images

## Project Structure

The project includes the following services:
- **common-library**: Shared library used by all services
- **service-registry**: Eureka service registry (port 8761)
- **api-gateway**: API Gateway (port 8080)
- **order-service**: Order management (port 8081)
- **inventory-service**: Inventory management (port 8082)
- **payment-service**: Payment processing (port 8083)
- **notification-service**: Notifications (port 8084)
- **shipping-service**: Shipping management (port 8085)
- **mvp-frontend**: Frontend UI (port 3000)

### Infrastructure Services:
- **Kafka**: Message broker (ports 9092, 29092)
- **Zookeeper**: Kafka coordination (port 2181)
- **PostgreSQL**: Database for order, payment, and shipping services (port 5432)
- **MongoDB**: Database for inventory and notification services (port 27017)
- **Redis**: Cache for notification service (port 6379)

## Building and Running

### 1. Build and Start All Services

```bash
podman-compose -f podman-compose.yml up --build
```

This command will:
- Build all Maven projects from source
- Create Docker images for each service
- Start all infrastructure services (Kafka, PostgreSQL, MongoDB, Redis)
- Start all microservices in the correct order

### 2. Start Services in Detached Mode

```bash
podman-compose -f podman-compose.yml up --build -d
```

### 3. View Logs

View logs for all services:
```bash
podman-compose -f podman-compose.yml logs -f
```

View logs for a specific service:
```bash
podman-compose -f podman-compose.yml logs -f order-service
```

### 4. Stop Services

```bash
podman-compose -f podman-compose.yml down
```

### 5. Stop and Remove Volumes

```bash
podman-compose -f podman-compose.yml down -v
```

## Service Startup Order

The services start in the following order:

1. **Infrastructure**: Zookeeper, Kafka, PostgreSQL, MongoDB, Redis
2. **Common Library**: Built first as a dependency
3. **Service Registry**: Eureka server starts with health checks
4. **Microservices**: All business services wait for service registry to be healthy
5. **API Gateway**: Starts after all microservices are running
6. **Frontend**: Starts after API Gateway is ready

## Accessing Services

- **Frontend**: http://localhost:3000
- **API Gateway**: http://localhost:8080
- **Service Registry (Eureka)**: http://localhost:8761
- **Order Service**: http://localhost:8081
- **Inventory Service**: http://localhost:8082
- **Payment Service**: http://localhost:8083
- **Notification Service**: http://localhost:8084
- **Shipping Service**: http://localhost:8085

## Health Checks

The service registry includes a health check that ensures it's fully started before dependent services begin. You can check the health status:

```bash
curl http://localhost:8761/actuator/health
```

## Troubleshooting

### Services fail to start

1. Check if all required ports are available
2. Ensure you have enough memory (at least 8GB recommended)
3. Check logs for specific service errors:
   ```bash
   podman-compose -f podman-compose.yml logs service-name
   ```

### Build failures

1. Ensure you have a stable internet connection for Maven dependencies
2. Clear Maven cache if needed:
   ```bash
   podman-compose -f podman-compose.yml down
   podman volume prune
   ```

### Database connection issues

1. Wait for PostgreSQL and MongoDB to fully initialize
2. Check database logs:
   ```bash
   podman-compose -f podman-compose.yml logs postgres
   podman-compose -f podman-compose.yml logs mongodb
   ```

## Rebuilding Specific Services

To rebuild a specific service without rebuilding everything:

```bash
podman-compose -f podman-compose.yml up --build --force-recreate order-service
```

## Development Workflow

1. Make changes to your code
2. Rebuild the specific service:
   ```bash
   podman-compose -f podman-compose.yml up --build --force-recreate service-name
   ```
3. The service will restart with your changes

## Differences from docker-compose.yml

The `podman-compose.yml` file differs from `docker-compose.yml` in the following ways:

1. **Builds from source**: Uses Dockerfiles to build Maven projects instead of mounting pre-built JARs
2. **Multi-stage builds**: Each service uses a multi-stage build for smaller final images
3. **Dependency management**: Proper build order with `depends_on` conditions
4. **Health checks**: Service registry includes health checks for better startup coordination
5. **Environment variables**: Services are configured with Docker-specific profiles

## Clean Up

To completely remove all containers, images, and volumes:

```bash
# Stop and remove containers
podman-compose -f podman-compose.yml down -v

# Remove all built images
podman rmi ecommerce/common-library:latest
podman rmi ecommerce/service-registry:latest
podman rmi ecommerce/order-service:latest
podman rmi ecommerce/inventory-service:latest
podman rmi ecommerce/payment-service:latest
podman rmi ecommerce/notification-service:latest
podman rmi ecommerce/shipping-service:latest
podman rmi ecommerce/api-gateway:latest

# Prune unused resources
podman system prune -a
```

## Notes

- First build will take longer as Maven downloads all dependencies
- Subsequent builds will be faster due to Docker layer caching
- The common-library is built first and cached for other services
- All services use Alpine-based images for smaller size
- Java 17 is used for all services
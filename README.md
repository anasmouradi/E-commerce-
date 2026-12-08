# ShopSphere Backend

Maven reactor containing eight independent Spring Boot projects. Each service retains its own `pom.xml` and can also be opened on its own.

## Open in IntelliJ IDEA

Use **File > Open**, select this folder's `pom.xml`, and import as a Maven project. IntelliJ will load the child services as modules. Use JDK 21.

## Services

- api-gateway
- auth-service
- cart-service
- inventory-service
- notification-service
- order-service
- payment-service
- product-service

These are generated Spring Boot project starters with their configured dependencies. Business features and service-to-service configuration still need implementation.

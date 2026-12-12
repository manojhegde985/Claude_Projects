# Spring Boot notes

A Spring Boot starter is a dependency bundle that pulls in everything needed for a feature, for example spring-boot-starter-web for REST APIs.

@Transactional makes a method run inside a database transaction. If an unchecked exception is thrown, the changes are rolled back.

Resilience4j gives circuit breaker, retry and rate limiter for microservices. A circuit breaker stops calling a failing service for a while to avoid cascading failures.

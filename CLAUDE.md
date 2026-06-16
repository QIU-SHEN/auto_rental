# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Car rental management system (auto_rental) — Spring Boot 3.0.10, Java 17, MyBatis-Plus 3.5.5, MySQL 8.0.

## Build & Run

```bash
# Build
mvn clean package

# Run (starts on port 8888)
mvn spring-boot:run

# Run tests
mvn test

# Run a specific test class
mvn test -Dtest=GeneratorCode
```

The main class is `com.coder.rental.AppServer`.

## Database

MySQL database `auto_rental` at `localhost:3306` (credentials in `application.yml`). Redis at `localhost:6379` (used for token storage).

Tables use two prefixes:
- `sys_*` — system/auth tables (user, dept, permission, role_permission, user_role)
- `busi_*` — business tables (auto_maker, auto_brand, auto_info, customer, maintain, violation, order, rental_type)

All tables use logical delete (`deleted` field) configured via MyBatis-Plus global config.

## Architecture

Standard layered architecture: **controller → service → mapper → entity**.

- **Entities** extend MyBatis-Plus `Serializable` and use Lombok (`@Getter/@Setter`, `@Accessors(chain = true)`). `User` additionally implements Spring Security `UserDetails`. Permission list is stored as a `@TableField(exist = false)` transient field on `User`.
- **Mappers** extend `BaseMapper<T>` from MyBatis-Plus. Custom SQL lives in XML mapper files under `src/main/resources/com/coder/rental/mapper/`.
- **Services** follow the `IService`/`ServiceImpl` split. `ServiceImpl<Mapper, Entity>` provides CRUD via MyBatis-Plus out of the box.
- **Controllers** use `@RestController` with `/rental/{resource}` URL prefix. They return `Result<T>` — the unified response wrapper (code, msg, success, data fields). `Result.success()` for success, `Result.success(T data)` for queries, `Result.fail()` for errors.

## Authentication & Authorization

Spring Security + JWT (Hutool) + Redis, fully stateless (no sessions — `SessionCreationPolicy.STATELESS`).

Login flow:
1. POST to `/rental/user/login` (form login, no auth required)
2. `LoginSuccessHandler` generates JWT, stores it in Redis as `token:{token}`, returns it to client
3. All other requests go through `VerifyTokenFilter` (runs before `UsernamePasswordAuthenticationFilter`), which extracts the token from the `token` header (falls back to `token` query param), validates against Redis, parses the JWT to get the username, loads `UserDetails` via `CustomerUserDetailsService`, and sets `SecurityContextHolder`

Key security files under `com.coder.rental.security`:
- `SecurityConfig` — main Spring Security filter chain configuration
- `VerifyTokenFilter` — pre-login token validation filter
- `CustomerUserDetailsService` — loads user + permissions from DB
- `CustomerPasswordEncoder` — BCrypt password encoding
- `LoginSuccessHandler` / `LoginFailHandler` — login result handlers
- `CustomerAccessDeniedHandler` / `CustomerAnonymousEntryPoint` — 403/401 handlers

JWT config: 30-minute expiry, key `qiushen` (hardcoded in `JWTUtils`).

## Configuration

- `application.yml` — datasource, Redis, MyBatis-Plus (pagination plugin, logical delete, SQL logging enabled via `StdOutImpl`), date format config
- `MybatisPlusConfig` — pagination interceptor for MySQL
- `CORSConfig` — fully permissive CORS (all origins, methods, headers, credentials)
- `GlobalException` — `@RestControllerAdvice` that catches all `Exception` and returns `Result.fail()`
- `MyMetaObjectHandler` — auto-fills `createTime` and `updateTime` on insert/update

## Code Generation

`GeneratorCode` test class can regenerate entity/mapper/service/controller from the database schema. Run it via:

```bash
mvn test -Dtest=GeneratorCode#generatorCode
```

This uses MyBatis-Plus Generator with Freemarker templates. Tables and table prefixes are defined as constants in the test class.

## Key Dependencies

- **ORM**: MyBatis-Plus 3.5.5 (with pagination and code generator)
- **Security**: Spring Security + JWT via `cn.hutool:hutool-jwt`, Redis for token store
- **JSON**: Fastjson2 (Alibaba)
- **Utilities**: Hutool 5.8.26
- **File**: Aliyun OSS SDK, EasyExcel 3.3.3 (Alibaba)
- **API docs**: Springfox Swagger 3.0

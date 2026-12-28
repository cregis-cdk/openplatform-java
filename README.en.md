<p align="center">English | <a href="./README.md">简体中文</a></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/cregis-cdk/.github/main/assets/logo-horizontal-white.svg">
    <img src="https://raw.githubusercontent.com/cregis-cdk/.github/main/assets/logo-horizontal.svg" width="320" alt="Cregis CDK">
  </picture>
</p>

<p align="center">
  <a href="https://cregis-cdk.github.io">Website</a> ·
  <a href="https://github.com/cregis-cdk">GitHub Organization</a> ·
  <a href="https://github.com/cregis-cdk/openplatform-java">Java SDK</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/license-Apache--2.0-blue.svg" alt="License: Apache-2.0">
  <img src="https://img.shields.io/badge/Java-21-orange.svg" alt="Java 21">
  <img src="https://img.shields.io/badge/Maven%20Central-io.github.cregis--cdk-c71a36.svg" alt="Maven Central: io.github.cregis-cdk">
</p>

# Cregis OpenPlatform Java SDK

## Introduction

The official Java SDK for the Cregis Custody Open Platform, covering all business APIs: **OAuth authorization, Treasury Units, addresses, coins / fund control / whitelist, payout / pooling, task approval, merchant & enterprise users, Board (guardians), transaction records, and callback signature verification**.

**Current version: 2.0.3**

**Key Features**

- Sync + async: every API provides a synchronous method and a corresponding `...Async` method; async methods return `CompletableFuture<T>`
- Automatic signing: both Basic and Resource signatures are computed by the SDK, so you never have to assemble the signature string by hand
- Serialization matches the gateway: nested object keys are sorted recursively, array element order is preserved, objects inside arrays are sorted, and fields whose value is `null` are omitted
- Unified entry point `CregisCdkClient`, with services obtained per domain: `oauth()`, `treasury()`, `payout()`, `transaction()`, `merchant()`, `user()`, `board()`, `fundControl()`, `whitelist()`, `callback()`
- Unified error model `CregisSdkException`: retains the original business code and provides `SdkErrorCode` categorization and retryability checks
- Built-in callback signature verification `onCallback` (validates `X-App-Id`, the `X-Timestamp` time window, and HMAC-SHA256)
- Default OkHttp HTTP client, with optional `openplatform-http-netty` (Netty); Spring Boot auto-configuration provided

---

## Access Modes & Vault Environment

The Open Platform supports three access modes. **The vault runtime environment (TEE) is determined by the creation method and the authorizing entity**:

| Access Mode | Identity Relationship | Authorization & Invocation | Who Determines the Vault Environment |
| --- | --- | --- | --- |
| 1. Target enterprise authorizes the developer to act on its behalf | The developer has no Custody enterprise identity; the target enterprise does | The target enterprise completes authorization on the authorization page; the developer uses `authorizationId` to create treasury units, initiate payouts, etc. on behalf of the target enterprise | The target enterprise (its Custody enterprise environment) |
| 2. Developer has its own enterprise and creates treasury units for target customers | The developer has a Custody enterprise identity; target customers do not need one | The developer's enterprise authorizes its own app, then creates treasury units for target customers to use directly | The developer's enterprise (DEDICATED enterprises use an independent TEE) |
| 3. Developer has its own enterprise and creates enterprises on behalf of target customers | The developer has a Custody enterprise identity; customer enterprises are provisioned by the platform | The host enterprise (the developer's own enterprise) completes authorization first, then calls `registerMerchant` to provision customer enterprises, vaults, and projects | The host enterprise's authorization determines the sharing scope (see below) |

**Vault Runtime Environment (TEE) Notes**

- Enterprises created **directly through the Custody platform** are **DEDICATED enterprises**, with an independent TEE environment.
- Enterprises created through the **third-party platform API** (`merchant/register`) are all of the **SHARED shared TEE type**, with two sharing modes:
  - **Public security domain**: when no independent DEDICATED enterprise provides a TEE environment, the enterprise shares the platform's public TEE security environment.
  - **Private security domain**: when the business service provider (developer) has registered a DEDICATED enterprise in Custody, the enterprises it provisions for merchants share that independent TEE (private security domain).
- In mode 3, the environment of hosted enterprises is determined automatically by the host enterprise authorization — no environment parameters are needed.
- Corresponding SDK methods: authorization `client.oauth().getAuthorizationUrl(...)`; mode 3 enterprise provisioning `client.merchant().registerMerchant(request, authorizationId)`.

---

## Table of Contents

- [Introduction](#introduction)
- [Access Modes & Vault Environment](#access-modes--vault-environment)
- [Requirements](#requirements)
- [Installation](#installation)
- [Modules](#modules)
- [Quick Start](#quick-start)
- [Configuration](#configuration)
- [Authentication & Signing](#authentication--signing)
- [API Reference](#api-reference)
  - [OAuth](#oauth)
  - [Merchant Registration](#merchant-registration)
  - [Users](#users)
  - [Board](#board)
  - [Treasury Units](#treasury-units)
  - [Addresses](#addresses)
  - [Coins / Fund Control / Whitelist](#coins--fund-control--whitelist)
  - [Payout / Pooling](#payout--pooling)
  - [Task Approval](#task-approval)
  - [Transaction Records](#transaction-records)
- [Callback Verification](#callback-verification)
- [Error Handling](#error-handling)
- [Environment URLs](#environment-urls)
- [Versions & Changes](#versions--changes)
- [Related Links](#related-links)
- [License](#license)

---

## Requirements

| Item | Requirement |
|---|---|
| JDK | **21+** (`maven.compiler.source/target` in `pom.xml` are both `21`) |
| Maven | 3.8+; the repository bundles `./mvnw`, so no local Maven installation is required |
| Optional | Netty HTTP client: requires adding `io.netty:netty-all` (4.2.x, declared as `provided` in `openplatform-http-netty`) |
| Optional | Spring Boot Starter: requires **Spring Boot 4** (build baseline `4.0.11`) |

---

## Installation

### Maven

```xml
<dependency>
    <groupId>io.github.cregis-cdk</groupId>
    <artifactId>openplatform-sdk</artifactId>
    <version>2.0.3</version>
</dependency>
```

### Gradle

```groovy
implementation 'io.github.cregis-cdk:openplatform-sdk:2.0.3'
```

Maven Central page: <https://central.sonatype.com/artifact/io.github.cregis-cdk/openplatform-sdk>.

Build from source (standalone repo root, or under `openplatform-sdk/java/` in the monorepo):

```bash
./mvnw -pl openplatform-sdk -am install -DskipTests
```

Run tests:

```bash
./mvnw -pl openplatform-sdk -am test          # unit tests
./mvnw -pl openplatform-sdk -am verify        # all tests (including integration tests, auto-skipped when credentials are missing)
```

---

## Modules

| Module | Coordinates | Description |
|---|---|---|
| `openplatform-parent` | `io.github.cregis-cdk:openplatform-parent` | Parent POM, unified versions and dependency management (the `<parent>` of each module) |
| `openplatform-sdk` | `io.github.cregis-cdk:openplatform-sdk` | Core SDK: signing, HTTP abstraction, error model, DTOs, default OkHttp implementation |
| `openplatform-http-netty` | `io.github.cregis-cdk:openplatform-http-netty` | Optional Netty HTTP client (you must add `io.netty:netty-all` 4.2.x yourself) |
| `openplatform-spring-boot-starter` | `io.github.cregis-cdk:openplatform-spring-boot-starter` | Spring Boot 4 auto-configuration (config prefix `cregis.sdk`); Netty client is an optional dependency |

The Java package root is `io.github.cregiscdk.openplatform`.

> Migration note: the old package name `com.cregis.sdk.*` was changed to `io.github.cregiscdk.openplatform.*` in 1.x (2.0.0 then moved from `io.github.cregiskit.openplatform.*` to the current package name); when upgrading, update imports and dependency coordinates accordingly.

---

## Quick Start

```java
import io.github.cregiscdk.openplatform.CregisCdkClient;
import io.github.cregiscdk.openplatform.core.config.SdkConfig;
import io.github.cregiscdk.openplatform.dto.model.PayTo;
import io.github.cregiscdk.openplatform.dto.request.*;
import io.github.cregiscdk.openplatform.dto.response.*;

import java.util.List;

SdkConfig config = SdkConfig.builder()
        .appId("your-app-id")            // App ID (UUID)
        .appSecret("your-app-secret")
        .baseUrl("https://custody-sit.cregis.ae/openplatform")
        .build();

CregisCdkClient client = new CregisCdkClient(config);

// 1. Get the authorization URL (Basic signature)
AuthorizationResponse auth = client.oauth().getAuthorizationUrl(
        GetAuthorizationUrlRequest.builder()
                .permissions(List.of("treasury:read", "payout:create")) // Optional; defaults to ['read'] if omitted
                .state("random-state")
                .callback("https://your-app.com/oauth/callback")
                .token("your-user-token")                                // Required, used for callback identity mapping
                .build());
String authorizeUrl = auth.getAuthorizeUrl();

// 2. The frontend opens authorizeUrl to complete authorization; the authorization page returns authorizationId via postMessage
//    (that is, the authorizationId), which your backend stores and passes as authorizationId to subsequent business APIs (Resource signature).
String authorizationId = "authorize-id-from-auth-page";

// 3. Query treasury units and accounts
List<TreasuryUnitResponse> units = client.treasury().listTreasuryUnits(
        authorizationId,
        ListTreasuryUnitsRequest.builder().pageNum(1).pageSize(10).build());
Long unitId = units.get(0).getId();

List<UnitAccountResponse> accounts = client.treasury().listUnitAccount(authorizationId, unitId);
Long fromAccountId = accounts.get(0).getId();

// 4. Initiate a payout (returns an approval task)
AuditTaskResponse task = client.payout().createPayout(authorizationId,
        CreatePayoutRequest.builder()
                .unitId(unitId)
                .fromAccountId(fromAccountId)
                .coinId("CLCC")
                .network("ethereum-sepolia")
                .fromAddress("0x0000000000000000000000000000000000000000")
                .orderId("ORDER-0001")
                .merchantType("NON_FINANCIAL_CORPORATE")
                .payTo(List.of(PayTo.builder()
                        .to("0x0000000000000000000000000000000000000000")
                        .amount(100L)
                        .build()))
                .build());

// 5. Submit the approval
client.transaction().submitTask(authorizationId, task.getTaskId(),
        SubmitTaskRequest.builder().confirmed(true).build());
```

> For async calls: replace `client.xxx().method(...)` above with `client.xxx().methodAsync(...)`, which returns `CompletableFuture<T>`.
> All exceptions are unified as `CregisSdkException` (see [Error Handling](#error-handling)).

---

## Configuration

### SdkConfig

```java
SdkConfig config = SdkConfig.builder()
        .appId("your-app-id")
        .appSecret("your-app-secret")
        .baseUrl("https://custody-sit.cregis.ae/openplatform")
        .build();

CregisCdkClient client = new CregisCdkClient(config);          // Default OkHttp
```

| Field | Type | Default | Description |
|---|---|---|---|
| `appId` | `String` | — | App ID (UUID), required |
| `appSecret` | `String` | — | App secret, required |
| `baseUrl` | `String` | — | Gateway URL, required |
| `httpClientType` | `String` | `okhttp` | `okhttp` / `netty`; the Spring Boot starter selects the `HttpClient` bean accordingly |
| `connectTimeout` | `int` | `10` | Connection timeout (seconds) |
| `readTimeout` | `int` | `30` | Read timeout (seconds) |
| `maxRetries` | `int` | `3` | Reserved field (currently unused by the client) |
| `webhookEnabled` | `boolean` | `false` | Reserved field (currently unused by the client) |
| `webhookPath` | `String` | `/cregis/callback` | Reserved field (currently unused by the client) |
| `callbackTimestampToleranceMs` | `long` | `300000` (5 minutes) | Maximum allowed clock skew for the callback `X-Timestamp` (milliseconds); set to `0` to disable time-window validation |

If any of `appId` / `appSecret` / `baseUrl` is missing or empty, `new CregisCdkClient(config)` throws `IllegalStateException`.

Custom HTTP implementation:

```java
import io.github.cregiscdk.openplatform.http.netty.NettyHttpClientAdapter;

// Netty implementation (requires openplatform-http-netty and io.netty:netty-all)
CregisCdkClient nettyClient = new CregisCdkClient(config, new NettyHttpClientAdapter(10));
```

### Spring Boot Starter

```xml
<dependency>
    <groupId>io.github.cregis-cdk</groupId>
    <artifactId>openplatform-spring-boot-starter</artifactId>
    <version>2.0.3</version>
</dependency>
```

`application.yml` (requires Spring Boot 4):

```yaml
cregis:
  sdk:
    app-id: your-app-id
    app-secret: your-app-secret
    base-url: https://custody-sit.cregis.ae/openplatform
    http-client-type: okhttp      # okhttp / netty
    connect-timeout: 10s
    read-timeout: 30s
    max-retries: 3
```

The auto-configuration registers `CregisCdkClient` and `HttpClient` beans (both annotated with `@ConditionalOnMissingBean`); when `http-client-type: netty` is set, it registers a `NettyHttpClientAdapter` bean (you must add `openplatform-http-netty` and `io.netty:netty-all` yourself).

---

## Authentication & Signing

For every request, the SDK automatically builds the `{ "basic": {...}, "business": {...} }` request body and computes the signature; callers only need to provide `appId` / `appSecret` / `baseUrl`.

| Scenario | Applicable APIs | Signature string |
|---|---|---|
| Basic | `oauth/authorizeUrl`; `merchant/register` (when `authorizationId` is not passed) | `MD5(appSecret + appId + timestamp + nonce + MD5(businessJSON))` |
| Resource | All other business APIs; `merchant/register` when `authorizationId` is passed | `MD5(appSecret + appId + authorizationId + timestamp + nonce + MD5(businessJSON))` |

- `timestamp` is Unix **seconds**; `nonce` is a 32-character random alphanumeric string; the signature result is a 32-character lowercase hexadecimal MD5.
- `basic` fields: `appId`, `timestamp`, `nonce`, `signature`; the Resource signature additionally carries `authorizationId`.
- When serializing `business`, object keys are sorted recursively, **array element order is preserved while object keys inside arrays are sorted**, and fields whose value is `null` are omitted.
- The `authorizationId` in the Resource signature is the `authorizationId` returned by the authorization page (generated by Custody internally calling the gateway `oauth/verify`; developers do not need to call that API).
- Requests carry `User-Agent: io.github.cregis-cdk:openplatform-sdk/<version> (java)` as well as `X-SDK-Name` / `X-SDK-Version` / `X-SDK-Language` headers, so the gateway can record the SDK identity in its API logs.

---

## API Reference

All services are obtained through `CregisCdkClient`: `oauth()`, `treasury()`, `payout()`, `transaction()`, `merchant()`, `user()`, `board()`, `fundControl()`, `whitelist()`, `callback()`; the callback entry point `onCallback(...)` lives directly on `CregisCdkClient`.

Async versions are uniformly the method name + `Async`, returning `CompletableFuture<T>` (not repeated in the tables below).

### OAuth

> The authorization page language is carried by the returned `authorizeUrl`: the gateway writes a `language` parameter based on the request language (`Accept-Language`, `zh` / `en`), and the authorization page follows it automatically — no extra parameter is needed.

| Method | Description | Key response fields | Possible business codes |
|---|---|---|---|
| `AuthorizationResponse getAuthorizationUrl(GetAuthorizationUrlRequest)` | Get the authorization URL, `POST /api/thirdparty/oauth/authorizeUrl` | `authorizeUrl` / `expiresIn` | — |

`GetAuthorizationUrlRequest`: `token` (required, a token generated by the developer for authorization callback identity mapping); `permissions` (optional, `List<String>`, requested permission scopes), `state` (optional, CSRF protection), `callback` (optional, callback URL for the authorization result).

Standard permission scopes (`GET /api/thirdparty/oauth/scopes` returns the same list): `treasury:read`, `transaction:read`, `treasury:create`, `payout:create`, `treasury:config`, `merchant:register`, `org:manage`. When `permissions` is omitted, the authorization page displays `['read']` by default.

> After the frontend opens `authorizeUrl` and completes authorization, the authorization page returns `authorizationId` via postMessage, exposed by the Web SDK as `{ status, authorizationId }`; store this value in your backend and pass it directly as `authorizationId` for subsequent business requests.
> `POST /api/thirdparty/oauth/verify` is called internally by Custody after the user successfully authorizes; it is **not a developer API**, and the SDK provides no corresponding method.

### Merchant Registration

`client.merchant()`:

| Method | Description | Key response fields | Possible business codes |
|---|---|---|---|
| `MerchantRegisterResponse registerMerchant(MerchantRegisterRequest)` | Register an enterprise via the third-party platform (Basic signature), `POST /api/thirdparty/merchant/register`, idempotent | `ecode` / `vaultCode` / `authorizedId` / `alreadyExists` | `400036`, `400067`, `400099`, `400103`, `400109`, `400438` |
| `MerchantRegisterResponse registerMerchant(MerchantRegisterRequest, String authorizationId)` | Same as above, but when `authorizationId` is passed it uses the Resource signature and carries it in `basic.authorizationId` | Same as above | Same as above |

`MerchantRegisterRequest`: required `legalName` (`appId` is injected by the gateway from `basic.appId`, no need to pass it); optional `alias`, `email`, `dbaName`, `jurisdiction`, `registrationNumber`, `dateOfIncorporation`, `taxId`, `entityType`, `networks`, `owner`.

`MerchantRegisterResponse.authorizedId`: the authorization record ID returned by the gateway on **first successful registration** (that is, `authorizationId`), which can be used directly as `basic.authorizationId` for subsequent requests; it is not returned when `alreadyExists=true`. `resourceAccessKey` is an upstream field and is stripped by the gateway when responding.

**Purpose of the optional `authorizationId`**: `registerMerchant(request)` uses the Basic signature; `registerMerchant(request, authorizationId)` (and its corresponding `registerMerchantAsync` overload) switches to the Resource signature when `authorizationId` is passed, carrying it in `basic.authorizationId`; the gateway validates the authorization record and determines the ownership accordingly. Typical scenario: to host a customer enterprise's vault in that enterprise's activated **DEDICATED enterprise TEE** environment, you only need to pass the `authorizationId` corresponding to that enterprise.

### Users

`client.user()`:

| Method | Description | Key response fields | Possible business codes |
|---|---|---|---|
| `ConsoleUserResponse addUser(String authorizationId, AddUserRequest)` | Add an enterprise user, `POST /api/thirdparty/user/add` | `ConsoleUserResponse`: `id` / `email` / `pk` / `state` / `ecode` | `400011`, `400067`, `400099`, `400103` |

`AddUserRequest`: `email`, `password`, `publicKey`, `ecode`, `role`.

### Board

`client.board()` (guardians / approval committee):

| Method | Description | Key response fields | Possible business codes |
|---|---|---|---|
| `BoardResponse initBoard(String authorizationId, InitBoardRequest)` | Initialize a Board, `POST /api/thirdparty/board/init` | `BoardResponse`: `id` / `userInfos` / `threshold` / `status` | `400005`, `400008`, `400070`, `400103`, `400127` |
| `AuditTaskResponse updateBoard(String authorizationId, UpdateBoardRequest)` | Update a Board, `POST /api/thirdparty/board/update`; returns an approval task, and the change takes effect only after threshold signing | `AuditTaskResponse`: `taskId` / `state` / `signers` | `400030`, `400103`, `400119`, `400127` |

`InitBoardRequest`: `guardians: List<String>`, `threshold: Integer`, optional `lang`, `note`.

`UpdateBoardRequest`: all optional — `guardians`, `threshold`, `businessId` (third-party business id; generated by custody if omitted), `lang`, `note`, `validUntilTime` (signature validity period, in minutes, custody default 1440).

### Treasury Units

`client.treasury()`:

| Method | Description | Key response fields | Possible business codes |
|---|---|---|---|
| `TreasuryUnitResponse createTreasuryUnit(String authorizationId, CreateTreasuryUnitRequest)` | Create a treasury unit, `POST /api/thirdparty/treasury/create` | `TreasuryUnitResponse`: `id` (= `unitId`) / `ecode` / `status` | `400056`, `400103`, `400112`, `400127` |
| `TreasuryUnitResponse createCustomUnit(String authorizationId, CreateCustomUnitRequest)` | Create a custom-structure treasury unit, `POST /api/thirdparty/treasury/create-custom` | `TreasuryUnitResponse`: `id` / `accounts` / `status` | `400056`, `400062`, `400103`, `400112`, `400127` |
| `List<TreasuryUnitResponse> listTreasuryUnits(String authorizationId, ListTreasuryUnitsRequest)` | List treasury units, `POST /api/thirdparty/treasury/list` | Array (no pagination wrapper) | `400103` |
| `List<UnitAccountResponse> listUnitAccount(String authorizationId, Long unitId)` | List accounts, `POST /api/thirdparty/treasury/list-unit-account/{unitId}` | `UnitAccountResponse`: `id` (= `cusAccountId`) / `type` / `coinId` / `network` | `400103` |

`CreateTreasuryUnitRequest` required fields: `unitName`, `businessScope`, `topology`, `coinIds`, `primaryManager`, `payoutManager`.
`ListTreasuryUnitsRequest`: `pageNum`, `pageSize`, `sortFields`.

### Addresses

`client.treasury()`:

| Method | Description | Key response fields | Possible business codes |
|---|---|---|---|
| `PageResponse<UnitAddressResponse> getUnitAddressByAccount(String authorizationId, Long cusAccountId, GetUnitAddressRequest)` | **Query available addresses by account (paginated, including on-chain balance)**, `POST /api/thirdparty/treasury/address-by-account/{cusAccountId}` | `UnitAddressResponse`: `address` / `coinId` / `network` / `status` / `holdAmount` / **`balance`** (on-chain balance, string in smallest unit) | `400042`, `400103`, `400006`, `400441` |
| `PageResponse<UnitAddressResponse> getUnitAddress(String authorizationId, GetUnitAddressRequest)` | ⚠️ **Deprecated**: query by accountType (the upstream legacy API has been removed; calls will fail) | Use `getUnitAddressByAccount` instead | — |
| `AccountAddressResponse[] createUnitAddress(String authorizationId, CreateUnitAddressRequest)` | Create addresses by account type, `POST /api/thirdparty/treasury/create-unit-address/{unitId}/{accountType}/{network}/{coinId}/{number}` | `AccountAddressResponse[]`: `address` / `status` / `cusAccountId` | `400006`, `400012`, `400103` |
| `List<AccountAddressResponse> createUnitAddressByAccount(String authorizationId, Long cusAccountId, Integer number)` | Create addresses by account, `POST /api/thirdparty/treasury/create-unit-address-by-account/{cusAccountId}/{number}` | `List<AccountAddressResponse>`: `address` / `status` / `cusAccountId` | `400012`, `400103` |

**Address Query (v1 breaking change)**

- `getUnitAddressByAccount` uses `POST /api/thirdparty/treasury/address-by-account/{cusAccountId}`; the coin / network are **determined by the account (`cusAccountId`)**, and the `coinId` / `network` fields of `GetUnitAddressRequest` are **deprecated and ignored if passed**.
- `GetUnitAddressRequest`: `unitId` (required), `pageSize`, `pageNum`, `accountType` (retained field), `balanceGt` (on-chain smallest unit, decimal string); `coinId` and `network` are marked `@Deprecated`.
- New `balanceGt` (on-chain smallest unit, decimal string):
  - **Passed** → balance filtering (`balance > balanceGt`, strictly greater than, sorted by balance descending; `total` is the upstream total after filtering, so the number of items on this page may be less than `pageSize`; an upstream query failure returns `400441`, with no fallback).
  - **Not passed** → sorted by creation time descending, and this page's `balance` is back-filled (`"0"` if not found).
- The response `UnitAddressResponse` adds `balance` (on-chain smallest unit, e.g. USDT-TRC20 has precision 6, `"5000000000"` = 5000 USDT); the account ID field is `accountId` (`vaultAccountId` is marked `@Deprecated`).
- ⚠️ The old `getUnitAddress()` (using the removed `/treasury/address`) is marked `@Deprecated`; please migrate to `getUnitAddressByAccount()`.
- 📖 Full integration guide (fields, both query paths, response examples, error codes, SDK examples): [`docs/unit-address-query.md`](docs/unit-address-query.md)

### Coins / Fund Control / Whitelist

| Method | Service | Description | Key response fields | Possible business codes |
|---|---|---|---|---|
| `List<AuditTaskResponse> addCoins(String authorizationId, AddUnitCoinsRequest)` | `treasury()` | Add coins / networks to a treasury unit, `POST /api/thirdparty/treasury/add-coins` | Array of approval tasks | `400006`, `400012`, `400042`, `400056`, `400070`, `400103`, `400127`, `400215`, `400216` |
| `AuditTaskResponse updateFundControl(String authorizationId, FundControlUpdateRequest)` | `fundControl()` | Update fund-flow control rules, `POST /api/thirdparty/treasury/fund-control-update` | `AuditTaskResponse`: `taskId` / `taskOperation: FUND_FLOW` | `400006`, `400030`, `400103`, `400120` |
| `AuditTaskResponse updateWhitelist(String authorizationId, WhitelistUpdateRequest)` | `whitelist()` | Update the whitelist, `POST /api/thirdparty/treasury/whitelist-update` | `AuditTaskResponse`: `taskId` / `taskOperation: SET_WHITE_LIST` | `400026`, `400027`, `400030`, `400103` |

`AddUnitCoinsRequest`: `treasuryUnitId`, `coinIds` (`List<CoinDto>`), `accountFundControls` (account-level fund-flow rules; if omitted, only coins are added without changing fund flow), `note`.
`FundControlUpdateRequest`: `cusAccountId`, `treasuryUnitId`, `fundControls`, `note`, optional `businessId` (third-party business id; generated by custody if omitted).
`WhitelistUpdateRequest`: `addItems`, `removeItems`, `treasuryUnitId`, `cusAccountId`, `allowListEnabled`, `note`, optional `businessId`, `lang`.

### Payout / Pooling

`client.payout()` and `client.treasury()`:

| Method | Service | Description | Key response fields | Possible business codes |
|---|---|---|---|---|
| `AuditTaskResponse createPayout(String authorizationId, CreatePayoutRequest)` | `payout()` | Initiate a payout, `POST /api/thirdparty/treasury/payout` | `AuditTaskResponse`: `taskId` / `state` / `signContent` / `signers` | `300004`, `400006`, `400011`, `400013`, `400042`, `400048`, `400101`, `400103`, `400127`, `400214`, `400440`, `400441` |
| `PayoutResponse pooling(String authorizationId, PoolingRequest)` | `treasury()` | Initiate pooling, `POST /api/thirdparty/treasury/pooling` | `PayoutResponse`: `orderId` / `orderState` / `taskId` | `300004`, `400006`, `400042`, `400083`, `400102`, `400103` |
| `PageResponse<PayoutResponse> listTransferOutOrders(String authorizationId, QueryRequest)` | `payout()` | Outbound orders, `POST /api/thirdparty/treasury/transfer-out-orders` | `PageResponse<PayoutResponse>`: `orderState` / `payToList` / `txId` | `400103` |
| `PageResponse<TransferInOrderResponse> listTransferInOrders(String authorizationId, QueryRequest)` | `payout()` | Inbound orders, `POST /api/thirdparty/treasury/transfer-in-orders` | `PageResponse<TransferInOrderResponse>`: `orderState` / `cpAddress` / `amount` | `400103` |

`CreatePayoutRequest` required fields: `payTo`, `fromAccountId`, `unitId`, `coinId`, `network`, `fromAddress`, `orderId`, `merchantType` (corresponding to the required fields of the upstream `ThirdPayoutRequest`); also `operation` (`withdraw` / `allocate` / `payout`), `toCusAccountId` (required for `allocate`), `username`, `userId`, `note`, `lang`, `initiator`, `travelRule`.
`PoolingRequest`: `unitId`, `fromAccountId`, `address`, `amount`, `coinId`, `network`, `includes`, `excludes`, `lang`, `note`.
`QueryRequest`: `pageIndex`, `pageSize`, `sortFields`, `queryList` (each item has `key` / `value` / `oper` / `join`).

> Pooling only allows a platform-created acquiring account as the source; otherwise custody returns `120042 ONLY_ACQUIRING_ACCOUNT_ALLOWED`.

### Task Approval

`client.transaction()`:

| Method | Description | Key response fields | Possible business codes |
|---|---|---|---|
| `void submitTask(String authorizationId, String taskId, SubmitTaskRequest)` | Submit approval / rejection, `POST /api/thirdparty/treasury/submit-task/{taskId}` | `void` (`data` is `null` on success) | `400001`, `400013`, `400103` |
| `PageResponse<AuditTaskResponse> listTasks(String authorizationId, TaskListRequest)` | List tasks, `POST /api/thirdparty/treasury/tasks` | `records` / `total` / `current` / `size` (upstream has no `pages`) | `400103` |
| `List<AuditTaskResponse> getTaskDetail(String authorizationId, TaskDetailRequest)` | Get task detail, `POST /api/thirdparty/task/detail` | Array (no pagination wrapper) | `400103` |

`SubmitTaskRequest`: `confirmed: boolean`, optional `signatures: Map<String, List<String>>`.
`TaskListRequest`: all optional — `pageNum` (starts from 1), `pageSize`, `businessId`, `taskType` (`orders` fund tasks / `issues` system operations), `taskId`, `state`.
`TaskDetailRequest`: `businessId`, `taskType` (`orders` / `issues`) are required.

### Transaction Records

`client.transaction()`:

| Method | Description | Key response fields | Possible business codes |
|---|---|---|---|
| `PageResponse<TransactionResponse> listActivities(String authorizationId, QueryRequest)` | Activity records, `POST /api/thirdparty/treasury/activities` | `TransactionResponse`: `direction` / `status` / `travelRuleStatus` | `400103` |
| `PageResponse<FundRecordResponse> listFundRecords(String authorizationId, QueryRequest)` | Account-level fund transactions, `POST /api/thirdparty/treasury/fund-records` | `FundRecordResponse`: `txType` / `direction` / `fromAddr` / `toAddr` | `400103` |
| `PageResponse<UnitFundRecordResponse> listUnitFundRecords(String authorizationId, QueryRequest)` | Treasury-unit-level fund transactions, `POST /api/thirdparty/treasury/unit-fund-records` | `UnitFundRecordResponse`: `txType` / `ledgerId` | `400103` |

`PageResponse<T>`: `records`, `total`, `current`, `size`, `pages`.

---

## Callback Verification

Platform callbacks (authorization callbacks, transaction/approval callbacks, etc.) are signature-verified by the SDK. Algorithm:

```
Without event: HMAC-SHA256(appSecret, appId + "." + timestamp + "." + md5(sortedJSON(data)))
With event:    HMAC-SHA256(appSecret, appId + "." + event + "." + timestamp + "." + md5(sortedJSON(data)))
```

`timestamp` is a millisecond timestamp (`X-Timestamp`), `event` comes from `X-Event` (the segment is omitted when absent), `data` is the callback body, and `sortedJSON` follows the same serialization rules as the `business` of request signatures (keys sorted recursively).

`X-Event` values: authorization callbacks **do not send** `X-Event` when going through the `callback` of `authorizeUrl` (`event` is `null`); they use `authorization.created` when going through the app's default `callbackUrl`; business callbacks use `transaction.completed` / `transaction.failed`. Before verification, check whether `X-Event` is present, then select the corresponding concatenation method.

### Using `onCallback` in Spring MVC

```java
import io.github.cregiscdk.openplatform.CregisCdkClient;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class CallbackController {

    private final CregisCdkClient client;

    public CallbackController(CregisCdkClient client) {
        this.client = client;
    }

    @PostMapping("/cregis/callback")
    public void callback(@RequestBody Map<String, Object> body,
                         HttpServletRequest request) {
        client.onCallback(request, body, (data, event) -> {
            // Executed only after verification passes; event is X-Event, null when absent
            if ("transaction.completed".equals(event)) {
                // Handle the transaction-completed callback; data is the callback body
            }
            System.out.println("event=" + event + ", data=" + data);
        });
    }
}
```

Before invoking `handler`, `onCallback(request, data, handler)` validates in order:

1. `X-App-Id` matches the configured `appId`;
2. `X-Timestamp` falls within the `callbackTimestampToleranceMs` (default 5 minutes) window; set to `0` to disable time-window validation;
3. `X-Signature` (a `sha256=` prefix is allowed) matches the HMAC-SHA256 computed by the SDK (constant-time comparison).

If `X-App-Id` / `X-Timestamp` / `X-Signature` is missing or any validation fails, `CregisSdkException` is thrown (error code `WEBHOOK_VERIFY_FAILED`). `data` must be kept as-is; do not modify fields before the call, otherwise verification will fail.

### Manual Signature Verification

When not relying on a Servlet, you can use `client.callback()` directly:

```java
boolean ok = client.callback().verifySignature(
        appSecret, appId, event, timestamp, signature, data);
```

| Method | Description |
|---|---|
| `boolean verifySignature(appSecret, appId, event, timestamp, signature, data)` | Constant-time comparison of the HMAC-SHA256 signature |
| `String buildSignature(appSecret, appId, event, timestamp, data)` | Compute the signature string (hexadecimal, without the `sha256=` prefix) |

---

## Error Handling

When the business code indicates non-success, a `CregisSdkException` (`RuntimeException` subclass) is thrown, carrying the SDK category, original business code, custody constant, and meaning.

```java
try {
    client.treasury().listUnitAccount(authorizationId, 80L);
} catch (CregisSdkException e) {
    e.getErrorCode();             // SdkErrorCode (SDK category)
    e.getServerErrorCode();       // 400103 ← original business code
    e.getCustodyError();          // CustodyErrorCodes.THIRD_PARTY_RESOURCE_KEY_NOT_EXISTS
    e.getCustodyErrorName();      // "THIRD_PARTY_RESOURCE_KEY_NOT_EXISTS"
    e.getCustodyErrorMeaning();   // English meaning
    e.getCustodyErrorRetryable(); // Whether this business code is retryable
    e.isRetryable();              // Custody flag takes precedence, otherwise based on HTTP status / error code
    e.getRequestId();             // traceId
    e.getHttpStatusCode();
    e.getMessage();               // Error message including the business code and its meaning
}
```

Example of retrying by category:

```java
try {
    client.treasury().listUnitAccount(authorizationId, 80L);
} catch (CregisSdkException e) {
    if (e.isRetryable()) {
        // Retry after backoff (e.g. 42901 rate limiting, 5xx gateway error, HTTP timeout)
    } else if (e.getErrorCode() == SdkErrorCode.API_UNAUTHORIZED) {
        // Go through OAuth again to obtain authorizationId
    } else {
        // Business error: handle according to getServerErrorCode() / getCustodyError()
    }
}
```

### Error Code → SDK Category

| Business code source | `serverErrorCode` | `errorCode` (`SdkErrorCode`) | `isRetryable()` |
|---|---|---|---|
| Gateway | `40001` / `40002` | `API_VALIDATION_ERROR` | No |
| Gateway | `40101`–`40107` / `40301` / `40401` | `API_UNAUTHORIZED` | No |
| Gateway | `42901` | `API_RATE_LIMITED` | Yes |
| Gateway | `500` / `50001` / `50201` / `50301` / `50401` / `50402` | `API_SERVER_ERROR` | Yes |
| Custody | `400103` | `CUSTODY_RESOURCE_NOT_EXISTS` | No |
| Custody | `300004` / `400440` | `CUSTODY_INSUFFICIENT_FUNDS` | No |
| Custody | category `VALIDATION` | `CUSTODY_VALIDATION_ERROR` | No |
| Custody | category `STATE` | `CUSTODY_STATE_ERROR` | No |
| Custody | category `INFRA` / other registered codes | `CUSTODY_BUSINESS_ERROR` | See table below |
| Unknown | other | `API_ERROR` | No |

### Helper API

| Method | Description |
|---|---|
| `CustodyErrorCodes.fromCode(int)` | Business code → enum, returns `null` if unregistered |
| `CustodyErrorCodes#getCode()` | Numeric business code |
| `CustodyErrorCodes#getCategory()` | `VALIDATION` / `AUTH` / `STATE` / `CAPACITY` / `INFRA` |
| `CustodyErrorCodes#isRetryable()` | Whether this business code is retryable |
| `CustodyErrorCodes#getMeaning()` | English meaning (the javadoc retains the Chinese trigger conditions) |
| `SdkErrorCode#getDefaultMessage()` | Default description of the category |
| `SdkErrorCode#apiCodes()` | All "API response type" categories |

### Custody Business Code Master Table (35)

The categories and "retryable" flags are SDK-side conventions, in one-to-one correspondence with the `CustodyErrorCodes` enum (the enum is generated from the Open Platform error code documentation).

| `code` | Constant | Category | Retryable | Meaning / Trigger Condition |
|--------|------|------|--------|----------------|
| `120042` | `ONLY_ACQUIRING_ACCOUNT_ALLOWED` | VALIDATION | No | The pooling source account is not a platform-created acquiring account |
| `300004` | `ACCOUNT_BALANCE_NOT_ENOUGH` | CAPACITY | No | Insufficient balance in the payout account; account freeze row update affected 0 rows; no available address during pooling or estimated amount insufficient |
| `400001` | `TASK_NOT_FOUND` | STATE | No | `taskId` is empty, cannot be found by taskId / primary key, or the task ecode does not match the current key |
| `400005` | `INIT_BOARD_FAILED` | STATE | No | Invalid threshold when initializing the Board (≤0 or > guardian count), or TrustVault `initBoard` returns non-200 |
| `400006` | `ACCOUNT_NOT_EXIST` | STATE | No | The account does not exist or does not belong to the current enterprise: adding coins referencing an external account, creating addresses, payout, pooling, updating fund flow, updating whitelist |
| `400008` | `BOARD_EXIST` | STATE | No | The enterprise already has a Board in `AVAILABLE` or `PENDING` state; duplicate initialization is not allowed |
| `400011` | `OPERATION_NOT_SUPPORT` | VALIDATION | No | When adding a user, the ecode does not match the enterprise owning the key; accountType for address query is not PAYIN/PAYOUT/PRIMARY; payout operation is not payout/withdraw/allocate |
| `400012` | `CREATE_ADDRESS_FAILED` | INFRA | Yes | When adding coins for a new network or creating addresses by account, TrustVault `getAddress` returns non-200 |
| `400013` | `UPDATE_ACCOUNT_FAILED` | INFRA | Yes | Fallback catch for payout and submit-task: any exception that is not a `SparkException` |
| `400026` | `MERCHANT_ACCOUNT_NOT_EXIST` | STATE | No | CRM error code: when changing the whitelist, the account does not belong to the current ecode / unit |
| `400027` | `WHITELIST_UPDATE_IN_PROGRESS` | STATE | No | The same account already has a `PENDING` whitelist change |
| `400030` | `BOARD_NOT_EXIST` | STATE | No | When updating the Board, fund flow, or whitelist, the enterprise has no `AVAILABLE` Board |
| `400036` | `CREATE_VAULT_FAILED` | INFRA | Yes | Project creation returns null when the third party registers an enterprise, or `ProjectInitHandler` fails to create the vault |
| `400042` | `ACCOUNT_UNIT_NOT_EXIST` | STATE | No | The unit does not exist, does not belong to the current enterprise, or was not created by the current developer |
| `400048` | `ACCOUNT_GROUP_NOT_ACTIVATED` | STATE | No | The payout account has `status = 0` (not activated) |
| `400056` | `CONTRACT_FACTORY_DEPLOY_FAILED` | INFRA | Yes | Contract factory deployment fails for a new network when creating a unit or adding coins |
| `400062` | `ACCOUNT_UNIT_NAME_EXIST` | STATE | No | The custom unit name already exists within the enterprise |
| `400067` | `PUBLIC_KEY_EXIST` | STATE | No | The public key is already used by another user; or the same email attempts to change its public key |
| `400070` | `SIGNER_NOT_EXIST_OR_NOT_ENOUGH` | STATE | No | When initializing the Board, guardians is empty; when adding coins and dispatching a fund-flow task, TrustVault does not return signers |
| `400083` | `ACCOUNT_POOLING` | STATE | No | The account is currently being pooled (Redis pooling lock is held) |
| `400099` | `PASSWORD_FORMAT_ERROR` | VALIDATION | No | The password is empty, shorter than 8 characters, or uses fewer than 3 of uppercase / lowercase / digits / special characters |
| `400101` | `INVALID_PAYOUT_AMOUNT` | VALIDATION | No | After aggregating payout payTo by address, the total amount is ≤ 0 |
| `400102` | `ENERGY_PERIOD_NOT_START` | INFRA | Yes | TRON energy rental fails during pooling |
| `400103` | `THIRD_PARTY_RESOURCE_KEY_NOT_EXISTS` | AUTH | No | `resourceAccessKey` is empty, does not exist, or its status is not `ACTIVE` (all APIs except enterprise registration) |
| `400109` | `MERCHANT_NOT_EXIST` | STATE | No | The enterprise ecode is empty or the enterprise does not exist (enterprise registration onboarding orchestration chain) |
| `400112` | `INIT_TREASURY_UNIT_FAILED` | INFRA | Yes | TrustVault unit initialization returns non-200, or the returned account count does not match the request |
| `400119` | `BOARD_UPDATE_IN_PROGRESS` | STATE | No | There is already a `PENDING` Board change |
| `400120` | `FUNDFLOW_UPDATE_IN_PROGRESS` | STATE | No | The same vault account already has a `PENDING` fund-flow change |
| `400127` | `MERCHANT_PROJECT_NOT_EXIST` | STATE | No | No project found for the enterprise of the key; no project found for the unit during payout |
| `400214` | `PAY_TO_ADDRESS_EXCEED_LIMIT` | VALIDATION | No | The number of payout addresses exceeds the network limit (default 150); one-to-many payout when Travel Rule is enabled |
| `400215` | `COIN_ACCOUNT_ALREADY_EXISTS` | STATE | No | When adding coins, this coin + network already exists |
| `400216` | `NETWORK_NOT_SUPPORT` | VALIDATION | No | The new network being added for coins is not among the project's supported networks |
| `400438` | `CREATE_MERCHANT_FAILED` | INFRA | Yes | Persisting the enterprise returns null when the third party registers an enterprise |
| `400440` | `ADDRESS_BALANCE_NOT_ENOUGH` | CAPACITY | No | The payout source address is empty; or the address's available amount (after deducting isolated funds and other in-flight payouts) cannot cover this order |
| `400441` | `ADDRESS_BALANCE_CHECK_FAILED` | INFRA | Yes | Failed to acquire the payout address lock, it is held by another request, or Redis is unavailable (fail-closed) |

---

## Environment URLs

| Environment | `baseUrl` |
|---|---|
| Local | `http://127.0.0.1:1000` |
| SIT sandbox | `https://custody-sit.cregis.ae/openplatform` |
| Keyfort sandbox | `https://custody.cregis.ae/openplatform` |
| Keyfort production | `https://keyfort.cregis.com/openplatform` |

---

## Versions & Changes

### 2.0.3

- Removed the `appId` field from `MerchantRegisterRequest`: the gateway injects `basic.appId` from the Basic credentials, so callers no longer pass it (the field was redundant and could disagree with the actual caller).
- Synced `SdkInfo.SDK_VERSION` to `2.0.3`; documentation updates (Chinese/English READMEs, dependency coordinate examples).

### 2.0.2

- Renamed the client class `CregisClient` to `CregisCdkClient` (`CregisClient` is kept as a `@Deprecated` compatibility alias).
- Fixed `AuthorizationResponse`: the `POST /api/thirdparty/oauth/authorizeUrl` response only contains `authorizeUrl` and `expiresIn`; removed the non-existent `authorizationId` (formerly `authorizeId`) field. Aligned `MerchantRegisterResponse.authorizedId` documentation with `authorizationId`.
- Synced `SdkInfo.SDK_VERSION` to `2.0.2`; documentation updates (Chinese/English READMEs, access modes & vault environment, authorization page language notes).

### 2.0.1

- Dependency security upgrades: Spring Boot 4.0.11, Netty 4.2.22.Final (fixing known high-severity vulnerabilities); `SdkInfo.SDK_VERSION` synced to `2.0.1`; comprehensive README improvements (unified structure / complete runnable examples / aligned with the latest APIs).

### 2.0.0

- **Organization and coordinate migration (breaking change)**: GitHub organization `cregis-kit` → `cregis-cdk`; Maven coordinates `io.github.cregis-kit:*` → `io.github.cregis-cdk:*` (`openplatform-parent` / `openplatform-sdk` / `openplatform-http-netty` / `openplatform-spring-boot-starter`); Java package name `io.github.cregiskit.openplatform.*` → `io.github.cregiscdk.openplatform.*`; upgrades must update imports and dependency coordinates accordingly.
- `MerchantService.registerMerchant` adds an optional `authorizationId` overload (`registerMerchant(request, authorizationId)` / the corresponding `registerMerchantAsync`): when passed, it uses the Resource signature, to host a customer enterprise's vault in its activated DEDICATED enterprise TEE environment.
- JDK baseline 21; dependency upgrades Spring Boot 4.0.11, Netty 4.2.22 (fixing SCA vulnerabilities).
- `SdkInfo.SDK_VERSION` synced to `2.0.0`.

### 1.2.9

- **Address query breaking change** (integrating the new custody API `POST /api/third-party/get-unit-address/{resourceAccessKey}/{cusAccountId}`):
  - `getUnitAddressByAccount` response `UnitAddressResponse` adds `balance` (on-chain balance, string in smallest unit), and the account ID field is aligned to `accountId` (`vaultAccountId` is marked `@Deprecated`).
  - `GetUnitAddressRequest` adds `balanceGt` (balance threshold, on-chain smallest unit); `coinId` / `network` are marked `@Deprecated` (determined by the account; ignored if passed).
  - Adds `getUnitAddressByAccountAsync`.
  - `getUnitAddress` / `getUnitAddressAsync` are marked `@Deprecated` (the upstream legacy API `/treasury/address` has been removed); please migrate to `getUnitAddressByAccount`.

### 1.2.8

- Adds `TransactionService.getTaskDetail` / `getTaskDetailAsync` (`TaskDetailRequest` → `List<AuditTaskResponse>`), corresponding to gateway `POST /api/thirdparty/task/detail`; upstream is `GET /api/third-party/detail/task/{resourceAccessKey}` (the gateway converts `business` into query parameters).
- `UpdateBoardRequest`, `FundControlUpdateRequest`, `WhitelistUpdateRequest` add an optional `businessId` (third-party business id). Behavior when omitted is identical to 1.2.7.
- `SdkInfo.SDK_VERSION` synced to `1.2.8`.

### 1.2.7

- Adds `TransactionService.listTasks` / `listTasksAsync` (`TaskListRequest` → `PageResponse<AuditTaskResponse>`), corresponding to gateway `POST /api/thirdparty/treasury/tasks`; upstream is `GET /api/third-party/list/task/{resourceAccessKey}` (the gateway converts `business` into query parameters).
- `SdkInfo.SDK_VERSION` synced to `1.2.7`.

### 1.2.6

**Error Codes**

- Adds the `CustodyErrorCodes` enum (35 business codes, including `getCategory()` / `isRetryable()` / `getMeaning()` (English) / `fromCode(int)`).
- `SdkErrorCode` adds `API_UNAUTHORIZED` / `API_VALIDATION_ERROR` / `API_RATE_LIMITED` / `API_SERVER_ERROR` / `CUSTODY_VALIDATION_ERROR` / `CUSTODY_STATE_ERROR` / `CUSTODY_RESOURCE_NOT_EXISTS` / `CUSTODY_INSUFFICIENT_FUNDS` / `CUSTODY_BUSINESS_ERROR` and `fromServerCode(int)`; `VALIDATION_ERROR` / `TOKEN_EXPIRED` are marked `@Deprecated`.
- `CregisSdkException` adds `getCustodyError()` / `getCustodyErrorName()` / `getCustodyErrorMeaning()` / `getCustodyErrorRetryable()` / `isRetryable()`; business codes are now truly mapped by category (previously all fell back to `API_ERROR`).

Alignment with the 2026-10 upstream API:

- **Address query**: `UnitAddressResponse` completes all fields of `ProjectUnitAccountAddress` (`id`, `ecode`, `vaultCode`, `projectId`, `vaultAccountId`, `series`, `alias`, `isSmart`, `isContract`, `status`, `available`, `holdAmount`, `holdFrozen`, `riskLevel`, `riskScore`, `riskCheckTime`, `expireTime`, `userId`, `lastUsedTime`, `coolingEndTime`, `createTime`, `updateTime`).
- **Address creation**: `createUnitAddress` / `createUnitAddressByAccount` changed from returning `void` / `List<UnitAddressResponse>` to returning `AccountAddressResponse[]` / `List<AccountAddressResponse>` (upstream `AccountAddressVO`).
- **Fund transactions**: `FundRecordResponse` adds `fromAddr`, `toAddr`, `direction`.
- **Payout orders**: `PayoutResponse` adds `vaspDid`, `vaspName`, `vaspReviewStatus`, `vaspReviewedBy`, `vaspReviewedAt`.
- **Users**: `UserService.addUser` returns `ConsoleUserResponse` (previously `Map<String, Object>`).
- **Fund-flow rules**: `FundControlService.updateFundControl` returns `AuditTaskResponse` (an approval task; previously `void`).
- **Travel Rule**: `TravelRulePayload` adds `beneficiaryVaspDid`, `beneficiaryVaspName`.
- **Treasury units**: `TreasuryUnitResponse` is aligned with upstream `ProjectUnit` (create / create-custom / list share the same structure); `networks` and `sort` are not declared in the upstream schema and are not returned in SIT testing; these fields are retained only for binary compatibility.

### 1.2.5

- Adds `BoardService.updateBoard` / `updateBoardAsync` (`UpdateBoardRequest` → `AuditTaskResponse`), corresponding to gateway `POST /api/thirdparty/board/update`. Updating a Board generates an approval task that takes effect only after threshold signing.

### 1.2.4

- **`MerchantRegisterResponse` adds the `authorizedId` field**: on first successful registration, the gateway returns the authorization record ID (that is, `authorizationId`), which can be used directly as `basic.authorizationId` for subsequent requests. `resourceAccessKey` is an upstream field and is stripped by the gateway when called through the gateway.

### 1.2.3

- **`onCallback` parameter changed to `HttpServletRequest` + business data `Map`**, consistent with the Node.js SDK: callers no longer need to assemble a `CallbackRequest` POJO themselves; instead they pass the raw HTTP request object and the deserialized body directly.

### 1.2.2

- **`onCallback` hardening**: validates that `appId` matches the configuration and that `X-Timestamp` falls within the `callbackTimestampToleranceMs` (default 5 minutes) window, then verifies the HMAC-SHA256 signature; adds `SdkConfig.callbackTimestampToleranceMs`, which can be set to `0` to disable time-window validation.
- **`CallbackHandler` signature change**: `handle(Map<String, Object> data)` → `handle(Map<String, Object> data, String event)`. The event name comes from `X-Event` and is `null` when absent. This is a compile-time incompatible change; handlers must be updated after upgrading.
- Requests add `User-Agent` and `X-SDK-Name` / `X-SDK-Version` / `X-SDK-Language` headers, which the gateway uses to record the SDK identity in API logs.

### 1.2.1

- Removes `verifyOAuthToken` / `verifyOAuthTokenAsync`: `oauth/verify` is an internal API used by the Custody backend to call the gateway, not a developer SDK capability. The `authorizationId` returned by the authorization page / Web SDK can be used directly as `authorizationId`.
- The `token` field of `getAuthorizationUrl` is now required.

### 1.2.0

- Fixes the `createUnitAddressByAccount` return type (`void` → `List<UnitAddressResponse>`) and adds `createUnitAddressByAccountAsync`.
- Maven Central publishing integrated (`release` profile + Central Portal publishing plugin).

### 1.1.0

- Adds `createCustomUnit`, `getUnitAddressByAccount`, `createUnitAddressByAccount` (including Async), `registerMerchant`, `addUser`, `initBoard`, `addCoins`, `updateFundControl`, `updateWhitelist`.
- **Signing**: object keys inside arrays are sorted recursively, consistent with the gateway (previously requests containing arrays of objects failed signature verification).
- `getUnitAddress` / `getUnitAddressByAccount` return `PageResponse<UnitAddressResponse>`.
- `createUnitAddressByAccount` returns `List<UnitAddressResponse>` and adds `createUnitAddressByAccountAsync`.
- 22 unit tests pass.

### 1.0.0

First release.

### Release

To publish to Maven Central (requires a local GPG private key and a Central Portal Token; see [RELEASE.md](RELEASE.md) for steps):

```bash
./release.sh <version>            # Upload and stop at Validated; manually confirm and then click Publish
./release.sh <version> --auto     # Publish automatically after upload
./release.sh --dry-run <version>  # Local build, test, and sign only; no upload
```

CI release: GitHub Actions → **Java SDK CI** → push a `java-sdk-v<version>` tag, or manually `Run workflow` and fill in `release_version` (for repository Secrets see `RELEASE.md`). The workflow syncs the version, signs, and publishes automatically.

---

## Related Links

- Website: <https://cregis-cdk.github.io>
- GitHub Organization: <https://github.com/cregis-cdk>
- Repository: <https://github.com/cregis-cdk/openplatform-java>
- SDK documentation page: [`docs/index.html`](docs/index.html)
- Address query integration guide: [`docs/unit-address-query.md`](docs/unit-address-query.md)
- Release guide: [`RELEASE.md`](RELEASE.md)
- Maven Central: <https://central.sonatype.com/artifact/io.github.cregis-cdk/openplatform-sdk>

---

## License

Apache License 2.0 — <https://www.apache.org/licenses/LICENSE-2.0>

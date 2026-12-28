<p align="center"><a href="./README.en.md">English</a> | 简体中文</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/cregis-cdk/.github/main/assets/logo-horizontal-white.svg">
    <img src="https://raw.githubusercontent.com/cregis-cdk/.github/main/assets/logo-horizontal.svg" width="320" alt="Cregis CDK">
  </picture>
</p>

<p align="center">
  <a href="https://cregis-cdk.github.io">官网</a> ·
  <a href="https://github.com/cregis-cdk">GitHub 组织</a> ·
  <a href="https://github.com/cregis-cdk/openplatform-java">Java SDK</a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/license-Apache--2.0-blue.svg" alt="License: Apache-2.0">
  <img src="https://img.shields.io/badge/Java-21-orange.svg" alt="Java 21">
  <img src="https://img.shields.io/badge/Maven%20Central-io.github.cregis--cdk-c71a36.svg" alt="Maven Central: io.github.cregis-cdk">
</p>

# Cregis OpenPlatform Java SDK

## 简介

Cregis 托管开放平台官方 Java SDK，覆盖 **OAuth 授权、财务单元（Treasury Unit）、地址、币种 / 资金控制 / 白名单、出金 / 归集、任务审批、商户与企业用户、Board（护卫队）、交易记录、回调验签** 全部业务接口。

**当前版本：2.0.3**

**特性要点**

- 同步 + 异步：每个接口都提供同步方法与对应的 `...Async` 方法，异步返回 `CompletableFuture<T>`
- 自动签名：Basic 与 Resource 两种签名由 SDK 计算，无需手工拼签名串
- 序列化与网关一致：嵌套对象 key 递归排序，数组元素顺序保留、数组内对象排序，`null` 字段剔除
- 统一入口 `CregisCdkClient`，按领域获取服务：`oauth()`、`treasury()`、`payout()`、`transaction()`、`merchant()`、`user()`、`board()`、`fundControl()`、`whitelist()`、`callback()`
- 统一错误模型 `CregisSdkException`：保留原始业务码，并提供 `SdkErrorCode` 分类与可重试判断
- 内置回调验签 `onCallback`（校验 `X-App-Id`、`X-Timestamp` 时间窗、HMAC-SHA256）
- 默认 OkHttp HTTP 客户端，可选 `openplatform-http-netty`（Netty）；提供 Spring Boot 自动配置

---

## 接入模式与金库环境

开放平台支持三种接入模式。**金库运行环境（TEE）随创建方式与授权主体确定**：

| 接入模式 | 身份关系 | 授权与调用 | 金库环境由谁决定 |
| --- | --- | --- | --- |
| 1. 目标企业授权开发者代操作 | 开发者无 Custody 企业身份，目标企业有 | 目标企业完成授权页授权，开发者用 `authorizationId` 代目标企业创建财务单元、发起出金等 | 目标企业（其在 Custody 的企业环境） |
| 2. 开发者自有企业，创建财务单元供目标客户使用 | 开发者有 Custody 企业身份，目标客户无需有 | 开发者企业授权自己的应用，再创建财务单元直接给目标客户使用 | 开发者企业（DEDICATED 企业使用独立 TEE） |
| 3. 开发者自有企业，代目标客户创建企业 | 开发者有 Custody 企业身份，客户企业由平台代建 | 宿主企业（开发者自己的企业）先完成授权，再调用 `registerMerchant` 代建客户企业、金库与项目 | 宿主企业授权决定共享范围（见下） |

**金库运行环境（TEE）说明**

- 通过 **Custody 平台直接创建**的企业是 **DEDICATED 企业**，拥有独立 TEE 环境。
- 通过**三方平台接口**（`merchant/register`）创建的企业都是 **SHARED 共享 TEE 类型**，分两种共享模式：
  - **公共安全域**：没有独立的 DEDICATED 企业提供 TEE 环境时，企业共享平台公共 TEE 安全环境。
  - **私有安全域**：业务服务商（开发者）在 Custody 注册了 DEDICATED 企业时，其为商户代建的企业共享该独立 TEE（私有安全域）。
- 模式 3 代建企业的环境归属由宿主企业授权自动确定，无需自行传入环境参数。
- 本 SDK 对应方法：授权 `client.oauth().getAuthorizationUrl(...)`；模式 3 代建企业 `client.merchant().registerMerchant(request, authorizationId)`。

---

## 目录

- [简介](#简介)
- [接入模式与金库环境](#接入模式与金库环境)
- [环境要求](#环境要求)
- [安装](#安装)
- [模块](#模块)
- [快速开始](#快速开始)
- [配置](#配置)
- [认证与签名](#认证与签名)
- [API Reference](#api-reference)
  - [OAuth](#oauth)
  - [商户注册](#商户注册)
  - [用户](#用户)
  - [Board](#board)
  - [财务单元 Treasury](#财务单元-treasury)
  - [地址](#地址)
  - [币种 / 资金控制 / 白名单](#币种--资金控制--白名单)
  - [出金 / 归集](#出金--归集)
  - [任务审批](#任务审批)
  - [交易记录](#交易记录)
- [回调验签](#回调验签)
- [错误处理](#错误处理)
- [环境地址](#环境地址)
- [版本与变更](#版本与变更)
- [相关链接](#相关链接)
- [License](#license)

---

## 环境要求

| 项 | 要求 |
|---|---|
| JDK | **21+**（`pom.xml` 中 `maven.compiler.source/target` 均为 `21`） |
| Maven | 3.8+；仓库自带 `./mvnw`，无需本机安装 Maven |
| 可选 | Netty HTTP 客户端：需引入 `io.netty:netty-all`（4.2.x，`openplatform-http-netty` 中为 `provided`） |
| 可选 | Spring Boot Starter：要求 **Spring Boot 4**（构建基线 `4.0.11`） |

---

## 安装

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

Maven Central 页面：<https://central.sonatype.com/artifact/io.github.cregis-cdk/openplatform-sdk>。

从源码构建（独立仓库根目录，或 monorepo 的 `openplatform-sdk/java/` 下）：

```bash
./mvnw -pl openplatform-sdk -am install -DskipTests
```

运行测试：

```bash
./mvnw -pl openplatform-sdk -am test          # 单元测试
./mvnw -pl openplatform-sdk -am verify        # 全部测试（含集成测试，缺少凭证时自动跳过）
```

---

## 模块

| 模块 | 坐标 | 说明 |
|---|---|---|
| `openplatform-parent` | `io.github.cregis-cdk:openplatform-parent` | 父 POM，统一版本与依赖管理（各模块的 `<parent>`） |
| `openplatform-sdk` | `io.github.cregis-cdk:openplatform-sdk` | 核心 SDK：签名、HTTP 抽象、错误模型、DTO、默认 OkHttp 实现 |
| `openplatform-http-netty` | `io.github.cregis-cdk:openplatform-http-netty` | 可选 Netty HTTP 客户端（需自行引入 `io.netty:netty-all` 4.2.x） |
| `openplatform-spring-boot-starter` | `io.github.cregis-cdk:openplatform-spring-boot-starter` | Spring Boot 4 自动配置（配置前缀 `cregis.sdk`）；Netty 客户端为可选依赖 |

Java 包根为 `io.github.cregiscdk.openplatform`。

> 迁移提示：旧包名 `com.cregis.sdk.*` 在 1.x 中已改为 `io.github.cregiscdk.openplatform.*`（2.0.0 又从 `io.github.cregiskit.openplatform.*` 迁到当前包名），升级请同步修改 import 与依赖坐标。

---

## 快速开始

```java
import io.github.cregiscdk.openplatform.CregisCdkClient;
import io.github.cregiscdk.openplatform.core.config.SdkConfig;
import io.github.cregiscdk.openplatform.dto.model.PayTo;
import io.github.cregiscdk.openplatform.dto.request.*;
import io.github.cregiscdk.openplatform.dto.response.*;

import java.util.List;

SdkConfig config = SdkConfig.builder()
        .appId("your-app-id")            // 应用 ID（UUID）
        .appSecret("your-app-secret")
        .baseUrl("https://custody-sit.cregis.ae/openplatform")
        .build();

CregisCdkClient client = new CregisCdkClient(config);

// 1. 获取授权地址（Basic 签名）
AuthorizationResponse auth = client.oauth().getAuthorizationUrl(
        GetAuthorizationUrlRequest.builder()
                .permissions(List.of("treasury:read", "payout:create")) // 可选；不传默认 ['read']
                .state("random-state")
                .callback("https://your-app.com/oauth/callback")
                .token("your-user-token")                                // 必填，用于回调身份映射
                .build());
String authorizeUrl = auth.getAuthorizeUrl();

// 2. 前端打开 authorizeUrl 完成授权；授权页通过 postMessage 返回 authorizationId（即 authorizationId），
//    由你的后端保存，后续业务接口作为 authorizationId 传入（Resource 签名）。
String authorizationId = "authorize-id-from-auth-page";

// 3. 查询财务单元与账户
List<TreasuryUnitResponse> units = client.treasury().listTreasuryUnits(
        authorizationId,
        ListTreasuryUnitsRequest.builder().pageNum(1).pageSize(10).build());
Long unitId = units.get(0).getId();

List<UnitAccountResponse> accounts = client.treasury().listUnitAccount(authorizationId, unitId);
Long fromAccountId = accounts.get(0).getId();

// 4. 发起出金（返回审批任务）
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

// 5. 提交审批
client.transaction().submitTask(authorizationId, task.getTaskId(),
        SubmitTaskRequest.builder().confirmed(true).build());
```

> 异步调用：将上述 `client.xxx().method(...)` 换成 `client.xxx().methodAsync(...)`，返回 `CompletableFuture<T>`。
> 异常统一为 `CregisSdkException`（见 [错误处理](#错误处理)）。

---

## 配置

### SdkConfig

```java
SdkConfig config = SdkConfig.builder()
        .appId("your-app-id")
        .appSecret("your-app-secret")
        .baseUrl("https://custody-sit.cregis.ae/openplatform")
        .build();

CregisCdkClient client = new CregisCdkClient(config);          // 默认 OkHttp
```

| 字段 | 类型 | 默认 | 说明 |
|---|---|---|---|
| `appId` | `String` | — | 应用 ID（UUID），必填 |
| `appSecret` | `String` | — | 应用密钥，必填 |
| `baseUrl` | `String` | — | 网关地址，必填 |
| `httpClientType` | `String` | `okhttp` | `okhttp` / `netty`；Spring Boot starter 据此选择 `HttpClient` bean |
| `connectTimeout` | `int` | `10` | 连接超时（秒） |
| `readTimeout` | `int` | `30` | 读取超时（秒） |
| `maxRetries` | `int` | `3` | 保留字段（当前客户端未使用） |
| `webhookEnabled` | `boolean` | `false` | 保留字段（当前客户端未使用） |
| `webhookPath` | `String` | `/cregis/callback` | 保留字段（当前客户端未使用） |
| `callbackTimestampToleranceMs` | `long` | `300000`（5 分钟） | 回调 `X-Timestamp` 允许的最大时钟偏差（毫秒）；设为 `0` 关闭时间窗校验 |

`appId` / `appSecret` / `baseUrl` 任一缺失或为空时，`new CregisCdkClient(config)` 抛出 `IllegalStateException`。

自定义 HTTP 实现：

```java
import io.github.cregiscdk.openplatform.http.netty.NettyHttpClientAdapter;

// Netty 实现（需引入 openplatform-http-netty 与 io.netty:netty-all）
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

`application.yml`（要求 Spring Boot 4）：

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

自动配置注册 `CregisCdkClient` 与 `HttpClient` bean（均带 `@ConditionalOnMissingBean`）；`http-client-type: netty` 时会注册 `NettyHttpClientAdapter` bean（需自行引入 `openplatform-http-netty` 与 `io.netty:netty-all`）。

---

## 认证与签名

SDK 自动为每次请求构造 `{ "basic": {...}, "business": {...} }` 请求体并计算签名，调用方只需提供 `appId` / `appSecret` / `baseUrl`。

| 场景 | 适用接口 | 签名串 |
|---|---|---|
| Basic | `oauth/authorizeUrl`；`merchant/register`（未传 `authorizationId` 时） | `MD5(appSecret + appId + timestamp + nonce + MD5(businessJSON))` |
| Resource | 其余业务接口；`merchant/register` 传入 `authorizationId` 时 | `MD5(appSecret + appId + authorizationId + timestamp + nonce + MD5(businessJSON))` |

- `timestamp` 为 Unix **秒**；`nonce` 为 32 位随机字母数字串；签名结果为 32 位小写十六进制 MD5。
- `basic` 字段：`appId`、`timestamp`、`nonce`、`signature`；Resource 签名额外携带 `authorizationId`。
- `business` 序列化时递归排序对象 key，**数组元素顺序保留、数组内对象 key 排序**，值为 `null` 的字段剔除。
- Resource 签名中的 `authorizationId` 即授权页返回的 `authorizationId`（由 Custody 内部调用网关 `oauth/verify` 生成，开发者无需调用该接口）。
- 请求附带 `User-Agent: io.github.cregis-cdk:openplatform-sdk/<version> (java)` 与 `X-SDK-Name` / `X-SDK-Version` / `X-SDK-Language` 头，供网关在 API 日志中记录 SDK 身份。

---

## API Reference

所有服务通过 `CregisCdkClient` 获取：`oauth()`、`treasury()`、`payout()`、`transaction()`、`merchant()`、`user()`、`board()`、`fundControl()`、`whitelist()`、`callback()`；回调入口 `onCallback(...)` 直接位于 `CregisCdkClient` 上。

异步版本统一为方法名 + `Async`，返回 `CompletableFuture<T>`（下表不重复列出）。

### OAuth

> 授权页语言由返回的 `authorizeUrl` 携带：网关按 `oauth/authorizeUrl` 请求头中的语言（`Accept-Language`，支持 `zh` / `en`）在授权地址上写入 `language` 参数，授权页自动按该语言展示与调用接口，无需额外传参。

| 方法 | 说明 | 返回字段要点 | 可能业务码 |
|---|---|---|---|
| `AuthorizationResponse getAuthorizationUrl(GetAuthorizationUrlRequest)` | 获取授权 URL，`POST /api/thirdparty/oauth/authorizeUrl` | `authorizeUrl` / `expiresIn` | — |

`GetAuthorizationUrlRequest`：`token`（必填，开发者生成的 token，用于授权回调身份映射）；`permissions`（可选，`List<String>`，请求的权限范围）、`state`（可选，防 CSRF）、`callback`（可选，授权结果回调地址）。

标准权限范围（`GET /api/thirdparty/oauth/scopes` 返回同一清单）：`treasury:read`、`transaction:read`、`treasury:create`、`payout:create`、`treasury:config`、`merchant:register`、`org:manage`。不传 `permissions` 时授权页默认按 `['read']` 展示。

> 前端打开 `authorizeUrl` 完成授权后，授权页通过 postMessage 返回 `authorizationId`，Web SDK 暴露为 `{ status, authorizationId }`；该值由你后端保存，直接作为后续业务请求的 `authorizationId`。
> `POST /api/thirdparty/oauth/verify` 由 Custody 在用户授权成功后内部调用，**不是开发者接口**，SDK 不提供对应方法。

### 商户注册

`client.merchant()`：

| 方法 | 说明 | 返回字段要点 | 可能业务码 |
|---|---|---|---|
| `MerchantRegisterResponse registerMerchant(MerchantRegisterRequest)` | 三方平台注册企业（Basic 签名），`POST /api/thirdparty/merchant/register`，幂等 | `ecode` / `vaultCode` / `authorizedId` / `alreadyExists` | `400036`、`400067`、`400099`、`400103`、`400109`、`400438` |
| `MerchantRegisterResponse registerMerchant(MerchantRegisterRequest, String authorizationId)` | 同上，但传入 `authorizationId` 后按 Resource 签名并在 `basic.authorizationId` 携带 | 同上 | 同上 |

`MerchantRegisterRequest`：必填 `legalName`（`appId` 由网关按 `basic.appId` 自动注入，无需传递）；可选 `alias`、`email`、`dbaName`、`jurisdiction`、`registrationNumber`、`dateOfIncorporation`、`taxId`、`entityType`、`networks`、`owner`。

`MerchantRegisterResponse.authorizedId`：网关在**首次注册成功**时返回的授权记录 ID（即 `authorizationId`），可直接作为后续请求的 `basic.authorizationId`；`alreadyExists=true` 时不返回。`resourceAccessKey` 为上游字段，经网关响应时会被剥离。

**可选 `authorizationId` 的用途**：`registerMerchant(request)` 使用 Basic 签名；`registerMerchant(request, authorizationId)`（及对应的 `registerMerchantAsync` 重载）传入 `authorizationId` 时改为 Resource 签名，并在 `basic.authorizationId` 中携带，由网关校验授权记录并确定归属。典型场景：把客户企业金库托管到该企业已开通的 **DEDICATED 企业 TEE** 环境时，只需传该企业对应的 `authorizationId`。

### 用户

`client.user()`：

| 方法 | 说明 | 返回字段要点 | 可能业务码 |
|---|---|---|---|
| `ConsoleUserResponse addUser(String authorizationId, AddUserRequest)` | 添加企业用户，`POST /api/thirdparty/user/add` | `ConsoleUserResponse`：`id` / `email` / `pk` / `state` / `ecode` | `400011`、`400067`、`400099`、`400103` |

`AddUserRequest`：`email`、`password`、`publicKey`、`ecode`、`role`。

### Board

`client.board()`（护卫队 / 审批委员会）：

| 方法 | 说明 | 返回字段要点 | 可能业务码 |
|---|---|---|---|
| `BoardResponse initBoard(String authorizationId, InitBoardRequest)` | 初始化 Board，`POST /api/thirdparty/board/init` | `BoardResponse`：`id` / `userInfos` / `threshold` / `status` | `400005`、`400008`、`400070`、`400103`、`400127` |
| `AuditTaskResponse updateBoard(String authorizationId, UpdateBoardRequest)` | 修改 Board，`POST /api/thirdparty/board/update`；返回审批任务，改动需按门限签名后生效 | `AuditTaskResponse`：`taskId` / `state` / `signers` | `400030`、`400103`、`400119`、`400127` |

`InitBoardRequest`：`guardians: List<String>`、`threshold: Integer`，可选 `lang`、`note`。

`UpdateBoardRequest`：均可选——`guardians`、`threshold`、`businessId`（三方业务 id，不传由 custody 生成）、`lang`、`note`、`validUntilTime`（签名有效期，单位分钟，custody 默认 1440）。

### 财务单元 Treasury

`client.treasury()`：

| 方法 | 说明 | 返回字段要点 | 可能业务码 |
|---|---|---|---|
| `TreasuryUnitResponse createTreasuryUnit(String authorizationId, CreateTreasuryUnitRequest)` | 创建财务单元，`POST /api/thirdparty/treasury/create` | `TreasuryUnitResponse`：`id`（= `unitId`）/ `ecode` / `status` | `400056`、`400103`、`400112`、`400127` |
| `TreasuryUnitResponse createCustomUnit(String authorizationId, CreateCustomUnitRequest)` | 创建自定义结构财务单元，`POST /api/thirdparty/treasury/create-custom` | `TreasuryUnitResponse`：`id` / `accounts` / `status` | `400056`、`400062`、`400103`、`400112`、`400127` |
| `List<TreasuryUnitResponse> listTreasuryUnits(String authorizationId, ListTreasuryUnitsRequest)` | 查询财务单元列表，`POST /api/thirdparty/treasury/list` | 数组（无分页包装） | `400103` |
| `List<UnitAccountResponse> listUnitAccount(String authorizationId, Long unitId)` | 查询账户列表，`POST /api/thirdparty/treasury/list-unit-account/{unitId}` | `UnitAccountResponse`：`id`（= `cusAccountId`）/ `type` / `coinId` / `network` | `400103` |

`CreateTreasuryUnitRequest` 必填 `unitName`、`businessScope`、`topology`、`coinIds`、`primaryManager`、`payoutManager`。
`ListTreasuryUnitsRequest`：`pageNum`、`pageSize`、`sortFields`。

### 地址

`client.treasury()`：

| 方法 | 说明 | 返回字段要点 | 可能业务码 |
|---|---|---|---|
| `PageResponse<UnitAddressResponse> getUnitAddressByAccount(String authorizationId, Long cusAccountId, GetUnitAddressRequest)` | **按账户查询可用地址（分页，含链上余额）**，`POST /api/thirdparty/treasury/address-by-account/{cusAccountId}` | `UnitAddressResponse`：`address` / `coinId` / `network` / `status` / `holdAmount` / **`balance`**（链上余额，最小单位字符串） | `400042`、`400103`、`400006`、`400441` |
| `PageResponse<UnitAddressResponse> getUnitAddress(String authorizationId, GetUnitAddressRequest)` | ⚠️ **已废弃**：按 accountType 查询（上游旧接口已删除，调用将失败） | 改用 `getUnitAddressByAccount` | — |
| `AccountAddressResponse[] createUnitAddress(String authorizationId, CreateUnitAddressRequest)` | 按账户类型创建地址，`POST /api/thirdparty/treasury/create-unit-address/{unitId}/{accountType}/{network}/{coinId}/{number}` | `AccountAddressResponse[]`：`address` / `status` / `cusAccountId` | `400006`、`400012`、`400103` |
| `List<AccountAddressResponse> createUnitAddressByAccount(String authorizationId, Long cusAccountId, Integer number)` | 按账户创建地址，`POST /api/thirdparty/treasury/create-unit-address-by-account/{cusAccountId}/{number}` | `List<AccountAddressResponse>`：`address` / `status` / `cusAccountId` | `400012`、`400103` |

**地址查询（v1 破坏性变更）**

- `getUnitAddressByAccount` 走 `POST /api/thirdparty/treasury/address-by-account/{cusAccountId}`，币种 / 网络**由账户（`cusAccountId`）决定**，`GetUnitAddressRequest` 的 `coinId` / `network` **已废弃、传入会被忽略**。
- `GetUnitAddressRequest`：`unitId`（必填）、`pageSize`、`pageNum`、`accountType`（保留字段）、`balanceGt`（链上最小单位，十进制字符串）；`coinId`、`network` 标 `@Deprecated`。
- 新增 `balanceGt`（链上最小单位，十进制字符串）：
  - **传** → 余额过滤（`balance > balanceGt`，严格大于，按余额降序；`total` 取上游过滤后的总数，本页条数可能小于 `pageSize`；上游查询失败返回 `400441`，不降级）。
  - **不传** → 按创建时间倒序，并回填本页 `balance`（查不到置 `"0"`）。
- 响应 `UnitAddressResponse` 新增 `balance`（链上最小单位，如 USDT-TRC20 精度 6，`"5000000000"` = 5000 USDT），账户 ID 字段为 `accountId`（`vaultAccountId` 标 `@Deprecated`）。
- ⚠️ 旧 `getUnitAddress()`（走已删除的 `/treasury/address`）已标 `@Deprecated`，请迁移到 `getUnitAddressByAccount()`。
- 📖 完整对接说明（字段、两条查询路径、响应示例、错误码、SDK 示例）：[`docs/unit-address-query.md`](docs/unit-address-query.md)

### 币种 / 资金控制 / 白名单

| 方法 | 所属服务 | 说明 | 返回字段要点 | 可能业务码 |
|---|---|---|---|---|
| `List<AuditTaskResponse> addCoins(String authorizationId, AddUnitCoinsRequest)` | `treasury()` | 给财务单元添加币种 / 网络，`POST /api/thirdparty/treasury/add-coins` | 审批任务数组 | `400006`、`400012`、`400042`、`400056`、`400070`、`400103`、`400127`、`400215`、`400216` |
| `AuditTaskResponse updateFundControl(String authorizationId, FundControlUpdateRequest)` | `fundControl()` | 更新资金流控制规则，`POST /api/thirdparty/treasury/fund-control-update` | `AuditTaskResponse`：`taskId` / `taskOperation: FUND_FLOW` | `400006`、`400030`、`400103`、`400120` |
| `AuditTaskResponse updateWhitelist(String authorizationId, WhitelistUpdateRequest)` | `whitelist()` | 更新白名单，`POST /api/thirdparty/treasury/whitelist-update` | `AuditTaskResponse`：`taskId` / `taskOperation: SET_WHITE_LIST` | `400026`、`400027`、`400030`、`400103` |

`AddUnitCoinsRequest`：`treasuryUnitId`、`coinIds`（`List<CoinDto>`）、`accountFundControls`（按账户维度的资金流规则，不传只加币种不改资金流）、`note`。
`FundControlUpdateRequest`：`cusAccountId`、`treasuryUnitId`、`fundControls`、`note`，可选 `businessId`（三方业务 id，不传由 custody 生成）。
`WhitelistUpdateRequest`：`addItems`、`removeItems`、`treasuryUnitId`、`cusAccountId`、`allowListEnabled`、`note`，可选 `businessId`、`lang`。

### 出金 / 归集

`client.payout()` 与 `client.treasury()`：

| 方法 | 所属服务 | 说明 | 返回字段要点 | 可能业务码 |
|---|---|---|---|---|
| `AuditTaskResponse createPayout(String authorizationId, CreatePayoutRequest)` | `payout()` | 发起出金，`POST /api/thirdparty/treasury/payout` | `AuditTaskResponse`：`taskId` / `state` / `signContent` / `signers` | `300004`、`400006`、`400011`、`400013`、`400042`、`400048`、`400101`、`400103`、`400127`、`400214`、`400440`、`400441` |
| `PayoutResponse pooling(String authorizationId, PoolingRequest)` | `treasury()` | 发起归集，`POST /api/thirdparty/treasury/pooling` | `PayoutResponse`：`orderId` / `orderState` / `taskId` | `300004`、`400006`、`400042`、`400083`、`400102`、`400103` |
| `PageResponse<PayoutResponse> listTransferOutOrders(String authorizationId, QueryRequest)` | `payout()` | 出金订单，`POST /api/thirdparty/treasury/transfer-out-orders` | `PageResponse<PayoutResponse>`：`orderState` / `payToList` / `txId` | `400103` |
| `PageResponse<TransferInOrderResponse> listTransferInOrders(String authorizationId, QueryRequest)` | `payout()` | 入金订单，`POST /api/thirdparty/treasury/transfer-in-orders` | `PageResponse<TransferInOrderResponse>`：`orderState` / `cpAddress` / `amount` | `400103` |

`CreatePayoutRequest` 必填 `payTo`、`fromAccountId`、`unitId`、`coinId`、`network`、`fromAddress`、`orderId`、`merchantType`（对应上游 `ThirdPayoutRequest` 必填字段）；另有 `operation`（`withdraw` / `allocate` / `payout`）、`toCusAccountId`（`allocate` 必填）、`username`、`userId`、`note`、`lang`、`initiator`、`travelRule`。
`PoolingRequest`：`unitId`、`fromAccountId`、`address`、`amount`、`coinId`、`network`、`includes`、`excludes`、`lang`、`note`。
`QueryRequest`：`pageIndex`、`pageSize`、`sortFields`、`queryList`（每项含 `key` / `value` / `oper` / `join`）。

> 归集仅允许 platform 创建的 acquiring 账户作为来源，否则 custody 返回 `120042 ONLY_ACQUIRING_ACCOUNT_ALLOWED`。

### 任务审批

`client.transaction()`：

| 方法 | 说明 | 返回字段要点 | 可能业务码 |
|---|---|---|---|
| `void submitTask(String authorizationId, String taskId, SubmitTaskRequest)` | 提交审批 / 拒绝，`POST /api/thirdparty/treasury/submit-task/{taskId}` | `void`（成功时 `data` 为 `null`） | `400001`、`400013`、`400103` |
| `PageResponse<AuditTaskResponse> listTasks(String authorizationId, TaskListRequest)` | 查询任务列表，`POST /api/thirdparty/treasury/tasks` | `records` / `total` / `current` / `size`（上游无 `pages`） | `400103` |
| `List<AuditTaskResponse> getTaskDetail(String authorizationId, TaskDetailRequest)` | 获取任务详情，`POST /api/thirdparty/task/detail` | 数组（无分页包装） | `400103` |

`SubmitTaskRequest`：`confirmed: boolean`，可选 `signatures: Map<String, List<String>>`。
`TaskListRequest`：全部可选——`pageNum`（从 1 开始）、`pageSize`、`businessId`、`taskType`（`orders` 资金任务 / `issues` 系统操作）、`taskId`、`state`。
`TaskDetailRequest`：`businessId`、`taskType`（`orders` / `issues`）必填。

### 交易记录

`client.transaction()`：

| 方法 | 说明 | 返回字段要点 | 可能业务码 |
|---|---|---|---|
| `PageResponse<TransactionResponse> listActivities(String authorizationId, QueryRequest)` | 活动记录，`POST /api/thirdparty/treasury/activities` | `TransactionResponse`：`direction` / `status` / `travelRuleStatus` | `400103` |
| `PageResponse<FundRecordResponse> listFundRecords(String authorizationId, QueryRequest)` | 账户级资金流水，`POST /api/thirdparty/treasury/fund-records` | `FundRecordResponse`：`txType` / `direction` / `fromAddr` / `toAddr` | `400103` |
| `PageResponse<UnitFundRecordResponse> listUnitFundRecords(String authorizationId, QueryRequest)` | 财务单元级资金流水，`POST /api/thirdparty/treasury/unit-fund-records` | `UnitFundRecordResponse`：`txType` / `ledgerId` | `400103` |

`PageResponse<T>`：`records`、`total`、`current`、`size`、`pages`。

---

## 回调验签

平台回调（授权回调、交易/审批回调等）由 SDK 校验签名。算法：

```
无 event：HMAC-SHA256(appSecret, appId + "." + timestamp + "." + md5(sortedJSON(data)))
有 event：HMAC-SHA256(appSecret, appId + "." + event + "." + timestamp + "." + md5(sortedJSON(data)))
```

`timestamp` 为毫秒时间戳（`X-Timestamp`），`event` 来自 `X-Event`（缺省时该段省略），`data` 为回调 body，`sortedJSON` 与请求签名的 `business` 序列化规则一致（key 递归排序）。

`X-Event` 取值：授权回调走 `authorizeUrl` 的 `callback` 时**不发送** `X-Event`（`event` 为 `null`）；走应用默认 `callbackUrl` 时为 `authorization.created`；业务回调为 `transaction.completed` / `transaction.failed`。验签前先判断 `X-Event` 是否存在，再选择对应拼接方式。

### 在 Spring MVC 中使用 `onCallback`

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
            // 验签通过后才执行；event 为 X-Event，缺失时为 null
            if ("transaction.completed".equals(event)) {
                // 处理交易完成回调；data 为回调 body
            }
            System.out.println("event=" + event + ", data=" + data);
        });
    }
}
```

`onCallback(request, data, handler)` 在调用 `handler` 之前依次校验：

1. `X-App-Id` 与配置的 `appId` 一致；
2. `X-Timestamp` 落在 `callbackTimestampToleranceMs`（默认 5 分钟）窗口内；设为 `0` 关闭时间窗校验；
3. `X-Signature`（允许带 `sha256=` 前缀）与本 SDK 计算的 HMAC-SHA256 一致（常量时间比较）。

`X-App-Id` / `X-Timestamp` / `X-Signature` 缺失或任一校验失败时抛出 `CregisSdkException`（错误码 `WEBHOOK_VERIFY_FAILED`）。`data` 必须保持原样，调用前不要修改字段，否则验签失败。

### 手工验签

不依赖 Servlet 时，可直接使用 `client.callback()`：

```java
boolean ok = client.callback().verifySignature(
        appSecret, appId, event, timestamp, signature, data);
```

| 方法 | 说明 |
|---|---|
| `boolean verifySignature(appSecret, appId, event, timestamp, signature, data)` | 常量时间比较 HMAC-SHA256 签名 |
| `String buildSignature(appSecret, appId, event, timestamp, data)` | 计算签名字符串（十六进制，无 `sha256=` 前缀） |

---

## 错误处理

业务码非成功时抛出 `CregisSdkException`（`RuntimeException` 子类），同时携带 SDK 分类、原始业务码、custody 常量与含义。

```java
try {
    client.treasury().listUnitAccount(authorizationId, 80L);
} catch (CregisSdkException e) {
    e.getErrorCode();             // SdkErrorCode（SDK 分类）
    e.getServerErrorCode();       // 400103 ← 原始业务码
    e.getCustodyError();          // CustodyErrorCodes.THIRD_PARTY_RESOURCE_KEY_NOT_EXISTS
    e.getCustodyErrorName();      // "THIRD_PARTY_RESOURCE_KEY_NOT_EXISTS"
    e.getCustodyErrorMeaning();   // English meaning
    e.getCustodyErrorRetryable(); // 该业务码是否可重试
    e.isRetryable();              // custody 标记优先，否则按 HTTP 状态 / 错误码
    e.getRequestId();             // traceId
    e.getHttpStatusCode();
    e.getMessage();               // 含业务码与含义的错误信息
}
```

按分类重试的示例：

```java
try {
    client.treasury().listUnitAccount(authorizationId, 80L);
} catch (CregisSdkException e) {
    if (e.isRetryable()) {
        // 退避后重试（如 42901 限流、5xx 网关错误、HTTP 超时）
    } else if (e.getErrorCode() == SdkErrorCode.API_UNAUTHORIZED) {
        // 重新走 OAuth 获取 authorizationId
    } else {
        // 业务错误：按 getServerErrorCode() / getCustodyError() 处理
    }
}
```

### 错误码 → SDK 分类

| 业务码来源 | `serverErrorCode` | `errorCode`（`SdkErrorCode`） | `isRetryable()` |
|---|---|---|---|
| 网关 | `40001` / `40002` | `API_VALIDATION_ERROR` | 否 |
| 网关 | `40101`–`40107` / `40301` / `40401` | `API_UNAUTHORIZED` | 否 |
| 网关 | `42901` | `API_RATE_LIMITED` | 是 |
| 网关 | `500` / `50001` / `50201` / `50301` / `50401` / `50402` | `API_SERVER_ERROR` | 是 |
| Custody | `400103` | `CUSTODY_RESOURCE_NOT_EXISTS` | 否 |
| Custody | `300004` / `400440` | `CUSTODY_INSUFFICIENT_FUNDS` | 否 |
| Custody | 分类 `VALIDATION` | `CUSTODY_VALIDATION_ERROR` | 否 |
| Custody | 分类 `STATE` | `CUSTODY_STATE_ERROR` | 否 |
| Custody | 分类 `INFRA` / 其他已登记码 | `CUSTODY_BUSINESS_ERROR` | 见下表 |
| 未知 | 其他 | `API_ERROR` | 否 |

### 辅助 API

| 方法 | 说明 |
|---|---|
| `CustodyErrorCodes.fromCode(int)` | 业务码 → 枚举，未登记返回 `null` |
| `CustodyErrorCodes#getCode()` | 数字业务码 |
| `CustodyErrorCodes#getCategory()` | `VALIDATION` / `AUTH` / `STATE` / `CAPACITY` / `INFRA` |
| `CustodyErrorCodes#isRetryable()` | 该业务码是否可重试 |
| `CustodyErrorCodes#getMeaning()` | 英文含义（javadoc 保留中文触发条件） |
| `SdkErrorCode#getDefaultMessage()` | 分类的默认说明 |
| `SdkErrorCode#apiCodes()` | 所有「API 响应类」分类 |

### Custody 业务码总表（35 个）

分类与「可重试」为 SDK 侧约定，与 `CustodyErrorCodes` 枚举一一对应（枚举由开放平台错误码文档生成）。

| `code` | 常量 | 分类 | 可重试 | 含义 / 触发条件 |
|--------|------|------|--------|----------------|
| `120042` | `ONLY_ACQUIRING_ACCOUNT_ALLOWED` | VALIDATION | 否 | 归集来源账户不是 platform 创建的 acquiring 账户 |
| `300004` | `ACCOUNT_BALANCE_NOT_ENOUGH` | CAPACITY | 否 | 出金账户余额不足；账户冻结行更新影响行数为 0；归集时无可用地址或预估金额不足 |
| `400001` | `TASK_NOT_FOUND` | STATE | 否 | `taskId` 为空、按 taskId / 主键都查不到、或任务 ecode 与当前 key 不一致 |
| `400005` | `INIT_BOARD_FAILED` | STATE | 否 | 初始化 Board 时门限非法（≤0 或 > 守护人数），或 TrustVault `initBoard` 非 200 |
| `400006` | `ACCOUNT_NOT_EXIST` | STATE | 否 | 账户不存在或不属于当前企业：加币种引用外部账户、创建地址、出金、归集、修改资金流、修改白名单 |
| `400008` | `BOARD_EXIST` | STATE | 否 | 企业已有 `AVAILABLE` 或 `PENDING` 的 Board，不允许重复初始化 |
| `400011` | `OPERATION_NOT_SUPPORT` | VALIDATION | 否 | 添加用户时 ecode 与 key 所属企业不一致；地址查询的 accountType 非 PAYIN/PAYOUT/PRIMARY；出金 operation 非 payout/withdraw/allocate |
| `400012` | `CREATE_ADDRESS_FAILED` | INFRA | 是 | 加币种新增网络、或按账户创建地址时，TrustVault `getAddress` 非 200 |
| `400013` | `UPDATE_ACCOUNT_FAILED` | INFRA | 是 | 出金、提交任务的兜底 catch：任何非 `SparkException` 的异常 |
| `400026` | `MERCHANT_ACCOUNT_NOT_EXIST` | STATE | 否 | CRM 错误码：白名单变更时账户不属于当前 ecode / unit |
| `400027` | `WHITELIST_UPDATE_IN_PROGRESS` | STATE | 否 | 同账户已有 `PENDING` 的白名单变更 |
| `400030` | `BOARD_NOT_EXIST` | STATE | 否 | 修改 Board、资金流、白名单时企业没有 `AVAILABLE` 的 Board |
| `400036` | `CREATE_VAULT_FAILED` | INFRA | 是 | 三方注册企业时建项目返回 null，或 `ProjectInitHandler` 创建金库失败 |
| `400042` | `ACCOUNT_UNIT_NOT_EXIST` | STATE | 否 | unit 不存在、不属于当前企业，或不是当前开发者创建的 |
| `400048` | `ACCOUNT_GROUP_NOT_ACTIVATED` | STATE | 否 | 出金账户 `status = 0`（未激活） |
| `400056` | `CONTRACT_FACTORY_DEPLOY_FAILED` | INFRA | 是 | 创建 unit、加币种时新网络的合约工厂部署失败 |
| `400062` | `ACCOUNT_UNIT_NAME_EXIST` | STATE | 否 | 自定义 unit 名称在企业内已存在 |
| `400067` | `PUBLIC_KEY_EXIST` | STATE | 否 | 公钥已被其他用户占用；或同一邮箱试图更换公钥 |
| `400070` | `SIGNER_NOT_EXIST_OR_NOT_ENOUGH` | STATE | 否 | 初始化 Board 时 guardians 为空；加币种下发资金流任务时 TrustVault 未返回签名人 |
| `400083` | `ACCOUNT_POOLING` | STATE | 否 | 该账户正在归集中（Redis 归集锁被占用） |
| `400099` | `PASSWORD_FORMAT_ERROR` | VALIDATION | 否 | 密码为空、长度不足 8 位，或大小写/数字/特殊字符不足 3 类 |
| `400101` | `INVALID_PAYOUT_AMOUNT` | VALIDATION | 否 | 出金 payTo 按地址聚合后总金额 ≤ 0 |
| `400102` | `ENERGY_PERIOD_NOT_START` | INFRA | 是 | 归集时 TRON 能量租赁失败 |
| `400103` | `THIRD_PARTY_RESOURCE_KEY_NOT_EXISTS` | AUTH | 否 | `resourceAccessKey` 为空、不存在或状态非 `ACTIVE`（除注册企业外所有接口） |
| `400109` | `MERCHANT_NOT_EXIST` | STATE | 否 | 企业 ecode 为空或企业不存在（注册企业的入驻编排链路） |
| `400112` | `INIT_TREASURY_UNIT_FAILED` | INFRA | 是 | TrustVault 初始化 unit 非 200，或返回账户数与请求不一致 |
| `400119` | `BOARD_UPDATE_IN_PROGRESS` | STATE | 否 | 已有 `PENDING` 的 Board 变更 |
| `400120` | `FUNDFLOW_UPDATE_IN_PROGRESS` | STATE | 否 | 同金库账户已有 `PENDING` 的资金流变更 |
| `400127` | `MERCHANT_PROJECT_NOT_EXIST` | STATE | 否 | 按 key 的企业找不到项目；出金时按 unit 找不到项目 |
| `400214` | `PAY_TO_ADDRESS_EXCEED_LIMIT` | VALIDATION | 否 | 出金付款地址数超过网络上限（默认 150）；Travel Rule 开启时一对多付款 |
| `400215` | `COIN_ACCOUNT_ALREADY_EXISTS` | STATE | 否 | 加币种时该币种 + 网络已存在 |
| `400216` | `NETWORK_NOT_SUPPORT` | VALIDATION | 否 | 加币种的新网络不在项目支持网络内 |
| `400438` | `CREATE_MERCHANT_FAILED` | INFRA | 是 | 三方注册企业时企业落库返回 null |
| `400440` | `ADDRESS_BALANCE_NOT_ENOUGH` | CAPACITY | 否 | 出金来源地址为空；或地址可用额（扣除隔离资金与其他在途出金）不足以覆盖本单 |
| `400441` | `ADDRESS_BALANCE_CHECK_FAILED` | INFRA | 是 | 出金地址锁获取失败、被其他请求持有，或 Redis 不可用（fail-closed） |

---

## 环境地址

| 环境 | `baseUrl` |
|---|---|
| 本地 | `http://127.0.0.1:1000` |
| SIT 沙箱 | `https://custody-sit.cregis.ae/openplatform` |
| Keyfort 沙箱 | `https://custody.cregis.ae/openplatform` |
| Keyfort 生产 | `https://keyfort.cregis.com/openplatform` |

---

## 版本与变更

### 2.0.3

- `MerchantRegisterRequest` 移除 `appId` 字段：网关按 Basic 凭证注入 `basic.appId`，调用方无需再传（原字段为冗余且易与实际调用方不一致）。
- `SdkInfo.SDK_VERSION` 同步为 `2.0.3`；README / 文档更新（中英文 README、依赖坐标示例）。

### 2.0.2

- 客户端类 `CregisClient` 重命名为 `CregisCdkClient`（`CregisClient` 保留为 `@Deprecated` 兼容别名）。
- `AuthorizationResponse` 修正：`POST /api/thirdparty/oauth/authorizeUrl` 的响应仅包含 `authorizeUrl` 与 `expiresIn`，移除不存在的 `authorizationId`（原 `authorizeId`）字段；`MerchantRegisterResponse.authorizedId` 注释对齐 `authorizationId`。
- `SdkInfo.SDK_VERSION` 同步为 `2.0.2`；README / 文档更新（中英文 README、接入模式与金库环境、授权页语言说明）。

### 2.0.1

- 依赖安全升级：Spring Boot 4.0.11、Netty 4.2.22.Final（修复已知高危漏洞）；`SdkInfo.SDK_VERSION` 同步为 `2.0.1`；README 全面优化（统一结构/补全可运行示例/对齐最新接口）。

### 2.0.0

- **组织与坐标迁移（破坏性变更）**：GitHub 组织 `cregis-kit` → `cregis-cdk`；Maven 坐标 `io.github.cregis-kit:*` → `io.github.cregis-cdk:*`（`openplatform-parent` / `openplatform-sdk` / `openplatform-http-netty` / `openplatform-spring-boot-starter`）；Java 包名 `io.github.cregiskit.openplatform.*` → `io.github.cregiscdk.openplatform.*`，升级需同步修改 import 与依赖坐标。
- `MerchantService.registerMerchant` 新增可选 `authorizationId` 重载（`registerMerchant(request, authorizationId)` / 对应 `registerMerchantAsync`）：传入时按 Resource 签名，用于把客户企业金库托管到其已开通的 DEDICATED 企业 TEE 环境。
- JDK 基线 21；依赖升级 Spring Boot 4.0.11、Netty 4.2.22（修复 SCA 漏洞）。
- `SdkInfo.SDK_VERSION` 同步为 `2.0.0`。

### 1.2.9

- **地址查询破坏性变更**（对接 custody 新接口 `POST /api/third-party/get-unit-address/{resourceAccessKey}/{cusAccountId}`）：
  - `getUnitAddressByAccount` 响应 `UnitAddressResponse` 新增 `balance`（链上余额，最小单位字符串），账户 ID 字段对齐为 `accountId`（`vaultAccountId` 标 `@Deprecated`）。
  - `GetUnitAddressRequest` 新增 `balanceGt`（余额阈值，链上最小单位）；`coinId` / `network` 标 `@Deprecated`（由账户决定，传入被忽略）。
  - 新增 `getUnitAddressByAccountAsync`。
  - `getUnitAddress` / `getUnitAddressAsync` 标 `@Deprecated`（上游旧接口 `/treasury/address` 已删除），请迁移到 `getUnitAddressByAccount`。

### 1.2.8

- 新增 `TransactionService.getTaskDetail` / `getTaskDetailAsync`（`TaskDetailRequest` → `List<AuditTaskResponse>`），对应网关 `POST /api/thirdparty/task/detail`，上游为 `GET /api/third-party/detail/task/{resourceAccessKey}`（网关把 `business` 转为 query 参数）。
- `UpdateBoardRequest`、`FundControlUpdateRequest`、`WhitelistUpdateRequest` 新增可选 `businessId`（三方业务 id）。不传时行为与 1.2.7 完全一致。
- `SdkInfo.SDK_VERSION` 同步为 `1.2.8`。

### 1.2.7

- 新增 `TransactionService.listTasks` / `listTasksAsync`（`TaskListRequest` → `PageResponse<AuditTaskResponse>`），对应网关 `POST /api/thirdparty/treasury/tasks`，上游为 `GET /api/third-party/list/task/{resourceAccessKey}`（网关把 `business` 转为 query 参数）。
- `SdkInfo.SDK_VERSION` 同步为 `1.2.7`。

### 1.2.6

**错误码**

- 新增 `CustodyErrorCodes` 枚举（35 个业务码，含 `getCategory()` / `isRetryable()` / `getMeaning()`（英文）/ `fromCode(int)`）。
- `SdkErrorCode` 新增 `API_UNAUTHORIZED` / `API_VALIDATION_ERROR` / `API_RATE_LIMITED` / `API_SERVER_ERROR` / `CUSTODY_VALIDATION_ERROR` / `CUSTODY_STATE_ERROR` / `CUSTODY_RESOURCE_NOT_EXISTS` / `CUSTODY_INSUFFICIENT_FUNDS` / `CUSTODY_BUSINESS_ERROR` 与 `fromServerCode(int)`；`VALIDATION_ERROR` / `TOKEN_EXPIRED` 标为 `@Deprecated`。
- `CregisSdkException` 新增 `getCustodyError()` / `getCustodyErrorName()` / `getCustodyErrorMeaning()` / `getCustodyErrorRetryable()` / `isRetryable()`；业务码确实按类别映射（此前全部落到 `API_ERROR`）。

对齐 2026-10 上游 API：

- **地址查询**：`UnitAddressResponse` 补齐 `ProjectUnitAccountAddress` 全部字段（`id`、`ecode`、`vaultCode`、`projectId`、`vaultAccountId`、`series`、`alias`、`isSmart`、`isContract`、`status`、`available`、`holdAmount`、`holdFrozen`、`riskLevel`、`riskScore`、`riskCheckTime`、`expireTime`、`userId`、`lastUsedTime`、`coolingEndTime`、`createTime`、`updateTime`）。
- **创建地址**：`createUnitAddress` / `createUnitAddressByAccount` 由 `void` / `List<UnitAddressResponse>` 改为返回 `AccountAddressResponse[]` / `List<AccountAddressResponse>`（上游 `AccountAddressVO`）。
- **资金流水**：`FundRecordResponse` 新增 `fromAddr`、`toAddr`、`direction`。
- **出金订单**：`PayoutResponse` 新增 `vaspDid`、`vaspName`、`vaspReviewStatus`、`vaspReviewedBy`、`vaspReviewedAt`。
- **用户**：`UserService.addUser` 返回 `ConsoleUserResponse`（此前为 `Map<String, Object>`）。
- **资金流规则**：`FundControlService.updateFundControl` 返回 `AuditTaskResponse`（审批任务，此前为 `void`）。
- **Travel Rule**：`TravelRulePayload` 新增 `beneficiaryVaspDid`、`beneficiaryVaspName`。
- **财务单元**：`TreasuryUnitResponse` 与上游 `ProjectUnit` 对齐（create / create-custom / list 共用同一结构）；`networks`、`sort` 在上游 schema 中未声明、SIT 实测不返回，保留字段仅为二进制兼容。

### 1.2.5

- 新增 `BoardService.updateBoard` / `updateBoardAsync`（`UpdateBoardRequest` → `AuditTaskResponse`），对应网关 `POST /api/thirdparty/board/update`。修改 Board 会生成审批任务，需按门限签名后生效。

### 1.2.4

- **`MerchantRegisterResponse` 新增 `authorizedId` 字段**：网关在首次注册成功后返回授权记录 ID（即 `authorizationId`），可直接作为后续请求的 `basic.authorizationId`。`resourceAccessKey` 为上游字段，经网关调用时会被剥离。

### 1.2.3

- **`onCallback` 入参改为 `HttpServletRequest` + 业务数据 `Map`**，与 Node.js SDK 保持一致：不再要求调用方自行组装 `CallbackRequest` POJO，而是直接传入原始 HTTP 请求对象和反序列化后的 body。

### 1.2.2

- **`onCallback` 加固**：校验 `appId` 必须与配置一致、`X-Timestamp` 必须落在 `callbackTimestampToleranceMs`（默认 5 分钟）窗口内，再验证 HMAC-SHA256 签名；新增 `SdkConfig.callbackTimestampToleranceMs`，设为 `0` 可关闭时间窗校验。
- **`CallbackHandler` 签名变更**：`handle(Map<String, Object> data)` → `handle(Map<String, Object> data, String event)`。事件名来自 `X-Event`，缺失时为 `null`。这是编译期不兼容改动，升级后需同步修改 handler。
- 请求增加 `User-Agent` 与 `X-SDK-Name` / `X-SDK-Version` / `X-SDK-Language` 头，网关据此在 API 日志中记录 SDK 身份。

### 1.2.1

- 移除 `verifyOAuthToken` / `verifyOAuthTokenAsync`：`oauth/verify` 是 Custody 后台回调网关的内部接口，不属于开发者 SDK 能力。授权页 / Web SDK 返回的 `authorizationId` 可直接作为 `authorizationId` 使用。
- `getAuthorizationUrl` 的 `token` 字段改为必填。

### 1.2.0

- 修正 `createUnitAddressByAccount` 返回类型（`void` → `List<UnitAddressResponse>`），并补充 `createUnitAddressByAccountAsync`。
- Maven Central 发布接入（`release` profile + Central Portal publishing plugin）。

### 1.1.0

- 新增 `createCustomUnit`、`getUnitAddressByAccount`、`createUnitAddressByAccount`（含 Async）、`registerMerchant`、`addUser`、`initBoard`、`addCoins`、`updateFundControl`、`updateWhitelist`。
- **签名**：数组内对象的 key 递归排序，与网关一致（此前含对象数组的请求会验签失败）。
- `getUnitAddress` / `getUnitAddressByAccount` 返回 `PageResponse<UnitAddressResponse>`。
- `createUnitAddressByAccount` 返回 `List<UnitAddressResponse>` 并补充 `createUnitAddressByAccountAsync`。
- 单元测试 22 项通过。

### 1.0.0

首个发布版本。

### 发布

发布到 Maven Central（需要本地 GPG 私钥与 Central Portal Token，步骤见 [RELEASE.md](RELEASE.md)）：

```bash
./release.sh <version>            # 上传并停在 Validated，人工确认后点 Publish
./release.sh <version> --auto     # 上传后自动发布
./release.sh --dry-run <version>  # 仅本地构建、测试、签名，不上传
```

CI 发布：GitHub Actions → **Java SDK CI** → 推送 `java-sdk-v<version>` tag，或手动 `Run workflow` 填入 `release_version`（仓库 Secrets 见 `RELEASE.md`）。工作流会同步版本、签名并自动发布。

---

## 相关链接

- 官网：<https://cregis-cdk.github.io>
- GitHub 组织：<https://github.com/cregis-cdk>
- 仓库：<https://github.com/cregis-cdk/openplatform-java>
- SDK 文档页：[`docs/index.html`](docs/index.html)
- 地址查询对接指南：[`docs/unit-address-query.md`](docs/unit-address-query.md)
- 发布指南：[`RELEASE.md`](RELEASE.md)
- Maven Central：<https://central.sonatype.com/artifact/io.github.cregis-cdk/openplatform-sdk>

---

## License

Apache License 2.0 — <https://www.apache.org/licenses/LICENSE-2.0>

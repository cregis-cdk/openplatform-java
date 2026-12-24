# 地址查询（按账户 ID，含链上余额）

> 接口：`POST /api/thirdparty/treasury/address-by-account/{cusAccountId}`
> 上游：`POST /api/third-party/get-unit-address/{resourceAccessKey}/{cusAccountId}`
> 适用版本：Java SDK **1.2.9+**

根据商户账户 ID（`cusAccountId`）分页查询该账户下的可用地址列表，并**回填链上余额**。
币种与网络由账户决定，调用方**无需**传 `coinId` / `network`。

---

## 1. 变更摘要（对接方必读）

| 项 | 变更前 | 变更后 |
|---|---|---|
| 请求 `coinId` / `network` | 必传 | **已移除**，由账户决定（SDK 中字段保留但标 `@Deprecated`，传入被忽略） |
| 新增请求字段 | — | `balanceGt`（可选，余额阈值，链上最小单位字符串） |
| 响应结构 | 实体字段（`ProjectUnitAccountAddress`） | `AccountAddressVO`，**新增 `balance`** |
| 响应账户 ID 字段 | `vaultAccountId` | `accountId`（`vaultAccountId` 标 `@Deprecated`） |
| 排序 | 固定 `createTime desc` | 不传 `balanceGt` → `createTime desc`；传 `balanceGt` → `balance desc` |
| 余额来源 | 无 | TrustVault 实时查询（查不到置 `"0"`） |

> ⚠️ 旧接口 `POST /api/third-party/get-unit-address/{resourceAccessKey}`（按 `accountType`）与旧
> 创建接口已删除。SDK 的 `getUnitAddress()` / `getUnitAddressAsync()` 已标 `@Deprecated`，
> 请迁移到 `getUnitAddressByAccount()` / `getUnitAddressByAccountAsync()`。

---

## 2. 基本信息

| 项 | 值 |
|---|---|
| 方法 | `POST` |
| SDK 方法 | `treasury().getUnitAddressByAccount(authorizationId, cusAccountId, request)` |
| SDK 异步 | `treasury().getUnitAddressByAccountAsync(...)` |
| 请求体 | JSON |

### 路径参数

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `cusAccountId` | Long | 是 | 商户账户 ID（`ProjectUnitAccount.id`）。币种与网络由该账户决定 |

### 请求体（`GetUnitAddressRequest`）

| 字段 | 类型 | 必填 | 默认 | 说明 |
|---|---|---|---|---|
| `unitId` | Long | 是 | — | 财务单元 ID |
| `pageNum` | int | 否 | `1` | 页码 |
| `pageSize` | int | 否 | `10` | 每页条数 |
| `balanceGt` | String（大整数） | 否 | `null` | **余额阈值**，链上最小单位。传入即走「余额过滤」路径；不传走「不过滤」路径 |
| ~~`coinId`~~ | String | — | — | **已移除**（由账户决定） |
| ~~`network`~~ | String | — | — | **已移除**（由账户决定） |
| `accountType` | String | 否 | `null` | 保留字段，**不参与任何逻辑** |

#### 请求示例

**A. 不过滤余额（按创建时间倒序）**
```json
{ "unitId": 5012, "pageNum": 1, "pageSize": 10 }
```

**B. 只看有余额的地址（`balance > 0`，按余额倒序）**
```json
{ "unitId": 5012, "pageNum": 1, "pageSize": 10, "balanceGt": "0" }
```

**C. 只看余额大于 1 USDT（USDT-TRC20 最小单位 6 位 → `1000000`）**
```json
{ "unitId": 5012, "pageNum": 1, "pageSize": 10, "balanceGt": "1000000" }
```

---

## 3. 两条查询路径（核心语义）

> 一条路径的「过滤 + 分页 + 总数 + 排序」必须全部归属同一个数据源。

### 3.1 余额过滤路径（传了 `balanceGt`）

| 项 | 行为 |
|---|---|
| 过滤条件 | `coinId = 账户.coinId` 且 `network = 账户.network` 且 **`balance > balanceGt`（严格大于）** |
| 排序 | `balance` 降序，`address` 升序 |
| 分页 / `total` | 均由上游执行；`total` 为上游过滤后的总数 |
| 本页条数 | **可能小于 `pageSize`**（本地未登记的地址会被丢弃），属正常现象 |
| 失败口径 | **fail-closed**：上游查询失败 → 整个请求失败 `400441`，不降级为空列表 |

### 3.2 不过滤路径（未传 `balanceGt`）

| 项 | 行为 |
|---|---|
| 过滤条件 | 按本地库 `treasuryUnitId` + `cusAccountId` + 账户的 `coinId`/`network` |
| 排序 | `createTime` 降序，`id` 降序 |
| `total` | 本地库分页总数 |
| 余额 | 对本页地址批量查余额回填，**查不到置 `"0"`** |
| 失败口径 | 上游失败时余额回落 `"0"`，**不影响**分页结果返回 |

---

## 4. 响应字段说明（`UnitAddressResponse`）

| 字段 | 类型 | 说明 |
|---|---|---|
| `id` | Long | 地址记录 ID |
| `ecode` | String | 企业 code |
| `vaultCode` | String | 金库 code |
| `projectId` | Long | 项目 ID |
| `address` | String | 链上地址 |
| `alias` | String | 别名 |
| `accountId` | String | TrustVault 账户 ID |
| `cusAccountId` | Long | 商户账户 ID |
| `treasuryUnitId` | Long | 财务单元 ID |
| `coinId` | String | 币种 ID（由账户决定） |
| `network` | String | 网络（由账户决定） |
| `isSmart` | Integer | 是否智能账户地址 |
| `isContract` | Integer | 是否已部署合约：`1` 是 / `0` 否 |
| `status` | Integer | 地址状态：`1` 待部署合约、`2` 部署合约中、`3` 部署成功可用、`4` 冻结 |
| `holdAmount` | Long | 该地址被隔离(hold)的合计金额，`>0` 时禁止归集 |
| `riskLevel` / `riskScore` | String | 风险等级 / 评分 |
| `accountType` | String | 账户类型 |
| `createTime` / `updateTime` | String | 创建 / 更新时间 |
| **`balance`** | String | **链上余额**，链上最小单位（十进制字符串） |

`balance` 单位：链上最小单位，如 USDT-TRC20 精度 6 位，`"5000000000"` 即 5000 USDT。
不过滤路径查不到置 `"0"`；过滤路径必为 `> balanceGt` 的值。

---

## 5. 响应示例

### 5.1 不过滤余额
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [
      {
        "id": 120034,
        "address": "TXk9i...",
        "alias": "deposit-1",
        "accountId": "acc_xxx",
        "cusAccountId": 77231,
        "treasuryUnitId": 5012,
        "coinId": "USDT",
        "network": "TRON",
        "isSmart": 0,
        "isContract": 0,
        "status": 3,
        "holdAmount": 0,
        "accountType": "PAYIN",
        "balance": "0"
      }
    ],
    "total": 1, "size": 10, "current": 1, "pages": 1
  }
}
```

### 5.2 按余额过滤（`balanceGt = "0"`，按余额降序）
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [
      {
        "id": 120035,
        "address": "TXq7b...",
        "alias": "hot-1",
        "accountId": "acc_xxx",
        "cusAccountId": 77232,
        "coinId": "USDT",
        "network": "TRON",
        "status": 3,
        "accountType": "PAYOUT",
        "balance": "5000000000"
      }
    ],
    "total": 37, "size": 10, "current": 1, "pages": 4
  }
}
```
> `total` 为上游过滤后的总数；`records` 实际条数可能因「本地未登记地址被丢弃」而小于 `pageSize`。

---

## 6. 注意事项

1. **`coinId` / `network` 已移除**：由 `cusAccountId` 对应账户决定，调用方无需也不应再传。
2. **过滤语义为严格大于**：`balanceGt = "0"` 表示「只看有余额的地址」，**不会**带出零余额地址。
3. **两条路径排序不同**：翻页时请保持 `balanceGt` 取值一致，否则排序基准变化会导致结果漂移。
4. **本页条数可能小于 `pageSize`**（仅过滤路径）：判断是否还有下一页请以 `total` / `pages` 为准，不要用 `records.size() == pageSize`。
5. **`balance` 单位为链上最小单位**：请按币种精度换算，勿直接当金额展示。
6. **失败口径差异**：不过滤路径上游不可用时余额置 `"0"`（接口仍成功）；过滤路径上游不可用时**整个请求失败**（`400441`）。
7. **翻页稳定性**：两条路径均带确定性次级排序键，避免相等值导致翻页重复或丢失。

---

## 7. 错误码

| code | 名称 | 触发条件 |
|---|---|---|
| 400103 | `THIRD_PARTY_RESOURCE_KEY_NOT_EXISTS` | `resourceAccessKey` 无效 / 非 ACTIVE |
| 400042 | `ACCOUNT_UNIT_NOT_EXIST` | `unitId` 不存在或不属于当前企业 |
| 400006 | `ACCOUNT_NOT_EXIST` | `cusAccountId` 不存在，或不属于该企业 / 该财务单元 |
| 400441 | `ADDRESS_BALANCE_CHECK_FAILED` | **仅过滤路径**：上游查询失败（不降级） |

---

## 8. SDK 用法示例

```java
import io.github.cregiskit.openplatform.dto.request.GetUnitAddressRequest;
import io.github.cregiskit.openplatform.dto.response.PageResponse;
import io.github.cregiskit.openplatform.dto.response.UnitAddressResponse;

// 只看有余额的地址（按余额降序）
GetUnitAddressRequest req = GetUnitAddressRequest.builder()
        .unitId(5012L)
        .pageNum(1)
        .pageSize(10)
        .balanceGt("0")
        .build();

PageResponse<UnitAddressResponse> page =
        client.treasury().getUnitAddressByAccount(authorizationId, 77231L, req);

for (UnitAddressResponse vo : page.getRecords()) {
    // balance 为链上最小单位字符串，按币种精度换算展示
    System.out.println(vo.getAddress() + " balance=" + vo.getBalance());
}

// 异步版本
client.treasury().getUnitAddressByAccountAsync(authorizationId, 77231L, req)
        .thenAccept(p -> { /* ... */ });
```

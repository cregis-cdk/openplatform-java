# Java SDK 发布指南（Maven Central）

发布地址：<https://central.sonatype.com/artifact/io.github.cregis-cdk/openplatform-sdk>

仓库已配置好发布流程：`pom.xml` 的 `release` profile 会签名并调用 **Central Portal publishing plugin**，把 bundle 上传到 `central.sonatype.com`。

---

## 一、一次性准备

### 1. 生成 GPG 签名密钥

Maven Central 要求所有构件都用 GPG 签名。

```bash
gpg --full-generate-key
#   类型: RSA and RSA
#   长度: 4096
#   有效期: 0（永不过期，或按公司规范）
```

上传公钥到 keyserver：

```bash
gpg --keyserver keyserver.ubuntu.com --send-keys <KEY_ID>
```

查看 KEY_ID：

```bash
gpg --list-secret-keys --keyid-format LONG
# sec   rsa4096/<KEY_ID> 2026-xx-xx
```

### 2. 申请 Central Portal Token

1. 登录 <https://central.sonatype.com/>
2. 右上角账号 → **View Account** → **Generate User Token**
3. 得到一对用户名/密码（**Token 不是登录密码**）

### 3. 写入 `~/.m2/settings.xml`

```xml
<settings>
  <servers>
    <server>
      <id>central</id>
      <username>你的 Token 用户名</username>
      <password>你的 Token 密码</password>
    </server>
  </servers>
</settings>
```

`<id>central</id>` 必须与 `pom.xml` 中 `<publishingServerId>central</publishingServerId>` 一致。

### 4. 命名空间

`io.github.cregis-cdk` 已通过 GitHub 仓库验证（对应 GitHub 组织 `cregis-cdk`），无需重复验证。

---

## 二、本地一键发布

三者在仓库根目录执行（独立仓库根即 SDK 目录；monorepo 内为 `openplatform-sdk/java/`）：

```bash
./release.sh 1.2.0            # 上传，停在 Validated；到网站点 Publish
./release.sh 1.2.0 --auto     # 上传并自动发布
./release.sh --dry-run 1.2.0  # 只构建+测试，不上传
```

脚本会依次：

1. 校验版本号格式，并同步 `pom.xml` 版本
2. 自动定位 JDK（本机可使用 VS Code Java 插件自带 JDK）
3. 查询 Central，**版本已存在则直接终止**（Central 不允许覆盖同一版本）
4. 检查仓库是否有未提交改动
5. 检查 GPG 私钥与 Central 凭据
6. 执行 `mvn -Prelease clean verify`（含单元测试 + 签名）
7. 执行 `mvn -Prelease deploy` 上传 bundle
8. 创建本地 tag `java-sdk-v<version>`

> 首次发布前建议先跑 `./release.sh --dry-run 1.2.0`。

---

## 三、GitHub Actions 自动发布

工作流：`.github/workflows/ci.yml`（推 `java-sdk-v*` tag，或手动触发 workflow_dispatch）

### 1. 配置仓库 Secrets

在 GitHub 仓库 → **Settings → Secrets and variables → Actions** 新增：

| Secret | 内容 |
|--------|------|
| `CENTRAL_USERNAME` | Central Portal Token 用户名 |
| `CENTRAL_PASSWORD` | Central Portal Token 密码 |
| `GPG_PRIVATE_KEY` | GPG 私钥的 **ASCII armor** 文本（见下） |
| `GPG_PASSPHRASE` | 生成密钥时设置的密码；未设置密码则填任意占位值 |

导出私钥：

```bash
gpg --armor --export-secret-keys <KEY_ID>
# 从 "-----BEGIN PGP PRIVATE KEY BLOCK-----" 开始整段复制
```

### 2. 触发

两种方式（均触发 ci.yml 的 `release` job）：

- **手动**：GitHub → **Actions** → **Java SDK CI** → **Run workflow** → 填 `release_version`（如 `1.2.0`）
- **打 tag**：`git tag -a java-sdk-v1.2.0 -m "Java SDK release 1.2.0" && git push origin java-sdk-v1.2.0`

工作流会：

1. 用 `versions:set` 同步版本（只改构建时的 pom，不回写提交）
2. 导入 GPG 私钥（来自 Secrets）
3. `mvn -Prelease -Dcentral.autoPublish=true deploy` 上传并自动发布
4. 若 tag 不存在则创建并推送 `java-sdk-v<version>`
5. 上传完成后到 <https://central.sonatype.com/publishing/deployments> 查看发布状态

---

## 四、发布后

- 约 10–30 分钟后同步到 Maven Central。
- 使用方引入：

```xml
<dependency>
    <groupId>io.github.cregis-cdk</groupId>
    <artifactId>openplatform-sdk</artifactId>
    <version>1.2.0</version>
</dependency>
```

- 页面：<https://central.sonatype.com/artifact/io.github.cregis-cdk/openplatform-sdk/1.2.0>

---

## 常见问题

| 现象 | 原因 / 处理 |
|------|-------------|
| `401 Unauthorized` | `settings.xml` 中 server id 不是 `central`，或 Token 未正确填写 |
| `Invalid signature` | GPG 公钥未上传到 keyserver，或密码错误 |
| `Version already exists` | 该版本已发布，Central 不允许覆盖；提升版本号 |
| `Namespace not verified` | `io.github.cregis-cdk` 需在 Central 完成域名验证（当前已完成） |
| 部署卡在 `Validating` | 去 portal 查看失败原因，常见为缺少 sources/javadoc jar（pom 已配置）或 POM 缺少 license/developer/scm 信息 |

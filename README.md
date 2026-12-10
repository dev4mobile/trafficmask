# trafficmask

给 HTTP 流量数据做脱敏的 Java SDK。

- **Java 8+**，**没有运行时依赖**（只用 JDK），不会和业务的 Jackson / Fastjson / XML 库冲突。
- 覆盖整条流量：URL（路径、查询参数、片段、`user:password@`）、请求头/响应头、Cookie / Set-Cookie、`Authorization`，
  以及 JSON、XML/SOAP、表单、multipart、纯文本 body，支持 `gzip` / `deflate` 压缩的 body。
- **默认只脱敏响应**，请求原样保留；`maskRequest`、`maskResponse` 是两个独立的开关，可以任意组合。
- 两种识别方式同时工作：**按字段名（键规则）** 和 **按内容（手机号、身份证、银行卡、邮箱、JWT、IPv4，可加自定义正则）**。
- 单遍流式处理，不建 DOM / 对象树：保留原始格式、键顺序和转义，只改需要脱敏的值；在 Java 8 上处理 4.3 MB JSON 约 0.15 秒。
- 容错：截断的 JSON/XML、非法编码、格式与 Content-Type 不符，都不会抛异常；解析不了的内容按文本做内容识别。
- 实例不可变、线程安全，建一次全局复用。

## 目录结构

```
trafficmask/
├── dist/                        构建好的 jar，可以直接交付
│   ├── trafficmask-1.0.0.jar
│   └── trafficmask-1.0.0-sources.jar
├── docs/                        集成手册
│   ├── 流量脱敏SDK集成手册.docx
│   ├── trafficmask.html         内容与 docx 相同，用浏览器打开
│   └── _gen/                    生成手册的脚本（见“更新手册”）
├── examples/                    示例工程：采集管道、Spring 过滤器、Logback
├── src/                         SDK 源码和测试
└── pom.xml
```

## 安装

```bash
mvn clean install
```

```xml
<dependency>
    <groupId>ai.servicewall</groupId>
    <artifactId>trafficmask</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

```java
import ai.servicewall.trafficmask.*;

// 1. 用默认规则（推荐全局单例）
TrafficMasker masker = TrafficMasker.defaults();

// 2. 脱敏一条完整的流量
HttpTraffic traffic = HttpTraffic.builder()
        .method("POST")
        .url("https://api.example.com/login?phone=13812345678")
        .requestHeader("Content-Type", "application/json")
        .requestHeader("Cookie", "JSESSIONID=8F3A2C...; theme=dark")
        .requestBody("{\"mobile\":\"13812345678\",\"password\":\"p@ss\"}")
        .status(200)
        .responseHeader("Content-Type", "application/json")
        .responseHeader("Content-Encoding", "gzip")
        .responseBody(gzipBytes)
        .build();

HttpTraffic safe = masker.mask(traffic);
// 默认只脱敏响应：responseBody 解压 -> 脱敏 -> 再按 gzip 压缩；Content-Length 自动更新
// 请求（url、Cookie、requestBody）原样保留

// 同时脱敏请求
TrafficMasker both = TrafficMasker.builder().maskRequest(true).build();
HttpTraffic safe2 = both.mask(traffic);
// url         -> https://api.example.com/login?phone=138****5678
// Cookie      -> JSESSIONID=******; theme=dark
// requestBody -> {"mobile":"138****5678","password":"******"}

// 3. 也可以只脱敏某一部分（这些方法不受 maskRequest / maskResponse 开关影响，总是脱敏）
masker.maskUrl("/api/users/13812345678?email=zhangsan%40example.com");
masker.maskHeader("Authorization", "Bearer eyJhbGciOi...");      // Bearer eyJh****sR8U
masker.maskBody(bodyBytes, "application/json; charset=GBK");      // 按 Content-Type 选择格式和字符集
masker.maskBody(bodyBytes, "application/json", "gzip");           // 带 Content-Encoding
masker.maskJson(json);
masker.maskXml(xml);
masker.maskForm("username=zs&password=123");
masker.maskText("客户电话 13812345678");                           // 只做内容识别
masker.maskValue("customer_name", "张三丰");                        // 自有格式的记录：按字段名 + 内容
```

## 自定义规则

```java
TrafficMasker masker = TrafficMasker.builder()
        // 请求和响应开关：只作用于 mask(HttpTraffic)
        .maskRequest(true)                // 脱敏请求：URL、请求头、请求 body（默认 false）
        .maskResponse(true)               // 脱敏响应：响应头、响应 body（默认 true）
        // 按字段名：忽略大小写和 _ - . 空格，idCard / id_card / ID-CARD 都能命中
        .field("bankInfo", MaskStrategies.full())                  // 规则命中对象/数组时，下面所有值都脱敏
        .field("$.data.customer.remark", MaskStrategies.fixed("[已脱敏]"))  // $. 开头：从根开始的路径
        .field("user.phone", MaskStrategies.keep(3, 4))            // 不带 $.：任意深度下的 user.phone
        .field("$.data.list[*].mobile", MaskStrategies.phone())    // 数组下标会被忽略
        .field(KeyMatcher.endsWith("Phone"), MaskStrategies.phone())
        .field(KeyMatcher.regex("ext_\\d+"), MaskStrategies.hash("my-secret-salt"))
        // 排除：不脱敏、也不做内容识别（优先级最高），用来消除误报
        .exclude("traceId")
        .exclude("orderNo")
        // 内容识别
        .enable(SensitiveType.IPV4)                                // IPv4 默认关闭
        .disable(SensitiveType.BANK_CARD)
        .enable(SensitiveType.PHONE, MaskStrategies.hash("salt"))  // 改某类数据的脱敏方式
        .detect("employeeId", "EMP\\d{6}", MaskStrategies.keep(3, 0))  // 自定义正则
        // 其他
        .maskAllCookieValues(true)        // 所有 Cookie 值都脱敏（默认只脱敏命中规则的 Cookie）
        .useDefaultRules(true)            // 是否启用内置键规则（默认开）
        .detectValues(true)               // 是否启用内容识别（默认开）
        .maxNestedDepth(3)                // 字符串里嵌套的 JSON/XML 最多解析几层
        .maxDecompressedBytes(32 << 20)   // 解压后超过此大小的 body 不处理
        .build();
```

**请求和响应开关**：两个开关互相独立。都关闭时，`mask()` 原样返回传入的对象；没有脱敏的一侧逐字节保留。

**匹配顺序**：排除 → 你加的规则（按添加顺序）→ 内置规则 → 内容识别。第一条命中的规则生效。

路径语法：`.` 分隔键，`*` 匹配一层，`**` 匹配任意层，`$.` 表示从根开始。
XML 的元素名、属性名（去掉命名空间前缀），表单/查询参数名、multipart 字段名、Cookie 名、Header 名都当作“键”。

## 内置脱敏策略（`MaskStrategies`）

| 策略 | 示例 |
| --- | --- |
| `phone()` | `13812345678` → `138****5678`，`010-12345678` → `010-****5678` |
| `idCard()` | `110101199003071233` → `110***********1233` |
| `bankCard()` | `6222021234567890128` → `622202*********0128`（前 6 后 4） |
| `email()` | `zhangsan@example.com` → `z***@example.com` |
| `name()` | `张三丰` → `张**` |
| `address()` | `北京市朝阳区建国路88号` → `北京市朝阳区******` |
| `token()` | 长度 ≥ 20：`eyJhbGci...sR8U` → `eyJh****sR8U`；否则 `******` |
| `ipv4()` | `192.168.10.23` → `192.168.*.*` |
| `fixed()` / `fixed(text)` | 整体替换为 `******` / 指定文本（不暴露长度，适合密码） |
| `full()` | 每个字符替换为 `*`（保留长度） |
| `keep(prefix, suffix)` | 保留前后若干字符 |
| `hash(salt)` | `sha256:1a2b3c...`，相同输入结果相同，可用于关联分析 |

也可以直接写 lambda：`.field("x", v -> v.substring(0, 2) + "***")`。策略抛出异常时，结果为 `******`（不会泄露原值）。
长度按 Unicode 码点计算，中文和 emoji 不会被截断。

## 内置键规则（`useDefaultRules`，默认开启）

键先做规范化（小写，去掉 `_ - .` 和空格）再比较。

| 类别 | 策略 | 键（示例，部分） |
| --- | --- | --- |
| 密码类 | `fixed()` | 包含 `password` `passwd` `secret` `privatekey` `credential` `密码`；等于 `pwd` `pin` `cvv` `otp` `smscode` `captcha` `验证码` … |
| 令牌类 | `token()` | 包含 `token` `apikey` `accesskey` `session` `authorization`；等于 `sid` `phpsessid` `ticket` `jwt` `appkey` … |
| 身份证 | `idCard()` | `idNo` `sfz` `ssn` `passport` `身份证号`；以 `idcard` `certno` `identityno` `passportno` `sfzh` … 结尾 |
| 银行卡 | `bankCard()` | `银行卡号` `卡号`；以 `bankcard` `cardno` `cardnumber` `acctno` `accountno` `creditcard` … 结尾 |
| 邮箱 | `email()` | `mail` `邮箱`；以 `email` 结尾 |
| 电话 | `phone()` | `tel` `telno` `手机号` `电话` `联系电话`；以 `phone` `mobile` `phoneno` `telephone` … 结尾 |
| 姓名 | `name()` | `xm` `linkman` `consignee` `firstname` `lastname` `姓名` `联系人` `收货人`；以 `realname` `fullname` `custname` `customername` `holdername` … 结尾 |
| 地址 | `address()` | `address` `addr` `地址` `详细地址` `收货地址`；以 `homeaddress` `detailaddress` `shippingaddress` … 结尾 |

完整列表见 `DefaultRules.java`。`ipAddress`、`macAddress` 这类键不会被当作地址。

## 内容识别（`SensitiveType`）

| 类型 | 默认 | 识别方式 |
| --- | --- | --- |
| `ID_CARD` | 开 | 18 位身份证，校验出生日期格式和 GB 11643 校验位 |
| `BANK_CARD` | 开 | 2–6 开头的 15–19 位数字，Luhn 校验通过（毫秒时间戳以 1 开头，不会误报） |
| `PHONE` | 开 | 1[3-9] 开头的 11 位手机号，可带 `+86` / `0086` / `86` |
| `EMAIL` | 开 | 邮箱地址 |
| `JWT` | 开 | `eyJ...` 格式的 JWT |
| `IPV4` | 关 | IPv4 地址（流量分析常需要 IP，默认不脱敏） |

内容识别用于没有命中键规则的值：未知字段、自由文本、URL 路径段、Header 值、XML 文本、JSON 的键等。

## 各部分的处理方式

下表是打开对应开关时的处理方式。`mask(HttpTraffic)` 默认只处理响应（响应头、响应 body）；URL、请求头和请求 body 属于请求，要 `maskRequest(true)` 才处理。

| 位置 | 处理 |
| --- | --- |
| URL | `user:password@` 的密码；路径段做内容识别；`;jsessionid=` 等矩阵参数；查询参数按键规则；`#access_token=...` 片段 |
| `Authorization` / `Proxy-Authorization` | 保留认证方案（`Bearer` / `Basic` …），凭证脱敏 |
| `Cookie` / `Set-Cookie` | 每个 Cookie 按名字匹配规则；`Set-Cookie` 的属性（Path、Expires…）保持不变 |
| `Referer` / `Location` | 按 URL 处理 |
| 其他 Header | Header 名按键规则，值做内容识别 |
| JSON（`*json*`） | 流式改写；规则命中对象/数组时作用于所有子值；数字被脱敏后变为字符串；字符串里嵌套的 JSON/XML 会继续解析；支持截断数据、NDJSON |
| XML（`*xml*`，含 SOAP） | 元素文本、属性值、CDATA；注释和 DOCTYPE 原样保留；不解析外部实体（无 XXE） |
| 表单（`x-www-form-urlencoded`） | 先 URL 解码再脱敏，再按原字符集编码 |
| multipart | 字节级处理：文件等二进制部分逐字节原样保留；文本部分（含 `text/csv`、JSON 文件）按各自 Content-Type 处理 |
| `text/*`、JS 等 | 内容识别；内容像 JSON 时按 JSON 处理 |
| 无 Content-Type | 从内容判断：JSON / XML / 表单 / 文本；二进制不处理 |
| 图片、`octet-stream`、protobuf 等二进制 | 不处理，原样返回 |

字符集：优先用 Content-Type 里的 charset；没有时依次尝试 UTF-8、GB18030。末尾被截断的半个 UTF-8 字符会原样保留。
内容没有变化时，`maskBody(byte[] ...)` 返回**同一个数组**，可以用 `==` 判断是否有改动。

## 注意事项

- **无法读取的内容不会被修改**：`br`、`zstd` 压缩的 body，超过 `maxDecompressedBytes` 的压缩 body，以及二进制格式（protobuf、gRPC 等）。如需这些数据也不外泄，请在接入侧丢弃这类 body。
- 姓名、地址没有可靠的内容特征，只能靠键规则识别；业务字段名特殊时，请用 `field(...)` 补充。
- 内容识别会有少量误报（例如恰好满足 Luhn 校验的订单号），可用 `exclude(...)` 排除对应字段。
- 截断的 JSON 中，被截断的最后一个字符串值脱敏后不会补上引号，保持“截断”的形态。

## 示例

`examples/` 里是集成手册用到的示例：采集管道、Spring MVC 过滤器、Logback 日志脱敏。运行方法见 `examples/README.md`。
示例是独立的 Maven 工程，它的 Spring、Logback 依赖不会进入 SDK。

## 构建与测试

```bash
mvn clean verify          # 需要 JDK 8+；在 JDK 9+ 上自动用 --release 8 编译
```

用 Docker 在真实的 Java 8 上测试：

```bash
docker run --rm -v "$PWD":/src -v "$HOME/.m2":/root/.m2 -w /src maven:3.9-eclipse-temurin-8 mvn -B verify
```

构建后，把 `target/` 里的两个 jar 复制到 `dist/`。

## 更新手册

手册里的示例代码直接取自 `examples/`。改了示例或手册模板后，重新生成两份手册：

```bash
cd docs
python3 _gen/build.py trafficmask.html     # HTML，模板是 _gen/manual.html.tpl
cd _gen && npm ci && node build-docx.js    # Word，需要 Node.js
```

流程图 `_gen/flow.png` 从 HTML 生成：`python3 _gen/figure.py`（需要 Google Chrome）。

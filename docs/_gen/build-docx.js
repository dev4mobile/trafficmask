// Builds the Word version of the integration manual: node build-docx.js
// Code samples come from the SDK's examples/ (compiled and run on Java 8); the diagram is flow.png (python3 figure.py).
const fs = require('fs');
const path = require('path');
const {
  Document, Packer, Paragraph, TextRun, Table, TableRow, TableCell, WidthType, ShadingType, ImageRun,
  AlignmentType, HeadingLevel, LevelFormat, BorderStyle, Header, Footer, PageNumber, TableLayoutType, LineRuleType,
} = require('docx');

const OUT = path.join(__dirname, '..', '流量脱敏SDK集成手册.docx');
// The SDK repository sits next to docs/ in the workspace; TRAFFICMASK_EXAMPLES overrides the path.
const EX = process.env.TRAFFICMASK_EXAMPLES || path.join(__dirname, '..', '..', 'examples', 'src', 'main');
const W = 9746; // A4 width minus 0.75 inch side margins, in DXA
const FONT = { ascii: 'Arial', hAnsi: 'Arial', eastAsia: 'Microsoft YaHei', cs: 'Arial' };
const MONO = { ascii: 'Consolas', hAnsi: 'Consolas', eastAsia: 'Microsoft YaHei', cs: 'Consolas' };
const INK = '18212B';
const MUTED = '5A6573';
const ACCENT = '1E5A73';
const LINE = 'BFC5CC';
const HEAD_FILL = 'EEF1F4';
const CODE_FILL = 'F4F6F8';
const WARN = '9A6411';
const WARN_FILL = 'F7EEDD';

// ---------- helpers ----------
// `code` becomes monospace, **text** becomes bold.
function runs(text, opts = {}) {
  return String(text).split(/(\*\*[^*]+\*\*|`[^`]+`)/).filter(Boolean).flatMap((p) => {
    if (p.length > 4 && p.startsWith('**') && p.endsWith('**')) return runs(p.slice(2, -2), { ...opts, bold: true });
    if (p.length > 2 && p.startsWith('`') && p.endsWith('`')) {
      return [new TextRun({ ...opts, text: p.slice(1, -1), font: MONO, size: opts.size ? opts.size - 1 : 19 })];
    }
    return [new TextRun({ ...opts, text: p })];
  });
}
const P = (text, para = {}) => new Paragraph({ children: runs(text), spacing: { after: 100 }, keepNext: /：$/.test(text), ...para });
const H1 = (t) => new Paragraph({ heading: HeadingLevel.HEADING_1, children: [new TextRun(t)] });
const H2 = (t) => new Paragraph({ heading: HeadingLevel.HEADING_2, children: [new TextRun(t)] });
const H3 = (t) => new Paragraph({ heading: HeadingLevel.HEADING_3, children: runs(t) });
const B = (text) => new Paragraph({ numbering: { reference: 'bullets', level: 0 }, children: runs(text), spacing: { after: 60 } });
const numberingConfigs = [{
  reference: 'bullets',
  levels: [{ level: 0, format: LevelFormat.BULLET, text: '•', alignment: AlignmentType.LEFT,
    style: { paragraph: { indent: { left: 420, hanging: 260 } } } }],
}];
let listId = 0;
function N(items) {
  const ref = `steps${listId++}`;
  numberingConfigs.push({
    reference: ref,
    levels: [{ level: 0, format: LevelFormat.DECIMAL, text: '%1.', alignment: AlignmentType.LEFT,
      style: { paragraph: { indent: { left: 420, hanging: 360 } } } }],
  });
  return items.map((t) => new Paragraph({ numbering: { reference: ref, level: 0 }, children: runs(t), spacing: { after: 60 } }));
}
// A code block: one shaded paragraph per line. `out` marks program output (white, accent bar on the left).
function Code(text, out = false) {
  const lines = text.replace(/\s+$/, '').split('\n');
  const bar = { style: BorderStyle.SINGLE, size: 18, color: ACCENT, space: 6 };
  return lines.map((line, i) => new Paragraph({
    children: [new TextRun({ text: line || ' ', font: MONO, size: 16, color: INK })],
    shading: { type: ShadingType.CLEAR, fill: out ? 'FFFFFF' : CODE_FILL, color: 'auto' },
    border: out ? { left: bar } : undefined,
    spacing: { before: i === 0 ? 60 : 0, after: i === lines.length - 1 ? 160 : 0, line: 250 },
    indent: { left: 140, right: 140 },
    keepNext: lines.length < 25 && i < lines.length - 1,
  }));
}
const Out = (text) => Code(text, true);
// Java and XML samples, without the package line.
const file = (rel) => fs.readFileSync(path.join(EX, rel), 'utf8').replace(/^package demo;\n\n/, '');
const Label = (text) => new Paragraph({ children: runs(text, { size: 18, color: MUTED }), spacing: { before: 60, after: 40 }, keepNext: true });
function Note(text, warn = false) {
  return new Paragraph({
    children: runs(text, { color: warn ? '5C3D0A' : INK }),
    spacing: { before: 60, after: 140 },
    shading: warn ? { type: ShadingType.CLEAR, fill: WARN_FILL, color: 'auto' } : undefined,
    border: { left: { style: BorderStyle.SINGLE, size: 18, color: warn ? WARN : ACCENT, space: 8 } },
    indent: { left: 180, right: 140 },
  });
}
const border = { style: BorderStyle.SINGLE, size: 4, color: LINE };
const borders = { top: border, bottom: border, left: border, right: border };
function Tbl(header, rows, ratios) {
  const total = ratios.reduce((a, b) => a + b, 0);
  const widths = ratios.map((r) => Math.floor((W * r) / total));
  widths[widths.length - 1] += W - widths.reduce((a, b) => a + b, 0);
  const cell = (text, i, head) => new TableCell({
    width: { size: widths[i], type: WidthType.DXA },
    borders,
    shading: head ? { type: ShadingType.CLEAR, fill: HEAD_FILL, color: 'auto' } : undefined,
    margins: { top: 60, bottom: 60, left: 100, right: 100 },
    children: String(text).split('\n').map((line) => new Paragraph({ children: runs(line, { size: 19, bold: head }) })),
  });
  return [new Table({
    width: { size: W, type: WidthType.DXA },
    columnWidths: widths,
    layout: TableLayoutType.FIXED,
    rows: [
      new TableRow({ tableHeader: true, cantSplit: true, children: header.map((h, i) => cell(h, i, true)) }),
      ...rows.map((r) => new TableRow({ cantSplit: true, children: r.map((c, i) => cell(c, i, false)) })),
    ],
  }), new Paragraph({ children: [], spacing: { before: 0, after: 0, line: 140, lineRule: LineRuleType.EXACT } })];
}
const gap = () => new Paragraph({ children: [], spacing: { after: 80 } });

// ---------- content ----------
const body = [];
const add = (...xs) => xs.flat().forEach((x) => body.push(x));

add(
  new Paragraph({ children: [new TextRun({ text: '流量脱敏 SDK 集成手册', bold: true, size: 44, color: INK })], spacing: { before: 400, after: 160 } }),
  new Paragraph({ children: [new TextRun({ text: 'trafficmask · 给 HTTP 流量数据做脱敏的 Java SDK', size: 24, color: MUTED })], spacing: { after: 300 } }),
  Tbl(['项', '内容'], [
    ['文档版本', 'V1.0（2026-12-10）'],
    ['适用版本', 'trafficmask 1.0.0'],
    ['运行环境', 'Java 8 及以上，无运行时依赖'],
    ['读者', '接入方的开发工程师'],
  ], [1, 4]),
  gap(),
  P('trafficmask 是一个 Java 库。把采集到的 HTTP 请求和响应交给它，它返回一份脱敏后的副本：Header、Cookie 和 body 里的手机号、身份证号、银行卡号、密码、令牌等都会被遮盖。默认只脱敏响应，请求原样保留；请求和响应各有一个独立的开关。接入只需要三步：引入 jar，建一个全局实例，对每条流量调用 `mask()`。'),
  new Paragraph({
    alignment: AlignmentType.CENTER,
    // single line spacing: LibreOffice clips an inline picture in a 1.25-line paragraph
    spacing: { before: 120, after: 60, line: 240, lineRule: LineRuleType.AUTO },
    children: [new ImageRun({ type: 'png', data: fs.readFileSync(path.join(__dirname, 'flow.png')),
      transformation: { width: 640, height: Math.round((640 * 524) / 2000) },
      altText: { title: '接入流程', description: '采集流量，组装成 HttpTraffic，交给 TrafficMasker 脱敏，再写到审计日志、Kafka 或数据分析系统', name: 'flow' } })],
  }),
  new Paragraph({ alignment: AlignmentType.CENTER, children: runs('图 1  SDK 运行在接入方的进程里。接入方负责采集流量和保存结果，SDK 只做脱敏：不联网，不写文件。', { size: 18, color: MUTED }), spacing: { after: 200 } }),
);

add(
  H1('1  概述'),
  Note('默认规则已经覆盖常见的敏感字段。大多数场景只需要 `TrafficMasker.defaults().mask(traffic)`，不需要额外配置。默认只脱敏响应；请求也要脱敏时，打开 `maskRequest`，见 5.1 节。'),
  B('**请求和响应分开控制**：默认只脱敏响应，请求原样保留。`maskRequest`、`maskResponse` 是两个独立的开关，可以任意组合。'),
  B('**覆盖整条流量**：URL、请求头和响应头、Cookie、`Authorization`，以及 JSON、XML/SOAP、表单、multipart、纯文本 body。gzip 和 deflate 压缩的 body 会先解压，脱敏后再按原方式压缩。'),
  B('**两种识别方式同时工作**：按字段名（键规则），以及按内容（手机号、身份证号、银行卡号、邮箱、JWT，可选 IPv4，也可以加自定义正则）。'),
  B('**只改敏感值**：保留原始格式、键的顺序和转义，没有敏感数据的部分逐字节不变。'),
  B('**不会因为数据有问题而抛异常**：被截断的 JSON/XML、非法编码、内容与 Content-Type 不符，都能处理。'),
  H2('1.1  环境要求'),
  Tbl(['项目', '说明'], [
    ['JDK', 'Java 8 及以上。已在 OpenJDK 1.8.0_504 上通过全部 56 个测试。'],
    ['依赖', '无。只用 JDK 自带的类，不会和业务里的 Jackson、Fastjson、XML 库冲突。'],
    ['jar 大小', '约 70 KB'],
    ['线程', '实例不可变、线程安全，全局建一个即可'],
    ['模块名', '`ai.servicewall.trafficmask`（Automatic-Module-Name）'],
    ['网络和磁盘', '不访问网络，不写文件，所有处理都在内存中完成'],
  ], [1, 4]),
);

add(
  H1('2  安装'),
  H2('2.1  Maven'),
  Code(String.raw`<dependency>
    <groupId>ai.servicewall</groupId>
    <artifactId>trafficmask</artifactId>
    <version>1.0.0</version>
</dependency>`),
  P('如果 jar 还没有发布到你们的 Maven 私服，先把它装进本地仓库：'),
  Code(String.raw`mvn install:install-file \
    -Dfile=trafficmask-1.0.0.jar \
    -Dsources=trafficmask-1.0.0-sources.jar \
    -DgroupId=ai.servicewall -DartifactId=trafficmask \
    -Dversion=1.0.0 -Dpackaging=jar`),
  P('要让团队共用，用 `mvn deploy:deploy-file` 把同一个 jar 发布到私服。'),
  H2('2.2  Gradle'),
  Code(String.raw`implementation 'ai.servicewall:trafficmask:1.0.0'

// 或者直接引用 jar 文件
implementation files('libs/trafficmask-1.0.0.jar')`),
  H2('2.3  Java 9+ 模块'),
  Code('requires ai.servicewall.trafficmask;'),
  H2('2.4  从源码构建'),
  Code('mvn clean install    # 需要 JDK 8+；在 JDK 9+ 上自动按 Java 8 编译'),
  P('构建产物是 `target/trafficmask-1.0.0.jar` 和 `target/trafficmask-1.0.0-sources.jar`。'),
);

add(
  H1('3  快速开始'),
  P('下面是一次查询订单的请求和它的响应。`defaults()` 只脱敏响应：'),
  Code(String.raw`import ai.servicewall.trafficmask.*;

TrafficMasker masker = TrafficMasker.defaults();      // 全局共用；默认只脱敏响应

HttpTraffic traffic = HttpTraffic.builder()
        .method("GET")
        .url("https://api.example.com/v1/orders/202612100001?mobile=13812345678")
        .requestHeader("Authorization", "Bearer eyJhbGciOiJIUzI1NiJ9.eyJzdWIi...THsR8U")
        .requestHeader("Cookie", "JSESSIONID=8F3A2C1B9D7E; theme=dark")
        .status(200)
        .responseHeader("Content-Type", "application/json; charset=UTF-8")
        .responseHeader("Set-Cookie", "SESSION=a1b2c3d4e5f6; Path=/; HttpOnly")
        .responseBody(responseJson)                     // String 或 byte[]
        .build();

HttpTraffic safe = masker.mask(traffic);               // 返回新对象，traffic 本身不变
String body = safe.getResponseBodyAsString();`),
  Label('responseJson（脱敏前）'),
  Code(String.raw`{
  "orderNo": "202612100001",
  "customer": {
    "name": "张三",
    "idCard": "110101199003071233",
    "phone": "13812345678",
    "address": "北京市朝阳区建国路88号"
  },
  "payment": {"cardNo": "6222021234567890128", "amount": 199.00},
  "remark": "发票寄到 zhangsan@example.com"
}`),
  Label('safe.getResponseBodyAsString()（脱敏后，格式不变）'),
  Out(String.raw`{
  "orderNo": "202612100001",
  "customer": {
    "name": "张三",
    "idCard": "110***********1233",
    "phone": "138****5678",
    "address": "北京市朝阳区******"
  },
  "payment": {"cardNo": "622202*********0128", "amount": 199.00},
  "remark": "发票寄到 z***@example.com"
}`),
  P('其他部分的结果：'),
  Tbl(['位置', '脱敏前', '脱敏后', '原因'], [
    ['响应 `Set-Cookie`', '`SESSION=a1b2c3d4e5f6; Path=/; HttpOnly`', '`SESSION=******; Path=/; HttpOnly`', '只改值，属性不变'],
    ['响应 `customer.name`', '`张三`', '`张三`', '`name` 不在默认规则里，见下方说明'],
    ['请求 URL 参数 `mobile`', '`13812345678`', '`13812345678`', '默认不脱敏请求'],
    ['请求 `Authorization`', '`Bearer eyJhbGci…THsR8U`', '不变', '默认不脱敏请求'],
    ['请求 `Cookie`', '`JSESSIONID=8F3A2C1B9D7E; theme=dark`', '不变', '默认不脱敏请求'],
  ], [1.7, 2.6, 2.3, 1.9]),
  Note('**`"name": "张三"` 没有被脱敏。**默认规则不包含 `name` 这个通用字段名，因为它也常用来表示商品名、文件名、接口名。你们的 `name` 表示人名时，加一条规则：`.field("customer.name", MaskStrategies.name())`，见第 5 节。', true),
  H2('3.1  同时脱敏请求'),
  P('请求里常有令牌、Cookie 和登录密码。要一起脱敏时，打开 `maskRequest`：'),
  Code(String.raw`TrafficMasker masker = TrafficMasker.builder()
        .maskRequest(true)      // 默认 false
        .build();`),
  P('对同一条流量，请求部分的结果如下。响应的结果和上面一样。', { keepNext: true }),
  Tbl(['位置', '脱敏后', '原因'], [
    ['URL 参数 `mobile`', '`138****5678`', '键规则：电话'],
    ['`Authorization`', '`Bearer eyJh****sR8U`', '保留认证方案，令牌只留首尾 4 位'],
    ['`Cookie`', '`JSESSIONID=******; theme=dark`', '`JSESSIONID` 命中令牌规则（名字含 session），`theme` 没有命中规则'],
  ], [1.8, 2.6, 3.6]),
  Note('默认设置下，请求里的令牌、Cookie 和密码会原样保存。如果采集结果会离开你们的系统，或者会被更多人看到，建议打开 `maskRequest`。'),
);

add(
  H1('4  接入方式'),
  P('按数据来源选一种。几种方式可以同时使用，并共用同一个 `TrafficMasker` 实例。本章的完整示例代码在 SDK 源码的 `examples/` 目录里，可以直接编译运行。', { keepNext: true }),
  Tbl(['方式', '适用场景', '主要方法'], [
    ['A. 采集管道（4.1）', '网关日志、流量镜像、探针、抓包。数据已经是完整的请求和响应。', '`mask(HttpTraffic)`'],
    ['B. Spring 过滤器（4.2）', '在业务应用里记录访问日志或审计流水', '`mask(HttpTraffic)`'],
    ['C. 日志框架（4.3）', '业务日志里可能出现手机号、身份证号', '`maskText(String)`'],
    ['D. 单独的部分（4.4）', '只有 URL、Header 或 body，或者是自有格式的记录', '`maskUrl`、`maskHeaders`\n`maskBody`、`maskValue` 等'],
  ], [1.7, 3.1, 2.5]),

  H2('4.1  A. 采集管道'),
  P('把你们自己的数据结构转成 `HttpTraffic`，脱敏后再转回来。下面的 `CapturedRecord` 代表你们自己的结构，字段是 method、url、两组 headers、两个 body 和 status。'),
  Code(file('java/demo/PipelineExample.java')),
  B('body 传原始字节，并且一定要带上 `Content-Type` 和 `Content-Encoding` 头。SDK 根据它们选择格式和字符集，并处理 gzip/deflate。'),
  B('只有请求、没有响应时，不设置 `status` 和 `response*` 即可，`getStatus()` 返回 0。'),
  B('body 改变时，SDK 会把 `Content-Length` 改成新的长度。例如 gzip 响应从 44 字节变为 42 字节，头也随之改为 42。'),
  B('`requestHeaders(map)` 会跳过 null 键。`HttpURLConnection.getHeaderFields()` 把状态行放在 null 键下，可以直接传入。'),
  B('为了性能，body 数组不会被复制。交给 builder 之后，不要再修改这个数组。'),

  H2('4.2  B. Spring 过滤器'),
  P('用 Spring 的 `ContentCachingRequestWrapper` 和 `ContentCachingResponseWrapper` 缓存 body，请求处理完之后组装 `HttpTraffic` 并脱敏。客户端收到的仍是原始响应。'),
  Code(file('java/demo/TrafficAuditFilter.java')),
  P('注册过滤器（Spring Boot 2.x）：'),
  Code(file('java/demo/MaskerConfig.java')),
  Label('运行结果（默认设置，用 MockHttpServletRequest 模拟一次查询请求）'),
  Out(String.raw`GET http://localhost/api/customers/1001?mobile=13812345678 -> 200
request unchanged = true
response = {"id":1001,"realName":"张*","mobile":"138****5678","idCard":"110***********1233"}`),
  P('默认设置下，请求的 URL 和 `Authorization` 原样保留，响应被脱敏。要记录脱敏后的请求，把 `MaskerConfig` 里的 `maskRequest` 改成 `true`。'),
  Note('必须在 `finally` 里调用 `copyBodyToResponse()`，否则客户端收不到响应体。要先调用 `getContentAsByteArray()` 取出 body，因为 `copyBodyToResponse()` 会清空缓存。', true),
  Note('`ContentCachingResponseWrapper` 会把整个响应放进内存。文件下载、SSE 和其他流式接口不要经过这个过滤器，用 `addUrlPatterns` 把它们排除。', true),
  B('`ContentCachingRequestWrapper` 只缓存业务代码读过的内容。业务代码没有读 body 就返回时（例如鉴权失败），请求 body 为空。'),
  B('Tomcat 等容器的 `getHeaderNames()` 不一定包含 `Content-Type`，示例里已经补上。缺少这个头时，SDK 只能从内容判断格式，结果不一定准确。'),
  B('流量大时，把 `masker.mask()` 和 `sink` 放到线程池里异步执行，不增加接口耗时。`getContentAsByteArray()` 返回的是副本，可以交给其他线程。'),
  B('Spring Boot 3 / Spring 6 使用 `jakarta.servlet`：把 import 里的 `javax.servlet` 换成 `jakarta.servlet`，其他代码不变。'),

  H2('4.3  C. 日志框架（Logback）'),
  P('写一个 Converter，在输出日志之前对消息做内容识别。日志消息没有字段名，所以只有内容识别生效：手机号、身份证号、银行卡号、邮箱、JWT 和你加的自定义正则。'),
  Code(file('java/demo/MaskingMessageConverter.java')),
  P('在 `logback.xml` 里注册，并用 `%maskedMsg` 代替 `%msg`：'),
  Code(file('resources/logback.xml')),
  Code('log.info("用户 {} 提交订单，身份证 {}", "13812345678", "110101199003071233");'),
  Out('10:27:25.606 INFO  demo.OrderService - 用户 138****5678 提交订单，身份证 110***********1233'),
  B('异常堆栈（`%ex`）不经过这个 Converter。异常消息里可能有敏感数据时，需要另外处理。'),
  B('每条日志都会多一次正则扫描。日志量很大时，先在测试环境确认耗时。'),
  B('Log4j2 可以按同样的思路写一个 `LogEventPatternConverter`。'),

  H2('4.4  D. 只脱敏某一部分'),
  P('这些方法不受 `maskRequest`、`maskResponse` 开关影响，调用时总是脱敏。下表的输出都是 `TrafficMasker.defaults()` 的真实运行结果。', { keepNext: true }),
  Tbl(['方法', '输入', '输出'], [
    ['`maskUrl(url)`', '`https://admin:S3cret@api.example.com/users/13812345678/profile?email=zhangsan%40example.com#access_token=abcDEF123456`', '`https://admin:******@api.example.com/users/138****5678/profile?email=z***%40example.com#access_token=******`'],
    ['`maskQueryString(q)`', '`username=zs&password=123456&idNo=110101199003071233`', '`username=zs&password=******&idNo=110***********1233`'],
    ['`maskHeader(name, value)`', '`Authorization: Basic YWRtaW46UzNjcmV0`', '`Basic ******`'],
    ['`maskHeader(name, value)`', '`X-User-Phone: 13812345678`', '`138****5678`'],
    ['`maskHeaders(map)`', '`Map<String, List<String>>`', '新的 Map，头的顺序和大小写不变'],
    ['`maskJson(json)`', '`{"list":[{"mobile":13812345678,"realName":"李小龙"}],"traceId":"a1b2c3"}`', '`{"list":[{"mobile":"138****5678","realName":"李**"}],"traceId":"a1b2c3"}`'],
    ['`maskXml(xml)`', '`<user idCard="110101199003071233"><tel>13812345678</tel></user>`', '`<user idCard="110***********1233"><tel>138****5678</tel></user>`'],
    ['`maskForm(form)`', '`username=zs&password=123456&mobile=13812345678`', '`username=zs&password=******&mobile=138****5678`'],
    ['`maskText(text)`', '`用户 13812345678 下单，身份证 110101199003071233，卡号 6222021234567890128`', '`用户 138****5678 下单，身份证 110***********1233，卡号 622202*********0128`'],
    ['`maskValue(field, value)`', '`("customer_name", "张三丰")`', '`张**`'],
    ['`maskValue(field, value)`', '`("remark", "请联系 13812345678")`', '`请联系 138****5678`'],
    ['`maskBody(bytes, contentType)`', 'body 字节和 Content-Type，例如 `application/json; charset=GBK`', '脱敏后的字节。没有变化时返回同一个数组。'],
    ['`maskBody(bytes, contentType, contentEncoding)`', '压缩的 body，例如 `gzip`', '解压、脱敏，再按原方式压缩'],
  ], [2.2, 3.5, 3.5]),
  P('`maskValue` 适合数据库记录、CSV、自定义日志字段等自有格式：先按字段名匹配规则，再做内容识别。`maskText` 只做内容识别。'),
);

add(
  H1('5  配置规则'),
  P('以下情况需要自己建实例：业务字段名特殊、要排除误报、要改脱敏格式、要识别业务自有的编号。builder 在默认规则的基础上添加规则，默认规则仍然有效。'),
  Code(String.raw`TrafficMasker masker = TrafficMasker.builder()
        .field("customer.name", MaskStrategies.name())        // 任意深度下 customer 对象里的 name
        .field("bankInfo", MaskStrategies.full())             // 命中对象时，下面所有值都脱敏
        .field("$.data.customer.remark", MaskStrategies.fixed("[已脱敏]"))  // $. 开头：从根开始
        .field("$.data.list[*].mobile", MaskStrategies.keep(3, 2))      // 数组下标会被忽略
        .field(KeyMatcher.endsWith("Phone"), MaskStrategies.phone())
        .field(KeyMatcher.regex("ext_\\d+"), MaskStrategies.hash("my-salt", 16))
        .field("vin", v -> v.length() > 6 ? "***" + v.substring(v.length() - 6) : "***")
        .exclude("orderNo")                                   // 排除：不脱敏，也不做内容识别
        .enable(SensitiveType.IPV4)                           // IPv4 默认关闭
        .detect("employeeId", "EMP\\d{6}", MaskStrategies.keep(3, 0))   // 自定义正则
        .build();`),
  Label('输入'),
  Code(String.raw`{"data": {
  "orderNo": "6222021234567890128",
  "bankInfo": {"bank": "ICBC", "branch": "Chaoyang"},
  "customer": {"name": "张三", "remark": "VIP 客户", "homePhone": "010-12345678"},
  "list": [{"mobile": "13812345678"}, {"mobile": "13987654321"}],
  "ext_1": "abc",
  "vin": "LSVAU2180N2183294",
  "note": "操作人 EMP123456，来源 192.168.10.23"
}}`),
  Label('masker.maskJson(输入)'),
  Out(String.raw`{"data": {
  "orderNo": "6222021234567890128",
  "bankInfo": {"bank": "****", "branch": "********"},
  "customer": {"name": "张*", "remark": "[已脱敏]", "homePhone": "010-****5678"},
  "list": [{"mobile": "138******78"}, {"mobile": "139******21"}],
  "ext_1": "sha256:40b3da03374435fc",
  "vin": "***183294",
  "note": "操作人 EMP******，来源 192.168.*.*"
}}`),
  P('`orderNo` 的值恰好能通过银行卡号的 Luhn 校验。没有 `exclude("orderNo")` 时，它会被当成银行卡号脱敏为 `622202*********0128`。'),

  H2('5.1  请求和响应开关'),
  Tbl(['开关', '默认值', '打开后 `mask()` 处理的部分'], [
    ['`maskRequest(boolean)`', 'false', 'URL（包括查询参数）、请求头（包括 `Authorization`、`Cookie`）、请求 body'],
    ['`maskResponse(boolean)`', 'true', '响应头（包括 `Set-Cookie`）、响应 body'],
  ], [2.4, 1, 4.6]),
  B('两个开关互相独立，可以任意组合。都关闭时，`mask()` 原样返回传入的对象。'),
  B('没有脱敏的一侧逐字节保留，它的 `Content-Length` 也不变。'),
  B('只有 `mask(HttpTraffic)` 读这两个开关。`maskUrl`、`maskHeader`、`maskBody`、`maskText` 等方法总是脱敏。'),
  B('用 `isMaskRequest()`、`isMaskResponse()` 可以查看一个实例的设置。'),

  H2('5.2  匹配顺序'),
  ...N([
    '`exclude(...)` 排除规则',
    '`field(...)` 规则，按添加的顺序',
    '内置键规则（`useDefaultRules(false)` 可以关闭）',
    '内容识别',
  ]),
  P('第一条命中的规则生效。规则命中对象或数组时，作用于它下面所有的值；排除规则命中对象时，它下面的值都不脱敏，也不做内容识别。'),

  H2('5.3  字段名和路径的写法'),
  Tbl(['写法', '含义'], [
    ['`idCard`', '字段名。比较时忽略大小写，并去掉 `_`、`-` 和空格，所以 `idCard`、`id_card`、`ID-CARD` 都能命中。'],
    ['`user.phone`', '任意深度下，`user` 对象里的 `phone`'],
    ['`$.data.user.phone`', '同上，但 `data` 必须在根上'],
    ['`$.data.*.phone`', '`*` 匹配一层'],
    ['`order.**.phone`', '`**` 匹配任意层，也可以是 0 层'],
    ['`$.data.list[*].mobile`', '数组下标被忽略，等同于 `$.data.list.mobile`'],
    ['`KeyMatcher.contains("token")`', '字段名包含 token'],
    ['`KeyMatcher.endsWith("Phone")`', '字段名以 phone 结尾'],
    ['`KeyMatcher.regex("ext_\\\\d+")`', '原始字段名完全匹配正则，不做大小写和符号的处理'],
    ['`KeyMatcher.name("a.b")`', '字段名本身带 `.` 时使用。直接写 `"a.b"` 会被当作路径。'],
  ], [3, 4.6]),
  P('以下都算“字段名”：JSON 的键；XML 的元素名和属性名（去掉命名空间前缀）；查询参数名和表单参数名；multipart 的字段名；Cookie 名；Header 名。'),

  H2('5.4  内容识别'),
  Tbl(['类型', '默认', '识别方式', '默认策略'], [
    ['`ID_CARD`', '开', '18 位身份证号，校验出生日期格式和 GB 11643 校验位', '`idCard()`'],
    ['`BANK_CARD`', '开', '2–6 开头的 15–19 位数字，并通过 Luhn 校验。毫秒时间戳以 1 开头，不会被误识别。', '`bankCard()`'],
    ['`PHONE`', '开', '1[3-9] 开头的 11 位手机号，可以带 `+86`、`0086`、`86` 前缀', '`phone()`'],
    ['`EMAIL`', '开', '邮箱地址', '`email()`'],
    ['`JWT`', '开', '`eyJ` 开头的 JWT', '`token()`'],
    ['`IPV4`', '关', 'IPv4 地址。流量分析通常需要 IP，所以默认不脱敏。', '`ipv4()`'],
  ], [1.5, 0.7, 4.2, 1.4]),
  B('`enable(type)` 打开一类识别；`enable(type, strategy)` 同时改它的脱敏策略。'),
  B('`disable(type)` 关闭一类识别。'),
  B('`detect(name, regex, strategy)` 加自定义正则。每个匹配到的片段都用这个策略脱敏，自定义正则比内置识别先执行。'),
  B('`detectValues(false)` 关闭全部内容识别，只按字段名脱敏。'),

  H2('5.5  其他配置'),
  Tbl(['方法', '默认值', '说明'], [
    ['`useDefaultRules(boolean)`', 'true', '是否启用内置键规则（第 8 节）'],
    ['`detectValues(boolean)`', 'true', '是否启用内容识别'],
    ['`maskAllCookieValues(boolean)`', 'false', 'true 时所有 Cookie 的值都脱敏；默认只脱敏命中规则的 Cookie'],
    ['`maxNestedDepth(int)`', '3', '字符串值里嵌套的 JSON/XML 最多解析几层，0 表示不解析'],
    ['`maxDecompressedBytes(int)`', '32 MiB', '解压后超过这个大小的 body 不处理，原样返回'],
  ], [2.8, 1, 4.2]),
);

add(
  H1('6  脱敏策略'),
  P('策略在 `MaskStrategies` 里。长度按 Unicode 码点计算，中文和 emoji 不会被截成半个字符。', { keepNext: true }),
  Tbl(['策略', '效果'], [
    ['`phone()`', '`13812345678` → `138****5678`，`010-12345678` → `010-****5678`'],
    ['`idCard()`', '`110101199003071233` → `110***********1233`'],
    ['`bankCard()`', '`6222021234567890128` → `622202*********0128`（前 6 位，后 4 位）'],
    ['`email()`', '`zhangsan@example.com` → `z***@example.com`'],
    ['`name()`', '`张三丰` → `张**`'],
    ['`address()`', '`北京市朝阳区建国路88号` → `北京市朝阳区******`'],
    ['`token()`', '20 个字符及以上：`eyJhbGci…THsR8U` → `eyJh****sR8U`；更短的值：`******`'],
    ['`ipv4()`', '`192.168.10.23` → `192.168.*.*`'],
    ['`fixed()`', '整体替换为 `******`，不暴露长度，适合密码'],
    ['`fixed(text)`', '整体替换为指定文本，例如 `[已脱敏]`'],
    ['`full()`', '每个字符换成 `*`，保留长度'],
    ['`keep(prefix, suffix)`', '保留前 prefix 个和后 suffix 个字符，值太短时全部遮盖。`keep(p, s, \'#\')` 可以换遮盖字符。'],
    ['`hash(salt)`', '`sha256:…`。相同输入得到相同结果，可以用来做关联分析。`hash(salt, n)` 只保留前 n 个十六进制字符。'],
  ], [1.8, 6]),
  P('`MaskStrategy` 是函数式接口，也可以直接写 lambda：`.field("vin", v -> "***" + v.substring(v.length() - 6))`。策略抛出异常时，结果是 `******`，原值不会泄露。'),
);

add(
  H1('7  各部分的处理方式'),
  Tbl(['位置', '处理'], [
    ['URL', '`user:password@` 里的密码；路径段做内容识别；`;jsessionid=` 等矩阵参数；查询参数按键规则；`#access_token=…` 片段'],
    ['`Authorization`、`Proxy-Authorization`', '保留认证方案（`Bearer`、`Basic` 等），凭证脱敏'],
    ['`Cookie`、`Set-Cookie`', '每个 Cookie 按名字匹配规则；`Set-Cookie` 的属性（Path、Expires 等）不变；引号保留'],
    ['`Referer`、`Location`', '按 URL 处理'],
    ['其他 Header', 'Header 名按键规则匹配，值做内容识别'],
    ['JSON', '流式改写，只改敏感值。规则命中对象或数组时作用于所有子值。字符串里嵌套的 JSON/XML 会继续解析。支持被截断的数据和 NDJSON。'],
    ['XML、SOAP', '元素文本、属性值、CDATA。注释和 DOCTYPE 原样保留。不解析外部实体，不存在 XXE 风险。'],
    ['表单', '先 URL 解码，脱敏后按原字符集重新编码'],
    ['multipart', '按字节处理：文件等二进制部分逐字节保留；文本部分（包括 `text/csv`、JSON 文件）按各自的 Content-Type 处理'],
    ['`text/*`、JS 等', '内容识别；内容像 JSON 时按 JSON 处理'],
    ['没有 Content-Type', '从内容判断：JSON、XML、表单或文本；二进制不处理'],
    ['图片、`octet-stream`、protobuf 等', '不处理，原样返回'],
  ], [2.4, 5.6]),
  B('**字符集**：优先用 Content-Type 里的 charset。没有声明时，依次尝试 UTF-8 和 GB18030。末尾被截断的半个 UTF-8 字符原样保留。'),
  B('**压缩**：支持 gzip 和 deflate。被截断的 gzip 数据会尽量读出已有的部分。'),
  B('**请求和响应**：上表是打开对应开关时的处理方式。`mask()` 默认只处理响应，URL、请求头和请求 body 要 `maskRequest(true)` 才处理，见 5.1 节。'),
  B('**Content-Length**：`mask()` 在 body 改变后更新这个头。'),
  B('**原对象**：`mask()` 返回新对象，传入的 `HttpTraffic` 不变。'),
  B('**没有变化时**：`maskBody(byte[] …)` 返回同一个数组，`maskBody(String …)` 返回同一个字符串。'),
);

add(
  H1('8  内置键规则'),
  P('字段名先转小写，并去掉 `_ - .` 和空格，再与下表比较。完整列表见源码 `DefaultRules.java`。', { keepNext: true }),
  Tbl(['类别', '策略', '字段名（部分）'], [
    ['密码', '`fixed()`', '包含 `password` `passwd` `secret` `privatekey` `credential` `密码`；等于 `pwd` `pin` `cvv` `otp` `smscode` `captcha` `验证码` 等'],
    ['令牌', '`token()`', '包含 `token` `apikey` `accesskey` `session` `authorization`；等于 `sid` `phpsessid` `ticket` `jwt` `appkey` 等'],
    ['身份证', '`idCard()`', '`idNo` `sfz` `ssn` `passport` `身份证号`；以 `idcard` `certno` `identityno` `passportno` `sfzh` 等结尾'],
    ['银行卡', '`bankCard()`', '`银行卡号` `卡号`；以 `bankcard` `cardno` `cardnumber` `acctno` `accountno` `creditcard` 等结尾'],
    ['邮箱', '`email()`', '`mail` `邮箱`；以 `email` 结尾'],
    ['电话', '`phone()`', '`tel` `telno` `手机号` `电话` `联系电话`；以 `phone` `mobile` `phoneno` `telephone` 等结尾'],
    ['姓名', '`name()`', '`xm` `linkman` `consignee` `firstname` `lastname` `姓名` `联系人` `收货人`；以 `realname` `fullname` `custname` `customername` `holdername` 等结尾。**不包含单独的 `name`。**'],
    ['地址', '`address()`', '`address` `addr` `地址` `详细地址` `收货地址`；以 `homeaddress` `detailaddress` `shippingaddress` 等结尾。`ipAddress`、`macAddress` 不算地址。'],
  ], [0.9, 1.3, 5.8]),
);

add(
  H1('9  性能与线程安全'),
  B('一套规则建一个实例，所有线程共用。不要每次请求都调用 `build()`：它会编译规则和正则。'),
  B('单遍流式处理，不建对象树。在 Java 8 上，单线程处理 4.3 MB 的 JSON 约需 0.15 秒。'),
  B('body 会整个读进内存，gzip body 解压后再处理。'),
  H2('9.1  降低开销的方法'),
  B('流量大时，在线程池里异步脱敏，不阻塞业务线程。'),
  B('在采集侧限制 body 大小，例如只保留前 1 MB。被截断的 JSON、XML 也能正常脱敏。'),
  B('只需要按字段名脱敏时，用 `detectValues(false)` 关闭内容识别。'),
  B('不需要解析字符串里嵌套的 JSON/XML 时，用 `maxNestedDepth(0)`。'),
  B('用 `maxDecompressedBytes` 限制解压后的大小，防止压缩炸弹。'),
);

add(
  H1('10  常见问题'),
  H3('为什么请求没有被脱敏？'),
  P('`mask()` 默认只脱敏响应。用 `TrafficMasker.builder().maskRequest(true).build()` 打开请求脱敏，见 5.1 节。'),
  H3('为什么 `"name": "张三"` 没有被脱敏？'),
  P('默认规则不包含单独的 `name`，因为它也常表示商品名、文件名。姓名、地址没有可靠的内容特征，只能靠字段名识别。用 `field("customer.name", MaskStrategies.name())` 补充规则。'),
  H3('订单号、流水号被当成银行卡号脱敏了，怎么办？'),
  P('有些编号恰好能通过 Luhn 校验。用 `exclude("orderNo")` 排除这个字段。如果你们的数据里不会出现银行卡号，也可以用 `disable(SensitiveType.BANK_CARD)`。'),
  H3('为什么 JSON 里的数字变成了字符串？'),
  P('脱敏后的值含有 `*`，不能再作为 JSON 数字，所以写成字符串：`"mobile":13812345678` 变为 `"mobile":"138****5678"`。下游如果按数字解析这个字段，需要注意。'),
  H3('哪些内容不会被脱敏？'),
  B('`br`、`zstd` 压缩的 body，以及解压后超过 `maxDecompressedBytes` 的 body。'),
  B('二进制格式：protobuf、gRPC、图片、`application/octet-stream`，以及 multipart 里的二进制文件（文本文件，例如 CSV、JSON，会被处理）。'),
  P('SDK 读不了这些内容，所以原样返回。如果这些数据也不能外泄，请在采集侧丢弃这类 body，或者只保存元数据。'),
  H3('怎么知道 body 有没有被改过？'),
  P('`maskBody(byte[] …)` 在没有改动时返回同一个数组，用 `==` 比较即可。'),
  H3('SDK 会抛异常吗？'),
  B('`mask` 和各个 `mask*` 方法对任何输入都不抛异常。要脱敏的值为 null 时返回 null。'),
  B('builder 的参数不合法时抛 `IllegalArgumentException`，例如参数为 null、`maxNestedDepth` 小于 0、路径为空（`"$"`）。这只会在启动时发生。'),
  B('自定义策略抛异常时，结果为 `******`，不会泄露原值。'),
  H3('被截断的 JSON 能处理吗？'),
  P('能。被截断的最后一个字符串值脱敏后不会补上引号，保持截断的样子。'),
  H3('脱敏后能还原吗？'),
  P('不能，脱敏不可逆。需要关联同一个人的多条记录时，用 `hash(salt)`：相同输入得到相同结果。盐值要保密，否则可以用穷举手机号的方式反推。'),
);

add(
  H1('11  上线前检查'),
  ...N([
    '确定是否要脱敏请求。默认不脱敏，请求里的 `Authorization`、`Cookie` 和登录密码会原样保留。',
    '用真实流量样本（覆盖主要接口）跑一遍 `mask()`，人工检查结果。',
    '检查业务特有的敏感字段，例如 `name`、客户编号、合同号，缺的用 `field(...)` 补上。',
    '检查误报：订单号、流水号等被误脱敏时，用 `exclude(...)` 排除。',
    '确认传入了 `Content-Type` 和 `Content-Encoding` 头。',
    '确定 br、zstd 和二进制 body 的处理方式：丢弃，或者只保存元数据。',
    '在目标流量下压测，确认 CPU 和延迟。必要时改为异步脱敏。',
    '确认进程里只建了一个 `TrafficMasker` 实例（每套规则一个）。',
  ]),
);

add(
  H1('12  API 速查'),
  P('所有类都在 `ai.servicewall.trafficmask` 包里。'),
  H2('12.1  TrafficMasker'),
  Tbl(['方法', '说明'], [
    ['`static defaults()`', '使用内置规则的共享实例'],
    ['`static builder()`', '新建 builder'],
    ['`mask(HttpTraffic)`', '按开关脱敏请求和响应（默认只脱敏响应），返回新对象'],
    ['`isMaskRequest()` / `isMaskResponse()`', '查看两个开关的设置'],
    ['`maskUrl(String)`', '完整 URL 或 `/path?query`'],
    ['`maskQueryString(String)`', '不带 `?` 的查询字符串'],
    ['`maskHeader(name, value)`', '一个 Header 值'],
    ['`maskHeaders(Map)`', '一组 Header，返回新 Map'],
    ['`maskBody(String, contentType)`', '文本 body'],
    ['`maskBody(byte[], contentType)`', '原始字节 body'],
    ['`maskBody(byte[], contentType, contentEncoding)`', '可能被压缩的 body'],
    ['`maskJson` / `maskXml` / `maskForm`', '指定格式的文本'],
    ['`maskText(String)`', '自由文本，只做内容识别'],
    ['`maskValue(fieldName, value)`', '一个字段的值：先按字段名，再按内容'],
  ], [4.2, 3.8]),
  H2('12.2  TrafficMasker.Builder'),
  Tbl(['方法', '说明'], [
    ['`maskRequest(boolean)` / `maskResponse(boolean)`', '`mask()` 是否脱敏请求（默认 false）、响应（默认 true）'],
    ['`field(nameOrPath | KeyMatcher, MaskStrategy)`', '添加脱敏规则'],
    ['`exclude(nameOrPath | KeyMatcher)`', '添加排除规则'],
    ['`enable(SensitiveType[, MaskStrategy])`', '打开一类内容识别'],
    ['`disable(SensitiveType)`', '关闭一类内容识别'],
    ['`detect(name, regex | Pattern, MaskStrategy)`', '自定义内容识别'],
    ['`useDefaultRules` / `detectValues` / `maskAllCookieValues` / `maxNestedDepth` / `maxDecompressedBytes`', '见 5.5 节'],
    ['`build()`', '生成不可变的实例'],
  ], [4.8, 3.2]),
  H2('12.3  HttpTraffic'),
  Tbl(['方法', '说明'], [
    ['`builder()` / `toBuilder()`', '新建，或基于已有对象修改'],
    ['`method` / `url` / `status`', '请求方法、URL、响应状态码'],
    ['`requestHeader(name, value)` / `responseHeader(name, value)`', '追加一个 Header 值，名字不区分大小写'],
    ['`requestHeaders(Map)` / `responseHeaders(Map)`', '替换全部 Header，跳过 null 键'],
    ['`requestBody(byte[] | String)` / `responseBody(byte[] | String)`', 'String 按 Content-Type 的字符集编码，没有声明时用 UTF-8'],
    ['`getXxx()` / `getRequestHeader(name)` / `getResponseHeader(name)`', '读取字段；Header 名不区分大小写'],
    ['`getRequestBodyAsString()` / `getResponseBodyAsString()`', '按 Content-Type 的字符集解码，不解压'],
  ], [4.8, 3.2]),
  H2('12.4  其他类'),
  Tbl(['类', '说明'], [
    ['`MaskStrategy`', '函数式接口 `String mask(String value)`'],
    ['`MaskStrategies`', '内置策略，见第 6 节'],
    ['`KeyMatcher`', '`name`、`contains`、`endsWith`、`regex`、`path`、`of`'],
    ['`SensitiveType`', '`ID_CARD`、`BANK_CARD`、`PHONE`、`EMAIL`、`JWT`、`IPV4`'],
  ], [2.4, 5.6]),
);

// ---------- document ----------
const doc = new Document({
  creator: 'ServiceWall',
  title: '流量脱敏 SDK 集成手册',
  description: 'trafficmask 1.0.0 集成手册',
  styles: {
    default: { document: { run: { font: FONT, size: 21, color: INK }, paragraph: { spacing: { line: 300 } } } },
    paragraphStyles: [
      { id: 'Heading1', name: 'Heading 1', basedOn: 'Normal', next: 'Normal', quickFormat: true,
        run: { font: FONT, size: 32, bold: true, color: '1F3A4F' },
        paragraph: { spacing: { before: 360, after: 160 }, keepNext: true, outlineLevel: 0 } },
      { id: 'Heading2', name: 'Heading 2', basedOn: 'Normal', next: 'Normal', quickFormat: true,
        run: { font: FONT, size: 26, bold: true, color: '2C5A7A' },
        paragraph: { spacing: { before: 240, after: 120 }, keepNext: true, outlineLevel: 1 } },
      { id: 'Heading3', name: 'Heading 3', basedOn: 'Normal', next: 'Normal', quickFormat: true,
        run: { font: FONT, size: 22, bold: true, color: INK },
        paragraph: { spacing: { before: 200, after: 80 }, keepNext: true, outlineLevel: 2 } },
    ],
  },
  numbering: { config: numberingConfigs },
  sections: [{
    properties: { page: { size: { width: 11906, height: 16838 }, margin: { top: 1440, bottom: 1440, left: 1080, right: 1080 } } },
    headers: { default: new Header({ children: [new Paragraph({ alignment: AlignmentType.RIGHT, children: [new TextRun({ text: '流量脱敏 SDK 集成手册 · v1.0.0', size: 16, color: '8A95A3' })] })] }) },
    footers: { default: new Footer({ children: [new Paragraph({ alignment: AlignmentType.CENTER, children: [new TextRun({ children: [PageNumber.CURRENT], size: 16, color: '8A95A3' })] })] }) },
    children: body,
  }],
});

Packer.toBuffer(doc).then((buf) => {
  fs.writeFileSync(OUT, buf);
  console.log('wrote', OUT);
});

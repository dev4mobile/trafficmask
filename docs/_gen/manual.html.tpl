<!doctype html>
<html lang="zh-CN"><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>流量脱敏 SDK 集成手册</title>
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Noto+Sans+SC:wght@400;500;700&family=Noto+Serif+SC:wght@600;700&family=JetBrains+Mono:wght@400;500&display=swap">
<style>
/* VOICE integration manual for developers at customer sites: plain, exact, copy-paste ready
   IDEA the same report system as the other docs here; the header carries faint tiles of masked values, the thing this SDK produces
   PICTURE one flow diagram: capture -> HttpTraffic -> TrafficMasker -> output
   COLOUR white surface, ink, one teal accent for masked results, muted grey for unchanged values
   TYPE Noto Serif SC headings + Noto Sans SC body + JetBrains Mono code
   LAYOUT title and summary, diagram full width; sections in one column under a row of section links; tables and code scroll on phones */
:root{
  --bg:#F5F6F7;--surface:#FFFFFF;--fg:#18212B;--muted:#5A6573;--line:#DCE1E6;
  --accent:#1E5A73;--accent-soft:#E3EEF2;--wm:rgba(24,33,43,.07);
  --warn:#9A6411;--warn-soft:#F7EEDD;--code-bg:#EEF1F4;
  --f-body:"Noto Sans SC","PingFang SC","Microsoft YaHei",system-ui,sans-serif;
  --f-head:"Noto Serif SC","Songti SC","SimSun",serif;
  --f-mono:"JetBrains Mono",ui-monospace,"SF Mono",Menlo,Consolas,monospace;
}
@media (prefers-color-scheme:dark){:root:not([data-theme="light"]){
  --bg:#10151B;--surface:#161D25;--fg:#E2E7ED;--muted:#97A2AF;--line:#2A3440;
  --accent:#74B6D1;--accent-soft:#1A2D37;--wm:rgba(226,231,237,.06);
  --warn:#E0A94F;--warn-soft:#352A16;--code-bg:#1C252F;color-scheme:dark;
}}
:root[data-theme="dark"]{
  --bg:#10151B;--surface:#161D25;--fg:#E2E7ED;--muted:#97A2AF;--line:#2A3440;
  --accent:#74B6D1;--accent-soft:#1A2D37;--wm:rgba(226,231,237,.06);
  --warn:#E0A94F;--warn-soft:#352A16;--code-bg:#1C252F;color-scheme:dark;
}
:root[data-theme="light"]{color-scheme:light}
*{box-sizing:border-box;min-width:0}
html{scroll-padding-top:64px}
body{margin:0;background:var(--bg);color:var(--fg);font-family:var(--f-body);font-size:16px;line-height:1.75;overflow-x:clip}
a{color:var(--accent);text-underline-offset:2px}
a:focus-visible{outline:2px solid var(--accent);outline-offset:2px;border-radius:3px}
code,pre{font-family:var(--f-mono);font-size:.86em;font-variant-ligatures:none;font-feature-settings:"liga" 0,"calt" 0}
code{background:var(--code-bg);padding:.08em .38em;border-radius:4px;overflow-wrap:anywhere}
pre{background:var(--code-bg);border:1px solid var(--line);border-radius:8px;padding:14px 16px;overflow-x:auto;line-height:1.6;margin:12px 0 18px;tab-size:4}
pre code{background:none;padding:0;overflow-wrap:normal}
pre.out{background:var(--surface);border-left:3px solid var(--accent)}
.label{display:block;font-size:13px;color:var(--muted);margin:14px 0 -6px}
.wrap{max-width:1080px;margin:0 auto;padding-left:max(16px,5vw);padding-right:max(16px,5vw)}
.hero{position:relative;overflow:hidden;background:var(--surface);border-bottom:1px solid var(--line)}
.wm{position:absolute;inset:-40% -10%;display:grid;grid-template-columns:repeat(6,1fr);gap:56px 40px;transform:rotate(-24deg);pointer-events:none;user-select:none}
.wm span{color:var(--wm);font-size:15px;white-space:nowrap;font-family:var(--f-mono)}
.hero .wrap{position:relative;padding-block:44px 32px}
h1{font-family:var(--f-head);font-size:clamp(30px,4.4vw,44px);line-height:1.15;letter-spacing:-.01em;margin:0 0 14px;text-wrap:balance}
.lede{max-width:44em;margin:0;font-size:17px}
.meta{display:flex;flex-wrap:wrap;gap:8px;margin-top:18px}
.chip{font-size:13px;padding:2px 10px;border:1px solid var(--line);border-radius:999px;background:var(--bg);color:var(--muted)}
.fig{margin:28px 0 0}
.fig .scroll{background:var(--surface);border:1px solid var(--line);border-radius:10px;padding:8px}
.dg{display:block;width:100%;min-width:760px;height:auto;color:var(--fg)}
.dg text{font-family:var(--f-body);font-size:13px;fill:currentColor}
.dg .t{font-size:15px;font-weight:700}
.dg .s{font-size:12px;fill:var(--muted)}
.dg .m{font-family:var(--f-mono);font-size:13px}
.dg .box{fill:var(--surface);stroke:var(--line);stroke-width:1.5}
.dg .hl{stroke:var(--accent);stroke-width:2}
.dg .zone{fill:var(--accent-soft);stroke:var(--accent);stroke-width:1.5}
.dg .ln{stroke:currentColor;stroke-width:1.5;fill:none}
.dg .lnA{stroke:var(--accent);stroke-width:1.8;fill:none}
.dg .acc{fill:var(--accent);font-weight:500}
.dg .ah{fill:currentColor}
.dg .ahA{fill:var(--accent)}
figcaption{font-size:14px;color:var(--muted);margin-top:10px}
nav.sec{position:static;background:var(--bg);border-bottom:1px solid var(--line);z-index:2}
nav.sec .scroll{display:flex;gap:4px;padding-block:8px;white-space:nowrap}
nav.sec a{flex:none;font-size:14px;padding:4px 10px;border-radius:6px;color:var(--muted);text-decoration:none}
nav.sec a:hover{background:var(--accent-soft);color:var(--fg)}
@media(min-width:900px){nav.sec{position:sticky;top:0}}
main{padding-block:12px 72px}
section{margin-top:44px}
h2{font-family:var(--f-head);font-size:25px;line-height:1.35;margin:0 0 14px;padding-bottom:8px;border-bottom:1px solid var(--line);text-wrap:balance}
h3{font-size:17px;margin:26px 0 8px}
p{margin:0 0 12px;max-width:46em}
ul,ol{margin:0 0 14px;padding-left:1.4em;max-width:46em}
li{margin:4px 0}
.callout{background:var(--surface);border:1px solid var(--line);border-left:3px solid var(--accent);border-radius:8px;padding:14px 18px;margin:0 0 18px;max-width:46em}
.callout.warn{border-left-color:var(--warn);background:var(--warn-soft)}
.callout p:last-child,.callout ul:last-child{margin:0}
.scroll{overflow-x:auto}
table{border-collapse:collapse;width:100%;background:var(--surface);border:1px solid var(--line);border-radius:8px;font-size:15px;margin:6px 0 18px}
th,td{text-align:left;vertical-align:top;padding:9px 12px;border-bottom:1px solid var(--line)}
th{font-weight:700;background:var(--code-bg);font-size:14px}
tr:last-child td{border-bottom:0}
td.k{white-space:nowrap}
td code{overflow-wrap:anywhere}
.ok{color:var(--accent);font-weight:500}
.no{color:var(--muted)}
.faq h3{margin-top:22px}
@media(max-width:600px){
  table{font-size:13px}th,td{padding:6px 4px}
  .stack thead{display:none}.stack tr{display:grid;padding-block:10px;border-bottom:1px solid var(--line)}
  .stack td{display:flow-root;border:0;padding:3px 0;padding-inline-start:7em;text-align:start;white-space:normal}
  .stack td::before{content:attr(data-l);float:inline-start;width:6.5em;margin-inline-start:-7em;color:var(--muted)}
  .stack td:empty{display:none}
}
@media print{nav.sec{display:none}.wm{display:none}pre{white-space:pre-wrap}}
</style>
<script>new MutationObserver(()=>{for(const c of document.querySelectorAll('.stack td:not([data-l])')){let i=0,p=c;while(p=p.previousElementSibling)i+=p.colSpan;c.dataset.l=c.closest('table').rows[0].cells[i]?.textContent||''}}).observe(document,{childList:true,subtree:true})</script>
<body>

<header class="hero">
  <div class="wm" aria-hidden="true" id="wm"></div>
  <div class="wrap">
    <h1>流量脱敏 SDK 集成手册</h1>
    <p class="lede">trafficmask 是一个 Java 库。把采集到的 HTTP 请求和响应交给它，它返回一份脱敏后的副本：Header、Cookie 和 body 里的手机号、身份证号、银行卡号、密码、令牌等都会被遮盖。默认只脱敏响应，请求原样保留；请求和响应各有一个独立的开关。接入只需要三步：引入 jar，建一个全局实例，对每条流量调用 <code>mask()</code>。</p>
    <div class="meta">
      <span class="chip">v1.0.0</span>
      <span class="chip">2026-12-10</span>
      <span class="chip">Java 8+</span>
      <span class="chip">无运行时依赖</span>
      <span class="chip">线程安全</span>
    </div>
    <figure class="fig">
      <div class="scroll">
        <svg class="dg" viewBox="0 0 1000 262" role="img" aria-label="接入方采集流量，组装成 HttpTraffic，交给 TrafficMasker 脱敏，再写到审计日志、Kafka 或数据分析系统">
          <defs>
            <marker id="ar" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path class="ah" d="M0 0L10 5L0 10z"/></marker>
            <marker id="arA" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path class="ahA" d="M0 0L10 5L0 10z"/></marker>
          </defs>
          <rect class="box" x="20" y="62" width="190" height="150" rx="8"/>
          <text x="115" y="94" text-anchor="middle" class="t">采集</text>
          <text x="115" y="126" text-anchor="middle" class="s">Spring 过滤器</text>
          <text x="115" y="151" text-anchor="middle" class="s">网关日志 / 流量镜像</text>
          <text x="115" y="176" text-anchor="middle" class="s">探针 / 抓包</text>
          <line class="ln" x1="212" y1="137" x2="266" y2="137" marker-end="url(#ar)"/>
          <rect class="box" x="270" y="97" width="160" height="80" rx="8"/>
          <text x="350" y="132" text-anchor="middle" class="t">HttpTraffic</text>
          <text x="350" y="157" text-anchor="middle" class="s">请求 + 响应</text>
          <line class="ln" x1="432" y1="137" x2="472" y2="137" marker-end="url(#ar)"/>
          <rect class="zone" x="476" y="22" width="300" height="218" rx="10"/>
          <text x="626" y="52" text-anchor="middle" class="t">TrafficMasker.mask()</text>
          <rect class="box hl" x="490" y="70" width="130" height="42" rx="6"/>
          <text x="555" y="96" text-anchor="middle">URL / 查询参数</text>
          <rect class="box hl" x="632" y="70" width="130" height="42" rx="6"/>
          <text x="697" y="96" text-anchor="middle">Header / Cookie</text>
          <rect class="box hl" x="490" y="122" width="130" height="42" rx="6"/>
          <text x="555" y="148" text-anchor="middle">JSON / XML / 表单</text>
          <rect class="box hl" x="632" y="122" width="130" height="42" rx="6"/>
          <text x="697" y="148" text-anchor="middle">multipart / gzip</text>
          <text x="590" y="206" text-anchor="end" class="m">13812345678</text>
          <line class="lnA" x1="600" y1="202" x2="648" y2="202" marker-end="url(#arA)"/>
          <text x="656" y="206" class="m acc">138****5678</text>
          <line class="lnA" x1="778" y1="137" x2="816" y2="137" marker-end="url(#arA)"/>
          <rect class="box" x="820" y="62" width="160" height="150" rx="8"/>
          <text x="900" y="94" text-anchor="middle" class="t">输出</text>
          <text x="900" y="126" text-anchor="middle" class="s">审计日志</text>
          <text x="900" y="151" text-anchor="middle" class="s">Kafka / ES</text>
          <text x="900" y="176" text-anchor="middle" class="s">数据分析</text>
        </svg>
      </div>
      <figcaption>SDK 运行在接入方的进程里。接入方负责采集流量和保存结果，SDK 只做脱敏：不联网，不写文件。</figcaption>
    </figure>
  </div>
</header>

<nav class="sec" aria-label="章节">
  <div class="wrap scroll">
    <a href="#overview">概述</a><a href="#install">安装</a><a href="#quickstart">快速开始</a><a href="#integrate">接入方式</a><a href="#rules">配置规则</a><a href="#strategies">脱敏策略</a><a href="#behavior">处理细节</a><a href="#defaults">内置规则</a><a href="#perf">性能</a><a href="#faq">常见问题</a><a href="#checklist">上线检查</a><a href="#api">API 速查</a>
  </div>
</nav>

<main class="wrap">

<section id="overview">
  <h2>一次调用完成整条流量的脱敏</h2>
  <div class="callout"><p>默认规则已经覆盖常见的敏感字段。大多数场景只需要 <code>TrafficMasker.defaults().mask(traffic)</code>，不需要额外配置。默认只脱敏响应；请求也要脱敏时，打开 <code>maskRequest</code>，见<a href="#switches">请求和响应开关</a>。</p></div>
  <ul>
    <li><b>请求和响应分开控制</b>：默认只脱敏响应，请求原样保留。<code>maskRequest</code>、<code>maskResponse</code> 是两个独立的开关，可以任意组合。</li>
    <li><b>覆盖整条流量</b>：URL、请求头和响应头、Cookie、<code>Authorization</code>，以及 JSON、XML/SOAP、表单、multipart、纯文本 body。gzip 和 deflate 压缩的 body 会先解压，脱敏后再按原方式压缩。</li>
    <li><b>两种识别方式同时工作</b>：按字段名（键规则），以及按内容（手机号、身份证号、银行卡号、邮箱、JWT，可选 IPv4，也可以加自定义正则）。</li>
    <li><b>只改敏感值</b>：保留原始格式、键的顺序和转义，没有敏感数据的部分逐字节不变。</li>
    <li><b>不会因为数据有问题而抛异常</b>：被截断的 JSON/XML、非法编码、内容与 Content-Type 不符，都能处理。</li>
  </ul>
  <h3>环境要求</h3>
  <div class="scroll"><table class="stack">
    <thead><tr><th>项目</th><th>说明</th></tr></thead>
    <tbody>
      <tr><td class="k">JDK</td><td>Java 8 及以上。已在 OpenJDK 1.8.0_504 上通过全部 56 个测试。</td></tr>
      <tr><td class="k">依赖</td><td>无。只用 JDK 自带的类，不会和业务里的 Jackson、Fastjson、XML 库冲突。</td></tr>
      <tr><td class="k">jar 大小</td><td>约 70 KB</td></tr>
      <tr><td class="k">线程</td><td>实例不可变、线程安全，全局建一个即可</td></tr>
      <tr><td class="k">模块名</td><td><code>ai.servicewall.trafficmask</code>（Automatic-Module-Name）</td></tr>
      <tr><td class="k">网络和磁盘</td><td>不访问网络，不写文件，所有处理都在内存中完成</td></tr>
    </tbody>
  </table></div>
</section>

<section id="install">
  <h2>引入 jar 包</h2>
  <h3>Maven</h3>
<pre><code>&lt;dependency&gt;
    &lt;groupId&gt;ai.servicewall&lt;/groupId&gt;
    &lt;artifactId&gt;trafficmask&lt;/artifactId&gt;
    &lt;version&gt;1.0.0&lt;/version&gt;
&lt;/dependency&gt;</code></pre>
  <p>如果 jar 还没有发布到你们的 Maven 私服，先把它装进本地仓库：</p>
<pre><code>mvn install:install-file \
    -Dfile=trafficmask-1.0.0.jar \
    -Dsources=trafficmask-1.0.0-sources.jar \
    -DgroupId=ai.servicewall -DartifactId=trafficmask \
    -Dversion=1.0.0 -Dpackaging=jar</code></pre>
  <p>要让团队共用，用 <code>mvn deploy:deploy-file</code> 把同一个 jar 发布到私服。</p>
  <h3>Gradle</h3>
<pre><code>implementation 'ai.servicewall:trafficmask:1.0.0'

// 或者直接引用 jar 文件
implementation files('libs/trafficmask-1.0.0.jar')</code></pre>
  <h3>Java 9+ 模块</h3>
<pre><code>requires ai.servicewall.trafficmask;</code></pre>
  <h3>从源码构建</h3>
<pre><code>mvn clean install    # 需要 JDK 8+；在 JDK 9+ 上自动按 Java 8 编译</code></pre>
  <p>构建产物是 <code>target/trafficmask-1.0.0.jar</code> 和 <code>target/trafficmask-1.0.0-sources.jar</code>。</p>
</section>

<section id="quickstart">
  <h2>快速开始：脱敏一条完整的流量</h2>
  <p>下面是一次查询订单的请求和它的响应。<code>defaults()</code> 只脱敏响应。</p>
<pre><code>import ai.servicewall.trafficmask.*;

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
String body = safe.getResponseBodyAsString();</code></pre>
  <span class="label">responseJson（脱敏前）</span>
<pre><code>{
  "orderNo": "202612100001",
  "customer": {
    "name": "张三",
    "idCard": "110101199003071233",
    "phone": "13812345678",
    "address": "北京市朝阳区建国路88号"
  },
  "payment": {"cardNo": "6222021234567890128", "amount": 199.00},
  "remark": "发票寄到 zhangsan@example.com"
}</code></pre>
  <span class="label">safe.getResponseBodyAsString()（脱敏后，格式不变）</span>
<pre class="out"><code>{
  "orderNo": "202612100001",
  "customer": {
    "name": "张三",
    "idCard": "110***********1233",
    "phone": "138****5678",
    "address": "北京市朝阳区******"
  },
  "payment": {"cardNo": "622202*********0128", "amount": 199.00},
  "remark": "发票寄到 z***@example.com"
}</code></pre>
  <p>其他部分的结果：</p>
  <div class="scroll"><table class="stack">
    <thead><tr><th>位置</th><th>脱敏前</th><th>脱敏后</th><th>原因</th></tr></thead>
    <tbody>
      <tr><td class="k">响应 <code>Set-Cookie</code></td><td><code>SESSION=a1b2c3d4e5f6; Path=/; HttpOnly</code></td><td><code class="ok">SESSION=******; Path=/; HttpOnly</code></td><td>只改值，属性不变</td></tr>
      <tr><td class="k">响应 <code>customer.name</code></td><td><code>张三</code></td><td><code>张三</code></td><td><code>name</code> 不在默认规则里，见下方说明</td></tr>
      <tr><td class="k">请求 URL 参数 <code>mobile</code></td><td><code>13812345678</code></td><td><code>13812345678</code></td><td>默认不脱敏请求</td></tr>
      <tr><td class="k">请求 <code>Authorization</code></td><td><code>Bearer eyJhbGci…THsR8U</code></td><td>不变</td><td>默认不脱敏请求</td></tr>
      <tr><td class="k">请求 <code>Cookie</code></td><td><code>JSESSIONID=8F3A2C1B9D7E; theme=dark</code></td><td>不变</td><td>默认不脱敏请求</td></tr>
    </tbody>
  </table></div>
  <div class="callout warn"><p><b><code>"name": "张三"</code> 没有被脱敏。</b>默认规则不包含 <code>name</code> 这个通用字段名，因为它也常用来表示商品名、文件名、接口名。你们的 <code>name</code> 表示人名时，加一条规则：<code>.field("customer.name", MaskStrategies.name())</code>，见<a href="#rules">配置规则</a>。</p></div>
  <h3>同时脱敏请求</h3>
  <p>请求里常有令牌、Cookie 和登录密码。要一起脱敏时，打开 <code>maskRequest</code>：</p>
<pre><code>TrafficMasker masker = TrafficMasker.builder()
        .maskRequest(true)      // 默认 false
        .build();</code></pre>
  <p>对同一条流量，请求部分的结果如下。响应的结果和上面一样。</p>
  <div class="scroll"><table class="stack">
    <thead><tr><th>位置</th><th>脱敏后</th><th>原因</th></tr></thead>
    <tbody>
      <tr><td class="k">URL 参数 <code>mobile</code></td><td><code class="ok">138****5678</code></td><td>键规则：电话</td></tr>
      <tr><td class="k"><code>Authorization</code></td><td><code class="ok">Bearer eyJh****sR8U</code></td><td>保留认证方案，令牌只留首尾 4 位</td></tr>
      <tr><td class="k"><code>Cookie</code></td><td><code class="ok">JSESSIONID=******; theme=dark</code></td><td><code>JSESSIONID</code> 命中令牌规则（名字含 session），<code>theme</code> 没有命中规则</td></tr>
    </tbody>
  </table></div>
  <div class="callout"><p>默认设置下，请求里的令牌、Cookie 和密码会原样保存。如果采集结果会离开你们的系统，或者会被更多人看到，建议打开 <code>maskRequest</code>。</p></div>
</section>

<section id="integrate">
  <h2>四种接入方式</h2>
  <p>按数据来源选一种。几种方式可以同时使用，并共用同一个 <code>TrafficMasker</code> 实例。本章的完整示例代码在 SDK 源码的 <code>examples/</code> 目录里，可以直接编译运行。</p>
  <div class="scroll"><table class="stack">
    <thead><tr><th>方式</th><th>适用场景</th><th>主要方法</th></tr></thead>
    <tbody>
      <tr><td class="k"><a href="#way-pipeline">A. 采集管道</a></td><td>网关日志、流量镜像、探针、抓包。数据已经是完整的请求和响应。</td><td><code>mask(HttpTraffic)</code></td></tr>
      <tr><td class="k"><a href="#way-filter">B. Spring 过滤器</a></td><td>在业务应用里记录访问日志或审计流水</td><td><code>mask(HttpTraffic)</code></td></tr>
      <tr><td class="k"><a href="#way-log">C. 日志框架</a></td><td>业务日志里可能出现手机号、身份证号</td><td><code>maskText(String)</code></td></tr>
      <tr><td class="k"><a href="#way-parts">D. 单独的部分</a></td><td>只有 URL、Header 或 body，或者是自有格式的记录</td><td><code>maskUrl</code>、<code>maskHeaders</code>、<code>maskBody</code>、<code>maskValue</code> 等</td></tr>
    </tbody>
  </table></div>

  <h3 id="way-pipeline">A. 采集管道</h3>
  <p>把你们自己的数据结构转成 <code>HttpTraffic</code>，脱敏后再转回来。下面的 <code>CapturedRecord</code> 代表你们自己的结构，字段是 method、url、两组 headers、两个 body 和 status。</p>
<pre><code>@@FILE:java/demo/PipelineExample.java@@</code></pre>
  <ul>
    <li>body 传原始字节，并且一定要带上 <code>Content-Type</code> 和 <code>Content-Encoding</code> 头。SDK 根据它们选择格式和字符集，并处理 gzip/deflate。</li>
    <li>只有请求、没有响应时，不设置 <code>status</code> 和 <code>response*</code> 即可，<code>getStatus()</code> 返回 0。</li>
    <li>body 改变时，SDK 会把 <code>Content-Length</code> 改成新的长度。例如 gzip 响应从 44 字节变为 42 字节，头也随之改为 42。</li>
    <li><code>requestHeaders(map)</code> 会跳过 null 键。<code>HttpURLConnection.getHeaderFields()</code> 把状态行放在 null 键下，可以直接传入。</li>
    <li>为了性能，body 数组不会被复制。交给 builder 之后，不要再修改这个数组。</li>
  </ul>

  <h3 id="way-filter">B. Spring 过滤器</h3>
  <p>用 Spring 的 <code>ContentCachingRequestWrapper</code> 和 <code>ContentCachingResponseWrapper</code> 缓存 body，请求处理完之后组装 <code>HttpTraffic</code> 并脱敏。客户端收到的仍是原始响应。</p>
<pre><code>@@FILE:java/demo/TrafficAuditFilter.java@@</code></pre>
  <p>注册过滤器（Spring Boot 2.x）：</p>
<pre><code>@@FILE:java/demo/MaskerConfig.java@@</code></pre>
  <span class="label">运行结果（默认设置，用 MockHttpServletRequest 模拟一次查询请求）</span>
<pre class="out"><code>GET http://localhost/api/customers/1001?mobile=13812345678 -&gt; 200
request unchanged = true
response = {"id":1001,"realName":"张*","mobile":"138****5678","idCard":"110***********1233"}</code></pre>
  <p>默认设置下，请求的 URL 和 <code>Authorization</code> 原样保留，响应被脱敏。要记录脱敏后的请求，把 <code>MaskerConfig</code> 里的 <code>maskRequest</code> 改成 <code>true</code>。</p>
  <div class="callout warn">
    <ul>
      <li>必须在 <code>finally</code> 里调用 <code>copyBodyToResponse()</code>，否则客户端收不到响应体。要先调用 <code>getContentAsByteArray()</code> 取出 body，因为 <code>copyBodyToResponse()</code> 会清空缓存。</li>
      <li><code>ContentCachingResponseWrapper</code> 会把整个响应放进内存。文件下载、SSE 和其他流式接口不要经过这个过滤器，用 <code>addUrlPatterns</code> 把它们排除。</li>
    </ul>
  </div>
  <ul>
    <li><code>ContentCachingRequestWrapper</code> 只缓存业务代码读过的内容。业务代码没有读 body 就返回时（例如鉴权失败），请求 body 为空。</li>
    <li>Tomcat 等容器的 <code>getHeaderNames()</code> 不一定包含 <code>Content-Type</code>，示例里已经补上。缺少这个头时，SDK 只能从内容判断格式，结果不一定准确。</li>
    <li>流量大时，把 <code>masker.mask()</code> 和 <code>sink</code> 放到线程池里异步执行，不增加接口耗时。<code>getContentAsByteArray()</code> 返回的是副本，可以交给其他线程。</li>
    <li>Spring Boot 3 / Spring 6 使用 <code>jakarta.servlet</code>：把 import 里的 <code>javax.servlet</code> 换成 <code>jakarta.servlet</code>，其他代码不变。</li>
  </ul>

  <h3 id="way-log">C. 日志框架（Logback）</h3>
  <p>写一个 Converter，在输出日志之前对消息做内容识别。日志消息没有字段名，所以只有内容识别生效：手机号、身份证号、银行卡号、邮箱、JWT 和你加的自定义正则。</p>
<pre><code>@@FILE:java/demo/MaskingMessageConverter.java@@</code></pre>
  <p>在 <code>logback.xml</code> 里注册，并用 <code>%maskedMsg</code> 代替 <code>%msg</code>：</p>
<pre><code>@@FILE:resources/logback.xml@@</code></pre>
<pre><code>log.info("用户 {} 提交订单，身份证 {}", "13812345678", "110101199003071233");</code></pre>
<pre class="out"><code>10:27:25.606 INFO  demo.OrderService - 用户 138****5678 提交订单，身份证 110***********1233</code></pre>
  <ul>
    <li>异常堆栈（<code>%ex</code>）不经过这个 Converter。异常消息里可能有敏感数据时，需要另外处理。</li>
    <li>每条日志都会多一次正则扫描。日志量很大时，先在测试环境确认耗时。</li>
    <li>Log4j2 可以按同样的思路写一个 <code>LogEventPatternConverter</code>。</li>
  </ul>

  <h3 id="way-parts">D. 只脱敏某一部分</h3>
  <p>这些方法不受 <code>maskRequest</code>、<code>maskResponse</code> 开关影响，调用时总是脱敏。下表的输出都是 <code>TrafficMasker.defaults()</code> 的真实运行结果。</p>
  <div class="scroll"><table class="stack">
    <thead><tr><th>方法</th><th>输入</th><th>输出</th></tr></thead>
    <tbody>
      <tr><td class="k"><code>maskUrl(url)</code></td><td><code>https://admin:S3cret@api.example.com/users/13812345678/profile?email=zhangsan%40example.com#access_token=abcDEF123456</code></td><td><code>https://admin:******@api.example.com/users/138****5678/profile?email=z***%40example.com#access_token=******</code></td></tr>
      <tr><td class="k"><code>maskQueryString(q)</code></td><td><code>username=zs&amp;password=123456&amp;idNo=110101199003071233</code></td><td><code>username=zs&amp;password=******&amp;idNo=110***********1233</code></td></tr>
      <tr><td class="k"><code>maskHeader(name, value)</code></td><td><code>Authorization: Basic YWRtaW46UzNjcmV0</code></td><td><code>Basic ******</code></td></tr>
      <tr><td class="k"><code>maskHeader(name, value)</code></td><td><code>X-User-Phone: 13812345678</code></td><td><code>138****5678</code></td></tr>
      <tr><td class="k"><code>maskHeaders(map)</code></td><td><code>Map&lt;String, List&lt;String&gt;&gt;</code></td><td>新的 Map，头的顺序和大小写不变</td></tr>
      <tr><td class="k"><code>maskJson(json)</code></td><td><code>{"list":[{"mobile":13812345678,"realName":"李小龙"}],"traceId":"a1b2c3"}</code></td><td><code>{"list":[{"mobile":"138****5678","realName":"李**"}],"traceId":"a1b2c3"}</code></td></tr>
      <tr><td class="k"><code>maskXml(xml)</code></td><td><code>&lt;user idCard="110101199003071233"&gt;&lt;tel&gt;13812345678&lt;/tel&gt;&lt;/user&gt;</code></td><td><code>&lt;user idCard="110***********1233"&gt;&lt;tel&gt;138****5678&lt;/tel&gt;&lt;/user&gt;</code></td></tr>
      <tr><td class="k"><code>maskForm(form)</code></td><td><code>username=zs&amp;password=123456&amp;mobile=13812345678</code></td><td><code>username=zs&amp;password=******&amp;mobile=138****5678</code></td></tr>
      <tr><td class="k"><code>maskText(text)</code></td><td><code>用户 13812345678 下单，身份证 110101199003071233，卡号 6222021234567890128</code></td><td><code>用户 138****5678 下单，身份证 110***********1233，卡号 622202*********0128</code></td></tr>
      <tr><td class="k"><code>maskValue(field, value)</code></td><td><code>("customer_name", "张三丰")</code></td><td><code>张**</code></td></tr>
      <tr><td class="k"><code>maskValue(field, value)</code></td><td><code>("remark", "请联系 13812345678")</code></td><td><code>请联系 138****5678</code></td></tr>
      <tr><td class="k"><code>maskBody(bytes, contentType)</code></td><td>body 字节和 Content-Type，例如 <code>application/json; charset=GBK</code></td><td>脱敏后的字节。没有变化时返回同一个数组。</td></tr>
      <tr><td class="k"><code>maskBody(bytes, contentType, contentEncoding)</code></td><td>压缩的 body，例如 <code>gzip</code></td><td>解压、脱敏，再按原方式压缩</td></tr>
    </tbody>
  </table></div>
  <p><code>maskValue</code> 适合数据库记录、CSV、自定义日志字段等自有格式：先按字段名匹配规则，再做内容识别。<code>maskText</code> 只做内容识别。</p>
</section>

<section id="rules">
  <h2>用 builder 补充或调整规则</h2>
  <p>以下情况需要自己建实例：业务字段名特殊、要排除误报、要改脱敏格式、要识别业务自有的编号。builder 在默认规则的基础上添加规则，默认规则仍然有效。</p>
<pre><code>TrafficMasker masker = TrafficMasker.builder()
        .field("customer.name", MaskStrategies.name())                  // 任意深度下 customer 对象里的 name
        .field("bankInfo", MaskStrategies.full())                       // 命中对象时，下面所有值都脱敏
        .field("$.data.customer.remark", MaskStrategies.fixed("[已脱敏]")) // $. 开头：从根开始的路径
        .field("$.data.list[*].mobile", MaskStrategies.keep(3, 2))      // 数组下标会被忽略
        .field(KeyMatcher.endsWith("Phone"), MaskStrategies.phone())
        .field(KeyMatcher.regex("ext_\\d+"), MaskStrategies.hash("my-salt", 16))
        .field("vin", v -&gt; v.length() &gt; 6 ? "***" + v.substring(v.length() - 6) : "***")
        .exclude("orderNo")                                             // 排除：不脱敏，也不做内容识别
        .enable(SensitiveType.IPV4)                                     // IPv4 默认关闭
        .detect("employeeId", "EMP\\d{6}", MaskStrategies.keep(3, 0))   // 自定义正则
        .build();</code></pre>
  <span class="label">输入</span>
<pre><code>{"data": {
  "orderNo": "6222021234567890128",
  "bankInfo": {"bank": "ICBC", "branch": "Chaoyang"},
  "customer": {"name": "张三", "remark": "VIP 客户", "homePhone": "010-12345678"},
  "list": [{"mobile": "13812345678"}, {"mobile": "13987654321"}],
  "ext_1": "abc",
  "vin": "LSVAU2180N2183294",
  "note": "操作人 EMP123456，来源 192.168.10.23"
}}</code></pre>
  <span class="label">masker.maskJson(输入)</span>
<pre class="out"><code>{"data": {
  "orderNo": "6222021234567890128",
  "bankInfo": {"bank": "****", "branch": "********"},
  "customer": {"name": "张*", "remark": "[已脱敏]", "homePhone": "010-****5678"},
  "list": [{"mobile": "138******78"}, {"mobile": "139******21"}],
  "ext_1": "sha256:40b3da03374435fc",
  "vin": "***183294",
  "note": "操作人 EMP******，来源 192.168.*.*"
}}</code></pre>
  <p><code>orderNo</code> 的值恰好能通过银行卡号的 Luhn 校验。没有 <code>exclude("orderNo")</code> 时，它会被当成银行卡号脱敏为 <code>622202*********0128</code>。</p>

  <h3 id="switches">请求和响应开关</h3>
  <div class="scroll"><table class="stack">
    <thead><tr><th>开关</th><th>默认值</th><th>打开后 <code>mask()</code> 处理的部分</th></tr></thead>
    <tbody>
      <tr><td class="k"><code>maskRequest(boolean)</code></td><td>false</td><td>URL（包括查询参数）、请求头（包括 <code>Authorization</code>、<code>Cookie</code>）、请求 body</td></tr>
      <tr><td class="k"><code>maskResponse(boolean)</code></td><td>true</td><td>响应头（包括 <code>Set-Cookie</code>）、响应 body</td></tr>
    </tbody>
  </table></div>
  <ul>
    <li>两个开关互相独立，可以任意组合。都关闭时，<code>mask()</code> 原样返回传入的对象。</li>
    <li>没有脱敏的一侧逐字节保留，它的 <code>Content-Length</code> 也不变。</li>
    <li>只有 <code>mask(HttpTraffic)</code> 读这两个开关。<code>maskUrl</code>、<code>maskHeader</code>、<code>maskBody</code>、<code>maskText</code> 等方法总是脱敏。</li>
    <li>用 <code>isMaskRequest()</code>、<code>isMaskResponse()</code> 可以查看一个实例的设置。</li>
  </ul>

  <h3>匹配顺序</h3>
  <ol>
    <li><code>exclude(...)</code> 排除规则</li>
    <li><code>field(...)</code> 规则，按添加的顺序</li>
    <li>内置键规则（<code>useDefaultRules(false)</code> 可以关闭）</li>
    <li>内容识别</li>
  </ol>
  <p>第一条命中的规则生效。规则命中对象或数组时，作用于它下面所有的值；排除规则命中对象时，它下面的值都不脱敏，也不做内容识别。</p>

  <h3>字段名和路径的写法</h3>
  <div class="scroll"><table class="stack">
    <thead><tr><th>写法</th><th>含义</th></tr></thead>
    <tbody>
      <tr><td class="k"><code>idCard</code></td><td>字段名。比较时忽略大小写，并去掉 <code>_</code>、<code>-</code> 和空格，所以 <code>idCard</code>、<code>id_card</code>、<code>ID-CARD</code> 都能命中。</td></tr>
      <tr><td class="k"><code>user.phone</code></td><td>任意深度下，<code>user</code> 对象里的 <code>phone</code></td></tr>
      <tr><td class="k"><code>$.data.user.phone</code></td><td>同上，但 <code>data</code> 必须在根上</td></tr>
      <tr><td class="k"><code>$.data.*.phone</code></td><td><code>*</code> 匹配一层</td></tr>
      <tr><td class="k"><code>order.**.phone</code></td><td><code>**</code> 匹配任意层，也可以是 0 层</td></tr>
      <tr><td class="k"><code>$.data.list[*].mobile</code></td><td>数组下标被忽略，等同于 <code>$.data.list.mobile</code></td></tr>
      <tr><td class="k"><code>KeyMatcher.contains("token")</code></td><td>字段名包含 token</td></tr>
      <tr><td class="k"><code>KeyMatcher.endsWith("Phone")</code></td><td>字段名以 phone 结尾</td></tr>
      <tr><td class="k"><code>KeyMatcher.regex("ext_\\d+")</code></td><td>原始字段名完全匹配正则，不做大小写和符号的处理</td></tr>
      <tr><td class="k"><code>KeyMatcher.name("a.b")</code></td><td>字段名本身带 <code>.</code> 时使用。直接写 <code>"a.b"</code> 会被当作路径。</td></tr>
    </tbody>
  </table></div>
  <p>以下都算“字段名”：JSON 的键；XML 的元素名和属性名（去掉命名空间前缀）；查询参数名和表单参数名；multipart 的字段名；Cookie 名；Header 名。</p>

  <h3>内容识别</h3>
  <div class="scroll"><table class="stack">
    <thead><tr><th>类型</th><th>默认</th><th>识别方式</th><th>默认策略</th></tr></thead>
    <tbody>
      <tr><td class="k"><code>ID_CARD</code></td><td>开</td><td>18 位身份证号，校验出生日期格式和 GB 11643 校验位</td><td><code>idCard()</code></td></tr>
      <tr><td class="k"><code>BANK_CARD</code></td><td>开</td><td>2–6 开头的 15–19 位数字，并通过 Luhn 校验。毫秒时间戳以 1 开头，不会被误识别。</td><td><code>bankCard()</code></td></tr>
      <tr><td class="k"><code>PHONE</code></td><td>开</td><td>1[3-9] 开头的 11 位手机号，可以带 <code>+86</code>、<code>0086</code>、<code>86</code> 前缀</td><td><code>phone()</code></td></tr>
      <tr><td class="k"><code>EMAIL</code></td><td>开</td><td>邮箱地址</td><td><code>email()</code></td></tr>
      <tr><td class="k"><code>JWT</code></td><td>开</td><td><code>eyJ</code> 开头的 JWT</td><td><code>token()</code></td></tr>
      <tr><td class="k"><code>IPV4</code></td><td>关</td><td>IPv4 地址。流量分析通常需要 IP，所以默认不脱敏。</td><td><code>ipv4()</code></td></tr>
    </tbody>
  </table></div>
  <ul>
    <li><code>enable(type)</code> 打开一类识别；<code>enable(type, strategy)</code> 同时改它的脱敏策略。</li>
    <li><code>disable(type)</code> 关闭一类识别。</li>
    <li><code>detect(name, regex, strategy)</code> 加自定义正则。每个匹配到的片段都用这个策略脱敏，自定义正则比内置识别先执行。</li>
    <li><code>detectValues(false)</code> 关闭全部内容识别，只按字段名脱敏。</li>
  </ul>

  <h3>其他配置</h3>
  <div class="scroll"><table class="stack">
    <thead><tr><th>方法</th><th>默认值</th><th>说明</th></tr></thead>
    <tbody>
      <tr><td class="k"><code>useDefaultRules(boolean)</code></td><td>true</td><td>是否启用<a href="#defaults">内置键规则</a></td></tr>
      <tr><td class="k"><code>detectValues(boolean)</code></td><td>true</td><td>是否启用内容识别</td></tr>
      <tr><td class="k"><code>maskAllCookieValues(boolean)</code></td><td>false</td><td>true 时所有 Cookie 的值都脱敏；默认只脱敏命中规则的 Cookie</td></tr>
      <tr><td class="k"><code>maxNestedDepth(int)</code></td><td>3</td><td>字符串值里嵌套的 JSON/XML 最多解析几层，0 表示不解析</td></tr>
      <tr><td class="k"><code>maxDecompressedBytes(int)</code></td><td>32 MiB</td><td>解压后超过这个大小的 body 不处理，原样返回</td></tr>
    </tbody>
  </table></div>
</section>

<section id="strategies">
  <h2>脱敏策略</h2>
  <p>策略在 <code>MaskStrategies</code> 里。长度按 Unicode 码点计算，中文和 emoji 不会被截成半个字符。</p>
  <div class="scroll"><table class="stack">
    <thead><tr><th>策略</th><th>效果</th></tr></thead>
    <tbody>
      <tr><td class="k"><code>phone()</code></td><td><code>13812345678</code> → <code>138****5678</code>，<code>010-12345678</code> → <code>010-****5678</code></td></tr>
      <tr><td class="k"><code>idCard()</code></td><td><code>110101199003071233</code> → <code>110***********1233</code></td></tr>
      <tr><td class="k"><code>bankCard()</code></td><td><code>6222021234567890128</code> → <code>622202*********0128</code>（前 6 位，后 4 位）</td></tr>
      <tr><td class="k"><code>email()</code></td><td><code>zhangsan@example.com</code> → <code>z***@example.com</code></td></tr>
      <tr><td class="k"><code>name()</code></td><td><code>张三丰</code> → <code>张**</code></td></tr>
      <tr><td class="k"><code>address()</code></td><td><code>北京市朝阳区建国路88号</code> → <code>北京市朝阳区******</code></td></tr>
      <tr><td class="k"><code>token()</code></td><td>20 个字符及以上：<code>eyJhbGci…THsR8U</code> → <code>eyJh****sR8U</code>；更短的值：<code>******</code></td></tr>
      <tr><td class="k"><code>ipv4()</code></td><td><code>192.168.10.23</code> → <code>192.168.*.*</code></td></tr>
      <tr><td class="k"><code>fixed()</code></td><td>整体替换为 <code>******</code>，不暴露长度，适合密码</td></tr>
      <tr><td class="k"><code>fixed(text)</code></td><td>整体替换为指定文本，例如 <code>[已脱敏]</code></td></tr>
      <tr><td class="k"><code>full()</code></td><td>每个字符换成 <code>*</code>，保留长度</td></tr>
      <tr><td class="k"><code>keep(prefix, suffix)</code></td><td>保留前 prefix 个和后 suffix 个字符，值太短时全部遮盖。<code>keep(p, s, '#')</code> 可以换遮盖字符。</td></tr>
      <tr><td class="k"><code>hash(salt)</code></td><td><code>sha256:…</code>。相同输入得到相同结果，可以用来做关联分析。<code>hash(salt, n)</code> 只保留前 n 个十六进制字符。</td></tr>
    </tbody>
  </table></div>
  <p><code>MaskStrategy</code> 是函数式接口，也可以直接写 lambda：<code>.field("vin", v -&gt; "***" + v.substring(v.length() - 6))</code>。策略抛出异常时，结果是 <code>******</code>，原值不会泄露。</p>
</section>

<section id="behavior">
  <h2>各部分的处理方式</h2>
  <div class="scroll"><table class="stack">
    <thead><tr><th>位置</th><th>处理</th></tr></thead>
    <tbody>
      <tr><td class="k">URL</td><td><code>user:password@</code> 里的密码；路径段做内容识别；<code>;jsessionid=</code> 等矩阵参数；查询参数按键规则；<code>#access_token=…</code> 片段</td></tr>
      <tr><td class="k"><code>Authorization</code>、<code>Proxy-Authorization</code></td><td>保留认证方案（<code>Bearer</code>、<code>Basic</code> 等），凭证脱敏</td></tr>
      <tr><td class="k"><code>Cookie</code>、<code>Set-Cookie</code></td><td>每个 Cookie 按名字匹配规则；<code>Set-Cookie</code> 的属性（Path、Expires 等）不变；引号保留</td></tr>
      <tr><td class="k"><code>Referer</code>、<code>Location</code></td><td>按 URL 处理</td></tr>
      <tr><td class="k">其他 Header</td><td>Header 名按键规则匹配，值做内容识别</td></tr>
      <tr><td class="k">JSON</td><td>流式改写，只改敏感值。规则命中对象或数组时作用于所有子值。字符串里嵌套的 JSON/XML 会继续解析。支持被截断的数据和 NDJSON。</td></tr>
      <tr><td class="k">XML、SOAP</td><td>元素文本、属性值、CDATA。注释和 DOCTYPE 原样保留。不解析外部实体，不存在 XXE 风险。</td></tr>
      <tr><td class="k">表单</td><td>先 URL 解码，脱敏后按原字符集重新编码</td></tr>
      <tr><td class="k">multipart</td><td>按字节处理：文件等二进制部分逐字节保留；文本部分（包括 <code>text/csv</code>、JSON 文件）按各自的 Content-Type 处理</td></tr>
      <tr><td class="k"><code>text/*</code>、JS 等</td><td>内容识别；内容像 JSON 时按 JSON 处理</td></tr>
      <tr><td class="k">没有 Content-Type</td><td>从内容判断：JSON、XML、表单或文本；二进制不处理</td></tr>
      <tr><td class="k">图片、<code>octet-stream</code>、protobuf 等</td><td>不处理，原样返回</td></tr>
    </tbody>
  </table></div>
  <ul>
    <li><b>字符集</b>：优先用 Content-Type 里的 charset。没有声明时，依次尝试 UTF-8 和 GB18030。末尾被截断的半个 UTF-8 字符原样保留。</li>
    <li><b>压缩</b>：支持 gzip 和 deflate。被截断的 gzip 数据会尽量读出已有的部分。</li>
    <li><b>请求和响应</b>：上表是打开对应开关时的处理方式。<code>mask()</code> 默认只处理响应，URL、请求头和请求 body 要 <code>maskRequest(true)</code> 才处理，见<a href="#switches">请求和响应开关</a>。</li>
    <li><b>Content-Length</b>：<code>mask()</code> 在 body 改变后更新这个头。</li>
    <li><b>原对象</b>：<code>mask()</code> 返回新对象，传入的 <code>HttpTraffic</code> 不变。</li>
    <li><b>没有变化时</b>：<code>maskBody(byte[] …)</code> 返回同一个数组，<code>maskBody(String …)</code> 返回同一个字符串。</li>
  </ul>
</section>

<section id="defaults">
  <h2>内置键规则</h2>
  <p>字段名先转小写，并去掉 <code>_ - .</code> 和空格，再与下表比较。完整列表见源码 <code>DefaultRules.java</code>。</p>
  <div class="scroll"><table class="stack">
    <thead><tr><th>类别</th><th>策略</th><th>字段名（部分）</th></tr></thead>
    <tbody>
      <tr><td class="k">密码</td><td><code>fixed()</code></td><td>包含 <code>password</code> <code>passwd</code> <code>secret</code> <code>privatekey</code> <code>credential</code> <code>密码</code>；等于 <code>pwd</code> <code>pin</code> <code>cvv</code> <code>otp</code> <code>smscode</code> <code>captcha</code> <code>验证码</code> 等</td></tr>
      <tr><td class="k">令牌</td><td><code>token()</code></td><td>包含 <code>token</code> <code>apikey</code> <code>accesskey</code> <code>session</code> <code>authorization</code>；等于 <code>sid</code> <code>phpsessid</code> <code>ticket</code> <code>jwt</code> <code>appkey</code> 等</td></tr>
      <tr><td class="k">身份证</td><td><code>idCard()</code></td><td><code>idNo</code> <code>sfz</code> <code>ssn</code> <code>passport</code> <code>身份证号</code>；以 <code>idcard</code> <code>certno</code> <code>identityno</code> <code>passportno</code> <code>sfzh</code> 等结尾</td></tr>
      <tr><td class="k">银行卡</td><td><code>bankCard()</code></td><td><code>银行卡号</code> <code>卡号</code>；以 <code>bankcard</code> <code>cardno</code> <code>cardnumber</code> <code>acctno</code> <code>accountno</code> <code>creditcard</code> 等结尾</td></tr>
      <tr><td class="k">邮箱</td><td><code>email()</code></td><td><code>mail</code> <code>邮箱</code>；以 <code>email</code> 结尾</td></tr>
      <tr><td class="k">电话</td><td><code>phone()</code></td><td><code>tel</code> <code>telno</code> <code>手机号</code> <code>电话</code> <code>联系电话</code>；以 <code>phone</code> <code>mobile</code> <code>phoneno</code> <code>telephone</code> 等结尾</td></tr>
      <tr><td class="k">姓名</td><td><code>name()</code></td><td><code>xm</code> <code>linkman</code> <code>consignee</code> <code>firstname</code> <code>lastname</code> <code>姓名</code> <code>联系人</code> <code>收货人</code>；以 <code>realname</code> <code>fullname</code> <code>custname</code> <code>customername</code> <code>holdername</code> 等结尾。<b>不包含单独的 <code>name</code>。</b></td></tr>
      <tr><td class="k">地址</td><td><code>address()</code></td><td><code>address</code> <code>addr</code> <code>地址</code> <code>详细地址</code> <code>收货地址</code>；以 <code>homeaddress</code> <code>detailaddress</code> <code>shippingaddress</code> 等结尾。<code>ipAddress</code>、<code>macAddress</code> 不算地址。</td></tr>
    </tbody>
  </table></div>
</section>

<section id="perf">
  <h2>性能与线程安全</h2>
  <ul>
    <li>一套规则建一个实例，所有线程共用。不要每次请求都调用 <code>build()</code>：它会编译规则和正则。</li>
    <li>单遍流式处理，不建对象树。在 Java 8 上，单线程处理 4.3 MB 的 JSON 约需 0.15 秒。</li>
    <li>body 会整个读进内存，gzip body 解压后再处理。</li>
  </ul>
  <h3>降低开销的方法</h3>
  <ul>
    <li>流量大时，在线程池里异步脱敏，不阻塞业务线程。</li>
    <li>在采集侧限制 body 大小，例如只保留前 1 MB。被截断的 JSON、XML 也能正常脱敏。</li>
    <li>只需要按字段名脱敏时，用 <code>detectValues(false)</code> 关闭内容识别。</li>
    <li>不需要解析字符串里嵌套的 JSON/XML 时，用 <code>maxNestedDepth(0)</code>。</li>
    <li>用 <code>maxDecompressedBytes</code> 限制解压后的大小，防止压缩炸弹。</li>
  </ul>
</section>

<section id="faq" class="faq">
  <h2>常见问题</h2>

  <h3>为什么请求没有被脱敏？</h3>
  <p><code>mask()</code> 默认只脱敏响应。用 <code>TrafficMasker.builder().maskRequest(true).build()</code> 打开请求脱敏，见<a href="#switches">请求和响应开关</a>。</p>

  <h3>为什么 <code>"name": "张三"</code> 没有被脱敏？</h3>
  <p>默认规则不包含单独的 <code>name</code>，因为它也常表示商品名、文件名。姓名、地址没有可靠的内容特征，只能靠字段名识别。用 <code>field("customer.name", MaskStrategies.name())</code> 补充规则。</p>

  <h3>订单号、流水号被当成银行卡号脱敏了，怎么办？</h3>
  <p>有些编号恰好能通过 Luhn 校验。用 <code>exclude("orderNo")</code> 排除这个字段。如果你们的数据里不会出现银行卡号，也可以用 <code>disable(SensitiveType.BANK_CARD)</code>。</p>

  <h3>为什么 JSON 里的数字变成了字符串？</h3>
  <p>脱敏后的值含有 <code>*</code>，不能再作为 JSON 数字，所以写成字符串：<code>"mobile":13812345678</code> 变为 <code>"mobile":"138****5678"</code>。下游如果按数字解析这个字段，需要注意。</p>

  <h3>哪些内容不会被脱敏？</h3>
  <ul>
    <li><code>br</code>、<code>zstd</code> 压缩的 body，以及解压后超过 <code>maxDecompressedBytes</code> 的 body。</li>
    <li>二进制格式：protobuf、gRPC、图片、<code>application/octet-stream</code>，以及 multipart 里的二进制文件（文本文件，例如 CSV、JSON，会被处理）。</li>
  </ul>
  <p>SDK 读不了这些内容，所以原样返回。如果这些数据也不能外泄，请在采集侧丢弃这类 body，或者只保存元数据。</p>

  <h3>怎么知道 body 有没有被改过？</h3>
  <p><code>maskBody(byte[] …)</code> 在没有改动时返回同一个数组，用 <code>==</code> 比较即可。</p>

  <h3>SDK 会抛异常吗？</h3>
  <ul>
    <li><code>mask</code> 和各个 <code>mask*</code> 方法对任何输入都不抛异常。要脱敏的值为 null 时返回 null。</li>
    <li>builder 的参数不合法时抛 <code>IllegalArgumentException</code>，例如参数为 null、<code>maxNestedDepth</code> 小于 0、路径为空（<code>"$"</code>）。这只会在启动时发生。</li>
    <li>自定义策略抛异常时，结果为 <code>******</code>，不会泄露原值。</li>
  </ul>

  <h3>被截断的 JSON 能处理吗？</h3>
  <p>能。被截断的最后一个字符串值脱敏后不会补上引号，保持截断的样子。</p>

  <h3>脱敏后能还原吗？</h3>
  <p>不能，脱敏不可逆。需要关联同一个人的多条记录时，用 <code>hash(salt)</code>：相同输入得到相同结果。盐值要保密，否则可以用穷举手机号的方式反推。</p>
</section>

<section id="checklist">
  <h2>上线前检查</h2>
  <ol>
    <li>确定是否要脱敏请求。默认不脱敏，请求里的 <code>Authorization</code>、<code>Cookie</code> 和登录密码会原样保留。</li>
    <li>用真实流量样本（覆盖主要接口）跑一遍 <code>mask()</code>，人工检查结果。</li>
    <li>检查业务特有的敏感字段，例如 <code>name</code>、客户编号、合同号，缺的用 <code>field(...)</code> 补上。</li>
    <li>检查误报：订单号、流水号等被误脱敏时，用 <code>exclude(...)</code> 排除。</li>
    <li>确认传入了 <code>Content-Type</code> 和 <code>Content-Encoding</code> 头。</li>
    <li>确定 br、zstd 和二进制 body 的处理方式：丢弃，或者只保存元数据。</li>
    <li>在目标流量下压测，确认 CPU 和延迟。必要时改为异步脱敏。</li>
    <li>确认进程里只建了一个 <code>TrafficMasker</code> 实例（每套规则一个）。</li>
  </ol>
</section>

<section id="api">
  <h2>API 速查</h2>
  <p>所有类都在 <code>ai.servicewall.trafficmask</code> 包里。</p>
  <h3><code>TrafficMasker</code></h3>
  <div class="scroll"><table class="stack">
    <thead><tr><th>方法</th><th>说明</th></tr></thead>
    <tbody>
      <tr><td class="k"><code>static defaults()</code></td><td>使用内置规则的共享实例</td></tr>
      <tr><td class="k"><code>static builder()</code></td><td>新建 builder</td></tr>
      <tr><td class="k"><code>mask(HttpTraffic)</code></td><td>按开关脱敏请求和响应（默认只脱敏响应），返回新对象</td></tr>
      <tr><td class="k"><code>isMaskRequest()</code> / <code>isMaskResponse()</code></td><td>查看两个开关的设置</td></tr>
      <tr><td class="k"><code>maskUrl(String)</code></td><td>完整 URL 或 <code>/path?query</code></td></tr>
      <tr><td class="k"><code>maskQueryString(String)</code></td><td>不带 <code>?</code> 的查询字符串</td></tr>
      <tr><td class="k"><code>maskHeader(name, value)</code></td><td>一个 Header 值</td></tr>
      <tr><td class="k"><code>maskHeaders(Map)</code></td><td>一组 Header，返回新 Map</td></tr>
      <tr><td class="k"><code>maskBody(String, contentType)</code></td><td>文本 body</td></tr>
      <tr><td class="k"><code>maskBody(byte[], contentType)</code></td><td>原始字节 body</td></tr>
      <tr><td class="k"><code>maskBody(byte[], contentType, contentEncoding)</code></td><td>可能被压缩的 body</td></tr>
      <tr><td class="k"><code>maskJson</code> / <code>maskXml</code> / <code>maskForm</code></td><td>指定格式的文本</td></tr>
      <tr><td class="k"><code>maskText(String)</code></td><td>自由文本，只做内容识别</td></tr>
      <tr><td class="k"><code>maskValue(fieldName, value)</code></td><td>一个字段的值：先按字段名，再按内容</td></tr>
    </tbody>
  </table></div>
  <h3><code>TrafficMasker.Builder</code></h3>
  <div class="scroll"><table class="stack">
    <thead><tr><th>方法</th><th>说明</th></tr></thead>
    <tbody>
      <tr><td class="k"><code>maskRequest(boolean)</code> / <code>maskResponse(boolean)</code></td><td><code>mask()</code> 是否脱敏请求（默认 false）、响应（默认 true）</td></tr>
      <tr><td class="k"><code>field(nameOrPath | KeyMatcher, MaskStrategy)</code></td><td>添加脱敏规则</td></tr>
      <tr><td class="k"><code>exclude(nameOrPath | KeyMatcher)</code></td><td>添加排除规则</td></tr>
      <tr><td class="k"><code>enable(SensitiveType[, MaskStrategy])</code></td><td>打开一类内容识别</td></tr>
      <tr><td class="k"><code>disable(SensitiveType)</code></td><td>关闭一类内容识别</td></tr>
      <tr><td class="k"><code>detect(name, regex | Pattern, MaskStrategy)</code></td><td>自定义内容识别</td></tr>
      <tr><td class="k"><code>useDefaultRules</code> / <code>detectValues</code> / <code>maskAllCookieValues</code> / <code>maxNestedDepth</code> / <code>maxDecompressedBytes</code></td><td>见<a href="#rules">其他配置</a></td></tr>
      <tr><td class="k"><code>build()</code></td><td>生成不可变的实例</td></tr>
    </tbody>
  </table></div>
  <h3><code>HttpTraffic</code></h3>
  <div class="scroll"><table class="stack">
    <thead><tr><th>方法</th><th>说明</th></tr></thead>
    <tbody>
      <tr><td class="k"><code>builder()</code> / <code>toBuilder()</code></td><td>新建，或基于已有对象修改</td></tr>
      <tr><td class="k"><code>method</code> / <code>url</code> / <code>status</code></td><td>请求方法、URL、响应状态码</td></tr>
      <tr><td class="k"><code>requestHeader(name, value)</code> / <code>responseHeader(name, value)</code></td><td>追加一个 Header 值，名字不区分大小写</td></tr>
      <tr><td class="k"><code>requestHeaders(Map)</code> / <code>responseHeaders(Map)</code></td><td>替换全部 Header，跳过 null 键</td></tr>
      <tr><td class="k"><code>requestBody(byte[] | String)</code> / <code>responseBody(byte[] | String)</code></td><td>String 按 Content-Type 的字符集编码，没有声明时用 UTF-8</td></tr>
      <tr><td class="k"><code>getXxx()</code> / <code>getRequestHeader(name)</code> / <code>getResponseHeader(name)</code></td><td>读取字段；Header 名不区分大小写</td></tr>
      <tr><td class="k"><code>getRequestBodyAsString()</code> / <code>getResponseBodyAsString()</code></td><td>按 Content-Type 的字符集解码，不解压</td></tr>
    </tbody>
  </table></div>
  <h3>其他类</h3>
  <div class="scroll"><table class="stack">
    <thead><tr><th>类</th><th>说明</th></tr></thead>
    <tbody>
      <tr><td class="k"><code>MaskStrategy</code></td><td>函数式接口 <code>String mask(String value)</code></td></tr>
      <tr><td class="k"><code>MaskStrategies</code></td><td>内置策略，见<a href="#strategies">脱敏策略</a></td></tr>
      <tr><td class="k"><code>KeyMatcher</code></td><td><code>name</code>、<code>contains</code>、<code>endsWith</code>、<code>regex</code>、<code>path</code>、<code>of</code></td></tr>
      <tr><td class="k"><code>SensitiveType</code></td><td><code>ID_CARD</code>、<code>BANK_CARD</code>、<code>PHONE</code>、<code>EMAIL</code>、<code>JWT</code>、<code>IPV4</code></td></tr>
    </tbody>
  </table></div>
</section>

</main>

<script>
{
  const samples = ['138****5678', '110***********1233', 'z***@example.com', '622202*********0128', 'Bearer eyJh****sR8U', '******'];
  document.getElementById('wm').innerHTML = Array.from({length: 72}, (_, i) => '<span>' + samples[i % samples.length] + '</span>').join('');
}
</script>
</body>
</html>

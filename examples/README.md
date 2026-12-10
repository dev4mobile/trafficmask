# trafficmask 示例

集成手册（`docs/trafficmask`）里的示例代码都在这里，可以直接编译运行。

| 文件 | 内容 |
| --- | --- |
| `PipelineExample.java`、`CapturedRecord.java` | 接入方式 A：采集管道 |
| `TrafficAuditFilter.java`、`MaskerConfig.java` | 接入方式 B：Spring MVC 过滤器（Spring Boot 2.x，javax.servlet） |
| `MaskingMessageConverter.java`、`logback.xml` | 接入方式 C：Logback 日志脱敏 |
| `Demo.java`、`Pretty.java` | 运行以上示例和手册里的其他例子，打印手册中引用的输出 |

运行（需要 JDK 8+ 和 Maven）：

```bash
cd ..  && mvn -q install            # 先把 SDK 装进本地仓库
cd examples && mvn -q compile exec:java
```

示例依赖 Spring 5.3、Spring Boot 2.7 和 Logback 1.2，只用来演示，不是 SDK 的依赖。

package demo;

import ai.servicewall.trafficmask.MaskStrategies;
import ai.servicewall.trafficmask.TrafficMasker;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MaskerConfig {

    /** 全局只建一个实例：它不可变、线程安全。 */
    @Bean
    public TrafficMasker trafficMasker() {
        return TrafficMasker.builder()
                .maskRequest(false)     // 请求不脱敏（默认值）
                .maskResponse(true)     // 响应脱敏（默认值）
                .field("$.data.customer.remark", MaskStrategies.fixed("[已脱敏]"))
                .exclude("traceId")
                .build();
    }

    @Bean
    public FilterRegistrationBean<TrafficAuditFilter> trafficAuditFilter(TrafficMasker masker) {
        FilterRegistrationBean<TrafficAuditFilter> reg = new FilterRegistrationBean<>(
                new TrafficAuditFilter(masker, traffic -> AuditLog.write(traffic)));
        reg.addUrlPatterns("/api/*");
        return reg;
    }
}

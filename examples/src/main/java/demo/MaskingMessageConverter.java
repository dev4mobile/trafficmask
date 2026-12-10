package demo;

import ch.qos.logback.classic.pattern.MessageConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ai.servicewall.trafficmask.TrafficMasker;

/** Logback：日志消息输出前做内容识别脱敏。 */
public class MaskingMessageConverter extends MessageConverter {

    private static final TrafficMasker MASKER = TrafficMasker.defaults();

    @Override
    public String convert(ILoggingEvent event) {
        return MASKER.maskText(super.convert(event));
    }
}

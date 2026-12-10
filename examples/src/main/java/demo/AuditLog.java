package demo;

import ai.servicewall.trafficmask.HttpTraffic;

/** 示例用的输出目标。 */
final class AuditLog {
    private AuditLog() {
    }

    static void write(HttpTraffic traffic) {
        System.out.println(traffic.getMethod() + " " + traffic.getUrl() + " -> " + traffic.getStatus());
        System.out.println(traffic.getRequestBodyAsString());
        System.out.println(traffic.getResponseBodyAsString());
    }
}

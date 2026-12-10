package demo;

import ai.servicewall.trafficmask.KeyMatcher;
import ai.servicewall.trafficmask.MaskStrategies;
import ai.servicewall.trafficmask.SensitiveType;
import ai.servicewall.trafficmask.TrafficMasker;

/** 自定义规则的示例。 */
public class Pretty {
    public static void main(String[] args) {
        TrafficMasker masker = TrafficMasker.builder()
                .field("customer.name", MaskStrategies.name())
                .field("bankInfo", MaskStrategies.full())
                .field("$.data.customer.remark", MaskStrategies.fixed("[已脱敏]"))
                .field("$.data.list[*].mobile", MaskStrategies.keep(3, 2))
                .field(KeyMatcher.endsWith("Phone"), MaskStrategies.phone())
                .field(KeyMatcher.regex("ext_\\d+"), MaskStrategies.hash("my-salt", 16))
                .field("vin", v -> v.length() > 6 ? "***" + v.substring(v.length() - 6) : "***")
                .exclude("orderNo")
                .enable(SensitiveType.IPV4)
                .detect("employeeId", "EMP\\d{6}", MaskStrategies.keep(3, 0))
                .build();
        String in = "{\"data\": {\n"
                + "  \"orderNo\": \"6222021234567890128\",\n"
                + "  \"bankInfo\": {\"bank\": \"ICBC\", \"branch\": \"Chaoyang\"},\n"
                + "  \"customer\": {\"name\": \"张三\", \"remark\": \"VIP 客户\", \"homePhone\": \"010-12345678\"},\n"
                + "  \"list\": [{\"mobile\": \"13812345678\"}, {\"mobile\": \"13987654321\"}],\n"
                + "  \"ext_1\": \"abc\",\n"
                + "  \"vin\": \"LSVAU2180N2183294\",\n"
                + "  \"note\": \"操作人 EMP123456，来源 192.168.10.23\"\n"
                + "}}";
        System.out.println(masker.maskJson(in));
        System.out.println("-----");
        System.out.println(TrafficMasker.defaults().maskXml("<user idCard=\"110101199003071233\"><tel>13812345678</tel></user>"));
        System.out.println(TrafficMasker.defaults().maskJson("{\"orderNo\":\"6222021234567890128\"}"));
        System.out.println(TrafficMasker.builder().exclude("orderNo").build().maskJson("{\"orderNo\":\"6222021234567890128\"}"));
    }
}

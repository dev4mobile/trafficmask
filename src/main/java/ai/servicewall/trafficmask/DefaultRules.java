package ai.servicewall.trafficmask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Built-in key rules. Keys are compared in normalized form (see {@link KeyMatcher}). */
final class DefaultRules {

    private DefaultRules() {
    }

    static List<RuleSet.Rule> create() {
        List<RuleSet.Rule> r = new ArrayList<>();

        MaskStrategy secret = MaskStrategies.fixed();
        contains(r, secret, "password", "passwd", "secret", "privatekey", "credential", "密码");
        names(r, secret, "pwd", "pass", "passcode", "pin", "cvv", "cvv2", "cvc", "cvn", "securitycode",
                "otp", "smscode", "verifycode", "verificationcode", "captcha", "验证码");

        MaskStrategy token = MaskStrategies.token();
        contains(r, token, "token", "apikey", "accesskey", "session", "authorization");
        names(r, token, "sid", "sessid", "phpsessid", "connectsid", "jwt", "auth", "appkey", "ticket",
                "serviceticket", "令牌");

        MaskStrategy idCard = MaskStrategies.idCard();
        names(r, idCard, "idno", "idnum", "idnumber", "identity", "sfz", "ssn", "passport",
                "身份证", "身份证号", "身份证号码", "证件号", "证件号码");
        endsWith(r, idCard, "idcard", "idcardno", "idcardnum", "idcardnumber", "certno", "certnum",
                "certificateno", "certificatenum", "certificatenumber", "identityno", "identitynum",
                "identitynumber", "identitycard", "passportno", "passportnumber", "citizenid", "nationalid",
                "sfzh", "sfzhm");

        MaskStrategy bankCard = MaskStrategies.bankCard();
        names(r, bankCard, "银行卡", "银行卡号", "卡号");
        endsWith(r, bankCard, "bankcard", "bankcardno", "bankcardnum", "bankcardnumber", "cardno",
                "cardnum", "cardnumber", "bankaccount", "bankaccountno", "acctno", "accountno",
                "creditcard", "debitcard");

        MaskStrategy email = MaskStrategies.email();
        names(r, email, "mail", "邮箱", "电子邮箱");
        endsWith(r, email, "email", "emailaddress", "emailaddr");

        MaskStrategy phone = MaskStrategies.phone();
        names(r, phone, "tel", "telno", "telnum", "sjh", "sjhm", "手机", "手机号", "手机号码", "电话",
                "电话号码", "联系电话");
        endsWith(r, phone, "phone", "mobile", "phoneno", "mobileno", "phonenum", "mobilenum",
                "phonenumber", "mobilenumber", "telephone", "telephoneno", "telephonenumber");

        MaskStrategy name = MaskStrategies.name();
        names(r, name, "xm", "xingming", "linkman", "consignee", "firstname", "lastname", "surname",
                "givenname", "姓名", "真实姓名", "联系人", "收货人");
        endsWith(r, name, "realname", "fullname", "truename", "custname", "customername", "holdername",
                "contactname", "receivername", "patientname", "personname");

        MaskStrategy address = MaskStrategies.address();
        names(r, address, "address", "addr", "street", "地址", "详细地址", "住址", "家庭住址", "收货地址");
        endsWith(r, address, "homeaddress", "homeaddr", "contactaddress", "contactaddr", "detailaddress",
                "detailaddr", "fulladdress", "addressdetail", "addressline", "receiveraddress",
                "shippingaddress", "deliveryaddress", "residenceaddress", "liveaddress", "workaddress",
                "companyaddress", "postaladdress", "mailingaddress");

        return Collections.unmodifiableList(r);
    }

    private static void names(List<RuleSet.Rule> r, MaskStrategy s, String... keys) {
        FieldAction action = FieldAction.mask(s);
        for (String k : keys) {
            r.add(new RuleSet.Rule(KeyMatcher.name(k), action));
        }
    }

    private static void contains(List<RuleSet.Rule> r, MaskStrategy s, String... keys) {
        FieldAction action = FieldAction.mask(s);
        for (String k : keys) {
            r.add(new RuleSet.Rule(KeyMatcher.contains(k), action));
        }
    }

    private static void endsWith(List<RuleSet.Rule> r, MaskStrategy s, String... keys) {
        FieldAction action = FieldAction.mask(s);
        for (String k : keys) {
            r.add(new RuleSet.Rule(KeyMatcher.endsWith(k), action));
        }
    }
}

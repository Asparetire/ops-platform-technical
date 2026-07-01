package com.example.ops.aspect;

import java.util.regex.Pattern;

public final class SensitiveDataUtil {
    private SensitiveDataUtil() {}

    private static final Pattern PASSWORD = Pattern.compile("(\"(?:password|pwd|oldPassword|newPassword)\"\\s*:\\s*\")[^\"]*\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern TOKEN = Pattern.compile("(\"(?:token|authorization|accessToken|refreshToken)\"\\s*:\\s*\")[^\"]*\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern PHONE = Pattern.compile("(\"(?:phone|mobile|managerPhone)\"\\s*:\\s*\")(\\d{3})\\d{4}(\\d{4})\"");
    private static final Pattern IDCARD = Pattern.compile("(\"(?:idCard|idCardNo)\"\\s*:\\s*\")(\\d{4})\\d{10}(\\d{4})\"");

    public static String mask(String json) {
        if (json == null || json.isEmpty()) return json;
        String s = PASSWORD.matcher(json).replaceAll("$1******\"");
        s = TOKEN.matcher(s).replaceAll("$1******\"");
        s = PHONE.matcher(s).replaceAll("$1$2****$3\"");
        s = IDCARD.matcher(s).replaceAll("$1$2**********$3\"");
        return s;
    }
}

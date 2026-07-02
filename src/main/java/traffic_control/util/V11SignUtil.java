package traffic_control.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 华为云 V11-HMAC-SHA256 签名工具（纯 Java 实现，无外部依赖）
 */
public class V11SignUtil {

    private static final String ALGORITHM = "V11-HMAC-SHA256";
    private static final String SERVICE = "iotdm";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

    /**
     * 获取 UTC 时间戳
     */
    public static String getUtcTimestamp() {
        return ZonedDateTime.now(ZoneId.of("UTC")).format(TIME_FORMATTER);
    }

    /**
     * 生成 Authorization 头
     */
    public static String generateAuthorization(String ak, String sk, String region, String method,
                                               String url, String body, String timestamp) {
        try {
            // 解析 URL
            String host = getHost(url);
            String path = getPath(url);

            // 构建规范请求
            String canonicalUri = path;
            String canonicalQueryString = "";
            String canonicalHeaders = buildCanonicalHeaders(method, host, body, timestamp);
            String signedHeaders = "host;x-sdk-date";
            if ("PUT".equalsIgnoreCase(method) && body != null && !body.isEmpty()) {
                signedHeaders = "content-type;host;x-sdk-date";
            }
            String hashedPayload = sha256Hex(body == null ? "" : body);

            String canonicalRequest = method + "\n" +
                    canonicalUri + "\n" +
                    canonicalQueryString + "\n" +
                    canonicalHeaders + "\n" +
                    signedHeaders + "\n" +
                    hashedPayload;

            // 构建待签名字符串
            String date = timestamp.substring(0, 8);
            String credentialScope = date + "/" + region + "/" + SERVICE;
            String hashedCanonicalRequest = sha256Hex(canonicalRequest);

            String stringToSign = ALGORITHM + "\n" +
                    timestamp + "\n" +
                    credentialScope + "\n" +
                    hashedCanonicalRequest;

            // 计算签名
            byte[] signingKey = deriveSigningKey(sk, date, region);
            String signature = hmacSha256Hex(signingKey, stringToSign);

            // 组装 Authorization
            return ALGORITHM + " Credential=" + ak + "/" + credentialScope +
                    ", SignedHeaders=" + signedHeaders +
                    ", Signature=" + signature;

        } catch (Exception e) {
            throw new RuntimeException("签名生成失败: " + e.getMessage(), e);
        }
    }

    private static String buildCanonicalHeaders(String method, String host, String body, String timestamp) {
        StringBuilder sb = new StringBuilder();
        sb.append("host:").append(host).append("\n");
        if ("PUT".equalsIgnoreCase(method) && body != null && !body.isEmpty()) {
            sb.append("content-type:application/json").append("\n");
        }
        sb.append("x-sdk-date:").append(timestamp).append("\n");
        return sb.toString();
    }

    private static byte[] deriveSigningKey(String sk, String date, String region) throws Exception {
        byte[] kDate = hmacSha256(("V11" + sk).getBytes(StandardCharsets.UTF_8), date);
        byte[] kRegion = hmacSha256(kDate, region);
        byte[] kService = hmacSha256(kRegion, SERVICE);
        return hmacSha256(kService, "V11_request");
    }

    private static byte[] hmacSha256(byte[] key, String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec spec = new SecretKeySpec(key, "HmacSHA256");
        mac.init(spec);
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }

    private static String hmacSha256Hex(byte[] key, String data) throws Exception {
        return bytesToHex(hmacSha256(key, data));
    }

    private static String sha256Hex(String data) throws Exception {
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest(data.getBytes(StandardCharsets.UTF_8));
        return bytesToHex(digest);
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private static String getHost(String url) {
        try {
            java.net.URL u = new java.net.URL(url);
            return u.getHost();
        } catch (Exception e) {
            return url.split("/")[2];
        }
    }

    private static String getPath(String url) {
        try {
            java.net.URL u = new java.net.URL(url);
            String path = u.getPath();
            String query = u.getQuery();
            return path + (query != null ? "?" + query : "");
        } catch (Exception e) {
            return url.substring(url.indexOf('/', 8));
        }
    }
}
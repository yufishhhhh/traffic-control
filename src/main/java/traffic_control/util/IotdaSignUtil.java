package traffic_control.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 华为云 IoTDA V11-HMAC-SHA256 签名工具（严格遵循华为云官方规范）
 */
public class IotdaSignUtil {

    private static final String ALGORITHM = "V11-HMAC-SHA256";
    private static final String SERVICE_NAME = "iotdm";

    /**
     * GET 请求签名
     */
    public static String signGet(String ak, String sk, String region,
                                 String path, String host, String timestamp) {
        return sign(ak, sk, region, "GET", path, "", host, timestamp);
    }

    /**
     * PUT 请求签名
     */
    public static String signPut(String ak, String sk, String region,
                                 String path, String body, String host, String timestamp) {
        return sign(ak, sk, region, "PUT", path, body, host, timestamp);
    }

    /**
     * 核心签名方法
     */
    private static String sign(String ak, String sk, String region,
                               String method, String path, String body,
                               String host, String timestamp) {

        try {
            // 1. 构建 Canonical Request
            String canonicalUri = path;
            String canonicalQuery = ""; // 无 query 参数时为空

            // 构建 Canonical Headers（必须按字典序排序！）
            String signedHeaders;
            String canonicalHeaders;
            if ("PUT".equalsIgnoreCase(method) && body != null && !body.isEmpty()) {
                // PUT 请求必须包含 content-type
                signedHeaders = "content-type;host;x-sdk-date";
                canonicalHeaders = "content-type:application/json\n"
                        + "host:" + host + "\n"
                        + "x-sdk-date:" + timestamp + "\n";
            } else {
                // GET 请求只需要 host 和 x-sdk-date
                signedHeaders = "host;x-sdk-date";
                canonicalHeaders = "host:" + host + "\n"
                        + "x-sdk-date:" + timestamp + "\n";
            }

            // 计算 body 的 SHA256
            String hashedPayload = sha256Hex(body == null ? "" : body);

            String canonicalRequest = method + "\n"
                    + canonicalUri + "\n"
                    + canonicalQuery + "\n"
                    + canonicalHeaders + "\n"
                    + signedHeaders + "\n"
                    + hashedPayload;

            // 2. 构建 String to Sign
            String date = timestamp.substring(0, 8);
            String credentialScope = date + "/" + region + "/" + SERVICE_NAME;
            String hashedCanonicalRequest = sha256Hex(canonicalRequest);

            String stringToSign = ALGORITHM + "\n"
                    + timestamp + "\n"
                    + credentialScope + "\n"
                    + hashedCanonicalRequest;

            // 3. 计算签名
            byte[] signingKey = deriveSigningKey(sk, date, region);
            String signature = hmacSha256Hex(signingKey, stringToSign);

            // 4. 组装 Authorization
            return ALGORITHM + " "
                    + "Credential=" + ak + "/" + credentialScope + ", "
                    + "SignedHeaders=" + signedHeaders + ", "
                    + "Signature=" + signature;

        } catch (Exception e) {
            throw new RuntimeException("签名生成失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取当前 UTC 时间戳
     */
    public static String getUtcTimestamp() {
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("UTC"));
        return now.format(DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'"));
    }

    // ==================== 内部工具方法 ====================

    private static byte[] deriveSigningKey(String sk, String date, String region) throws Exception {
        // 注意：V11 签名在 SK 前加 "V11" 前缀
        byte[] kDate = hmacSha256(("V11" + sk).getBytes(StandardCharsets.UTF_8), date);
        byte[] kRegion = hmacSha256(kDate, region);
        byte[] kService = hmacSha256(kRegion, SERVICE_NAME);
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
}
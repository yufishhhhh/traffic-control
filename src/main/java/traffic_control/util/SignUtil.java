package traffic_control.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 华为云 AK/SK 签名工具 (SDK-HMAC-SHA256)
 */
public class SignUtil {

    private static final String ALGORITHM = "SDK-HMAC-SHA256";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

    public static String getUtcTimestamp() {
        return ZonedDateTime.now(ZoneId.of("UTC")).format(TIME_FORMATTER);
    }

    public static String sign(String ak, String sk, String method, String url,
                              Map<String, String> headers, String body) {
        try {
            java.net.URL u = new java.net.URL(url);
            String host = u.getHost();
            int port = u.getPort();
            if (port != -1 && port != 443 && port != 80) {
                host = host + ":" + port;
            }
            String path = u.getPath();
            String query = u.getQuery();
            String canonicalQuery = query == null ? "" : sortQuery(query);

            String timestamp = headers.getOrDefault("X-Sdk-Date", getUtcTimestamp());
            String date = timestamp.substring(0, 8);

            String contentSha256 = headers.getOrDefault("X-Sdk-Content-Sha256", "UNSIGNED-PAYLOAD");

            Map<String, String> signedHeadersMap = new TreeMap<>();
            signedHeadersMap.put("host", host);
            signedHeadersMap.put("x-sdk-date", timestamp);
            signedHeadersMap.put("x-sdk-content-sha256", contentSha256);
            if (headers.containsKey("Content-Type")) {
                signedHeadersMap.put("content-type", headers.get("Content-Type").toLowerCase());
            }

            StringBuilder canonicalHeaders = new StringBuilder();
            StringBuilder signedHeaders = new StringBuilder();
            for (Map.Entry<String, String> entry : signedHeadersMap.entrySet()) {
                canonicalHeaders.append(entry.getKey()).append(":").append(entry.getValue()).append("\n");
                if (signedHeaders.length() > 0) signedHeaders.append(";");
                signedHeaders.append(entry.getKey());
            }

            String canonicalRequest = method + "\n" +
                    path + "\n" +
                    canonicalQuery + "\n" +
                    canonicalHeaders + "\n" +
                    signedHeaders + "\n" +
                    contentSha256;

            String credentialScope = date;
            String hashedCanonicalRequest = sha256Hex(canonicalRequest);

            String stringToSign = ALGORITHM + "\n" +
                    timestamp + "\n" +
                    credentialScope + "\n" +
                    hashedCanonicalRequest;

            byte[] signingKey = hmacSha256(sk.getBytes(StandardCharsets.UTF_8), date);
            String signature = hmacSha256Hex(signingKey, stringToSign);

            return ALGORITHM + " Access=" + ak + "/" + credentialScope +
                    ", SignedHeaders=" + signedHeaders +
                    ", Signature=" + signature;

        } catch (Exception e) {
            throw new RuntimeException("签名生成失败: " + e.getMessage(), e);
        }
    }

    private static String sortQuery(String query) {
        String[] pairs = query.split("&");
        Arrays.sort(pairs);
        return String.join("&", pairs);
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

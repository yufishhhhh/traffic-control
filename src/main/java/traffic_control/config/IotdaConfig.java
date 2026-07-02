package traffic_control.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "iotda")
public class IotdaConfig {
    private String appHost;       // 应用接入地址
    private String projectId;     // 项目ID
    private String accessKey;     // AK
    private String secretKey;     // SK
    private String region;        // 区域
    private String deviceId;      // 设备ID
    private String serviceId;     // 服务ID
}
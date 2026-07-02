package traffic_control.config;

import com.huaweicloud.sdk.core.auth.AbstractCredentials;
import com.huaweicloud.sdk.core.auth.BasicCredentials;
import com.huaweicloud.sdk.core.region.Region;
import com.huaweicloud.sdk.iotda.v5.IoTDAClient;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class IotdaClientConfig {

    private final IotdaConfig config;

    @Bean
    public IoTDAClient iotdaClient() {
        BasicCredentials auth = new BasicCredentials()
                .withAk(config.getAccessKey())
                .withSk(config.getSecretKey())
                .withProjectId(config.getProjectId());

        return IoTDAClient.newBuilder()
                .withCredential(auth)
                .withRegion(new Region(config.getRegion(), config.getAppHost()))
                .build();
    }
}

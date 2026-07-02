package traffic_control.service;

import com.huaweicloud.sdk.core.exception.ServiceResponseException;
import com.huaweicloud.sdk.iotda.v5.IoTDAClient;
import com.huaweicloud.sdk.iotda.v5.model.*;
import traffic_control.config.IotdaConfig;
import traffic_control.entity.TrafficRecord;
import traffic_control.repository.TrafficRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import traffic_control.entity.TrafficDTO;
import traffic_control.entity.CarCountDTO;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class IotdaService {

    private final IotdaConfig config;
    private final IoTDAClient client;
    private final TrafficRecordRepository recordRepository;

    /**
     * 查询设备属性（设备影子）
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getDeviceProperties() {
        try {
            ShowDeviceShadowRequest request = new ShowDeviceShadowRequest()
                    .withDeviceId(config.getDeviceId());

            ShowDeviceShadowResponse response = client.showDeviceShadow(request);

            Map<String, Object> result = new HashMap<>();
            if (response.getShadow() != null) {
                for (DeviceShadowData shadow : response.getShadow()) {
                    if (config.getServiceId().equals(shadow.getServiceId())
                            && shadow.getDesired() != null
                            && shadow.getDesired().getProperties() != null) {
                        Object props = shadow.getDesired().getProperties();
                        if (props instanceof Map) {
                            result.putAll((Map<String, Object>) props);
                        }
                    }
                }
            }
            log.info("查询设备属性成功: {}", result);
            return result;

        } catch (ServiceResponseException e) {
            log.error("查询设备属性失败，错误码: {}, 错误信息: {}", e.getErrorCode(), e.getErrorMsg());
            return null;
        } catch (Exception e) {
            log.error("查询设备属性异常: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 下发设备属性（更新设备影子 desired）
     */
    public boolean setDeviceProperties(int led1, int led2, int led3, int led4) {
        try {
            Map<String, Object> desired = new HashMap<>();
            desired.put("led1", led1);
            desired.put("led2", led2);
            desired.put("led3", led3);
            desired.put("led4", led4);

            UpdateDesired updateDesired = new UpdateDesired()
                    .withServiceId(config.getServiceId())
                    .withDesired(desired);

            UpdateDesireds body = new UpdateDesireds()
                    .withShadow(Collections.singletonList(updateDesired));

            UpdateDeviceShadowDesiredDataRequest request = new UpdateDeviceShadowDesiredDataRequest()
                    .withDeviceId(config.getDeviceId())
                    .withBody(body);

            UpdateDeviceShadowDesiredDataResponse response = client.updateDeviceShadowDesiredData(request);

            log.info("下发设备属性成功: led1={}, led2={}, led3={}, led4={}", led1, led2, led3, led4);
            //saveTrafficRecord(led1, led2, led3, led4);
            return true;

        } catch (ServiceResponseException e) {
            log.error("下发设备属性失败，错误码: {}, 错误信息: {}", e.getErrorCode(), e.getErrorMsg());
            return false;
        } catch (Exception e) {
            log.error("下发设备属性异常: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 保存交通记录（包含灯色 + 车流量）
     */
    /**
     * 保存交通记录（包含灯色 + 车流量）
     */
    public void saveTrafficRecord(TrafficDTO trafficDTO) {
        TrafficRecord record = new TrafficRecord();

        // 1. 保存灯色
        record.setNorth(trafficDTO.getNorth());
        record.setSouth(trafficDTO.getSouth());
        record.setEast(trafficDTO.getEast());
        record.setWest(trafficDTO.getWest());

        // 2. 保存车流量（从 carCount 中取）
        CarCountDTO carCount = trafficDTO.getCarCount();
        if (carCount != null) {
            record.setNorthCount(carCount.getNorth());
            record.setSouthCount(carCount.getSouth());
            record.setEastCount(carCount.getEast());
            record.setWestCount(carCount.getWest());
        }

        // 3. 公共字段
        record.setDuration(30);
        record.setCreateTime(LocalDateTime.now());

        recordRepository.save(record);
        log.info("交通记录已保存到数据库: 灯色={}/{}/{}/{}, 车流={}/{}/{}/{}",
                trafficDTO.getNorth(), trafficDTO.getSouth(),
                trafficDTO.getEast(), trafficDTO.getWest(),
                carCount != null ? carCount.getNorth() : 0,
                carCount != null ? carCount.getSouth() : 0,
                carCount != null ? carCount.getEast() : 0,
                carCount != null ? carCount.getWest() : 0
        );
    }


    private String parseLightStatus(int value) {
        return switch (value) {
            case 1 -> "GREEN";
            case 2 -> "YELLOW";
            default -> "RED";
        };
    }

    /**
     * 获取设备灯色状态（供B同学调用）
     * 返回格式：{"north":"GREEN", "south":"RED", ...}
     */
    public Map<String, String> getDeviceStatus() {
        Map<String, Object> properties = getDeviceProperties();
        if (properties == null) {
            // 设备不在线或查询失败，返回全红默认值
            return Map.of(
                    "north", "RED",
                    "south", "RED",
                    "east", "RED",
                    "west", "RED"
            );
        }
        Map<String, String> statusMap = new HashMap<>();
        // 安全取值，转换为 int
        int led1 = properties.get("led1") instanceof Integer ? (Integer) properties.get("led1") : 0;
        int led2 = properties.get("led2") instanceof Integer ? (Integer) properties.get("led2") : 0;
        int led3 = properties.get("led3") instanceof Integer ? (Integer) properties.get("led3") : 0;
        int led4 = properties.get("led4") instanceof Integer ? (Integer) properties.get("led4") : 0;

        statusMap.put("north", led1 == 1 ? "GREEN" : "RED");
        statusMap.put("south", led2 == 1 ? "GREEN" : "RED");
        statusMap.put("east",  led3 == 1 ? "GREEN" : "RED");
        statusMap.put("west",  led4 == 1 ? "GREEN" : "RED");
        return statusMap;
    }
}

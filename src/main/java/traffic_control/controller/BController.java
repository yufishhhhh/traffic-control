package traffic_control.controller;

import traffic_control.entity.TrafficDTO;
import traffic_control.entity.TrafficRecord;
import traffic_control.repository.TrafficRecordRepository;
import traffic_control.service.IotdaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BController {

    private final IotdaService iotdaService;
    private final TrafficRecordRepository recordRepository;  // 需要注入

    @GetMapping("/device/status")
    public Map<String, String> getDeviceStatus() {
        return iotdaService.getDeviceStatus();
    }

    @GetMapping("/traffic/update")
    public Map<String, Object> getTrafficUpdate() {
        Map<String, String> status = iotdaService.getDeviceStatus();
        return Map.of(
                "code", 200,
                "message", "GET request success",
                "data", status
        );
    }

    @PostMapping("/traffic/update")
    public Map<String, Object> receiveTrafficUpdate(@RequestBody TrafficDTO lightStatus) {
        log.info("收到B同学转发的灯色数据: {}", lightStatus);
        iotdaService.saveTrafficRecord(lightStatus);
        Integer carNorth = lightStatus.getCarCount() != null ? lightStatus.getCarCount().getNorth() : 0;
        log.info("北向车流量: {}", carNorth);
        return Map.of(
                "code", 200,
                "message", "received",
                "data", lightStatus
        );
    }

    /**
     * D同学调用：获取最新一条交通数据（含灯色+车流量）
     * GET /api/latest
     */
    @GetMapping("/latest")
    public Map<String, Object> getLatest() {
        try {
            TrafficRecord latest = recordRepository.findTopByOrderByCreateTimeDesc();

            if (latest == null) {
                return Map.of(
                        "code", 200,
                        "message", "success",
                        "data", Map.of(
                                "north", "RED",
                                "south", "RED",
                                "east", "RED",
                                "west", "RED",
                                "northCount", 0,
                                "southCount", 0,
                                "eastCount", 0,
                                "westCount", 0,
                                "duration", 30,
                                "createTime", LocalDateTime.now().toString()
                        )
                );
            }

            Map<String, Object> data = new HashMap<>();
            data.put("north", latest.getNorth());
            data.put("south", latest.getSouth());
            data.put("east", latest.getEast());
            data.put("west", latest.getWest());
            data.put("northCount", latest.getNorthCount());
            data.put("southCount", latest.getSouthCount());
            data.put("eastCount", latest.getEastCount());
            data.put("westCount", latest.getWestCount());
            data.put("duration", latest.getDuration());
            data.put("createTime", latest.getCreateTime() != null ? latest.getCreateTime().toString() : null);

            return Map.of(
                    "code", 200,
                    "message", "success",
                    "data", data
            );

        } catch (Exception e) {
            log.error("获取最新数据失败: {}", e.getMessage());
            return Map.of(
                    "code", 500,
                    "message", "error: " + e.getMessage()
            );
        }
    }
}
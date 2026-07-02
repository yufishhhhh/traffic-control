package traffic_control.controller;

import traffic_control.service.IotdaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/test")
@RequiredArgsConstructor
public class TestController {

    private final IotdaService iotdaService;

    @GetMapping("/query")
    public Map<String, Object> query() {
        return iotdaService.getDeviceProperties();
    }

    @GetMapping("/set")
    public String set() {
        boolean success = iotdaService.setDeviceProperties(1, 0, 0, 0); // 北向绿灯，其他红灯
        return success ? "下发成功" : "下发失败";
    }
}

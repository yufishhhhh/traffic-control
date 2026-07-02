package traffic_control.entity;

import lombok.Data;

@Data
public class TrafficDTO {
    private String north;
    private String south;
    private String east;
    private String west;
    private CarCountDTO carCount;
}
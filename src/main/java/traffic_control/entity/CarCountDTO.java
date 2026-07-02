package traffic_control.entity;

import lombok.Data;

@Data
public class CarCountDTO {
    private Integer north;
    private Integer south;
    private Integer east;
    private Integer west;
}
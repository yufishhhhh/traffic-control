package traffic_control.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "traffic_record")
public class TrafficRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ===== 灯色状态 =====
    @Column(name = "north", length = 10)
    private String north;

    @Column(name = "south", length = 10)
    private String south;

    @Column(name = "east", length = 10)
    private String east;

    @Column(name = "west", length = 10)
    private String west;

    // ===== 车流量统计（新增） =====
    @Column(name = "north_count")
    private Integer northCount;

    @Column(name = "south_count")
    private Integer southCount;

    @Column(name = "east_count")
    private Integer eastCount;

    @Column(name = "west_count")
    private Integer westCount;

    // ===== 公共字段 =====
    @Column(name = "duration")
    private Integer duration;

    @Column(name = "create_time")
    private LocalDateTime createTime;
}
package traffic_control.repository;

import traffic_control.entity.TrafficRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TrafficRecordRepository extends JpaRepository<TrafficRecord, Long> {

    // 查询最新一条记录（按创建时间倒序）
    TrafficRecord findTopByOrderByCreateTimeDesc();

}
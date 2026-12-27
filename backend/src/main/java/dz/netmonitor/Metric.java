package dz.netmonitor;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="metrics",indexes=@Index(name="ix_metric_device_time",columnList="deviceId,recordedAt"))
public class Metric {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public Long deviceId;
 public Instant recordedAt;
 public String status;
 public Double cpu,memory,traffic,latency;
}

package dz.netmonitor;
import jakarta.persistence.*;
@Entity @Table(name="devices",uniqueConstraints=@UniqueConstraint(columnNames="ip"))
public class Device {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public String name;
 @Column(nullable=false) public String ip;
 @Column(nullable=false) public String type;
 @Column(nullable=false) public String site;
 public boolean enabled=true;
 public String status="UNKNOWN";
 public Double cpu,memory,traffic,latency;
 public java.time.Instant lastSeen;
}

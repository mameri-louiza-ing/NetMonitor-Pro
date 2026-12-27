package dz.netmonitor;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="incidents",indexes=@Index(name="ix_incident_device",columnList="deviceId,state"))
public class Incident {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public Long deviceId;
 public String deviceName,type,severity,state,message;
 public Instant openedAt,closedAt;
}

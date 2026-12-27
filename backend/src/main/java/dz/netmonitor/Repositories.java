package dz.netmonitor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;
interface DeviceRepo extends JpaRepository<Device,Long>{boolean existsByIp(String ip); Optional<Device> findByIp(String ip);}
interface MetricRepo extends JpaRepository<Metric,Long>{
 List<Metric> findByDeviceIdOrderByRecordedAtDesc(Long id,Pageable page);
 void deleteByDeviceId(Long id);
}
interface IncidentRepo extends JpaRepository<Incident,Long>{
 List<Incident> findAllByOrderByOpenedAtDesc();
 Optional<Incident> findFirstByDeviceIdAndTypeAndStateNot(Long id,String type,String state);
 List<Incident> findByDeviceIdAndStateNot(Long id,String state);
 void deleteByDeviceId(Long id);
}

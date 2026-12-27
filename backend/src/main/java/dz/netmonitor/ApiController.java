package dz.netmonitor;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;
@RestController @RequestMapping("/api")
public class ApiController {
 final DeviceRepo devices;final MetricRepo metrics; final IncidentRepo incidents;final MonitorService monitor;
 ApiController(DeviceRepo d,MetricRepo m,IncidentRepo i,MonitorService s){devices=d;metrics=m;incidents=i;monitor=s;}
 @GetMapping("/csrf") Map<String,String> csrf(CsrfToken token){return Map.of("token",token.getToken(),"header",token.getHeaderName());}
 @GetMapping("/session") Map<String,Object> session(Authentication a){return Map.of("username",a.getName(),"admin",a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_ADMIN")),"mode",monitor.mode);}
 @GetMapping("/devices") List<Device> list(){return devices.findAll().stream().sorted(Comparator.comparing(d->d.name)).toList();}
 @GetMapping("/incidents") List<Incident> incidents(){return incidents.findAllByOrderByOpenedAtDesc();}
 @GetMapping("/devices/{id}/metrics") List<Metric> history(@PathVariable Long id,@RequestParam(defaultValue="48") int limit){
  find(id);var l=new ArrayList<>(metrics.findByDeviceIdOrderByRecordedAtDesc(id,PageRequest.of(0,Math.max(1,Math.min(500,limit)))));Collections.reverse(l);return l;
 }
 @GetMapping("/summary") Map<String,Object> summary(){
  var ds=list();var is=incidents();Map<String,Object> m=new LinkedHashMap<>();
  m.put("mode",monitor.mode);m.put("total",ds.size());
  for(String s:List.of("UP","WARNING","DOWN","UNKNOWN"))m.put(s.toLowerCase(),ds.stream().filter(d->d.status.equals(s)&&d.enabled).count());
  m.put("disabled",ds.stream().filter(d->!d.enabled).count());m.put("openIncidents",is.stream().filter(i->!i.state.equals("RESOLVED")).count());
  m.put("avgLatency",ds.stream().filter(d->d.enabled&&d.latency!=null).mapToDouble(d->d.latency).average().orElse(0));return m;
 }
 record DeviceInput(@NotBlank @Size(max=80) String name,@NotBlank @Size(max=15) String ip,@NotBlank @Size(max=40) String type,@NotBlank @Size(max=80) String site,boolean enabled){}
 static void validate(DeviceInput x){
  if(!x.ip.matches("(\\d{1,3}\\.){3}\\d{1,3}")||Arrays.stream(x.ip.split("\\.")).anyMatch(v->Integer.parseInt(v)>255||!v.equals(Integer.toString(Integer.parseInt(v))))||!List.of("Routeur","Commutateur","Serveur","Point d’accès").contains(x.type))
   throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Adresse IPv4 canonique ou type invalide");
 }
 Device find(Long id){return devices.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Équipement introuvable"));}
 @PostMapping("/devices") @ResponseStatus(HttpStatus.CREATED) @Transactional public Device create(@Valid @RequestBody DeviceInput x){
  validate(x);if(devices.existsByIp(x.ip))throw new ResponseStatusException(HttpStatus.CONFLICT,"Adresse IP déjà utilisée");return save(new Device(),x);
 }
 @PutMapping("/devices/{id}") @Transactional public Device edit(@PathVariable Long id,@Valid @RequestBody DeviceInput x){
  validate(x);Device d=find(id);if(devices.findByIp(x.ip).filter(other->!other.id.equals(id)).isPresent())throw new ResponseStatusException(HttpStatus.CONFLICT,"Adresse IP déjà utilisée");
  if(!d.ip.equals(x.ip)){d.status="UNKNOWN";d.cpu=null;d.memory=null;d.traffic=null;d.latency=null;d.lastSeen=null;}
  return save(d,x);
 }
 Device save(Device d,DeviceInput x){d.name=x.name;d.ip=x.ip;d.type=x.type;d.site=x.site;d.enabled=x.enabled;return devices.save(d);}
 @DeleteMapping("/devices/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional public void delete(@PathVariable Long id){find(id);metrics.deleteByDeviceId(id);incidents.deleteByDeviceId(id);devices.deleteById(id);}
 @PostMapping("/collect") public Map<String,String> collect(){monitor.runNow();return Map.of("status","ok");}
 record StateInput(@NotBlank String state){}
 @PatchMapping("/incidents/{id}") @Transactional public Incident change(@PathVariable Long id,@Valid @RequestBody StateInput x){
  if(!List.of("ACK","RESOLVED").contains(x.state))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"État non valide");
  Incident i=incidents.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(i.state.equals("RESOLVED"))throw new ResponseStatusException(HttpStatus.CONFLICT,"Incident déjà clôturé");
  i.state=x.state;if(i.state.equals("RESOLVED"))i.closedAt=Instant.now();return incidents.save(i);
 }
 static String cell(Object v){String s=Objects.toString(v,"");if(s.matches("^[=+@\\-].*"))s="'"+s;return '"'+s.replace("\"","\"\"")+'"';}
 @GetMapping(value="/reports/incidents.csv",produces="text/csv;charset=UTF-8") public ResponseEntity<String> csv(){
  StringBuilder b=new StringBuilder("id;equipement;type;gravite;etat;detection;cloture\r\n");
  for(Incident i:incidents())b.append(String.join(";",List.of(cell(i.id),cell(i.deviceName),cell(i.type),cell(i.severity),cell(i.state),cell(i.openedAt),cell(i.closedAt)))).append("\r\n");
  return ResponseEntity.ok().header("Content-Disposition","attachment; filename=incidents.csv").body(b.toString());
 }
}

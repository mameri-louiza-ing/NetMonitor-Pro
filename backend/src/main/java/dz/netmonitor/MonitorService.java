package dz.netmonitor;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import java.time.*;
import java.util.*;
import java.net.*;
import org.snmp4j.*;
import org.snmp4j.mp.SnmpConstants;
import org.snmp4j.smi.*;
import org.snmp4j.transport.DefaultUdpTransportMapping;
@Service
public class MonitorService {
 final DeviceRepo devices; final MetricRepo metrics; final IncidentRepo incidents;
 final String mode,community; final Random random=new Random(42);
 MonitorService(DeviceRepo d,MetricRepo m,IncidentRepo i,@Value("${netmonitor.mode}") String mode,@Value("${netmonitor.snmp-community}") String community){
  devices=d; metrics=m; incidents=i; this.mode=mode; this.community=community;
  if(!Set.of("demo","real").contains(mode))throw new IllegalArgumentException("NETMONITOR_MODE doit être demo ou real");
 }
 boolean demo(){return mode.equals("demo");}
 @EventListener(ApplicationReadyEvent.class) @Transactional
 public void init(){
  if(!demo() || devices.count()>0)return;
  String[][] ds={{"RTR-ALGER-01","192.0.2.1","Routeur","Alger"},{"SW-ALGER-01","192.0.2.2","Commutateur","Alger"},{"SRV-ALGER-01","192.0.2.3","Serveur","Alger"},{"RTR-TIZI-01","192.0.2.4","Routeur","Tizi Ouzou"},{"SW-TIZI-01","192.0.2.5","Commutateur","Tizi Ouzou"},{"AP-TIZI-01","192.0.2.6","Point d’accès","Tizi Ouzou"},{"SRV-ORAN-01","192.0.2.7","Serveur","Oran"},{"AP-ORAN-01","192.0.2.8","Point d’accès","Oran"}};
  Instant now=Instant.now();
  for(String[] x:ds){
   Device d=new Device();d.name=x[0];d.ip=x[1];d.type=x[2];d.site=x[3];devices.save(d);
   for(int n=23;n>=0;n--){
    sample(d,now.minusSeconds(n*600L),false);
   }
   if(d.name.equals("SW-TIZI-01")){d.status="WARNING";d.cpu=89.;d.memory=83.;d.latency=116.;store(d,now);}
   else if(d.name.equals("AP-ORAN-01")){d.status="DOWN";d.cpu=null;d.memory=null;d.traffic=null;d.latency=null;store(d,now);}
   assess(d);
  }
 }
 @Scheduled(fixedDelayString="${netmonitor.interval}",initialDelayString="${netmonitor.interval}") @Transactional
 public void collect(){for(Device d:devices.findAll()) if(d.enabled)sample(d,Instant.now(),true);}
 void sample(Device d,Instant now,boolean alerts){
  if(demo()){
   if(d.name.equals("AP-ORAN-01")){d.status="DOWN";d.cpu=null;d.memory=null;d.traffic=null;d.latency=null;}
   else {
    boolean warn=d.name.equals("SW-TIZI-01");
    d.cpu=round(warn?85+random.nextDouble()*8:18+random.nextDouble()*44);
    d.memory=round(warn?81+random.nextDouble()*6:30+random.nextDouble()*42);
    d.latency=round(warn?102+random.nextDouble()*22:7+random.nextDouble()*29);
    d.traffic=round(12+random.nextDouble()*110);
    d.status=status(d.cpu,d.memory,d.latency);
   }
  } else {
   d.cpu=null;d.memory=null;d.traffic=null;d.latency=null;
   // Do not transmit SNMP queries to example addresses or arbitrary public IPs.
   try{
    InetAddress ip=InetAddress.getByName(d.ip);
    if(!ip.isSiteLocalAddress()&&!ip.isLoopbackAddress()&&!ip.isLinkLocalAddress()){d.status="UNKNOWN";store(d,now);return;}
    long start=System.nanoTime();
    boolean reachable=ip.isReachable(1000);
    if(reachable)d.latency=round((System.nanoTime()-start)/1_000_000.0);
    if(!community.isBlank()){
     Double load=snmpCpu(d.ip); if(load!=null){d.cpu=load;reachable=true;}
    }
    d.status=reachable?status(d.cpu,d.memory,d.latency):"DOWN";
   }catch(Exception ex){d.status="UNKNOWN";}
  }
  if(!d.status.equals("DOWN")&&!d.status.equals("UNKNOWN"))d.lastSeen=now;
  store(d,now);if(alerts)assess(d);
 }
 static String status(Double cpu,Double mem,Double latency){return over(cpu,80)||over(mem,85)||over(latency,100)?"WARNING":"UP";}
 static boolean over(Double d,double x){return d!=null&&d>=x;}
 static double round(double x){return Math.round(x*10)/10.;}
 void store(Device d,Instant at){devices.save(d);Metric m=new Metric();m.deviceId=d.id;m.recordedAt=at;m.status=d.status;m.cpu=d.cpu;m.memory=d.memory;m.traffic=d.traffic;m.latency=d.latency;metrics.save(m);}
 void assess(Device d){
  if(d.status.equals("UNKNOWN"))return;
  String type=d.status.equals("DOWN")?"INDISPONIBILITE":d.status.equals("WARNING")?"PERFORMANCE":null;
  for(Incident i:incidents.findByDeviceIdAndStateNot(d.id,"RESOLVED")){
   if(!Objects.equals(i.type,type)){i.state="RESOLVED";i.closedAt=Instant.now();incidents.save(i);}
  }
  if(type!=null&&incidents.findFirstByDeviceIdAndTypeAndStateNot(d.id,type,"RESOLVED").isEmpty()){
   Incident i=new Incident();i.deviceId=d.id;i.deviceName=d.name;i.type=type;i.severity=type.equals("INDISPONIBILITE")?"CRITICAL":"HIGH";
   i.state="OPEN";i.openedAt=Instant.now();i.message=type.equals("INDISPONIBILITE")?"Équipement injoignable":"Seuil CPU, mémoire ou latence dépassé";incidents.save(i);
  }
 }
 Double snmpCpu(String ip){
  try(Snmp snmp=new Snmp(new DefaultUdpTransportMapping())){
   snmp.listen();CommunityTarget<UdpAddress> t=new CommunityTarget<>();
   t.setAddress(new UdpAddress(ip+"/161"));t.setCommunity(new OctetString(community));t.setVersion(SnmpConstants.version2c);t.setTimeout(700);t.setRetries(0);
   PDU p=new PDU();p.setType(PDU.GETNEXT);OID root=new OID("1.3.6.1.2.1.25.3.3.1.2");p.add(new VariableBinding(root));
   var ev=snmp.send(p,t);PDU r=ev.getResponse();
   if(r!=null&&r.getErrorStatus()==0&&!r.getVariableBindings().isEmpty()){
    var v=r.get(0);if(v.getOid().startsWith(root)&&v.getVariable() instanceof Integer32 n&&n.getValue()>=0&&n.getValue()<=100)return (double)n.getValue();
   }
  }catch(Exception ignored){}
  return null;
 }
 @Transactional public void runNow(){collect();}
}

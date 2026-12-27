package dz.netmonitor;
import java.util.*;import java.time.*;import java.net.*;import java.sql.*;
import org.snmp4j.*;import org.snmp4j.mp.SnmpConstants;import org.snmp4j.smi.*;import org.snmp4j.transport.DefaultUdpTransportMapping;
final class Collector{
 final Store db;final String mode,community;final Random random=new Random(42);
 Collector(Store db,String mode,String community){this.db=db;this.mode=mode;this.community=community;}
 static double round(double x){return Math.round(x*10)/10.;}
 static boolean over(Double x,double threshold){return x!=null&&x>=threshold;}
 static String status(Double c,Double m,Double l){return over(c,80)||over(m,85)||over(l,100)?"WARNING":"UP";}
 void seed()throws Exception{
  if(!mode.equals("demo")||!db.rows("SELECT id FROM devices").isEmpty())return;
  String[][] ds={{"RTR-ALGER-01","192.0.2.1","Routeur","Alger"},{"SW-ALGER-01","192.0.2.2","Commutateur","Alger"},{"SRV-ALGER-01","192.0.2.3","Serveur","Alger"},{"RTR-TIZI-01","192.0.2.4","Routeur","Tizi Ouzou"},{"SW-TIZI-01","192.0.2.5","Commutateur","Tizi Ouzou"},{"AP-TIZI-01","192.0.2.6","Point d’accès","Tizi Ouzou"},{"SRV-ORAN-01","192.0.2.7","Serveur","Oran"},{"AP-ORAN-01","192.0.2.8","Point d’accès","Oran"}};
  for(var d:ds){long id=db.insert("INSERT INTO devices(name,ip,type,site,enabled,status) VALUES(?,?,?,?,TRUE,'UNKNOWN')",d[0],d[1],d[2],d[3]);var row=db.one("SELECT * FROM devices WHERE id=?",id);for(int n=23;n>=0;n--)sample(row,Instant.now().minusSeconds(600L*n),n==0);}
 }
 synchronized void collect()throws Exception{for(var d:db.rows("SELECT * FROM devices WHERE enabled=TRUE ORDER BY id"))sample(d,Instant.now(),true);}
 void sample(Map<String,Object>d,Instant time,boolean alerts)throws Exception{
  long id=((Number)d.get("id")).longValue();String name=(String)d.get("name"),ip=(String)d.get("ip"),state;Double cpu=null,mem=null,traffic=null,lat=null;
  if(mode.equals("demo")){
   if(name.equals("AP-ORAN-01"))state="DOWN";else{
    boolean warn=name.equals("SW-TIZI-01");cpu=round(warn?85+random.nextDouble()*8:14+random.nextDouble()*52);mem=round(warn?81+random.nextDouble()*7:28+random.nextDouble()*47);lat=round(warn?102+random.nextDouble()*22:7+random.nextDouble()*29);traffic=round(12+random.nextDouble()*110);state=status(cpu,mem,lat);
   }
  }else{
   try{InetAddress a=InetAddress.getByName(ip);if(!(a.isSiteLocalAddress()||a.isLinkLocalAddress()||a.isLoopbackAddress()))state="UNKNOWN";else{long start=System.nanoTime();boolean ok=a.isReachable(1200);if(ok)lat=round((System.nanoTime()-start)/1e6);if(!community.isBlank()){cpu=snmpCpu(ip);if(cpu!=null)ok=true;}state=ok?status(cpu,mem,lat):"DOWN";}}catch(Exception e){state="UNKNOWN";}
  }
  String at=time.toString();db.exec("UPDATE devices SET status=?,cpu=?,memory=?,traffic=?,latency=?,last_seen=COALESCE(?,last_seen) WHERE id=?",state,cpu,mem,traffic,lat,Set.of("UP","WARNING").contains(state)?at:null,id);
  db.exec("INSERT INTO metrics(device_id,recorded_at,status,cpu,memory,traffic,latency) VALUES(?,?,?,?,?,?,?)",id,at,state,cpu,mem,traffic,lat);
  if(alerts&&!state.equals("UNKNOWN")){
   String type=state.equals("DOWN")?"INDISPONIBILITE":state.equals("WARNING")?"PERFORMANCE":null;
   for(var i:db.rows("SELECT * FROM incidents WHERE device_id=? AND state<>'RESOLVED'",id))if(!Objects.equals(i.get("type"),type))db.exec("UPDATE incidents SET state='RESOLVED',closed_at=? WHERE id=?",at,i.get("id"));
   if(type!=null&&db.one("SELECT id FROM incidents WHERE device_id=? AND type=? AND state<>'RESOLVED'",id,type)==null)db.insert("INSERT INTO incidents(device_id,device_name,type,severity,state,message,opened_at) VALUES(?,?,?,?,?,?,?)",id,name,type,type.equals("INDISPONIBILITE")?"CRITICAL":"HIGH","OPEN",type.equals("INDISPONIBILITE")?"Équipement injoignable":"Seuil CPU, mémoire ou latence dépassé",at);
  }
 }
 Double snmpCpu(String ip){
  try(Snmp snmp=new Snmp(new DefaultUdpTransportMapping())){
   snmp.listen();CommunityTarget<UdpAddress> t=new CommunityTarget<>();t.setAddress(new UdpAddress(ip+"/161"));t.setCommunity(new OctetString(community));t.setVersion(SnmpConstants.version2c);t.setTimeout(700);t.setRetries(0);
   PDU p=new PDU();p.setType(PDU.GETNEXT);OID root=new OID("1.3.6.1.2.1.25.3.3.1.2");p.add(new VariableBinding(root));PDU r=snmp.send(p,t).getResponse();
   if(r!=null&&r.getErrorStatus()==0&&!r.getVariableBindings().isEmpty()){var v=r.get(0);if(v.getOid().startsWith(root)&&v.getVariable() instanceof Integer32 n&&n.getValue()>=0&&n.getValue()<=100)return (double)n.getValue();}
  }catch(Exception ignored){}return null;
 }
}

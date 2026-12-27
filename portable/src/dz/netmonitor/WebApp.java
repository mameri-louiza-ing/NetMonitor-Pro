package dz.netmonitor;
import com.sun.net.httpserver.*;
import com.fasterxml.jackson.databind.*;
import javax.crypto.SecretKeyFactory;import javax.crypto.spec.PBEKeySpec;
import java.security.*;import java.net.*;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.io.*;import java.sql.*;import java.time.*;import java.util.*;import java.util.concurrent.*;

public final class WebApp{
 static final ObjectMapper JSON=new ObjectMapper();static final SecureRandom RAND=new SecureRandom();static final String COOKIE="NM_SESSION";
 final Store db;final Collector collector;final String mode;final Map<String,Session> sessions=new ConcurrentHashMap<>();final Map<String,Credential> users=new HashMap<>();
 record Session(String user,String csrf,long expires){}
 record Credential(byte[] salt,byte[] hash){}
 static String env(String k,String d){return System.getenv().getOrDefault(k,d);}
 static String token(){byte[] b=new byte[32];RAND.nextBytes(b);return Base64.getUrlEncoder().withoutPadding().encodeToString(b);}
 static byte[] derive(String pass,byte[] salt)throws Exception{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(pass.toCharArray(),salt,120000,256)).getEncoded();}
 static Credential cred(String p)throws Exception{byte[] s=new byte[16];RAND.nextBytes(s);return new Credential(s,derive(p,s));}
 WebApp()throws Exception{
  mode=env("NETMONITOR_MODE","demo");if(!Set.of("demo","real").contains(mode))throw new IllegalArgumentException("Mode invalide");
  String admin=env("NETMONITOR_PASSWORD","NetMonitor-demo!2026"),viewer=env("NETMONITOR_VIEWER_PASSWORD","Viewer-demo!2026");
  if(mode.equals("real")&& (admin.equals("NetMonitor-demo!2026")||viewer.equals("Viewer-demo!2026")))throw new IllegalArgumentException("Changer les deux mots de passe avant d'utiliser le mode réel.");
  if(!env("BIND_ADDRESS","127.0.0.1").equals("127.0.0.1")&&(admin.equals("NetMonitor-demo!2026")||viewer.equals("Viewer-demo!2026")))throw new IllegalArgumentException("Changer les deux mots de passe avant d'exposer le service.");
  users.put("admin",cred(admin));users.put("viewer",cred(viewer));Files.createDirectories(Path.of("data"));
  String url=env("DB_URL","jdbc:h2:file:./data/netmonitor-"+mode+";MODE=PostgreSQL");
  db=new Store(url,env("DB_USER",url.startsWith("jdbc:postgresql")?"netmonitor":"sa"),env("DB_PASSWORD",""));
  collector=new Collector(db,mode,env("NETMONITOR_SNMP_COMMUNITY",""));collector.seed();
 }
 static class Failure extends RuntimeException{final int code;Failure(int c,String m){super(m);code=c;}}
 static Failure fail(int c,String m){return new Failure(c,m);}
 static boolean admin(Session s){return s!=null&&"admin".equals(s.user);}
 Session session(HttpExchange e){String cookie=e.getRequestHeaders().getFirst("Cookie");if(cookie!=null)for(String part:cookie.split(";")){String[] kv=part.trim().split("=",2);if(kv.length==2&&kv[0].equals(COOKIE)){Session s=sessions.get(kv[1]);if(s!=null&&s.expires>System.currentTimeMillis())return s;}}return null;}
 void clear(HttpExchange e){String c=e.getRequestHeaders().getFirst("Cookie");if(c!=null)for(String part:c.split(";")){var kv=part.trim().split("=",2);if(kv.length==2&&kv[0].equals(COOKIE))sessions.remove(kv[1]);}}
 Session fresh(HttpExchange e,String user){clear(e);sessions.entrySet().removeIf(x->x.getValue().expires<System.currentTimeMillis());String id=token();Session s=new Session(user,token(),System.currentTimeMillis()+3600000*8L);sessions.put(id,s);e.getResponseHeaders().add("Set-Cookie",COOKIE+"="+id+"; Path=/; HttpOnly; SameSite=Strict; Max-Age=28800");return s;}
 static void send(HttpExchange e,int status,String type,byte[] body)throws IOException{
  e.getResponseHeaders().set("Content-Type",type);e.getResponseHeaders().set("X-Content-Type-Options","nosniff");e.getResponseHeaders().set("Cache-Control","no-store");e.getResponseHeaders().set("X-Frame-Options","DENY");
  if(status==204){e.sendResponseHeaders(status,-1);return;}e.sendResponseHeaders(status,body.length);try(var out=e.getResponseBody()){out.write(body);}
 }
 static void json(HttpExchange e,int status,Object body)throws IOException{send(e,status,"application/json; charset=utf-8",JSON.writeValueAsBytes(body));}
 static byte[] body(HttpExchange e)throws IOException{byte[] b=e.getRequestBody().readNBytes(65537);if(b.length>65536)throw fail(413,"Requête trop grande");return b;}
 static Map<String,String> params(String q){Map<String,String> m=new HashMap<>();if(q!=null)for(String s:q.split("&")){String[] a=s.split("=",2);if(a.length==2)m.put(URLDecoder.decode(a[0],StandardCharsets.UTF_8),URLDecoder.decode(a[1],StandardCharsets.UTF_8));}return m;}
 static JsonNode input(HttpExchange e)throws IOException{try{return JSON.readTree(body(e));}catch(Exception x){throw fail(400,"JSON invalide");}}
 static String txt(JsonNode j,String k,int max){if(j==null||!j.path(k).isTextual())throw fail(400,"Champ requis : "+k);String v=j.path(k).asText().trim();if(v.isBlank()||v.length()>max)throw fail(400,"Champ invalide : "+k);return v;}
 static String cell(Object o){String s=Objects.toString(o,"");if(s.matches("(?s)^\\s*[=+@-].*"))s="'"+s;return "\""+s.replace("\"","\"\"")+"\"";}
 Map<String,Object> find(String table,long id)throws SQLException{var r=db.one("SELECT * FROM "+table+" WHERE id=?",id);if(r==null)throw fail(404,"Enregistrement introuvable");return r;}
 void handle(HttpExchange e){
  try{route(e);}catch(Failure x){try{json(e,x.code,Map.of("message",x.getMessage()));}catch(IOException ignored){}}catch(Exception x){x.printStackTrace();try{json(e,500,Map.of("message","Erreur interne"));}catch(IOException ignored){}}finally{e.close();}
 }
 void route(HttpExchange e)throws Exception{
  String p=e.getRequestURI().getPath(),m=e.getRequestMethod();Session s=session(e);
  if(p.equals("/api/csrf")&&m.equals("GET")){if(s==null)s=fresh(e,null);json(e,200,Map.of("token",s.csrf,"header","X-CSRF-TOKEN"));return;}
  if(p.equals("/login")&&m.equals("POST")){
   if(s==null||!s.csrf.equals(e.getRequestHeaders().getFirst("X-CSRF-TOKEN")))throw fail(403,"Jeton CSRF manquant");
   var form=params(new String(body(e),StandardCharsets.UTF_8));String u=form.getOrDefault("username",""),pw=form.getOrDefault("password","");Credential c=users.get(u);
   if(c==null||!MessageDigest.isEqual(c.hash,derive(pw,c.salt)))throw fail(401,"Identifiants incorrects");fresh(e,u);send(e,204,"text/plain",new byte[0]);return;
  }
  if(p.startsWith("/api/")||p.equals("/logout")){
   if(s==null||s.user==null)throw fail(401,"Connexion requise");
   if(!m.equals("GET")){if(!s.csrf.equals(e.getRequestHeaders().getFirst("X-CSRF-TOKEN")))throw fail(403,"Jeton CSRF manquant");if(p.equals("/logout")&&m.equals("POST")){clear(e);e.getResponseHeaders().add("Set-Cookie",COOKIE+"=; Path=/; HttpOnly; SameSite=Strict; Max-Age=0");send(e,204,"text/plain",new byte[0]);return;}if(!admin(s))throw fail(403,"Action réservée à un administrateur");}
   synchronized(collector){apiRoute(e,p,m,s);}return;
  }
  if(!m.equals("GET"))throw fail(405,"Méthode non autorisée");
  String resource=p.equals("/")?"/static/index.html":"/static"+p;
  if(!(p.equals("/")||p.equals("/index.html")||p.matches("/assets/[a-zA-Z0-9_.-]+")))throw fail(404,"Page introuvable");
  try(var in=WebApp.class.getResourceAsStream(resource)){if(in==null)throw fail(404,"Ressource introuvable");send(e,200,p.endsWith(".js")?"text/javascript; charset=utf-8":p.endsWith(".css")?"text/css; charset=utf-8":"text/html; charset=utf-8",in.readAllBytes());}
 }
 void apiRoute(HttpExchange e,String p,String m,Session s)throws Exception{
  if(m.equals("GET")){
   if(p.equals("/api/session")){json(e,200,Map.of("username",s.user,"admin",admin(s),"mode",mode));return;}
   if(p.equals("/api/devices")){json(e,200,db.rows("SELECT * FROM devices ORDER BY name"));return;}
   if(p.equals("/api/incidents")){json(e,200,db.rows("SELECT * FROM incidents ORDER BY opened_at DESC"));return;}
   if(p.equals("/api/summary")){
    var ds=db.rows("SELECT * FROM devices");Map<String,Object> r=new LinkedHashMap<>();r.put("mode",mode);r.put("total",ds.size());
    for(String st:List.of("UP","WARNING","DOWN","UNKNOWN"))r.put(st.toLowerCase(Locale.ROOT),ds.stream().filter(d->Boolean.TRUE.equals(d.get("enabled"))&&st.equals(d.get("status"))).count());
    r.put("disabled",ds.stream().filter(d->Boolean.FALSE.equals(d.get("enabled"))).count());r.put("openIncidents",db.rows("SELECT id FROM incidents WHERE state<>'RESOLVED'").size());r.put("avgLatency",ds.stream().filter(d->Boolean.TRUE.equals(d.get("enabled"))&&d.get("latency")!=null).mapToDouble(d->((Number)d.get("latency")).doubleValue()).average().orElse(0));json(e,200,r);return;
   }
   if(p.matches("/api/devices/\\d+/metrics")){
    long id=Long.parseLong(p.split("/")[3]);find("devices",id);int limit;try{limit=Math.min(500,Math.max(1,Integer.parseInt(params(e.getRequestURI().getRawQuery()).getOrDefault("limit","48"))));}catch(NumberFormatException x){throw fail(400,"Limite invalide");}
    var rows=db.rows("SELECT * FROM metrics WHERE device_id=? ORDER BY recorded_at DESC LIMIT ?",id,limit);Collections.reverse(rows);json(e,200,rows);return;
   }
   if(p.equals("/api/reports/incidents.csv")){
    StringBuilder b=new StringBuilder("id;equipement;type;gravite;etat;detection;cloture\r\n");for(var i:db.rows("SELECT * FROM incidents ORDER BY opened_at DESC"))b.append(String.join(";",List.of(cell(i.get("id")),cell(i.get("deviceName")),cell(i.get("type")),cell(i.get("severity")),cell(i.get("state")),cell(i.get("openedAt")),cell(i.get("closedAt"))))).append("\r\n");
    e.getResponseHeaders().set("Content-Disposition","attachment; filename=incidents.csv");send(e,200,"text/csv; charset=utf-8",b.toString().getBytes(StandardCharsets.UTF_8));return;
   }
  }
  if(p.equals("/api/collect")&&m.equals("POST")){collector.collect();json(e,200,Map.of("status","ok"));return;}
  if((p.equals("/api/devices")&&m.equals("POST"))||(p.matches("/api/devices/\\d+")&&m.equals("PUT"))){
   JsonNode j=input(e);String name=txt(j,"name",80),ip=txt(j,"ip",15),type=txt(j,"type",40),site=txt(j,"site",80);boolean enabled=j.path("enabled").asBoolean(true);
   if(!ip.matches("(\\d{1,3}\\.){3}\\d{1,3}")||Arrays.stream(ip.split("\\.")).anyMatch(v->Integer.parseInt(v)>255||!v.equals(Integer.toString(Integer.parseInt(v))))||!List.of("Routeur","Commutateur","Serveur","Point d’accès").contains(type))throw fail(400,"Adresse IPv4 canonique ou type invalide");
   long id=m.equals("PUT")?Long.parseLong(p.split("/")[3]):0;if(id>0)find("devices",id);var duplicate=db.one("SELECT id FROM devices WHERE ip=? AND id<>?",ip,id);if(duplicate!=null)throw fail(409,"Adresse IP déjà utilisée");
   if(id==0)id=db.insert("INSERT INTO devices(name,ip,type,site,enabled,status) VALUES(?,?,?,?,?,'UNKNOWN')",name,ip,type,site,enabled);else{var d=find("devices",id);if(!ip.equals(d.get("ip")))db.exec("UPDATE devices SET status='UNKNOWN',cpu=NULL,memory=NULL,traffic=NULL,latency=NULL,last_seen=NULL WHERE id=?",id);db.exec("UPDATE devices SET name=?,ip=?,type=?,site=?,enabled=? WHERE id=?",name,ip,type,site,enabled,id);}
   json(e,m.equals("POST")?201:200,find("devices",id));return;
  }
  if(p.matches("/api/devices/\\d+")&&m.equals("DELETE")){long id=Long.parseLong(p.split("/")[3]);find("devices",id);db.exec("DELETE FROM devices WHERE id=?",id);send(e,204,"text/plain",new byte[0]);return;}
  if(p.matches("/api/incidents/\\d+")&&m.equals("PATCH")){long id=Long.parseLong(p.split("/")[3]);String state=txt(input(e),"state",20);if(!Set.of("ACK","RESOLVED").contains(state))throw fail(400,"État invalide");var i=find("incidents",id);if(i.get("state").equals("RESOLVED"))throw fail(409,"Incident déjà clôturé");db.exec("UPDATE incidents SET state=?,closed_at=? WHERE id=?",state,state.equals("RESOLVED")?Instant.now().toString():null,id);json(e,200,find("incidents",id));return;}
  throw fail(404,"Route introuvable");
 }
 public static void main(String[] args)throws Exception{
  WebApp app=new WebApp();int port=Integer.parseInt(env("PORT","8080"));HttpServer server=HttpServer.create(new InetSocketAddress(env("BIND_ADDRESS","127.0.0.1"),port),0);server.createContext("/",app::handle);server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
  ScheduledExecutorService scheduler=Executors.newSingleThreadScheduledExecutor();long interval=Long.parseLong(env("NETMONITOR_INTERVAL","30000"));scheduler.scheduleWithFixedDelay(()->{try{app.collector.collect();}catch(Exception x){System.err.println("Collecte: "+x.getMessage());}},interval,interval,TimeUnit.MILLISECONDS);
  Runtime.getRuntime().addShutdownHook(new Thread(()->{scheduler.shutdownNow();server.stop(0);try{app.db.close();}catch(Exception ignored){}}));server.start();System.out.println("NetMonitor Pro — "+app.mode+" — http://localhost:"+port);
 }
}

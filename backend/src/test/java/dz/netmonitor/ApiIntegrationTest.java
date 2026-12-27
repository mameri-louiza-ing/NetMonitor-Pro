package dz.netmonitor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:nettest;MODE=PostgreSQL;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop","netmonitor.interval=99999999"})
@AutoConfigureMockMvc
class ApiIntegrationTest {
 @Autowired MockMvc mvc;
 @Autowired DeviceRepo devices;
 @Autowired IncidentRepo incidents;
 @Test void protectedEndpoint() throws Exception {mvc.perform(get("/api/devices")).andExpect(status().isUnauthorized());}
 @Test @WithMockUser(roles="VIEWER") void viewerCannotMutate()throws Exception{
  mvc.perform(get("/api/summary")).andExpect(status().isOk()).andExpect(jsonPath("$.mode").value("demo"));
  mvc.perform(post("/api/collect").with(csrf())).andExpect(status().isForbidden());
 }
 @Test @WithMockUser(roles="ADMIN") void createUpdateDeleteAndRejectDuplicate() throws Exception{
  String json="{\"name\":\"TEST-SRV\",\"ip\":\"192.0.2.77\",\"type\":\"Serveur\",\"site\":\"Test\",\"enabled\":true}";
  mvc.perform(post("/api/devices").with(csrf()).contentType("application/json").content(json)).andExpect(status().isCreated());
  Long id=devices.findByIp("192.0.2.77").orElseThrow().id;
  mvc.perform(post("/api/devices").with(csrf()).contentType("application/json").content(json)).andExpect(status().isConflict());
  mvc.perform(put("/api/devices/"+id).with(csrf()).contentType("application/json").content(json.replace("TEST-SRV","TEST-EDIT"))).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("TEST-EDIT"));
  mvc.perform(post("/api/collect").with(csrf())).andExpect(status().isOk());
  mvc.perform(get("/api/devices/"+id+"/metrics")).andExpect(status().isOk()).andExpect(jsonPath("$[0].deviceId").value(id));
  mvc.perform(delete("/api/devices/"+id).with(csrf())).andExpect(status().isNoContent());assertTrue(devices.findById(id).isEmpty());
 }
 @Test @WithMockUser(roles="ADMIN") void rejectsInvalidIpAndMissingCsrf() throws Exception{
  String json="{\"name\":\"TEST\",\"ip\":\"999.0.2.1\",\"type\":\"Serveur\",\"site\":\"Test\",\"enabled\":true}";
  mvc.perform(post("/api/devices").with(csrf()).contentType("application/json").content(json)).andExpect(status().isBadRequest());
  mvc.perform(post("/api/collect")).andExpect(status().isForbidden());
 }
 @Test @WithMockUser(roles="ADMIN") void acknowledgeAndExport() throws Exception{
  Incident i=incidents.findAll().stream().filter(x->x.state.equals("OPEN")).findFirst().orElseThrow();
  mvc.perform(patch("/api/incidents/"+i.id).with(csrf()).contentType("application/json").content("{\"state\":\"ACK\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("ACK"));
  mvc.perform(get("/api/reports/incidents.csv")).andExpect(status().isOk()).andExpect(header().string("Content-Disposition","attachment; filename=incidents.csv"));
  mvc.perform(patch("/api/incidents/"+i.id).with(csrf()).contentType("application/json").content("{\"state\":\"RESOLVED\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("RESOLVED"));
 }
 @Test void thresholds(){assertEquals("UP",MonitorService.status(79.0,84.0,99.0));assertEquals("WARNING",MonitorService.status(80.0,null,null));assertEquals("WARNING",MonitorService.status(null,85.0,null));assertEquals("WARNING",MonitorService.status(null,null,100.0));}
}

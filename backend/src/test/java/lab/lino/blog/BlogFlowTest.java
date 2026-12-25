package lab.lino.blog;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import jakarta.servlet.http.Cookie;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:lino;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=","lino.admin.password=integration-test-password-1234","lino.admin.secure-cookie=false"})
@AutoConfigureMockMvc
class BlogFlowTest {
 @Autowired MockMvc mvc; @Autowired ObjectMapper json;
 @Test void fullFlow()throws Exception{
  mvc.perform(get("/api/admin/articles")).andExpect(status().isUnauthorized());
  mvc.perform(post("/api/admin/login").contentType("application/json").content("{}")).andExpect(status().isForbidden());
  var login=mvc.perform(post("/api/admin/login").header("X-Lino-Admin","1").contentType("application/json").content("{\"username\":\"admin\",\"password\":\"integration-test-password-1234\"}")).andExpect(status().isOk()).andReturn();
  String raw=login.getResponse().getHeader("Set-Cookie").split(";")[0].split("=",2)[1];Cookie cookie=new Cookie("lino_session",raw);
  var data=new HashMap<String,Object>(Map.of("title","我的第一篇文章","slug","first-post","excerpt","学习记录","category_id","tech","tags","Java","body","## Hello\n\nFirst post","status","draft"));
  var created=mvc.perform(post("/api/admin/articles").cookie(cookie).header("X-Lino-Admin","1").contentType("application/json").content(json.writeValueAsString(data))).andExpect(status().isOk()).andReturn();
  String id=json.readTree(created.getResponse().getContentAsString()).get("id").asText();
  mvc.perform(get("/api/articles/first-post")).andExpect(status().isNotFound());
  data.put("status","published");data.put("version",0);
  mvc.perform(put("/api/admin/articles/"+id).cookie(cookie).header("X-Lino-Admin","1").contentType("application/json").content(json.writeValueAsString(data))).andExpect(status().isOk());
  mvc.perform(get("/api/articles/first-post")).andExpect(status().isOk()).andExpect(jsonPath("$.title").value("我的第一篇文章"));
  mvc.perform(get("/api/articles").param("q","Java")).andExpect(status().isOk()).andExpect(jsonPath("$[0].slug").value("first-post"));
  mvc.perform(put("/api/admin/articles/"+id).cookie(cookie).header("X-Lino-Admin","1").contentType("application/json").content(json.writeValueAsString(data))).andExpect(status().isConflict());
  data.put("version",1);data.put("published_at",java.time.OffsetDateTime.now(java.time.ZoneOffset.UTC).plusDays(1).toString());
  mvc.perform(put("/api/admin/articles/"+id).cookie(cookie).header("X-Lino-Admin","1").contentType("application/json").content(json.writeValueAsString(data))).andExpect(status().isOk());
  mvc.perform(get("/api/articles/first-post")).andExpect(status().isNotFound());
  mvc.perform(get("/api/articles")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
  mvc.perform(post("/api/admin/entries/knowledge").cookie(cookie).header("X-Lino-Admin","1").contentType("application/json").content(json.writeValueAsString(Map.of("name","Java 知识地图","visible",true,"body","## JVM")))).andExpect(status().isOk());
  mvc.perform(get("/api/entries/knowledge")).andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Java 知识地图"));
  mvc.perform(patch("/api/admin/articles/"+id+"/archive").cookie(cookie).header("X-Lino-Admin","1")).andExpect(status().isOk());
  mvc.perform(get("/api/articles/first-post")).andExpect(status().isNotFound());
  mvc.perform(post("/api/admin/logout").cookie(cookie).header("X-Lino-Admin","1")).andExpect(status().isOk());
  mvc.perform(get("/api/admin/articles").cookie(cookie)).andExpect(status().isUnauthorized());
 }
}

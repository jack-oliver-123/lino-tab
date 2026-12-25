package lab.lino.blog;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
class AdminAuth extends OncePerRequestFilter {
 final JdbcTemplate db; final String username,password; final boolean secure;
 private final SecureRandom rng=new SecureRandom();
 private final ConcurrentHashMap<String,Attempt> attempts=new ConcurrentHashMap<>();
 record Attempt(long until,int count){}
 AdminAuth(JdbcTemplate db,@Value("${lino.admin.username}") String username,@Value("${lino.admin.password}") String password,@Value("${lino.admin.secure-cookie}") boolean secure){this.db=db;this.username=username;this.password=password;this.secure=secure;}
 @PostConstruct void validate(){if(password.length()<16||password.contains("CHANGE_ME"))throw new IllegalStateException("ADMIN_PASSWORD must be set to a unique password of at least 16 characters");}
 static String hash(String raw){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
 static boolean equal(String a,String b){return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8),b.getBytes(StandardCharsets.UTF_8));}
 String token(HttpServletRequest req){if(req.getCookies()!=null)for(Cookie c:req.getCookies())if("lino_session".equals(c.getName())&&c.getValue().matches("[A-Za-z0-9_-]{43}"))return c.getValue();return "";}
 boolean valid(HttpServletRequest req){String raw=token(req);return !raw.isEmpty()&&Boolean.TRUE.equals(db.queryForObject("select count(*) > 0 from admin_sessions where token_hash=? and expires_at > CURRENT_TIMESTAMP",Boolean.class,hash(raw)));}
 boolean allowAttempt(String key){long now=System.currentTimeMillis();if(attempts.size()>10000)attempts.entrySet().removeIf(e->e.getValue().until<now);if(attempts.size()>10000&&!attempts.containsKey(key))return false;return attempts.compute(key,(k,a)->a==null||a.until<now?new Attempt(now+600000,1):new Attempt(a.until,a.count+1)).count<=10;}
 String issue(){byte[] bytes=new byte[32];rng.nextBytes(bytes);String raw=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);db.update("delete from admin_sessions where expires_at <= CURRENT_TIMESTAMP");db.update("insert into admin_sessions(token_hash,expires_at) values (?,?)",hash(raw),OffsetDateTime.now(ZoneOffset.UTC).plusHours(12));return raw;}
 ResponseCookie cookie(String value,Duration expires){return ResponseCookie.from("lino_session",value).httpOnly(true).secure(secure).sameSite("Strict").path("/api/admin").maxAge(expires).build();}
 @Override protected boolean shouldNotFilter(HttpServletRequest req){return !req.getRequestURI().startsWith("/api/admin");}
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
  res.setHeader("Cache-Control","no-store");
  String method=req.getMethod(),path=req.getRequestURI();
  // Custom header required on every mutation, including login; no cross-origin CORS is enabled.
  if(!Set.of("GET","HEAD","OPTIONS").contains(method)&&!"1".equals(req.getHeader("X-Lino-Admin"))){res.sendError(403);return;}
  if(!("/api/admin/login".equals(path)&&"POST".equals(method))&&!valid(req)){res.setStatus(401);res.setContentType("application/json");res.getWriter().write("{\"message\":\"请先登录\"}");return;}
  chain.doFilter(req,res);
 }
}
@RestController
@RequestMapping("/api/admin")
class LoginController {
 final AdminAuth auth; LoginController(AdminAuth auth){this.auth=auth;}
 record Login(String username,String password){}
 @PostMapping("/login") ResponseEntity<?> login(@RequestBody Login in,HttpServletRequest req){
  if(!auth.allowAttempt(req.getRemoteAddr()))return ResponseEntity.status(429).body(Map.of("message","尝试次数过多，请十分钟后重试"));
  if(in.username()==null||in.password()==null||!AdminAuth.equal(auth.username,in.username())||!AdminAuth.equal(auth.password,in.password()))return ResponseEntity.status(401).body(Map.of("message","用户名或密码错误"));
  String token=auth.issue();return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE,auth.cookie(token,Duration.ofHours(12)).toString()).body(Map.of("username",auth.username));
 }
 @GetMapping("/me") Map<String,String> me(){return Map.of("username",auth.username);}
 @PostMapping("/logout") ResponseEntity<?> logout(HttpServletRequest req){auth.db.update("delete from admin_sessions where token_hash=?",AdminAuth.hash(auth.token(req)));return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE,auth.cookie("",Duration.ZERO).toString()).body(Map.of("ok",true));}
}

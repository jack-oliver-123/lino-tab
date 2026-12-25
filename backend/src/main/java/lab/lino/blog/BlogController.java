package lab.lino.blog;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api")
public class BlogController {
 final JdbcTemplate db;
 BlogController(JdbcTemplate db){this.db=db;}
 static final String VISIBLE="status='published' and published_at <= CURRENT_TIMESTAMP";
 static final String LIST="select id,slug,title,excerpt,category_id,tags,cover,status,published_at,created_at,updated_at,version from articles";
 static final Set<String> KINDS=Set.of("knowledge","projects","resources","products");
 static String str(Map<String,Object> x,String key,int max,boolean required){Object o=x.get(key);String s=o==null?"":String.valueOf(o);if(s.length()>max||(required&&s.isBlank()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,key+" 格式错误或超出长度");return s;}
 static String slug(String raw){if(!raw.matches("[a-z0-9]+(?:-[a-z0-9]+)*"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Slug 仅允许小写字母、数字和短横线");return raw;}
 static String safeLink(String s){if(s.isEmpty()||s.startsWith("/api/media/")&&!s.contains("..")||s.startsWith("/articles/")&&!s.contains("..")||s.matches("https?://[^\\s]+"))return s;throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"链接必须使用 HTTP(S) 或站内文章/媒体地址");}
 static String kind(String k){if(!KINDS.contains(k))throw new ResponseStatusException(HttpStatus.NOT_FOUND);return k;}
 Map<String,Object> one(String sql,Object... args){var list=db.queryForList(sql,args);if(list.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"内容不存在");return list.getFirst();}
 @GetMapping("/health") Map<String,Object> health(){db.queryForObject("select 1",Integer.class);return Map.of("status","UP");}
 @GetMapping("/categories") List<Map<String,Object>> categories(){return db.queryForList("select * from categories order by id");}
 @GetMapping("/articles") List<Map<String,Object>> articles(@RequestParam(defaultValue="") String category,@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="") String tag,@RequestParam(defaultValue="100") int limit,@RequestParam(defaultValue="0") int offset){
  if(limit<1||limit>100||offset<0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
  StringBuilder sql=new StringBuilder(LIST+" where "+VISIBLE);List<Object> a=new ArrayList<>();
  if(!category.isBlank()){sql.append(" and category_id=?");a.add(category);}
  if(!q.isBlank()){if(q.length()>200)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);sql.append(" and (lower(title) like ? or lower(excerpt) like ? or lower(tags) like ?)");String value="%"+q.toLowerCase(Locale.ROOT)+"%";a.addAll(List.of(value,value,value));}
  if(!tag.isBlank()){sql.append(" and lower(tags) like ?");a.add("%"+tag.toLowerCase(Locale.ROOT)+"%");}
  sql.append(" order by published_at desc,id limit ? offset ?");a.add(limit);a.add(offset);return db.queryForList(sql.toString(),a.toArray());
 }
 @GetMapping("/articles/{slug}") Map<String,Object> article(@PathVariable String slug){return one("select * from articles where slug=? and "+VISIBLE,slug);}
 @GetMapping("/entries/{kind}") List<Map<String,Object>> entries(@PathVariable String kind){return db.queryForList("select * from entries where kind=? and visible=true order by sort_order,name",kind(kind));}
 @GetMapping("/entries/{kind}/{id}") Map<String,Object> entry(@PathVariable String kind,@PathVariable String id){return one("select * from entries where kind=? and id=? and visible=true",kind(kind),id);}
 @GetMapping("/settings") Map<String,Object> settings(){return one("select about from site_settings where id=1");}
 @GetMapping("/admin/articles") List<Map<String,Object>> adminArticles(){return db.queryForList(LIST+" order by updated_at desc");}
 @GetMapping("/admin/articles/{id}") Map<String,Object> adminArticle(@PathVariable String id){return one("select * from articles where id=?",id);}
 @PostMapping("/admin/articles") Map<String,Object> create(@RequestBody Map<String,Object> data){return save(null,data);}
 @PutMapping("/admin/articles/{id}") Map<String,Object> edit(@PathVariable String id,@RequestBody Map<String,Object> data){return save(id,data);}
 private Map<String,Object> save(String id,Map<String,Object>x){
  String title=str(x,"title",200,true),slug=slug(str(x,"slug",100,true)),excerpt=str(x,"excerpt",500,false),category=str(x,"category_id",50,true),tags=str(x,"tags",500,false),body=str(x,"body",500000,false),cover=safeLink(str(x,"cover",500,false)),status=str(x,"status",16,true);
  if(!Set.of("draft","published","archived").contains(status))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"无效状态");
  OffsetDateTime date=null;
  if("published".equals(status)){if(body.isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"发布文章需要正文");String input=str(x,"published_at",40,false);try{date=input.isBlank()?OffsetDateTime.now(ZoneOffset.UTC):OffsetDateTime.parse(input);}catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"发布日期无效");}}
  if(id==null){id=UUID.randomUUID().toString();db.update("insert into articles(id,slug,title,excerpt,category_id,tags,body,cover,status,published_at) values (?,?,?,?,?,?,?,?,?,?)",id,slug,title,excerpt,category,tags,body,cover,status,date);}
  else{Object v=x.get("version");if(!(v instanceof Number n))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"缺少文章版本");int changed=db.update("update articles set slug=?,title=?,excerpt=?,category_id=?,tags=?,body=?,cover=?,status=?,published_at=?,updated_at=CURRENT_TIMESTAMP,version=version+1 where id=? and version=?",slug,title,excerpt,category,tags,body,cover,status,date,id,n.intValue());if(changed==0)throw new ResponseStatusException(HttpStatus.CONFLICT,"文章已经变化，请刷新后重试");}
  return adminArticle(id);
 }
 @PatchMapping("/admin/articles/{id}/archive") Map<String,Object> archive(@PathVariable String id){if(db.update("update articles set status='archived',version=version+1,updated_at=CURRENT_TIMESTAMP where id=?",id)==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND);return adminArticle(id);}
 @PostMapping("/admin/categories") Map<String,Object> category(@RequestBody Map<String,Object>x){String id=slug(str(x,"id",50,true));db.update("insert into categories(id,name,description,icon) values (?,?,?,?)",id,str(x,"name",80,true),str(x,"description",255,false),str(x,"icon",12,false));return one("select * from categories where id=?",id);}
 @PutMapping("/admin/categories/{id}") Map<String,Object> categoryEdit(@PathVariable String id,@RequestBody Map<String,Object>x){if(db.update("update categories set name=?,description=?,icon=? where id=?",str(x,"name",80,true),str(x,"description",255,false),str(x,"icon",12,false),id)==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND);return one("select * from categories where id=?",id);}
 @GetMapping("/admin/entries/{kind}") List<Map<String,Object>> adminEntries(@PathVariable String kind){return db.queryForList("select * from entries where kind=? order by sort_order,name",kind(kind));}
 @PostMapping("/admin/entries/{kind}") Map<String,Object> createEntry(@PathVariable String kind,@RequestBody Map<String,Object>x){return saveEntry(kind,null,x);}
 @PutMapping("/admin/entries/{kind}/{id}") Map<String,Object> editEntry(@PathVariable String kind,@PathVariable String id,@RequestBody Map<String,Object>x){return saveEntry(kind,id,x);}
 private Map<String,Object> saveEntry(String kind,String id,Map<String,Object>x){
  kind(kind);String name=str(x,"name",200,true),desc=str(x,"description",500,false),body=str(x,"body",500000,false),tags=str(x,"tags",500,false),link=safeLink(str(x,"link",500,false)),label=str(x,"label",80,false),icon=str(x,"icon",12,false);
  boolean visible=Boolean.TRUE.equals(x.get("visible"));int order=x.get("sort_order") instanceof Number n?n.intValue():0;
  if(id==null){id=UUID.randomUUID().toString();db.update("insert into entries(id,kind,name,description,body,tags,link,label,icon,visible,sort_order) values (?,?,?,?,?,?,?,?,?,?,?)",id,kind,name,desc,body,tags,link,label,icon,visible,order);}
  else if(db.update("update entries set name=?,description=?,body=?,tags=?,link=?,label=?,icon=?,visible=?,sort_order=?,updated_at=CURRENT_TIMESTAMP where kind=? and id=?",name,desc,body,tags,link,label,icon,visible,order,kind,id)==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND);
  return one("select * from entries where id=? and kind=?",id,kind);
 }
 @PutMapping("/admin/settings") Map<String,Object> updateSettings(@RequestBody Map<String,Object>x){db.update("update site_settings set about=? where id=1",str(x,"about",50000,true));return settings();}
 @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<?> duplicate(){return ResponseEntity.status(409).body(Map.of("message","Slug、分类或数据约束冲突，请检查输入"));}
 @ExceptionHandler(ResponseStatusException.class) ResponseEntity<?> status(ResponseStatusException e){return ResponseEntity.status(e.getStatusCode()).body(Map.of("message",Objects.requireNonNullElse(e.getReason(),"请求失败")));}
}

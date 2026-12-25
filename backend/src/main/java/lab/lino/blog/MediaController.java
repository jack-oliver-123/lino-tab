package lab.lino.blog;
import io.minio.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import java.io.*;
import java.util.*;

@RestController
@RequestMapping("/api")
class MediaController {
 final JdbcTemplate db; final String bucket; final MinioClient client;
 MediaController(JdbcTemplate db,@Value("${lino.storage.endpoint}") String endpoint,@Value("${lino.storage.access-key}") String access,@Value("${lino.storage.secret-key}") String secret,@Value("${lino.storage.bucket}") String bucket){this.db=db;this.bucket=bucket;this.client=access.isBlank()||secret.isBlank()?null:MinioClient.builder().endpoint(endpoint).credentials(access,secret).build();}
 void available(){if(client==null)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"媒体存储未配置");}
 synchronized void ensureBucket()throws Exception {if(!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build()))client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());}
 static String detect(byte[] b){
  if(b.length>=8&&(b[0]&255)==137&&b[1]==80&&b[2]==78&&b[3]==71&&b[4]==13&&b[5]==10&&b[6]==26&&b[7]==10)return "image/png";
  if(b.length>=3&&(b[0]&255)==255&&(b[1]&255)==216&&(b[2]&255)==255)return "image/jpeg";
  if(b.length>=12&&new String(b,0,4,java.nio.charset.StandardCharsets.US_ASCII).equals("RIFF")&&new String(b,8,4,java.nio.charset.StandardCharsets.US_ASCII).equals("WEBP"))return "image/webp";
  if(b.length>=6&&Set.of("GIF87a","GIF89a").contains(new String(b,0,6,java.nio.charset.StandardCharsets.US_ASCII)))return "image/gif";
  throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,"仅支持 PNG、JPEG、WebP、GIF");
 }
 @GetMapping("/admin/media") List<Map<String,Object>> list(){return db.queryForList("select id,original_name,mime,size_bytes,created_at from media order by created_at desc");}
 @PostMapping("/admin/media") Map<String,Object> upload(@RequestParam("file") MultipartFile file)throws Exception{
  available();if(file.isEmpty()||file.getSize()>8L*1024*1024)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"图片大小必须为 1 字节至 8 MB");
  String mime;try(InputStream in=file.getInputStream()){mime=detect(in.readNBytes(12));}
  ensureBucket();String id=UUID.randomUUID().toString(),key="images/"+id;String name=Objects.requireNonNullElse(file.getOriginalFilename(),"image");if(name.length()>255)name=name.substring(0,255);
  try(InputStream in=file.getInputStream()){client.putObject(PutObjectArgs.builder().bucket(bucket).object(key).stream(in,file.getSize(),-1).contentType(mime).build());}
  try{db.update("insert into media(id,object_key,original_name,mime,size_bytes) values (?,?,?,?,?)",id,key,name,mime,file.getSize());}catch(RuntimeException e){client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(key).build());throw e;}
  return Map.of("id",id,"url","/api/media/"+id,"original_name",name,"mime",mime);
 }
 @GetMapping("/media/{id}") ResponseEntity<StreamingResponseBody> download(@PathVariable String id)throws Exception{
  available();var rows=db.queryForList("select * from media where id=?",id);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND);
  var row=rows.getFirst();var object=client.getObject(GetObjectArgs.builder().bucket(bucket).object((String)row.get("object_key")).build());
  StreamingResponseBody body=out->{try(object){object.transferTo(out);}};
  return ResponseEntity.ok().contentType(MediaType.parseMediaType((String)row.get("mime"))).header("X-Content-Type-Options","nosniff").header("Cache-Control","public,max-age=86400").contentLength(((Number)row.get("size_bytes")).longValue()).body(body);
 }
}

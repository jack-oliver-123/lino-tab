package lab.lino.blog;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
class MediaTypeTest {
 @Test void detectsImagesAndRejectsActiveContent(){
  assertEquals("image/png",MediaController.detect(new byte[]{(byte)137,80,78,71,13,10,26,10}));
  assertEquals("image/jpeg",MediaController.detect(new byte[]{(byte)255,(byte)216,(byte)255}));
  assertEquals("image/webp",MediaController.detect("RIFF0000WEBP".getBytes(java.nio.charset.StandardCharsets.US_ASCII)));
  assertEquals("image/gif",MediaController.detect("GIF89a".getBytes(java.nio.charset.StandardCharsets.US_ASCII)));
  assertThrows(ResponseStatusException.class,()->MediaController.detect("<svg onload='alert(1)'>".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
 }
}

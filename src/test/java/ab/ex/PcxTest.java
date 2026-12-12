package ab.ex;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

public class PcxTest {

  @Test
  @Disabled
  void pcxPng() throws IOException {
    List<String> files = Files.list(Paths.get(".")).map(p -> p.toString())
        .filter(p -> p.endsWith(".PCX")).collect(Collectors.toList());
    for (String file : files) {
      BufferedImage image = Pcx.loadPcx(Files.readAllBytes(Paths.get(file)));
      ImageIO.write(image, "png", new File(file + ".png"));
    }
  }

}

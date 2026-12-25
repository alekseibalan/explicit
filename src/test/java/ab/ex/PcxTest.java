/*
 * Copyright (C) 2026 Aleksei Balan
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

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

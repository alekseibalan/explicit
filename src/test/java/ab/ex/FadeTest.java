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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.function.BiFunction;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

public class FadeTest {

  int rgbDiff(int c1, int c2) {
    return Math.abs((c1 >> 16 & 0xFF) - (c2 >> 16 & 0xFF)) +
        Math.abs((c1 >> 8 & 0xFF) - (c2 >> 8 & 0xFF)) + Math.abs((c1 & 0xFF) - (c2 & 0xFF));
  }

  int rgbSub(int c1, int c2) {
    return (c1 >> 16 & 0xFF) - (c2 >> 16 & 0xFF) + (c1 >> 8 & 0xFF) - (c2 >> 8 & 0xFF) + (c1 & 0xFF) - (c2 & 0xFF);
  }

  double sweep(BufferedImage expected, BufferedImage source, BiFunction<Integer, Double, Integer> function) {
    int sweepSteps = 1000;
    int difference = Integer.MAX_VALUE;
    int result = 0;
    int width = source.getWidth();
    int height = source.getHeight();
    if (width != expected.getWidth() || height != expected.getHeight()) throw new IllegalStateException();
    for (int i = 0; i <= sweepSteps; i++) {
      double time = i / (double) sweepSteps;
      int d = 0;
      for (int y = 0; y < height; y++) {
        for (int x = 0; x < width; x++) {
          int rgb = source.getRGB(x, y);
          // if (rgbDiff(rgb, 0) < 20)
              d += rgbDiff(expected.getRGB(x, y), function.apply(rgb, time));
        }
      }
      if (d < difference) {
        difference = d;
        result = i;
      }
    }
    return result / (double) sweepSteps;
  }

  void fadeFunction(BufferedImage[] images, BufferedImage image, BiFunction<Integer, Double, Integer> function) {
    int[] histogram = new int[64];
    for (int i = 0; i < images.length; i++) {
      BufferedImage testImage = images[i];
      int width = image.getWidth();
      int height = image.getHeight();
      assertEquals(width, testImage.getWidth());
      assertEquals(height, testImage.getHeight());
      double time = sweep(testImage, image, function);
      Arrays.fill(histogram, 0);
      for (int y = 0; y < height; y++) {
        for (int x = 0; x < width; x++) {
          int source = image.getRGB(x, y);
          int expected = testImage.getRGB(x, y);
          int actual = function.apply(source, time);
          for (int c = 0; c < 3; c++) {
            int cs = source >> c * 8 & 0xFF;
            int ce = expected >> c * 8 & 0xFF;
            int ca = actual >> c * 8 & 0xFF;
            histogram[cs / 4] += ce - ca;
          }
        }
      }
      StringBuilder s = new StringBuilder();
      for (int x = 0; x < histogram.length; x++) {
        int y = Math.min(Math.abs(histogram[x]) / 0x4000, 25);
        s.append(histogram[x] == 0 ? '.' : (char) (y + (histogram[x] < 0 ? 'a' : 'A')));
      }
      s.append(' ').append(time);
      System.out.println(s);
    }
  }

  @Test
  @Disabled
  void testWhiteout() throws IOException {
    BufferedImage image = ImageIO.read(Files.newInputStream(Paths.get("assets/explicit/CREDITS.GIF")));
    BufferedImage[] images = new BufferedImage[4];
    images[0] = image;
    for (int i = 1; i < 4; i++) { // TDD ftw
      images[i] = ImageIO.read(getClass().getResourceAsStream("credits_w" + i + ".png"));
    }
    fadeFunction(images, image, Fade::whiteout);
    assertEquals(255 * 3, rgbDiff(0xFF00FF00, 0xFF00FF));
    assertEquals(4, rgbDiff(0x010203, 0x030201));
  }
}

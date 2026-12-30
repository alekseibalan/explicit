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
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.util.Set;

public class Fade {
  static final double W_MAX = 0xfF / 255.0; // 0xCF / 255.0;

  @Deprecated
  public static double whiteout(double c, double time) {
    c = c > time * 1.15 ? c : 0;
    c = c * (1 - time) + W_MAX * time;
    return Math.max(c, time);
  }
  @Deprecated
  static int whiteout(int color, double time) {
    for (int i = 0; i < 3; i++) {
      double c = (color >> i * 8 & 0xFF) / 255.0;
      c = whiteout(c, time);
      color = color & ~(0xFF << i * 8) | (int) (c * 255) << i * 8;
    }
    return color;
  }
  public static void whiteout(BufferedImage image, double time) {
    int white = (int) (time * 255);
    DataBuffer buffer = image.getRaster().getDataBuffer();
    int size = buffer.getSize();
    for (int i = 0; i < size; i++) {
      int c = buffer.getElem(i);
      if ((c & 0xFF) < white) c = c & ~0xFF | white;
      if ((c >> 8 & 0xFF) < white) c = c & ~0xFF00 | white << 8;
      if ((c >> 16 & 0xFF) < white) c = c & ~0xFF0000 | white << 16;
      buffer.setElem(i, c);
    }
  }
  public static void blackout(BufferedImage image, double time) {
    int b = Math.max(0, (int) (time * 255));
    DataBuffer buffer = image.getRaster().getDataBuffer();
    int size = buffer.getSize();
    for (int i = 0; i < size; i++) {
      int c = buffer.getElem(i);
      int cr = c >> 16 & 0xFF;
      int cg = c >> 8 & 0xFF;
      int cb = c & 0xFF;
      c = c & 0xFF000000 | Math.max(0, cr - b) << 16 | Math.max(0, cg - b) << 8 | Math.max(0, cb - b);
      buffer.setElem(i, c);
    }
  }
  // simple fill/fadeout, time = [0, 1]
  public static void fill(BufferedImage image, double time, int color) {
    // assert time >= 0 && time <= 1;
    if (time <= 0) return;
    Graphics2D graphics = image.createGraphics();
    if (time >= 1) { // unconditional fill, supports transparent color
      graphics.setBackground(new Color(color));
      graphics.clearRect(0, 0, image.getWidth(), image.getHeight());
    } else {
      graphics.setColor(new Color(color));
      graphics.setComposite(AlphaComposite.SrcOver.derive((float) time));
      graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
    }
  }

  public static void multiply(BufferedImage rgbImage, int color) {
    if (!IMAGE_TYPE_RGB.contains(rgbImage.getType())) throw new IllegalStateException("rgb");
    if ((color & 0xFF000000) != 0xFF000000) throw new IllegalStateException("transparency");
    int mr = color >> 16 & 0xFF, mg = color >> 8 & 0xFF, mb = color & 0xFF;
    DataBuffer buffer = rgbImage.getRaster().getDataBuffer();
    for (int c, r, g, b, i = 0; i < buffer.getSize(); i++) {
      c = buffer.getElem(i);
      r = c >> 16 & 0xFF; g = c >> 8 & 0xFF; b = c & 0xFF;
      buffer.setElem(i, c & 0xFF000000 | mr * r / 0xFF << 16 | mg * g / 0xFF << 8 | mb * b / 0xFF);
    }
  }
  static final Set<Integer> IMAGE_TYPE_RGB = Set.of(BufferedImage.TYPE_INT_RGB, BufferedImage.TYPE_INT_ARGB);

}

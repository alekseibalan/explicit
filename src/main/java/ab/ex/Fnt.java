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

import java.awt.Point;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;

public class Fnt {

  public static final int SP_W = 1;
  final int[] pal;
  final byte[] fnt;
  final int[] index = new int[0x80];

  public Fnt(int[] pal, byte[] fnt, String chars) {
    this.pal = pal;
    this.fnt = fnt;
    for (int i = 0, c = 0; i < fnt.length; i++) {
      if (fnt[i] == 0) continue;
      index[chars.charAt(c++)] = i;
      i += (fnt[i++] & 0xFF) * (fnt[i++] & 0xFF) + 2;
    }
  }

  public static int[] sixBit(byte[] pal) {
    byte[] eightBit = new byte[pal.length];
    for (int i = 0; i < pal.length; i++) {
      int c = pal[i];
      eightBit[i] = (byte) (c << 2 | c >>> 4);
    }
    int[] rgb = new int[pal.length / 3];
    for (int i = 0, j = 0; j < pal.length; i++) {
      byte r = eightBit[j++];
      byte g = eightBit[j++];
      byte b = eightBit[j++];
      rgb[i] = 0xFF000000 | r << 16 & 0xFF0000 | g << 8 & 0xFF00 | b & 0xFF;
    }
    return rgb;
  }

  void print(DataBuffer buffer, int f, Point r, int width, boolean visible) {
    if (f == 0) throw new IllegalStateException();
    int w = fnt[f++] & 0xFF;
    int h = fnt[f++] & 0xFF;
    int h1 = fnt[f++] & 0xFF;
    int w1 = fnt[f++];
    r.x -= w1;
    int size = buffer.getSize();
    if (visible) {
      for (int y = 0; y < h; y++) {
        int iy = (y + r.y + h1) * width + r.x;
        if (iy >= size) break;
        for (int x = 0; x < w; x++) {
          int color = fnt[f++] & 0xFF;
          if (color > 0) buffer.setElem(iy + x, pal[color]);
        }
      }
    }
    r.x += w + SP_W;
    // System.out.println(" " + w + " " + h + " " + h1 + " " + w1);
  }

  public void print(BufferedImage image, Point point, char c, boolean visible) {
    print(image, point, c, visible, 0, 0);
  }

  public void print(BufferedImage image, Point point, char c, boolean visible, int lineSpacing, int left) {
    DataBuffer buffer = image.getRaster().getDataBuffer();
    int width = image.getWidth();
    if (c == '\n') {
      point.x = left;
      point.y += lineSpacing;
    } else print(buffer, index[c], point, width, visible);
  }

  public void print(BufferedImage image, String s, Point point) {
    print(image, s, point, 0, 0);
  }

  public void print(BufferedImage image, String s, Point point, int lineSpacing, int left) {
    DataBuffer buffer = image.getRaster().getDataBuffer();
    int width = image.getWidth();
    for (char c : s.toCharArray()) {
      // System.out.print(c);
      if (c == '\n') {
        point.x = left;
        point.y += lineSpacing;
      } else print(buffer, index[c], point, width, true);
    }
  }

}

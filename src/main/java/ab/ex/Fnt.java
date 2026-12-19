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
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;

public class Fnt {

  public static final int SP_W = 1;
  final int[] pal;
  final byte[] fnt;
  final int[] index = new int[0x80];

  public Fnt(byte[] pal, byte[] fnt, String chars) {
    this.fnt = fnt;
    for (int i = 0, c = 0; i < fnt.length; i++) {
      if (fnt[i] == 0) continue;
      index[chars.charAt(c++)] = i;
      i += fnt[i++] * fnt[i++] + 2;
    }
    this.pal = new int[pal.length / 3];
    for (int i = 0, j = 0; j < pal.length; i++) {
      byte r = pal[j++];
      byte g = pal[j++];
      byte b = pal[j++];
      this.pal[i] = 0xFF000000 | r << 16 & 0xFF0000 | g << 8 & 0xFF00 | b & 0xFF;
    }
  }

  public static byte[] sixBit(byte[] pal) {
    byte[] eightBit = new byte[pal.length];
    for (int i = 0; i < pal.length; i++) {
      int c = pal[i];
      eightBit[i] = (byte) (c << 2 | c >>> 4);
    }
    return eightBit;
  }

  void print(DataBuffer buffer, int f, Rectangle r) {
    if (f == 0) throw new IllegalStateException();
    int w = fnt[f++];
    int h = fnt[f++];
    int h1 = fnt[f++];
    int w1 = fnt[f++];
    r.x -= w1;
    for (int y = 0; y < h; y++) {
      for (int x = 0; x < w; x++) {
        int color = fnt[f++] & 0xFF;
        if (color > 0) buffer.setElem((y + r.y + h1) * r.width + r.x + x, pal[color]);
      }
    }
    r.x += w + SP_W;
    // System.out.println(" " + w + " " + h + " " + h1 + " " + w1);
  }

  public void print(BufferedImage image, String s, Point point) {
    print(image, s, new Rectangle(point));
  }

  public void print(BufferedImage image, String s, Rectangle point) {
    DataBuffer buffer = image.getRaster().getDataBuffer();
    Rectangle r = new Rectangle(point.x, point.y, image.getWidth(), 0);
    for (char c : s.toCharArray()) {
      System.out.print(c);
      if (c == '\n') {
        r = new Rectangle(point.x, r.y + point.height, r.width, r.height);
      } else print(buffer, index[c], r);
    }
  }

}

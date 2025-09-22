/*
 * Copyright (C) 2025 Aleksei Balan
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

package ab.hexp;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class Pcx {

  public static BufferedImage loadPcx(byte[] fileBytes) {
    ByteBuffer buffer = ByteBuffer.wrap(fileBytes).order(ByteOrder.LITTLE_ENDIAN);
    if (buffer.get() != 0x0A) throw new IllegalStateException("signature");
    if ((buffer.get() & 0xFF) > 5) throw new IllegalStateException("version");
    if (buffer.get() != 1) throw new IllegalStateException("encoding");
    int bits = buffer.get();
    if (bits != 8) throw new IllegalStateException("bits");
    int xmin = buffer.getShort();
    int ymin = buffer.getShort();
    int xmax = buffer.getShort();
    int ymax = buffer.getShort();
    int hdpi = buffer.getShort();
    int vdpi = buffer.getShort();
    byte[] colorMap16 = new byte[0x30];
    byte[] colorMap256 = new byte[0x300];
    buffer.get(colorMap16);
    if (buffer.get() != 0) throw new IllegalStateException("reserved");
    int colorPlanes = buffer.get();
    int colorPlaneBytes = buffer.getShort();
    int grayscale = buffer.getShort();
    int hres = buffer.getShort();
    int vres = buffer.getShort();
    byte[] reserved = new byte[54];
    buffer.get(reserved);
    //for (int i = 0; i < reserved.length; i++) if (reserved[i] != 0) throw new IllegalStateException("reserved");
    int w = xmax + 1;
    int h = ymax + 1;
    byte[] bytes = new byte[w * h];
    int bp = 0;
    byte b;
    int length;
    while (bp < bytes.length) {
      b = buffer.get();
      length = 1;
      if ((b & 0xC0) == 0xC0) {
        length = b & 0x3F;
        b = buffer.get();
      }
      for (; length > 0 && bp < bytes.length; length--) bytes[bp++] = b;
    }
    if (buffer.remaining() == 0x301) {
      if (buffer.get() != 0x0C) throw new IllegalStateException("colormap signature");
      buffer.get(colorMap256);
    }
    if (buffer.hasRemaining()) throw new IllegalStateException("size");

    BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
    int[] rgb = new int[0x100];
    for (int i = 0, j = 0; i < 0x100; i++) {
      rgb[i] = colorMap256[j++] << 16 & 0xFF0000 | colorMap256[j++] << 8 & 0xFF00 | colorMap256[j++] & 0xFF;
    }
    bp = 0;
    for (int y = 0; y < h; y++) {
      for (int x = 0; x < w; x++) {
        image.setRGB(x, y, rgb[bytes[bp++] & 0xFF]);
      }
    }
    try {
      ImageIO.write(image, "png", new File("assets/test.png"));
    } catch (IOException e) {
    }
    return image;
  }

}

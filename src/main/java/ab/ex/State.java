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
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

import ab.nbsnk.Engine3d;
import ab.nbsnk.Obj;

public class State {

  public Engine3d engine3d;
  public BufferedImage screenImage;

  public byte[] readAllBytes(String file) {
    try {
      return Files.readAllBytes(Paths.get(file));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  public Obj readGvo(String file) {
    Obj obj = Gvo.loadGvo(readAllBytes(file), false);
    if (obj.normal != null) Obj.normalizeNormal(obj);
    if (obj.texture == null) obj.texture = new double[]{0, 0,};
    // preprocess from Unity to nbsnk coordinates, invert z
    for (int i = 2; i < obj.vertex.length; i += 3) obj.vertex[i] *= -1;
    for (int i = 2; i < obj.normal.length; i += 3) obj.normal[i] *= -1;
    for (int i = 0; i < obj.face.length; i += 9) {
      int[] a = Arrays.copyOfRange(obj.face, i, i + 3);
      System.arraycopy(obj.face, i + 3, obj.face, i, 3);
      System.arraycopy(a, 0, obj.face, i + 3, 3);
    }
    return obj;
  }

  public BufferedImage rgb(int w, int h, BufferedImage image) {
    if (w == 0 && h == 0) { w = image.getWidth(); h = image.getHeight(); }
    BufferedImage rgb = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    rgb.createGraphics().drawImage(image, 0, 0, w, h, null);
    return rgb;
  }

}

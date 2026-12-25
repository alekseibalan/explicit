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
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Objects;

import javax.imageio.ImageIO;

import ab.nbsnk.Engine3d;

public class State {

  public Engine3d engine3d;
  public BufferedImage screenImage;
  public Loader loader = new Loader();
  public Fnt font;
  public BufferedImage[] video = new BufferedImage[0x100];

  public State() {
    byte[] bytes = loader.raw("ancientu");
    int[] pal = {0, 0xFF868686, 0xFF8E8E8E, 0xFF969696, 0xFF9E9E9E, 0xFFA6A6A6, 0xFFAEAEAE, 0xFFB6B6B6,
        0xFFBEBEBE, 0xFFC7C7C7, 0xFFCFCFCF, 0xFFD7D7D7, 0xFFDFDFDF, 0xFFE7E7E7, 0xFFEFEFEF, 0xFFF7F7F7}; // opaque
    pal = new int[]{0, 0xB4BEBEBE, 0xBFBEBEBE, 0xC9BEBEBE, 0xD4BEBEBE, 0xDFBEBEBE, 0xEABEBEBE, 0xF4BEBEBE,
        0xFFBEBEBE, 0xFFC7C7C7, 0xFFCFCFCF, 0xFFD7D7D7, 0xFFDFDFDF, 0xFFE7E7E7, 0xFFEFEFEF, 0xFFF7F7F7}; // transparent
    font = new Fnt(pal, bytes, " !#$%&'()*,-./0123456789:;?ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz");
    // video
    String[] libs = {"girls2", "guy100", "guy200", "guy300"};
    int iv = 0;
    BufferedImage img;
    for (String lib : libs) {
      Map<String, byte[]> map = new Jlib().apply(loader.raw(lib));
      assert map.size() == 64 : "map size " + map.size();
      for (int i = 0; i < 64; i++) {
        String key = String.format("%s%02d.GIF", lib.toUpperCase(), i + 1);
        ByteArrayInputStream stream = new ByteArrayInputStream(Objects.requireNonNull(map.get(key)));
        try {
          img = ImageIO.read(stream); // 4 bit indexed
        } catch (IOException e) {
          throw new UncheckedIOException(e);
        }
        assert 160 == img.getWidth() && 100 == img.getHeight();
        video[iv++] = img;
        // BufferedImage rgb = new BufferedImage(indexed.getWidth(), indexed.getHeight(), BufferedImage.TYPE_INT_ARGB);
        // rgb.createGraphics().drawImage(indexed, 0, 0, null);
      }
    }
    assert iv == 0x100;
  }

  public void fit(BufferedImage s, BufferedImage d) {
    int w = Math.min(s.getWidth() * d.getHeight() / s.getHeight(), d.getWidth());
    int h = Math.min(s.getHeight() * d.getWidth() / s.getWidth(), d.getHeight());
    d.createGraphics().drawImage(s, (d.getWidth() - w) / 2, (d.getHeight() - h) / 2, w, h, null);
  }

  public void fill(BufferedImage s, BufferedImage d) {
    int w = Math.max(s.getWidth() * d.getHeight() / s.getHeight(), d.getWidth());
    int h = Math.max(s.getHeight() * d.getWidth() / s.getWidth(), d.getHeight());
    d.createGraphics().drawImage(s, (d.getWidth() - w) / 2, (d.getHeight() - h) / 2, w, h, null);
  }

  @Deprecated
  public BufferedImage rgb(int w, int h, BufferedImage image) {
    if (w == 0 && h == 0) { w = image.getWidth(); h = image.getHeight(); }
    BufferedImage rgb = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    rgb.createGraphics().drawImage(image, 0, 0, w, h, null);
    return rgb;
  }

}

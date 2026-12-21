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

import ab.nbsnk.Engine3d;

public class State {

  public Engine3d engine3d;
  public BufferedImage screenImage;
  public Loader loader = new Loader();
  public Fnt font;

  public State() {
    byte[] bytes = loader.raw("ancientu");
    int[] pal = {0, 0xFF868686, 0xFF8E8E8E, 0xFF969696, 0xFF9E9E9E, 0xFFA6A6A6, 0xFFAEAEAE, 0xFFB6B6B6,
        0xFFBEBEBE, 0xFFC7C7C7, 0xFFCFCFCF, 0xFFD7D7D7, 0xFFDFDFDF, 0xFFE7E7E7, 0xFFEFEFEF, 0xFFF7F7F7}; // opaque
    pal = new int[]{0, 0x87FFFFFF, 0x8FFFFFFF, 0x97FFFFFF, 0x9FFFFFFF, 0xA7FFFFFF, 0xAFFFFFFF, 0xB7FFFFFF,
        0xBFFFFFFF, 0xC7FFFFFF, 0xCFFFFFFF, 0xD7FFFFFF, 0xDFFFFFFF, 0xE7FFFFFF, 0xEFFFFFFF, 0xF7FFFFFF}; // transparent
    font = new Fnt(pal, bytes, " !#$%&'()*,-./0123456789:;?ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz");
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

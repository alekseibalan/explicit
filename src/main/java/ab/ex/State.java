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

  @Deprecated
  public BufferedImage rgb(int w, int h, BufferedImage image) {
    if (w == 0 && h == 0) { w = image.getWidth(); h = image.getHeight(); }
    BufferedImage rgb = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    rgb.createGraphics().drawImage(image, 0, 0, w, h, null);
    return rgb;
  }

}

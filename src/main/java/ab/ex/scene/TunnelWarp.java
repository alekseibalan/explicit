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

package ab.ex.scene;

import java.awt.image.BufferedImage;

import ab.ex.Caption;
import ab.ex.ExCsv;
import ab.ex.Fade;
import ab.ex.State;

public class TunnelWarp implements Scene {

  State state;
  Caption caption;
  BufferedImage tile;
  BufferedImage infinity;

  @Override
  public void run(int timecode, long nano) {
    timecode = timecode / 4 * 3 + timecode % 4;
    BufferedImage image = state.screenImage;
    int tw = tile.getWidth();
    int th = tile.getHeight();
    int width = image.getWidth(), height = image.getHeight();
    int w2 = width / 2, h2 = height / 2;
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        int dx = x - w2, dy = y - h2;
        double r = Math.sqrt(dx * dx + dy * dy) / h2;
        if (r < 0.05) continue;
        r = 1 / r;
        double a = (Math.atan2(dy, -dx) / Math.PI) + 1;
        // animation of r and a
        r += timecode / 100.;
        a += 0.5 * (Math.sin(r * 4) / Math.PI + 1); // <- 3S#1 effect of the year
        r += timecode / 100.;
        // image.setRGB(x, y, (int) (r * 0x80) << 8 | (int) (a * 0x80) | 0xFF000000);
        // image.setRGB(x, y, ((int) (a * 8) & 1) << 15 | ((int) (r * 8) & 1) << 7 | 0xFF000000);
        image.setRGB(x, y, tile.getRGB((int) (a * tw / 2) % tw, (int) (r * th / 2) % th));
      }
    }
    state.fill(infinity, state.screenImage);
    caption.drawImage(state.screenImage);
    Fade.fill(state.screenImage, (0x40 - timecode) / 64., -1);
    Fade.fill(state.screenImage, (timecode - 0x280) / 128., 0xFF000000);
  }

  @Override
  public void open(State state, byte[] motion) {
    this.state = state;
    caption = new Caption(state.fnt("excolor",
        new int[]{0, 0xFF512CA6, 0xFF512C96, 0xFF51518E, 0xFF6561A6, 0xFF7D6DC3, 0xFF9E79DF}, "CEILPXit"));
    caption.text("E", 1, 32);
    caption.text("X", 48, 51);
    caption.text("P", 103, 42);
    caption.text("L", 145, 33);
    caption.text("I", 182, 43);
    caption.text("C", 212, 38);
    caption.text("i", 254, 57);
    caption.text("t", 289, 38);
    caption.update(0);
    tile = state.image("tunneltx");
    BufferedImage image = state.screenImage;
    int width = image.getWidth(), height = image.getHeight();
    infinity = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    int w2 = width / 2, h2 = height / 2;
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        int dx = x - w2, dy = y - h2;
        double r = Math.sqrt(dx * dx + dy * dy) / h2;
        int a = (int) (Math.max(0, 1 - Math.max(0, r - 0.06) * 2) * 0xFF);
        infinity.setRGB(x, y, a << 24 | 0xAA3630);
      }
    }
  }

  @Override
  public void close() {
  }

  @Override
  public byte[] validate(ExCsv csv) {
    return null;
  }

}

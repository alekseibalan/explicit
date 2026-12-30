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

public class Loading implements Scene {

  BufferedImage image;
  Caption caption;

  @Override
  public void run(int timecode, long nano) {
    Fade.fill(image, 1, 0xFF000000);
    caption.texts[0].string = String.format("%%%.1f", (timecode & 0xFF) / 2.55);
    caption.update(0);
    caption.drawImage(image);
  }

  @Override
  public void open(State state, byte[] motion) {
    image = state.screenImage;
    caption = new Caption(state.font);
    caption.text("", 2, 3);
    caption.text("Loading and Decrunching...", 2, -19);
  }

  @Override
  public void close() {
  }

  @Override
  public byte[] validate(ExCsv csv) {
    return null;
  }

}

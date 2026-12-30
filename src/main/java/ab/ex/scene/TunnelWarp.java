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

import ab.ex.Caption;
import ab.ex.ExCsv;
import ab.ex.Fade;
import ab.ex.State;

public class TunnelWarp implements Scene {

  State state;
  Caption caption;

  @Override
  public void run(int timecode, long nano) {
    Fade.fill(state.screenImage, 1, 0xFF663300);
    caption.drawImage(state.screenImage);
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
  }

  @Override
  public void close() {
  }

  @Override
  public byte[] validate(ExCsv csv) {
    return null;
  }

}

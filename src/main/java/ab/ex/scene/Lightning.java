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

import ab.ex.ExCsv;
import ab.ex.State;

public class Lightning implements Scene {

  State state;
  BufferedImage exbw;

  @Override
  public void run(int timecode, long nano) {
    state.fit(exbw, state.screenImage);
  }

  @Override
  public void open(State state, byte[] motion) {
    this.state = state;
    exbw = state.image("exbw");
  }

  @Override
  public void close() {
  }

  @Override
  public byte[] validate(ExCsv csv) {
    return null;
  }

}

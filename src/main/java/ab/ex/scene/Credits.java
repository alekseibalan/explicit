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
import ab.ex.Fade;
import ab.ex.State;

public class Credits implements Scene {

  BufferedImage screen;
  BufferedImage credits;

  @Override
  public void run(int timecode, long nano) {
    screen.getGraphics().drawImage(credits, 0, 0, null);
    int t = (timecode >> 2) * 3 + (timecode & 3);
    if (t <= 0x80) Fade.whiteout(screen, 1 - (t / (double) 0x80));
    if (timecode >= 0x300) Fade.blackout(screen, ((timecode - 0x300) >> 2) / (double) 0x20);
  }

  @Override
  public void open(State state, byte[] motion) {
    screen = state.screenImage;
    credits = new BufferedImage(screen.getWidth(), screen.getHeight(), BufferedImage.TYPE_INT_RGB);
    state.fit(state.loader.image("credits"), credits);
  }

  @Override
  public void close() {
  }

  @Override
  public byte[] validate(ExCsv csv) {
    return null;
  }

}

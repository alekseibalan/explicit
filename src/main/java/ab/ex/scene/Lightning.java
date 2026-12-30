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

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import ab.ex.ExCsv;
import ab.ex.Fade;
import ab.ex.State;

public class Lightning implements Scene { // TODO: blur

  private static final int TC_CENTER = 0x180;
  State state;
  BufferedImage screen;
  int[] artTime;
  int timecode;
  Random random;

  @Override
  public void run(int timecode, long nano) {
    timecode = timecode / 4 * 3 + timecode % 4;
    if (this.timecode == timecode) return;
    this.timecode = timecode;
    // dim last screen, draw the lines
    Fade.multiply(screen, 0xFFCCCCE6); // 1/2 of 0xFF999ACE
    Graphics2D graphics = screen.createGraphics();
    int x = 356/2 + TC_CENTER - timecode;
    random.setSeed(timecode);
    int lx = x, ly = 0;
    for (int y = 1; y < 20; y++) {
      int ny = y * 10 + random.nextInt(8) - 4;
      int nx = (random.nextInt(200) - 100) * Math.min(60, 100 - Math.abs(100 - ny)) / 80 + x;
      graphics.drawLine(lx, ly, nx, ny);
      lx = nx; ly = ny;
    }
    graphics.drawLine(lx, ly, x, 199);
    // upscale the screen, draw the art
    state.fill(screen, state.screenImage);
    DataBuffer buffer = screen.getRaster().getDataBuffer();
    for (int i = 0; i < artTime.length; i += 2) if (artTime[i] <= timecode) buffer.setElem(artTime[i + 1], 0xFFBFBFE4);
  }

  @Override
  public void open(State state, byte[] motion) {
    this.state = state;
    screen = new BufferedImage(356, 200, BufferedImage.TYPE_INT_RGB); // fill 355.6
    BufferedImage exbw = state.image("exbw");
    // random art animation
    random = new Random(0);
    List<Integer> pixels = new ArrayList<>();
    for (int i = 0; i < 320 * 200; i++) if ((exbw.getRGB(i % 320, i / 320) & 0xFF) >= 0x80) {
      int x = i % 320;
      pixels.add(320/2 + TC_CENTER - x + random.nextInt(80) - 40);
      pixels.add(i / 320 * 356 + (356 - 320) / 2 + x);
    }
    artTime = pixels.stream().mapToInt(a -> a).toArray();
  }

  @Override
  public void close() {
  }

  @Override
  public byte[] validate(ExCsv csv) {
    return null;
  }

}

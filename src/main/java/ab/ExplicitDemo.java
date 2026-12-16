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

package ab;

import java.awt.Dimension;
import java.awt.image.BufferedImage;

import ab.ex.ExCsv;
import ab.ex.State;
import ab.ex.scene.Bouncing;
import ab.ex.scene.Empty;
import ab.ex.scene.Scene;
import ab.jnc3.Screen;
import ab.nbsnk.EngineFx;
import ab.nbsnk.EngineNbs;
import ab.s3m.S3mContainer;
import ab.s3m.Squeaker3m;

/**
 * The demo uses left-handed Y-up coordinate system, like Unity.
 */
public class ExplicitDemo implements Runnable {

  static final int MUSIC_ROWS = 94 * 64 - 32;

  boolean open;

  static int timecode(Squeaker3m player) {
    return (player.row << 2 | player.tick) - 12;
  }

  @Override
  public void run() {
    Scene[] scenes = {new Empty(), new Bouncing(), new Empty()};
    byte[][] motion = new byte[scenes.length][];
    ExCsv exc = new ExCsv();
    for (int i = 0; i < motion.length; i++) motion[i] = scenes[i].validate(exc);
    int scene = 0;

    Screen screen = new Screen();
    screen.image = new BufferedImage(640, 400, BufferedImage.TYPE_INT_RGB);
    screen.preferredSize = new Dimension(640, 400);
    State state = new State();
    state.screenImage = screen.image;
    Squeaker3m player = new Squeaker3m(S3mContainer.fromBytes(state.readAllBytes("TEKREMIX.S3M")));
    player.row = 0x0B00 / 4;
    state.engine3d = new EngineFx().open(screen.image);
    player.open();

    open = true;
    screen.keyListener = key -> { if (key.equals("Esc")) open = false; };
    scenes[scene].open(state, motion[scene]);
    long nano = System.nanoTime();
    while (open) {
      int timecode = timecode(player);
      while (scene < scenes.length - 1 && scenes[scene + 1].startTimecode() <= timecode) {
        scenes[scene].close();
        scene++;
        scenes[scene].open(state, motion[scene]);
        nano = System.nanoTime();
      }
      timecode = timecode(player);
      scenes[scene].run(timecode, System.nanoTime() - nano);
      screen.update();
      try { Thread.sleep(1); } catch (InterruptedException ignore) {}
    }
    state.engine3d.close();
    screen.close();
    player.close();
  }

  public static void main(String[] args) {
    new ExplicitDemo().run();
  }

}

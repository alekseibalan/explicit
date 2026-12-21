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
import ab.ex.scene.Placeholder;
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
    Scene[] scenes = {
      new Placeholder(0x0000, "Loading"),
      new Placeholder(0x0000, "Lightning"),
      new Placeholder(0x0400, "TunnelWarp"),
      new Placeholder(0x0800, "AsmCode"),
      new Bouncing(), // 0x0C00
      new Empty(), // 0x1000
      new Placeholder(0x1100, "Refraction"),
      new Placeholder(0x1900, "Timeline"),
      new Placeholder(0x2F00, "Transparency"),
      new Placeholder(0x3500, "Phishies"),
      new Placeholder(0x4480, "FlyingCubes"),
      new Placeholder(0x4600, "HoldVideo"),
      new Placeholder(0x4700, "LazyCubes"),
      new Placeholder(0x5300, "UpClose"),
      new Placeholder(0x5B00, "Credits"),
      new Placeholder(0x5F00, ""),
    };
    byte[][] motion = new byte[scenes.length][];
    ExCsv exc = new ExCsv();
    for (int i = 0; i < motion.length; i++) motion[i] = scenes[i].validate(exc);
    int scene = 0;
    State state = new State();

    Screen screen = new Screen();
    screen.image = new BufferedImage(640, 360, BufferedImage.TYPE_INT_RGB);
    screen.preferredSize = new Dimension(640, 360);
    state.screenImage = new BufferedImage(640, 360, BufferedImage.TYPE_INT_RGB);
    Squeaker3m player = new Squeaker3m(S3mContainer.fromBytes(state.loader.raw("tekremix")));
    player.row = 0x0B00 / 4;
    state.engine3d = new EngineFx().open(state.screenImage);
    player.open();

    open = true;
    screen.keyListener = key -> { if (key.equals("Esc")) open = false; };
    int timecode = timecode(player);
    while (scenes[scene + 1].startTimecode() <= timecode) scene++;
    scenes[scene].open(state, motion[scene]);
    long nano = System.nanoTime();
    while (open) {
      timecode = timecode(player);
      scenes[scene].run(timecode, System.nanoTime() - nano);
      screen.image.createGraphics().drawImage(state.screenImage, 0, 0, null);
      screen.update();
      try { Thread.sleep(1); } catch (InterruptedException ignore) {}
      timecode = timecode(player);
      while (scenes[scene + 1].startTimecode() <= timecode) {
        scenes[scene].close();
        scene++;
        if (scene >= scenes.length - 1) { open = false; break; } // last scene is the exit timestamp
        scenes[scene].open(state, motion[scene]);
        nano = System.nanoTime();
      }
    }
    state.engine3d.close();
    screen.close();
    player.close();
  }

  public static void main(String[] args) {
    new ExplicitDemo().run();
  }

}

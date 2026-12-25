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
import ab.ex.scene.Credits;
import ab.ex.scene.Empty;
import ab.ex.scene.Placeholder;
import ab.ex.scene.Upclose;
import ab.jnc3.Screen;
import ab.nbsnk.EngineFx;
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
      new Scene(0x0000, new Placeholder("Loading")),
      new Scene(0x0000, new Placeholder("Lightning")),
      new Scene(0x0400, new Placeholder("TunnelWarp")),
      new Scene(0x0800, new Placeholder("AsmCode")),
      new Scene(0x0C00, new Bouncing()),
      new Scene(0x1000, new Empty()),
      new Scene(0x1100, new Placeholder("Refraction")),
      new Scene(0x1900, new Placeholder("Timeline")),
      new Scene(0x2F00, new Placeholder("Transparency")),
      new Scene(0x3500, new Placeholder("Phishies")),
      new Scene(0x4480, new Placeholder("FlyingCubes")),
      new Scene(0x4600, new Placeholder("HoldVideo")),
      new Scene(0x4700, new Placeholder("LazyCubes")),
      new Scene(0x5358, new Upclose()),
      new Scene(0x5B00, new Credits()),
      new Scene(0x5F00, new Placeholder("")),
    };
    byte[][] motion = new byte[scenes.length][];
    ExCsv exc = new ExCsv();
    for (int i = 0; i < motion.length; i++) motion[i] = scenes[i].scene.validate(exc);
    int scene = 0;
    State state = new State();

    Dimension preferredSize = new Dimension(640, 360);
    // Dimension preferredSize = new Dimension(2 * 640, 2 * 360); // HD
    Screen screen = new Screen();
    screen.image = new BufferedImage(preferredSize.width, preferredSize.height, BufferedImage.TYPE_INT_RGB);
    screen.preferredSize = preferredSize;
    state.screenImage = new BufferedImage(preferredSize.width, preferredSize.height, BufferedImage.TYPE_INT_RGB);
    Squeaker3m player = new Squeaker3m(S3mContainer.fromBytes(state.loader.raw("tekremix")));
    player.row = 0x0BC0 / 4;
    player.row = 0x5300 / 4;
    state.engine3d = new EngineFx().open(state.screenImage);
    player.open();

    open = true;
    screen.keyListener = key -> { if (key.equals("Esc")) open = false; };
    int timecode = timecode(player);
    while (scenes[scene + 1].startTimecode <= timecode) scene++;
    scenes[scene].scene.open(state, motion[scene]);
    long nano = System.nanoTime();
    while (open) {
      timecode = timecode(player) - scenes[scene].startTimecode;
      if (scenes[scene].scene instanceof Placeholder) timecode += scenes[scene].startTimecode;
      scenes[scene].scene.run(timecode, System.nanoTime() - nano);
      screen.image.createGraphics().drawImage(state.screenImage, 0, 0, null);
      screen.update();
      try { Thread.sleep(1); } catch (InterruptedException ignore) {}
      timecode = timecode(player);
      while (scenes[scene + 1].startTimecode <= timecode) {
        scenes[scene].scene.close();
        scene++;
        if (scene >= scenes.length - 1) { open = false; break; } // last scene is the exit timestamp
        scenes[scene].scene.open(state, motion[scene]);
        nano = System.nanoTime();
      }
    }
    state.engine3d.close();
    screen.close();
    player.close();
  }

  public static class Scene {
    int startTimecode; // starting timecode of the scene 8.6.2 pattern.row.tick
    ab.ex.scene.Scene scene;
    public Scene(int startTimecode, ab.ex.scene.Scene scene) {
      this.startTimecode = startTimecode;
      this.scene = scene;
    }
  }

  public static void main(String[] args) {
    new ExplicitDemo().run();
  }

}

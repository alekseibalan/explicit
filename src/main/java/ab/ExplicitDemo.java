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
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import ab.ex.ExCsv;
import ab.ex.State;
import ab.ex.scene.AsmCode;
import ab.ex.scene.Bouncing;
import ab.ex.scene.Credits;
import ab.ex.scene.Empty;
import ab.ex.scene.FlyingCubes;
import ab.ex.scene.HoldVideo;
import ab.ex.scene.Lightning;
import ab.ex.scene.Loading;
import ab.ex.scene.Phishies;
import ab.ex.scene.Placeholder;
import ab.ex.scene.Refraction;
import ab.ex.scene.Timeline;
import ab.ex.scene.Transparency;
import ab.ex.scene.TunnelWarp;
import ab.ex.scene.Upclose;
import ab.jnc3.Screen;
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
      new Scene(0x0000, new Loading()),
      new Scene(0x0000, new Lightning()),
      new Scene(0x0400, new TunnelWarp()),
      new Scene(0x0800, new AsmCode()),
      new Scene(0x0C00, new Bouncing()),
      new Scene(0x1000, new Empty()),
      new Scene(0x1100, new Refraction()),
      new Scene(0x1900, new Timeline()),
      new Scene(0x2F00, new Transparency()),
      new Scene(0x3500, new Phishies()),
      new Scene(0x4400, new FlyingCubes()),
      new Scene(0x4700, new HoldVideo()),
      new Scene(0x5358, new Upclose()),
      new Scene(0x5B00, new Credits()),
      new Scene(0x5F00, new Placeholder("")),
    };
    byte[][] motion = new byte[scenes.length][];
    ExCsv exc = null; // new ExCsv();
    for (int i = 0; i < motion.length; i++) {
      String name = scenes[i].scene.getClass().getSimpleName();
      try {
        if (exc == null) {
          InputStream stream = scenes[i].scene.getClass().getResourceAsStream(name + ".data");
          if (stream != null) motion[i] = stream.readAllBytes();
        } else {
          motion[i] = scenes[i].scene.validate(exc);
          if (motion[i] != null) Files.write(Paths.get(name + ".data"), motion[i]);
        }
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
    }
    int scene = 0;
    State state = new State();

    // state.screenImage = new BufferedImage(2 * 640, 2 * 360, BufferedImage.TYPE_INT_RGB); // HD
    Screen screen = new Screen();
    screen.preferredSize = new Dimension(state.screenImage.getWidth(), state.screenImage.getHeight());
    screen.image = new BufferedImage(screen.preferredSize.width, screen.preferredSize.height, BufferedImage.TYPE_INT_RGB);
    Squeaker3m player = new Squeaker3m(S3mContainer.fromBytes(state.raw("tekremix")));
    player.row = -0x40;
    state.open();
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
    state.close();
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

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
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

import javax.imageio.ImageIO;

import ab.ex.Bouncing;
import ab.ex.ExCsv;
import ab.ex.Gvo;
import ab.jnc3.Screen;
import ab.nbsnk.Engine3d;
import ab.nbsnk.EngineFx;
import ab.nbsnk.Obj;
import ab.nbsnk.Sketch2;
import ab.nbsnk.nodes.Shapes;

/**
 * The demo uses left-handed Y-up coordinate system, like Unity.
 */
public class ExplicitDemo implements Runnable {

  byte[] readAllBytes(String file) {
    try {
      return Files.readAllBytes(Paths.get(file));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  Obj readGvo(String file) {
    Obj obj = Gvo.loadGvo(readAllBytes(file), false);
    if (obj.normal != null) Obj.normalizeNormal(obj);
    if (obj.texture == null) obj.texture = new double[]{0, 0,};
    // preprocess from Unity to nbsnk coordinates, invert z
    for (int i = 2; i < obj.vertex.length; i += 3) obj.vertex[i] *= -1;
    for (int i = 2; i < obj.normal.length; i += 3) obj.normal[i] *= -1;
    for (int i = 0; i < obj.face.length; i += 9) {
      int[] a = Arrays.copyOfRange(obj.face, i, i + 3);
      System.arraycopy(obj.face, i + 3, obj.face, i, 3);
      System.arraycopy(a, 0, obj.face, i + 3, 3);
    }
    return obj;
  }

  static BufferedImage rgb(int w, int h, BufferedImage image) {
    if (w == 0 && h == 0) { w = image.getWidth(); h = image.getHeight(); }
    BufferedImage rgb = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    rgb.createGraphics().drawImage(image, 0, 0, w, h, null);
    return rgb;
  }

  int frame;
  int framePause = -1; // 0x312

  public class UnityShape {
    final Engine3d.Shape shape;
    private final Engine3d.Group link;
    final Engine3d.Group node;
    public UnityShape(Engine3d engine3d, Obj obj) {
      shape = engine3d.shape(obj);
      link = engine3d.group();
      shape.connect(link);
      node = engine3d.group();
      link.connect(node);
    }
    UnityShape translation(double x, double y, double z) {
      shape.translation(0, 0, 0);
      link.translation(0, 0, 0);
      node.translation(x, y, z);
      return this;
    }
    UnityShape rotation(int a1, int a2, int a3) {
      // 100 + 001 O- 110 +O 101 O+ 011 __-
      shape.rotation(a2 / -1024.0, 0, 0);
      link.rotation(0, a1 / 1024.0, 0);
      node.rotation(0, 0, a3 / 1024.0);
      return this;
    }
  }

  @Override
  public void run() {
    ExCsv exc = new ExCsv();
    // Bouncing.validate(exc);
    Obj duckObj = readGvo("DUCK1.GVO");
    Screen screen = new Screen();
    screen.image = new BufferedImage(320, 240, BufferedImage.TYPE_INT_RGB);
    screen.preferredSize = new Dimension(320, 240);
    BufferedImage background;
    try {
      background = rgb(320, 240, ImageIO.read(new ByteArrayInputStream(readAllBytes("DUCKBACK.GIF"))));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    Sketch2.renderNoise(background);
    Engine3d engine3d = new EngineFx().open(screen.image)
        .setFarClip(0x80000)
        // .setAmbient(0xFF221100)
        .background(background);

    double xs = 16; // scale the shadow so it stays behind the duck
    UnityShape duck = new UnityShape(engine3d, duckObj);
    duck.shape.setColor(0xFFCBCB00).setSpecular(0xFFFFFF55, 10);
    UnityShape shadow = new UnityShape(engine3d, duckObj.scale(xs));
    shadow.shape.setColor(0xFF000000);
    Engine3d.Shape sphere = engine3d.shape(new Shapes.Icosphere().scale(100.0))
        .setDiffuseMap(Shapes.image()).selfIllumination(0xFFFF7F7F);

    // light
    Engine3d.Light light = engine3d.light().setColor(-1);
    boolean[] open = {true};
    int size = exc.size;
    frame = size;
    screen.keyListener = key -> {
      if (key.equals("Esc")) open[0] = false;
      if (key.equals("Up")) framePause = framePause < 0 ? frame : -1;
      if (key.equals("Left") && framePause > 1) framePause -= 2;
      if (key.equals("Right") && framePause >= 0 && framePause < size - 3) framePause += 2;
    };
    // 9fd - obj
    int x = exc.id("x");
    int y = exc.id("y");
    int z = exc.id("z");
    int a1 = exc.id("a1");
    int a2 = exc.id("a2");
    int a3 = exc.id("a3");
    int l1x = exc.id("l1x");
    int l1y = exc.id("l1y");
    int l1z = exc.id("l1z");
    int mx = exc.id("mx");
    int my = exc.id("my");
    int mz = exc.id("mz");
    while (open[0]) {
      if (frame >= size) frame = 2;
      if (framePause >= 0) frame = framePause;
      int[] data = exc.i[frame];
      int[] datas = exc.i[frame + 1];
      assert data[l1x] != 0 || data[l1y] != 0 || data[l1z] != 0;
      shadow.rotation(datas[a1], datas[a2], datas[a3])
          .translation(xs*(datas[x] + datas[mx]), xs*(datas[y] + datas[my]), -xs*(datas[z] + datas[mz]));
      duck.rotation(data[a1], data[a2], data[a3])
          .translation(data[x] + data[mx], data[y] + data[my], -(data[z] + data[mz]));
      light.translation(data[l1x] + data[mx], data[l1y] + data[my], -(data[l1z] + data[mz]));
      engine3d.update();
      frame += 2;
      // screen.image.getGraphics().drawString("null", 10, 220);
      screen.update();
      try { Thread.sleep(12); } catch (InterruptedException ignore) {}
    }
    engine3d.close();
    screen.close();
  }

  public static void main(String[] args) {
    new ExplicitDemo().run();
  }
}

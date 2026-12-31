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
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import ab.ex.Caption;
import ab.ex.ExCsv;
import ab.ex.OutStream;
import ab.ex.State;
import ab.ex.UnityShape;
import ab.ex.disposable.EngineNbs;
import ab.ex.disposable.Shader;
import ab.nbsnk.Engine3d;
import ab.nbsnk.Obj;

public class Timeline implements Scene {

  enum A {TIMECODE, ID, A1, A2, A3, X, Y, Z, LX, LY, LZ}

  int[][] motion;
  int[][] objPos = new int[11][];
  State state;
  BufferedImage background;
  BufferedImage screen;
  Caption caption;
  UnityShape[] objects = new UnityShape[11];
  Engine3d.Light[] light = new Engine3d.Light[2];
  Engine3d engine3d;
  EngineNbs swEngine;
  int frame = -1;
  int ambient = 0xFF7f7f7f;

  @Override
  public void run(int timecode, long nano) {
    // move objects
    while (true) {
      if (frame >= 0) objPos[motion[frame][A.ID.ordinal()]] = motion[frame];
      if (frame >= motion.length - 1 || timecode < motion[frame + 1][A.TIMECODE.ordinal()]) break;
      frame++;
    }
    // draw objects
    state.fill(background, state.screenImage);
    for (int objId = 0; objId < objects.length; objId++) {
      int[] m = objPos[objId];
      if (m == null || m[A.TIMECODE.ordinal()] + 4 < timecode) continue; // one row late
      objects[objId].shape.setVisible(true);
      objects[objId].rotation(m[A.A1.ordinal()], m[A.A2.ordinal()], m[A.A3.ordinal()])
          .translation(m[A.X.ordinal()], m[A.Y.ordinal()], -m[A.Z.ordinal()]);
      for (int i = 0; i < 2; i++) light[i].translation(m[A.LX.ordinal()], m[A.LY.ordinal()], -m[A.LZ.ordinal()]);
      screen.getGraphics().drawImage(state.screenImage, 0, 0, null);
      switch (objId) {
        case 0:
        case 1:
          swEngine.shader.enableDimension = objId;
          swEngine.shader.culling = objId > 0;
          swEngine.update();
          break;
        case 3:
          // TODO setVisible light
          objects[objId].rotation(-m[A.A1.ordinal()], m[A.A2.ordinal()], m[A.A3.ordinal()]);
          light[0].setColor(0);
          engine3d.setAmbient(-1);
          engine3d.update();
          engine3d.setAmbient(ambient);
          light[0].setColor(-1);
          break;
        case 4:
          swEngine.shader.enableDimension = 2;
          swEngine.shader.enableIllumination = Shader.Illumination.GOURAUD;
          swEngine.setAmbient(0xFF5F5F5F);
          swEngine.update();
          swEngine.setAmbient(0);
          break;
        case 8:
          swEngine.setAmbient(0xFF5F5F5F);
          swEngine.update();
          swEngine.setAmbient(0);
          break;
        default: engine3d.update();
      }
      state.fillback(screen);
      objects[objId].shape.setVisible(false);
    }
    caption.update(timecode / 4 * 3 + timecode % 4);
    caption.drawImage(state.screenImage);
  }

  @Override
  public void open(State state, byte[] motion) {
    // motion
    ByteBuffer buffer = ByteBuffer.wrap(motion);
    List<int[]> list = new ArrayList<>();
    int timeCodeStart = -1;
    while (buffer.hasRemaining()) {
      int[] i = new int[A.values().length];
      int timecode = buffer.getShort();
      if (timeCodeStart < 0) timeCodeStart = timecode & 0xFF00;
      i[A.TIMECODE.ordinal()] = timecode - timeCodeStart;
      int objId = buffer.getShort();
      i[A.ID.ordinal()] = objId >> 12 & 0x0F;
      i[A.A1.ordinal()] = objId & 0xFFF;
      i[A.A2.ordinal()] = buffer.getShort();
      i[A.A3.ordinal()] = buffer.getShort();
      i[A.X.ordinal()] = buffer.getShort();
      i[A.Y.ordinal()] = buffer.getShort();
      i[A.Z.ordinal()] = buffer.getShort();
      i[A.LX.ordinal()] = buffer.getShort();
      i[A.LY.ordinal()] = buffer.getShort();
      i[A.LZ.ordinal()] = buffer.getShort();
      list.add(i);
    }
    this.motion = list.toArray(new int[0][]);

    caption = new Caption(state.font);
    caption.text("History is good.\nRemember your history.", 2, -10).appears(0, 0x180).slow(3);
    int t = 0x100, d = 0x158;
    screen = new BufferedImage(state.screenImage.getWidth(), state.screenImage.getHeight(), BufferedImage.TYPE_INT_RGB);
    this.state = state;
    swEngine = new EngineNbs().open(state.screenImage).setFarClip(0x80000).setFocalLength(62).background(0);
    swEngine.shader.dotSize = screen.getWidth() / 320;
    swEngine.shader.dotColor = -1;
    engine3d = state.engine3d;
    background = state.image("timeback");

    objects[0] = new UnityShape(swEngine, state.gvo("sphere", true));
    caption.text("1989: Pixel Vectors", 160, 150).moves(t); t += d;

    objects[1] = new UnityShape(swEngine, state.gvo("sphere", true));
    caption.text("1990: Line Vectors", 160, -19).moves(t); t += d;

    objects[2] = new UnityShape(engine3d, state.gvo("rcube", true));
    objects[2].shape.setColor(0xFF797D8E);
    caption.text("1991: Lambert Shading", 160, 150).moves(t); t += d;

    objects[3] = new UnityShape(engine3d, state.gvo("sphere", true));
    objects[3].shape.setDiffuseMap(state.diffuseMap(state.image("tlearth"), true));
    caption.text("1992: Texture Mapping", 160, -19).moves(t); t += d;

    objects[4] = new UnityShape(swEngine, state.gvo("duck1", false));
    objects[4].shape.setColor(0xFF797D8E).setSpecular(-1, 20);
    caption.text("1993: Gouraud Shading", 160, 150).moves(t); t += d;

    objects[5] = new UnityShape(engine3d, state.gvo("chrmface", true));
    objects[5].shape.setDiffuseMap(state.diffuseMap("tllight")).setSpecular(-1, 5);
    caption.text("Lambert Texture Mapping", 160, -19).moves(t); t += d;

    objects[6] = new UnityShape(engine3d, state.gvo("sinecube", false));
    objects[6].shape.setColor(0xFF797D8E).setSpecular(-1, 40);
    caption.text("1994: Phong Shading", 160, 150).moves(t); t += d;

    Obj skull = state.gvo("skull", false);
    state.invertCulling(skull);
    objects[7] = new UnityShape(engine3d, skull); // reflection
    objects[7].shape.setColor(0xff3f3f3f).setSpecular(-1, 2);
    caption.text("Reflection Mapping", 160, -19).moves(t); t += d;

    objects[8] = new UnityShape(swEngine, state.gvo("cross", false));
    objects[8].shape.setSpecular(-1, 10);
    objects[8].shape.setDiffuseMap(state.diffuseMap("tllight"));
    caption.text("Gouraud Texture Mapping", 160, 150).moves(t); t += d;

    objects[9] = new UnityShape(engine3d, state.gvo("romulan", false));
    objects[9].shape.setDiffuseMap(state.diffuseMap("tldark")).setSpecular(-1, 20);
    caption.text("1995: Phong Texture Mapping", 160, -19).moves(t); t += d;

    objects[10] = new UnityShape(engine3d, state.gvo("rock1", false));
    objects[10].shape.setColor(0xFF797D8E).setSpecular(-1, 20);
    BufferedImage bump = state.image("bump");
    try {
      bump = ImageIO.read(getClass().getResource("bump.jpg"));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    objects[10].shape.setBumpMap(bump);
    caption.text("Bump Mapping", 160, 150).moves(t);

    for (UnityShape o : objects) o.shape.setVisible(false);
    light[0] = engine3d.light().setColor(-1);
    light[1] = swEngine.light();
    light[1].setColor(-1); // FIXME chaining
    engine3d.setAmbient(ambient);
  }

  @Override
  public void close() {
    engine3d.setAmbient(0);
    for (Engine3d.Light l : light) l.connect(null);
    for (UnityShape o : objects) o.close();
    swEngine.close();
  }

  @Override
  public byte[] validate(ExCsv csv) {
    // multiple objects, one light, zero camera
    OutStream stream = new OutStream();
    for (int csvLine = 0; csvLine < csv.size; csvLine++) {
      int[] ci = csv.i[csvLine];
      String[] cs = csv.s[csvLine];
      String[] ts = cs[csv.id("timecode")].split(":");
      int timecode = Integer.parseInt(ts[0], 16) << 8 | Integer.parseInt(ts[1], 16) << 2 | Integer.parseInt(ts[2]);
      assert !"01F7:0882".equals(cs[csv.id("caller")]) ^ (timecode >= 0x1900 && timecode < 0x2F00);
      if (!"01F7:0882".equals(cs[csv.id("caller")])) continue;
      assert "02A7:7092".equals(cs[csv.id("view")]);
      assert ci[csv.id("m1")] == 65536;
      assert ci[csv.id("m2")] == 0 && ci[csv.id("m3")] == 0 && ci[csv.id("m4")] == 0;
      assert ci[csv.id("m5")] == 65536;
      assert ci[csv.id("m6")] == 0 && ci[csv.id("m7")] == 0 && ci[csv.id("m8")] == 0;
      assert ci[csv.id("m9")] == 65536;
      assert ci[csv.id("mx")] == 0 && ci[csv.id("my")] == 0 && ci[csv.id("mz")] == 0;
      for (int i = 2; i <= 8; i++) {
        assert ci[csv.id("l" + i + "x")] == 0;
        assert ci[csv.id("l" + i + "y")] == 0;
        assert ci[csv.id("l" + i + "z")] == 0;
      }
      int objId = 0;
      switch (cs[csv.id("obj")]) {
        case "02A7:7020": objId++;
        case "02A7:6FAE": objId++;
        case "02A7:6F3C": objId++;
        case "02A7:6ECA": objId++;
        case "02A7:6E58": objId++;
        case "02A7:6DE6": objId++;
        case "02A7:6D74": objId++;
        case "02A7:6D02": objId++;
        case "02A7:6C90": objId++;
        case "02A7:6C1E": objId++;
        case "02A7:6BAC": break;
        default: assert false;
      }
      stream.writeShort(timecode);
      stream.writeShort((short) (ci[csv.id("a1")] | objId << 12), ci[csv.id("a2")], ci[csv.id("a3")]);
      stream.writeShort(ci[csv.id("x")], ci[csv.id("y")], ci[csv.id("z")]);
      stream.writeShort(ci[csv.id("l1x")], ci[csv.id("l1y")], ci[csv.id("l1z")]);
    }
    return stream.toByteArray();
  }

}

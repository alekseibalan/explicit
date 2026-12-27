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

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import ab.ex.Caption;
import ab.ex.ExCsv;
import ab.ex.OutStream;
import ab.ex.State;
import ab.ex.UnityShape;
import ab.nbsnk.Engine3d;
import ab.nbsnk.Obj;

public class Bouncing implements Scene {

  enum A {TIMECODE, A1, A2, A3, DX, DY, DZ, SX, SY, SZ, LX, LY, LZ} // address
  private static final int CAMERA_Z = 2000;

  Engine3d engine3d;
  UnityShape duck;
  Engine3d.Light light;
  int frame = 0;
  List<Integer> m;
  int[][] motion;
  Caption caption;
  Graphics graphics;
  BufferedImage background;
  BufferedImage shadowImage;
  State state;

  @Override
  public void run(int timecode, long nano) {
    while (frame < motion.length - 1 && timecode >= motion[frame + 1][A.TIMECODE.ordinal()]) frame++;
    int[] m = motion[frame];
    // dark
    duck.shape.setColor(0xFF000000).setSpecular(0, 0);
    duck.rotation(m[A.A1.ordinal()], m[A.A2.ordinal()], m[A.A3.ordinal()])
        .translation(m[A.DX.ordinal()], m[A.DY.ordinal()], -m[A.DZ.ordinal()]);
    state.engine3d.camera().translation(-m[A.SX.ordinal()], -m[A.SY.ordinal()], m[A.SZ.ordinal()]);
    engine3d.update();
    state.fillback(background);
    shadowImage.getGraphics().drawImage(state.screenImage, 0, 0, null);
    // bright
    duck.shape.setColor(0xFF7F7F00).setSpecular(0xFFFFFF55, 80);
    light.translation(m[A.LX.ordinal()], m[A.LY.ordinal()], 2000 - m[A.DZ.ordinal()]); // Z is wrong
    state.engine3d.camera().translation(0, 0, CAMERA_Z);
    engine3d.update();
    state.fillback(shadowImage);
    caption.update(timecode >> 2);
    caption.drawImage(state.screenImage);
  }

  @Override
  public void open(State state, byte[] motion) {
    ByteBuffer buffer = ByteBuffer.wrap(motion);
    List<int[]> list = new ArrayList<>();
    int timeCodeStart = -1;
    while (buffer.hasRemaining()) {
      int[] i = new int[A.values().length];
      int timecode = buffer.getShort();
      if (timeCodeStart < 0) timeCodeStart = timecode & 0xFF00;
      i[A.TIMECODE.ordinal()] = timecode - timeCodeStart;
      i[A.A1.ordinal()] = buffer.getShort();
      i[A.A2.ordinal()] = buffer.getShort();
      i[A.A3.ordinal()] = buffer.getShort();
      i[A.DX.ordinal()] = buffer.getShort();
      i[A.DY.ordinal()] = buffer.getShort();
      i[A.DZ.ordinal()] = buffer.getShort();
      i[A.SX.ordinal()] = buffer.getShort();
      i[A.SY.ordinal()] = buffer.getShort();
      i[A.SZ.ordinal()] = buffer.getShort();
      i[A.LX.ordinal()] = buffer.getShort();
      i[A.LY.ordinal()] = buffer.getShort();
      i[A.LZ.ordinal()] = buffer.getShort();
      list.add(i);
    }
    this.motion = list.toArray(new int[0][]);
    if (this.motion[0][A.LX.ordinal()] == 0 && this.motion[0][A.LY.ordinal()] == 0 &&
        this.motion[0][A.LZ.ordinal()] == 0) { // fix the missing light of the first frame
      this.motion[0][A.LX.ordinal()] = this.motion[1][A.LX.ordinal()];
      this.motion[0][A.LY.ordinal()] = this.motion[1][A.LY.ordinal()];
      this.motion[0][A.LZ.ordinal()] = this.motion[1][A.LZ.ordinal()];
    }

    this.state = state;
    engine3d = state.engine3d;
    Obj duckObj = state.gvo("duck1", false);
    background = state.image("duckback");
    engine3d.setAmbient(0xFF4f4f4f);

    duck = new UnityShape(engine3d, duckObj);
    light = engine3d.light().setColor(-1);
    caption = new Caption(state.font);
    caption.text("Boing.", 4, 153).appears(0x40, 0xA0);
    shadowImage = new BufferedImage(state.screenImage.getWidth(), state.screenImage.getHeight(),
        BufferedImage.TYPE_INT_RGB);
  }

  @Override
  public void close() {
    state.engine3d.camera().translation(0, 0, 0);
    duck.close();
    light.connect(null);
  }

  @Override
  public byte[] validate(ExCsv csv) {
    // two paired objects, same position and angles (with jitter error)
    // zero camera with z=2000 and one light for the duck, moving camera for the shadow
    boolean assertsEnabled = false;
    assert assertsEnabled = true;
    if (!assertsEnabled) throw new AssertionError("java -ea");
    int x = csv.id("x");
    int y = csv.id("y");
    int z = csv.id("z");
    int a1 = csv.id("a1");
    int a2 = csv.id("a2");
    int a3 = csv.id("a3");
    int l1x = csv.id("l1x");
    int l1y = csv.id("l1y");
    int l1z = csv.id("l1z");
    int mx = csv.id("mx");
    int my = csv.id("my");
    int mz = csv.id("mz");
    List<Integer> lights = new ArrayList<>();
    for (int i = 2; i <= 8; i++) {
      lights.add(csv.id("l" + i + "x"));
      lights.add(csv.id("l" + i + "y"));
      lights.add(csv.id("l" + i + "z"));
    }
    OutStream stream = new OutStream();
    for (int i = 0; i < csv.size; i++) {
      int[] ci = csv.i[i];
      String[] cs = csv.s[i];
      int[] ci1 = csv.i[i + 1];
      String[] cs1 = csv.s[i + 1];
      if ("01F7:373A".equals(cs[csv.id("caller")])) break;
      assert ci[csv.id("m1")] == 65536;
      assert ci[csv.id("m2")] == 0 && ci[csv.id("m3")] == 0 && ci[csv.id("m4")] == 0;
      assert ci[csv.id("m5")] == 65536;
      assert ci[csv.id("m6")] == 0 && ci[csv.id("m7")] == 0 && ci[csv.id("m8")] == 0;
      assert ci[csv.id("m9")] == 65536;
      assert ci[csv.id("a1")] >= 0 && ci[csv.id("a1")] < 1024;
      assert ci[csv.id("a2")] >= 0 && ci[csv.id("a2")] < 1024;
      assert ci[csv.id("a3")] >= 0 && ci[csv.id("a3")] < 1024;
      for (Integer l : lights) assert ci[l] == 0;
      assert ci[csv.id("my")] == 0;
      switch (cs[csv.id("caller")]) {
        case "0207:09FD":
          assert "02A7:88F2".equals(cs[csv.id("view")]);
          assert "02A7:8886".equals(cs[csv.id("obj")]);
          assert ci[csv.id("mx")] == 0;
          assert ci[csv.id("my")] == 0;
          assert ci[csv.id("mz")] == CAMERA_Z;

          assert "0207:0A0C".equals(cs1[csv.id("caller")]);
          // assert cs1[csv.id("timecode")].equals(cs[csv.id("timecode")]);
          assert ci1[a1] == ci[a1];
          assert ci1[a2] == ci[a2];
          assert ci1[a3] == ci[a3];
          // assert ci1[x] == ci[x];
          // assert ci1[y] == ci[y];
          // assert ci1[z] == ci[z];
          break;
        case "0207:0A0C":
          assert "02A7:8A16".equals(cs[csv.id("view")]);
          assert "02A7:8B3A".equals(cs[csv.id("obj")]);
          break;
        default:
          assert false;
      }
      if (!"0207:09FD".equals(cs[csv.id("caller")])) continue;
      String[] timecode = cs[csv.id("timecode")].split(":");
      stream.writeShort(Integer.parseInt(timecode[0], 16) << 8 |
          Integer.parseInt(timecode[1], 16) << 2 | Integer.parseInt(timecode[2]));
      stream.writeShort(ci[a1], ci[a2], ci[a3]);
      stream.writeShort(ci1[x], ci1[y], ci1[z]);
      stream.writeShort(ci1[mx], ci1[my], ci1[mz]);
      stream.writeShort(ci[l1x], ci[l1y], ci[l1z]);
    }
    return stream.toByteArray();
  }

}

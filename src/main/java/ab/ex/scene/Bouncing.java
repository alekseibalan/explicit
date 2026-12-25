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

  public enum A {TIMECODE, A1, A2, A3, DX, DY, DZ, SX, SY, SZ, LX, LY, LZ} // address

  Engine3d engine3d;
  UnityShape duck;
  UnityShape shadow;
  Engine3d.Light light;
  double xs = 8; // scale the shadow so it stays behind the duck
  int frame = 0;
  List<Integer> m;
  int[][] motion;
  Caption caption;
  Graphics graphics;
  BufferedImage image;

  @Override
  public void run(int timecode, long nano) {
    while (frame < motion.length - 1 && timecode >= motion[frame + 1][A.TIMECODE.ordinal()]) frame++;
    int[] m = motion[frame];
    shadow.rotation(m[A.A1.ordinal()], m[A.A2.ordinal()], m[A.A3.ordinal()])
        .translation(xs * m[A.SX.ordinal()], xs * m[A.SY.ordinal()], xs * m[A.SZ.ordinal()]);
    duck.rotation(m[A.A1.ordinal()], m[A.A2.ordinal()], m[A.A3.ordinal()])
        .translation(m[A.DX.ordinal()], m[A.DY.ordinal()], m[A.DZ.ordinal()]);
    light.translation(m[A.LX.ordinal()], m[A.LY.ordinal()], m[A.DZ.ordinal()] - 2 * m[A.LZ.ordinal()]); // Z is wrong
    engine3d.update();
    caption.update(timecode >> 2);
    caption.drawImage(image);
  }

  @Override
  public void open(State state, byte[] motion) {
    image = state.screenImage;
    ByteBuffer buffer = ByteBuffer.wrap(motion);
    List<int[]> list = new ArrayList<>();
    while (buffer.hasRemaining()) {
      int[] i = new int[A.values().length];
      i[A.TIMECODE.ordinal()] = buffer.getShort();
      i[A.A1.ordinal()] = buffer.getShort();
      i[A.A2.ordinal()] = buffer.getShort();
      i[A.A3.ordinal()] = buffer.getShort();
      i[A.DX.ordinal()] = buffer.getInt();
      i[A.DY.ordinal()] = buffer.getInt();
      i[A.DZ.ordinal()] = buffer.getInt();
      i[A.SX.ordinal()] = buffer.getShort();
      i[A.SY.ordinal()] = buffer.getShort();
      i[A.SZ.ordinal()] = buffer.getShort();
      i[A.LX.ordinal()] = buffer.getShort();
      i[A.LY.ordinal()] = buffer.getShort();
      i[A.LZ.ordinal()] = buffer.getShort();
      list.add(i);
    }
    this.motion = list.toArray(new int[0][]);
    engine3d = state.engine3d;
    Obj duckObj = state.loader.gvo("duck1");
    BufferedImage background = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
    state.fill(state.loader.image("duckback"), background);
    engine3d
        .setFarClip(0x80000)
        .setFocalLength(62)
        .setAmbient(0xFF4f4f4f)
        .background(background);

    duck = new UnityShape(engine3d, duckObj);
    duck.shape.setColor(0xFF7F7F00).setSpecular(0xFFFFFF55, 80);
    shadow = new UnityShape(engine3d, duckObj.scale(xs));
    shadow.shape.setColor(0xFF000000);
    light = engine3d.light().setColor(-1);
    caption = new Caption(state.font);
    caption.text("Boing.", 4, 153).appears(0x40, 0xA0);
  }

  @Override
  public void close() {
  }

  @Override
  public byte[] validate(ExCsv csv) {
    boolean assertsEnabled = false;
    assert assertsEnabled = true;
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
    if (!assertsEnabled) throw new AssertionError("java -ea");
    List<Integer> lights = new ArrayList<>();
    for (int i = 2; i <= 8; i++) {
      lights.add(csv.id("l" + i + "x"));
      lights.add(csv.id("l" + i + "y"));
      lights.add(csv.id("l" + i + "z"));
    }
    OutStream stream = new OutStream();
    int timeCodeStart = -1;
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
          assert ci[csv.id("mz")] == 2000;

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
      int lx = ci[l1x];
      int ly = ci[l1y];
      int lz = ci[l1z];
      if (i == 0 && lx == 0 && ly == 0 && lz == 0) { // fix the missing light of the first frame
        lx = csv.i[i + 2][l1x];
        ly = csv.i[i + 2][l1y];
        lz = csv.i[i + 2][l1z];
      }
      assert lx != 0 || ly != 0 || lz != 0;
      String[] timecode = cs[csv.id("timecode")].split(":");
      if (timeCodeStart < 0) timeCodeStart = Integer.parseInt(timecode[0], 16);
      stream.writeShort(Integer.parseInt(timecode[0], 16) - timeCodeStart << 8 |
          Integer.parseInt(timecode[1], 16) << 2 | Integer.parseInt(timecode[2]));
      stream.writeShort(ci[a1], ci[a2], ci[a3]);
      stream.writeInt(ci[x] + ci[mx], ci[y] + ci[my], -(ci[z] + ci[mz]));
      stream.writeShort(ci1[x] + ci1[mx], ci1[y] + ci1[my], -(ci1[z] + ci1[mz]));
      stream.writeShort(ci[l1x] + ci[mx], ci[l1y] + ci[my], -(ci[l1z] + ci[mz]));
    }
    return stream.toByteArray();
  }

}

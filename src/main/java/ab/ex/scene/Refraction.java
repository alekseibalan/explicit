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
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import ab.ex.Caption;
import ab.ex.ExCsv;
import ab.ex.OutStream;
import ab.ex.State;
import ab.ex.UnityShape;
import ab.nbsnk.Engine3d;

public class Refraction implements Scene {

  enum A {TIMECODE, ID, A1, A2, A3, X, Z, LX, LY, LZ, L2X, L2Y, L2Z}

  int[][] motion;
  State state;
  BufferedImage background;
  Caption caption;
  UnityShape obj;
  Engine3d.Light light, light2;
  int frame = -1;

  @Override
  public void run(int timecode, long nano) {
    while (frame < motion.length - 1 && timecode >= motion[frame + 1][A.TIMECODE.ordinal()]) frame++;
    int[] m = motion[frame];
    obj.rotation(m[A.A1.ordinal()], m[A.A2.ordinal()], m[A.A3.ordinal()])
        .translation(m[A.X.ordinal()], 0, -m[A.Z.ordinal()]);
    light.translation(m[A.LX.ordinal()], m[A.LY.ordinal()], -m[A.LZ.ordinal()]);
    light2.translation(m[A.L2X.ordinal()], m[A.L2Y.ordinal()], -m[A.L2Z.ordinal()]);
    state.engine3d.update();
    state.fillback(background);
    caption.update(timecode >> 2);
    // caption.drawImage(state.screenImage);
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
      i[A.A1.ordinal()] = buffer.getShort();
      i[A.A2.ordinal()] = buffer.getShort();
      i[A.A3.ordinal()] = buffer.getShort();
      i[A.X.ordinal()] = buffer.getShort();
      i[A.Z.ordinal()] = buffer.getShort();
      i[A.LX.ordinal()] = buffer.getShort();
      i[A.LY.ordinal()] = buffer.getShort();
      i[A.LZ.ordinal()] = buffer.getShort();
      i[A.L2X.ordinal()] = buffer.getShort();
      i[A.L2Y.ordinal()] = buffer.getShort();
      i[A.L2Z.ordinal()] = buffer.getShort();
      list.add(i);
    }
    this.motion = list.toArray(new int[0][]);

    this.state = state;
    background = state.image("tllight");
    obj = new UnityShape(state.engine3d, state.gvo("rock1", true));
    obj.shape.setSpecular(-1, 50);
    light = state.engine3d.light().setColor(-1);
    light2 = state.engine3d.light().setColor(-1);
    caption = new Caption(state.font);
    caption.text("Refraction.", 4, 153).appears(0x40, 0xA0);
  }

  @Override
  public void close() {
    light.connect(null);
    light2.connect(null);
    obj.close();
  }

  @Override
  public byte[] validate(ExCsv csv) {
    // one object, two lights, zero camera
    OutStream stream = new OutStream();
    for (int csvLine = 0; csvLine < csv.size; csvLine++) {
      int[] ci = csv.i[csvLine];
      String[] cs = csv.s[csvLine];
      String[] ts = cs[csv.id("timecode")].split(":");
      int timecode = Integer.parseInt(ts[0], 16) << 8 | Integer.parseInt(ts[1], 16) << 2 | Integer.parseInt(ts[2]);
      assert !"01F7:373A".equals(cs[csv.id("caller")]) ^ (timecode >= 0x1100 && timecode < 0x1800);
      if (!"01F7:373A".equals(cs[csv.id("caller")])) continue;
      assert "02A7:875C".equals(cs[csv.id("view")]);
      assert "02A7:86F0".equals(cs[csv.id("obj")]);
      assert ci[csv.id("m1")] == 65536;
      assert ci[csv.id("m2")] == 0 && ci[csv.id("m3")] == 0 && ci[csv.id("m4")] == 0;
      assert ci[csv.id("m5")] == 65536;
      assert ci[csv.id("m6")] == 0 && ci[csv.id("m7")] == 0 && ci[csv.id("m8")] == 0;
      assert ci[csv.id("m9")] == 65536;
      assert ci[csv.id("mx")] == 0 && ci[csv.id("my")] == 0 && ci[csv.id("mz")] == 0;
      for (int i = 3; i <= 8; i++) {
        assert ci[csv.id("l" + i + "x")] == 0;
        assert ci[csv.id("l" + i + "y")] == 0;
        assert ci[csv.id("l" + i + "z")] == 0;
      }
      assert ci[csv.id("y")] == 0;
      stream.writeShort(timecode);
      stream.writeShort(ci[csv.id("a1")], ci[csv.id("a2")], ci[csv.id("a3")]);
      stream.writeShort(ci[csv.id("x")], ci[csv.id("z")]);
      stream.writeShort(ci[csv.id("l1x")], ci[csv.id("l1y")], ci[csv.id("l1z")]);
      stream.writeShort(ci[csv.id("l2x")], ci[csv.id("l2y")], ci[csv.id("l2z")]);
    }
    return stream.toByteArray();
  }

}

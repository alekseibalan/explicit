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
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import ab.ex.ExCsv;
import ab.ex.OutStream;
import ab.ex.State;
import ab.ex.UnityShape;
import ab.nbsnk.Engine3d;

public class Phishies implements Scene {

  enum A {TIMECODE, ID, X, A1, A2, CX, CY, CZ}
  int[][] motion;
  State state;
  int frame;
  UnityShape[] objs = new UnityShape[16];
  int objXyz[] = {-500, 0, 0, 0, 0, -500, 0, 0, 500, 110, 510, 0, 110, -510, 0};
  BufferedImage shadowImage;
  BufferedImage background;
  Engine3d.Light light;

  @Override
  public void run(int timecode, long nano) {
    while (frame < motion.length - 1 && timecode >= motion[frame + 1][A.TIMECODE.ordinal()]) frame++;
    int[] m = motion[frame];
    //objs[0].shape.setColor(0xFF7F7F00).setSpecular(0xFFFFFF55, 80);
    state.engine3d.camera().translation(-m[A.CX.ordinal()], m[A.CY.ordinal()], m[A.CZ.ordinal()])
        .rotation(0.5 + m[A.A1.ordinal()] / 65536.0, 0.5 + m[A.A2.ordinal()] / 65536.0, 0);
    light.translation(-m[A.CX.ordinal()], -m[A.CY.ordinal()], m[A.CZ.ordinal()]);
    Graphics2D graphics = shadowImage.createGraphics();
    graphics.drawImage(background, 0, 0, 10000, 8000, null);
    int objId = m[A.ID.ordinal()];
    objId = 0;
    for (int i = 0; i < objs.length; i++) objs[i].shape.setVisible(false);
    for (int i = 0; i < 5; i++) {
      if (Math.abs(m[A.X.ordinal()]) < 5 && i >= m[A.X.ordinal()]) continue;
      objs[i].shape.setVisible(true); // objId
      objs[i].shape.translation(objXyz[i * 3], objXyz[i * 3 + 1], objXyz[i * 3 + 2]);
    }
    state.engine3d.update();
    graphics.drawImage(state.screenImage, 0, 0, null);
    state.screenImage.getGraphics().drawImage(shadowImage, 0, 0, null);
    // state.fillback(shadowImage);
    // caption.update(timecode >> 2);
    // caption.drawImage(state.screenImage);
  }

  @Override
  public void open(State state, byte[] motion) {
    ByteBuffer buffer = ByteBuffer.wrap(motion);
    List<int[]> list = new ArrayList<>();
    while (buffer.hasRemaining()) {
      int[] i = new int[A.values().length];
      int timecode = buffer.getShort();
      i[A.TIMECODE.ordinal()] = timecode - 0x3500;
      i[A.ID.ordinal()] = buffer.get();
      i[A.X.ordinal()] = buffer.getShort();
      i[A.A1.ordinal()] = buffer.getShort();
      i[A.A2.ordinal()] = buffer.getShort();
      i[A.CX.ordinal()] = buffer.getShort();
      i[A.CY.ordinal()] = buffer.getShort();
      i[A.CZ.ordinal()] = buffer.getShort();
      list.add(i);
    }
    this.motion = list.toArray(new int[0][]);

    this.state = state;
    for (int i = 0; i < 16; i++) {
      objs[i] = new UnityShape(state.engine3d, state.gvo("phish" + i, false));
      objs[i].shape.setSpecular(-1, 50).rotation(0, 0.5, 0);
    }
    background = state.image("duckback");
    state.engine3d.setAmbient(0xFF4f4f4f);
    state.engine3d.camera().translation(0, 0, 5000);

    light = state.engine3d.light().setColor(0xFF999999);
    // caption = new Caption(state.font);
    // caption.text("Text", 4, 153).appears(0x40, 0xA0);
    shadowImage = new BufferedImage(state.screenImage.getWidth(), state.screenImage.getHeight(),
        BufferedImage.TYPE_INT_RGB);
  }

  @Override
  public void close() {
  }

  static interface RotationSolution {
    double rx(int[] m);
    double ry(int[] m);
  }
  static class Unity implements RotationSolution {
    public double rx(int[] m) { return Math.atan2(-m[5], Math.abs(m[4])) / 2 / Math.PI; } // atan2(-r23, sqrt(r21=0^2 + r22^2))
    public double ry(int[] m) { return Math.atan2(m[2], m[8]) / 2 / Math.PI; } // atan2(r13, r33)
  }
  static class Yzx implements RotationSolution {
    public double rx(int[] m) { return Math.atan2(-m[5], m[4]) / 2 / Math.PI; } // atan2(-r23, r22)
    public double ry(int[] m) { return Math.atan2(-m[6], m[0]) / 2 / Math.PI; } // atan2(-r31, r11)
  }
  static class Zyx implements RotationSolution {
    public double rx(int[] m) { return Math.atan2(m[7], m[8]) / 2 / Math.PI; } // atan2(r32, r33)
    public double ry(int[] m) { return Math.atan2(-m[6], Math.abs(m[0])) / 2 / Math.PI; } // atan2(-r31, sqrt(r11^2 + r21=0^2))
  }

  @Override
  public byte[] validate(ExCsv csv) {
    // 5 objects (-500,0,0) (0,0,+-500) (x,+-(x+400),0), 8 phases, zero rotation, no lights, moving camera
    OutStream stream = new OutStream();
    for (int csvLine = 0; csvLine < csv.size; csvLine++) {
      int[] ci = csv.i[csvLine];
      String[] cs = csv.s[csvLine];
      if (!"02A7:6A34".equals(cs[csv.id("view")])) continue;
      for (int i = 1; i <= 8; i++) {
        assert ci[csv.id("l" + i + "x")] == 0;
        assert ci[csv.id("l" + i + "y")] == 0;
        assert ci[csv.id("l" + i + "z")] == 0;
      }
      assert ci[csv.id("a1")] == 0;
      assert ci[csv.id("a2")] == 0;
      assert ci[csv.id("a3")] == 0;
      assert ci[csv.id("m4")] == 0; // y rotation before x, z is zero or half
    }
    for (int csvLine = 0, objectsNum = 1; csvLine < csv.size; csvLine += objectsNum) {
      int[] ci = csv.i[csvLine];
      String[] cs = csv.s[csvLine];
      String[] ts = cs[csv.id("timecode")].split(":");
      int timecode = Integer.parseInt(ts[0], 16) << 8 | Integer.parseInt(ts[1], 16) << 2 | Integer.parseInt(ts[2]);
      assert (timecode >= 0x3600 && timecode < 0x4300) ^ !"02A7:6A34".equals(cs[csv.id("view")]);
      if (!"02A7:6A34".equals(cs[csv.id("view")])) continue;
      objectsNum = 1;
      Phishies.RotationSolution rotation = new Unity();
      switch (cs[csv.id("caller")]) {
        case "01E7:38AE": case "01E7:35AF": case "01E7:32C2":
        case "01E7:2FE1": case "01E7:2D05": case "01E7:29D9": objectsNum += 2;
        case "01E7:270A": objectsNum += 2;
        case "01E7:24A6": case "01E7:21D7": break;
        default: assert false;
      }
      String[] matrixKey = new String[]{"m1", "m2", "m3", "m4", "m5", "m6", "m7", "m8", "m9", "mx", "my", "mz"};
      int[] matrix = new int[12];
      for (int i = 0; i < 12; i++) matrix[i] = ci[csv.id(matrixKey[i])];
      for (int iobj = 0; iobj < objectsNum; iobj++) {
        for (int i = 0; i < 12; i++) assert matrix[i] == csv.i[csvLine + iobj][csv.id(matrixKey[i])];
        int x = csv.i[csvLine + iobj][csv.id("x")];
        int y = csv.i[csvLine + iobj][csv.id("y")];
        int z = csv.i[csvLine + iobj][csv.id("z")];
        if (iobj == 0) assert (x == 0 || x == -500) && y == 0 && z == 0;
        if (iobj == 1) assert x == 0  && y == 0 && z == -500;
        if (iobj == 2) assert x == 0  && y == 0 && z == 500;
        if (iobj == 3) assert (x == -100 && y == 5000 || x > 0 && x + 400 == y) && z == 0;
        if (iobj == 4) assert (x == -100 && y == -5000 || x > 0 && x + 400 == -y) && z == 0;
        if (iobj == 4) assert x == csv.i[csvLine + 3][csv.id("x")] && -y == csv.i[csvLine + 3][csv.id("y")];
      }
      int objId = 0;
      switch (cs[csv.id("obj")]) {
        case "02A7:695C": objId++;
        case "02A7:6884": objId++;
        case "02A7:67AC": objId++;
        case "02A7:66D4": objId++;
        case "02A7:65FC": objId++;
        case "02A7:6524": objId++;
        case "02A7:644C": objId++;
        case "02A7:6374": break;
        default: assert false;
      }
      int a1 = (short) ((0.5 + rotation.ry(matrix)) * 65536);
      int a2 = (short) ((0.5 + rotation.rx(matrix)) * 65536);
      stream.writeShort(timecode);
      stream.writeByte(objId);
      stream.writeShort(objectsNum < 5 ? objectsNum : csv.i[csvLine + 3][csv.id("x")]);
      stream.writeShort(a1, a2);
      stream.writeShort(ci[csv.id("mx")], ci[csv.id("my")], ci[csv.id("mz")]);
    }
    return stream.toByteArray();
  }

}

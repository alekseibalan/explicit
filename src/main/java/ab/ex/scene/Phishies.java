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

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import ab.ex.Caption;
import ab.ex.ExCsv;
import ab.ex.Fade;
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
  BufferedImage screen;
  BufferedImage background;
  BufferedImage pixelAnimation;
  Engine3d.Light light;
  Caption caption;

  static void pixelAnimation(int t, BufferedImage s, BufferedImage dst) {
    int width = dst.getWidth();
    int height = dst.getHeight();
    int w = s.getWidth();
    int h = s.getHeight();
    int[] d = new int[4];
    int to = 220;
    double osc = Math.atan((Math.abs((t % (to * 4)) - to * 2) - to) * 4.0 / to);
    double max = Math.atan(4.0);
    double osc2 = Math.sin(t * Math.PI / 2.5 / to);
    double dl = 2 * w * ((3 * max + osc) / 2. / max);
    double dr = 2 * w * ((1 * max - osc) / 2. / max);
    double dy = h * (1 + osc2);
    d[0] = (int) (dl + dy);
    d[1] = (int) (dr + dy);
    d[2] = (int) (dr / 2 + dy * 2);
    d[3] = (int) (dl / 2 + dy * 2);
    for (int oe = 0; oe < 2; oe++) for (int y = 0; y < height; y++) for (int x = 0; x < width; x++)
      if (((x ^ y) & 1) == oe) dst.setRGB(x, y, s.getRGB((x + d[0 + oe]) / 2 % w, (y + d[2 + oe]) % h));
  }

  @Override
  public void run(int timecode, long nano) {
    while (frame < motion.length - 1 && timecode >= motion[frame + 1][A.TIMECODE.ordinal()]) frame++;
    int[] m = motion[frame];
    //objs[0].shape.setColor(0xFF7F7F00).setSpecular(0xFFFFFF55, 80);
    int cx = -m[A.CX.ordinal()];
    int cy = m[A.CY.ordinal()];
    int cz = m[A.CZ.ordinal()];
    state.engine3d.camera().translation(cx, cy, cz)
        .rotation(m[A.A1.ordinal()] / 65536.0, m[A.A2.ordinal()] / 65536.0, 0);
    light.translation(cx, cy, cz);
    pixelAnimation(timecode / 4 * 3 + timecode % 4, background, pixelAnimation);
    state.fit(pixelAnimation, screen);
    caption.update(timecode >> 2);
    caption.drawImage(screen);
    Graphics2D graphics = screen.createGraphics();
    graphics.setComposite(AlphaComposite.SrcOver.derive(0.8f));
    int objId = m[A.ID.ordinal()] * 2;
    objXyz[9] = m[A.X.ordinal()];
    objXyz[10] = objXyz[9] + 400;
    objXyz[12] = objXyz[9];
    objXyz[13] = -objXyz[10];
    long[] distance = new long[5];
    for (int i = 0; i < 5; i++) {
      int x = cx - objXyz[i * 3];
      int y = cy - objXyz[i * 3 + 1];
      int z = cz - objXyz[i * 3 + 2];
      distance[i] = x * x + y * y + z * z;
    }
    int[] orderedObjects = IntStream.range(0, Math.abs(m[A.X.ordinal()]) < 5 ? m[A.X.ordinal()] : 5).boxed()
        .sorted(Comparator.comparingLong(a -> -distance[a])).mapToInt(a -> a).toArray();
    if (frame == 0) orderedObjects = new int[0];
    for (int i = 0; i < objs.length; i++) objs[i].shape.setVisible(i == objId);
    for (int p : orderedObjects) {
      objs[objId].shape.translation(objXyz[p * 3], objXyz[p * 3 + 1], objXyz[p * 3 + 2]);
      state.engine3d.update();
      graphics.drawImage(state.screenImage, 0, 0, null);
    }
    if (timecode > 0x0E40) Fade.fadeout(screen, Math.min((timecode - 0x0E40) / 128., 1.), 0xFF000000);
    state.screenImage.getGraphics().drawImage(screen, 0, 0, null);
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
      if (i[A.X.ordinal()] < 0) continue;
      list.add(i);
    }
    this.motion = list.toArray(new int[0][]);

    this.state = state;
    state.engine3d.setAmbient(0xFF4A5745);
    light = state.engine3d.light().setColor(0xFF676E71);
    for (int i = 0; i < 16; i++) {
      objs[i] = new UnityShape(state.engine3d, state.gvo("phish" + i, false));
      objs[i].shape.setSpecular(0xFF4B3746, 50).setColor(-1)
          .rotation(0, 0.5, 0); // rotations are a complete mess in this class
    }
    background = state.image("watertex");
    pixelAnimation = new BufferedImage(320, 180, BufferedImage.TYPE_INT_RGB);
    state.engine3d.camera().translation(0, 0, 5000);

    caption = new Caption(state.font);
    caption.text("Phish.", 4, 153).appears(0x40, 0xB0);
    screen = new BufferedImage(state.screenImage.getWidth(), state.screenImage.getHeight(),
        BufferedImage.TYPE_INT_RGB);
  }

  @Override
  public void close() {
    state.engine3d.camera().translation(0, 0, 0).rotation(0, 0, 0);
    state.engine3d.setAmbient(0);
    light.connect(null);
    for (UnityShape obj : objs) obj.close();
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
      int a1 = (short) (rotation.ry(matrix) * 65536);
      int a2 = (short) (rotation.rx(matrix) * 65536);
      stream.writeShort(timecode);
      stream.writeByte(objId);
      stream.writeShort(objectsNum < 5 ? objectsNum : csv.i[csvLine + 3][csv.id("x")]);
      stream.writeShort(a1, a2);
      stream.writeShort(ci[csv.id("mx")], ci[csv.id("my")], ci[csv.id("mz")]);
    }
    return stream.toByteArray();
  }

}

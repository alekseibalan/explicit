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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.awt.image.IndexColorModel;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import ab.ex.Caption;
import ab.ex.ExCsv;
import ab.ex.OutStream;
import ab.ex.State;
import ab.ex.UnityShape;
import ab.nbsnk.Engine3d;

public class Refraction implements Scene {

  private static final int ITER_MAX = 56;
  private static final int ITER_MAX_COLOR = 163;

  enum A {TIMECODE, ID, A1, A2, A3, X, Z, LX, LY, LZ, L2X, L2Y, L2Z}

  int[][] motion;
  State state;
  BufferedImage background;
  BufferedImage tmpImage;
  double[] cPath = new double[]{
      0.285, 0.01, 0.45, 0.1428, -0.70176, -0.3842, -0.835, -0.2321,
      -0.7269, 0.1889, 0, -0.8, 0.35, 0.35, 0.4, 0.4, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, };
  Caption caption;
  UnityShape obj;
  Engine3d.Light light, light2;
  int frame = -1;

  void fillBackground(int timecode) {
    int tcs = 7; // 16 seeds per scene
    int th = timecode >> tcs;
    int tl = timecode & (1 << tcs) - 1;
    th = th % (cPath.length / 2) * 2;
    tl = tl / 4 * 3 + tl % 4;

    int w = background.getWidth(), h = background.getHeight();
    double tci = (double) tl / (3 << tcs - 2);
    double cr = tci * cPath[(th + 2) % cPath.length] + (1 - tci) * cPath[th];
    double ci = tci * cPath[(th + 3) % cPath.length] + (1 - tci) * cPath[th + 1];
    double zr, zi, nr;
    DataBuffer buffer = background.getRaster().getDataBuffer();
    for (int y = 0; y < h; y++) {
      for (int x = 0; x < w; x++) {
        zr = (x - w / 2) * 0.01; zi = (y - h / 2) * 0.01;
        int iteration = 0;
        while (zr * zr + zi * zi < 4 && iteration < ITER_MAX) {
            nr = zr * zr - zi * zi + cr;
            zi = 2.0 * zr * zi + ci;
            zr = nr;
            iteration++;
        }
        buffer.setElem(y * 320 + x, iteration - ITER_MAX + ITER_MAX_COLOR); // or 15
      }
    }
  }

  @Override
  public void run(int timecode, long nano) {
    while (frame < motion.length - 1 && timecode >= motion[frame + 1][A.TIMECODE.ordinal()]) frame++;
    int[] m = motion[frame];
    obj.rotation(m[A.A1.ordinal()], m[A.A2.ordinal()], m[A.A3.ordinal()])
        .translation(m[A.X.ordinal()], 0, -m[A.Z.ordinal()]);
    light.translation(m[A.LX.ordinal()], m[A.LY.ordinal()], -m[A.LZ.ordinal()]);
    light2.translation(m[A.L2X.ordinal()], m[A.L2Y.ordinal()], -m[A.L2Z.ordinal()]);
    state.engine3d.update();
    DataBuffer buffer3d = state.screenImage.getRaster().getDataBuffer();
    fillBackground(timecode);
    state.fill(background, tmpImage);
    DataBuffer buffer2d = tmpImage.getRaster().getDataBuffer();
    for (int i = buffer3d.getSize() - 1; i >= 0; i--) {
      int e = buffer3d.getElem(i);
      if (e == 0) {
        buffer3d.setElem(i, buffer2d.getElem(i));
        continue;
      }
      buffer3d.setElem(i, e & ((e ^ -1) << 23 | 0x80FFFFFF));
    }
    Graphics2D graphics = tmpImage.createGraphics();
    graphics.setColor(new Color(buffer2d.getElem(0)));
    int width0 = tmpImage.getWidth();
    int height0 = tmpImage.getHeight();
    graphics.fillRect(0, 0, width0, height0);
    graphics.drawImage(background, width0 / 8 + m[A.X.ordinal()] * width0 / 1000,
        height0 / 8, width0 * 3 / 4, height0 * 3 / 4, null);
    state.fillback(tmpImage);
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

    int[] pal = state.pal("juliapal"); // 0-15, 100-163
    background = new BufferedImage(320, 180, BufferedImage.TYPE_BYTE_INDEXED,
        new IndexColorModel(8, pal.length, pal, 0, false, -1, DataBuffer.TYPE_BYTE));
    tmpImage  = new BufferedImage(state.screenImage.getWidth(), state.screenImage.getHeight(),
        BufferedImage.TYPE_INT_ARGB);
    Random random = new Random(0);
    for (int i = cPath.length / 4 - 1; i >= 0; i--) {
      System.arraycopy(cPath, i * 2, cPath, i * 4 + 2, 2);
      cPath[i * 4] = random.nextDouble() * 1.6 - 0.8;
      cPath[i * 4 + 1] = random.nextDouble() * 1.6 - 0.8;
    }

    this.state = state;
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

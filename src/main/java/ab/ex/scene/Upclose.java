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

import ab.ex.ExCsv;
import ab.ex.Fade;
import ab.ex.OutStream;
import ab.ex.State;
import ab.ex.UnityShape;
import ab.nbsnk.Engine3d;

// TODO: purple filter, motion blur
public class Upclose implements Scene {

  enum A {TIMECODE, A1, A2, A3, X, Y, Z, LX, LY, LZ}

  BufferedImage screen;
  BufferedImage background;
  boolean setBackground;
  int[][] motion;
  Engine3d engine3d;
  UnityShape cube;
  Engine3d.Light light;
  BufferedImage[] video;
  int frame;
  int lastTimecode = -1;

  @Override
  public void run(int timecode, long nano) {
    timecode += 0x58; // 0x5358 - 0x5300

    if (timecode > 0x5900 - 0x5300) {
      // 2d
      screen.getGraphics().drawImage(background, 0, 0, null);
      int t = (timecode >> 2) * 3 + (timecode & 3);
      int timeFade = 0x5A00 - 0x5300;
      if (timecode >= timeFade) Fade.blackout(screen, ((timecode - timeFade) >> 2) / (double) 0x38);
      return;
    }
    // 3d
    while (frame < motion.length - 1 && timecode >= motion[frame + 1][A.TIMECODE.ordinal()]) frame++;
    int[] m = motion[frame];
    cube.rotation(m[A.A1.ordinal()], m[A.A2.ordinal()], m[A.A3.ordinal()])
        .translation(m[A.X.ordinal()], m[A.Y.ordinal()], m[A.Z.ordinal()]);
    light.translation(m[A.LX.ordinal()], m[A.LY.ordinal()], m[A.LZ.ordinal()]);
    int t2 = timecode >> 2;
    if (lastTimecode != t2) {
      if (lastTimecode < 0x100 && t2 >= 0x100) engine3d.background(background);
      lastTimecode = t2;
      BufferedImage texture = new BufferedImage(120, 100, BufferedImage.TYPE_INT_ARGB);
      texture.createGraphics().drawImage(video[t2 & 0x3F | 0x40], (texture.getWidth() - 160) / 2, 0, null);
      cube.shape.setDiffuseMap(texture);
    }
    engine3d.update();
  }

  @Override
  public void open(State state, byte[] motion) {
    // motion
    ByteBuffer buffer = ByteBuffer.wrap(motion);
    List<int[]> list = new ArrayList<>();
    while (buffer.hasRemaining()) {
      int[] i = new int[A.values().length];
      i[A.TIMECODE.ordinal()] = buffer.getShort();
      i[A.A1.ordinal()] = buffer.getShort();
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

    // 3D objects
    screen = state.screenImage;
    engine3d = state.engine3d;
    engine3d.setFarClip(0x80000).setFocalLength(62).setAmbient(0xFFCCCCCC)
        .background(new BufferedImage(screen.getWidth(), screen.getHeight(), BufferedImage.TYPE_INT_RGB));
    cube = new UnityShape(engine3d, state.loader.gvo("cube"));
    cube.shape.setColor(0xFFFFCCFF);
    light = engine3d.light().setColor(0xFFCCCCCC);

    // zombie art
    background = new BufferedImage(screen.getWidth(), screen.getHeight(), BufferedImage.TYPE_INT_RGB);
    BufferedImage image = state.loader.image("horrorg");
    int w = image.getWidth() * background.getHeight() / image.getHeight();
    background.createGraphics().drawImage(image, background.getWidth() - w, 0, w, background.getHeight(), null);
    video = state.video;
  }

  @Override
  public void close() {
  }

  @Override
  public byte[] validate(ExCsv csv) {
    int x = csv.id("x");
    int y = csv.id("y");
    int z = csv.id("z");
    int a1 = csv.id("a1");
    int a2 = csv.id("a2");
    int a3 = csv.id("a3");
    int l1x = csv.id("l1x");
    int l1y = csv.id("l1y");
    int l1z = csv.id("l1z");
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
      if (!"02A7:75E2".equals(cs[csv.id("obj")])) continue;
      if ("01F7:259B".equals(cs[csv.id("caller")])) continue;
      assert ci[csv.id("m1")] == 65536;
      assert ci[csv.id("m2")] == 0 && ci[csv.id("m3")] == 0 && ci[csv.id("m4")] == 0;
      assert ci[csv.id("m5")] == 65536;
      assert ci[csv.id("m6")] == 0 && ci[csv.id("m7")] == 0 && ci[csv.id("m8")] == 0;
      assert ci[csv.id("m9")] == 65536;
      assert ci[csv.id("mx")] == 0 && ci[csv.id("my")] == 0 && ci[csv.id("mz")] == 0;
      for (Integer l : lights) assert ci[l] == 0;
      assert cs[csv.id("timecode")].charAt(0) == '5';
      assert ci[csv.id("a1")] >= 0 && ci[csv.id("a1")] < 1024;
      assert ci[csv.id("a2")] >= 0 && ci[csv.id("a2")] < 1024;
      assert ci[csv.id("a3")] >= 0 && ci[csv.id("a3")] < 1024;
      String[] timecode = cs[csv.id("timecode")].split(":");
      if (timeCodeStart < 0) timeCodeStart = Integer.parseInt(timecode[0], 16);
      int tcShort = Integer.parseInt(timecode[0], 16) - timeCodeStart << 8 |
          Integer.parseInt(timecode[1], 16) << 2 | Integer.parseInt(timecode[2]);
      stream.writeShort(tcShort);
      stream.writeShort(ci[a1], ci[a2], ci[a3]);
      stream.writeShort(ci[x], ci[y], -ci[z]);
      stream.writeShort(ci[l1x], ci[l1y], -ci[l1z]);
      if (i == csv.size - 1) stream.writeShort(tcShort + 1, ci[a1], ci[a2], ci[a3],
          ci[x] - 100, ci[y], -ci[z], ci[l1x], ci[l1y], -ci[l1z]);
    }
    return stream.toByteArray();
  }

}

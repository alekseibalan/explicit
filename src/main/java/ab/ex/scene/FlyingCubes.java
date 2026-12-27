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

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import ab.ex.Caption;
import ab.ex.ExCsv;
import ab.ex.Fade;
import ab.ex.OutStream;
import ab.ex.State;
import ab.ex.UnityShape;
import ab.nbsnk.Engine3d;
import ab.nbsnk.Obj;

public class FlyingCubes implements Scene {

  enum A {TIMECODE, ID, A1, A2, A3, X, Y, Z, LX, LY, LZ}
  private static final int CAMERA_Z = 3400;

  int[][] motion;
  State state;
  int frame;
  int[][] objPos = new int[40][];
  Engine3d.Light light;
  UnityShape[] cubes = new UnityShape[40];
  int timecode2 = -1;
  Caption caption;
  Dimension screenSize;
  BufferedImage video;

  @Override
  public void run(int timecode, long nano) {
    // move objects
    while (true) {
      objPos[motion[frame][A.ID.ordinal()]] = motion[frame];
      if (frame >= motion.length - 1 || timecode < motion[frame + 1][A.TIMECODE.ordinal()]) break;
      frame++;
    }

    if (timecode > 0x280) {
      // background
      // int timecode8 = timecode >> 8;
      BufferedImage frame = state.video[timecode >> 2 & 0x3F];
      video.getGraphics().drawImage(frame, 0, 0, null);
      DataBuffer buffer = video.getRaster().getDataBuffer();
      for (int i = 0; i < buffer.getSize(); i++) {
        int c = buffer.getElem(i);
        buffer.setElem(i, c - (((c & 0xFF00) / 4) & 0xFF00));
      }
      Graphics2D screenGraphics = state.screenImage.createGraphics(); // setRenderingHint
      int videoHeight = screenSize.width * 3 / 4; // 16x9 wide, 16x10 dosbox, 16x12 crt
      screenGraphics.drawImage(video, 0, (screenSize.height - videoHeight) / 2, screenSize.width, videoHeight, null);
      int t = (timecode - 0x280 >> 2) * 3 + (timecode & 3);
      if (t <= 0x40) Fade.whiteout(state.screenImage, 1 - (t / (double) 0x40));
    } else {
      int t2 = timecode >> 2;
      if (timecode2 != t2) {
        timecode2 = t2;
        int tSize = 100;
        BufferedImage v = new BufferedImage(tSize * 8, tSize * 5, BufferedImage.TYPE_INT_RGB);
        v.getGraphics().drawImage(state.video[t2 & 0x3F], 0, -tSize / 2, tSize * 8, tSize * 6, null);
        for (int objId = 0; objId < cubes.length; objId++) {
          BufferedImage texture = new BufferedImage(tSize, tSize, BufferedImage.TYPE_INT_ARGB);
          texture.createGraphics().drawImage(v, objId % 8 * -tSize, objId / 8 * -tSize, null);
          cubes[objId].shape.setDiffuseMap(texture);
        }
      }

      // draw objects
      for (int objId = 0; objId < objPos.length; objId++) {
        int[] m = objPos[objId];
        if (m == null) continue; // one row late
        cubes[objId].rotation(m[A.A1.ordinal()], m[A.A2.ordinal()], m[A.A3.ordinal()])
            .translation(m[A.X.ordinal()], m[A.Y.ordinal()], -m[A.Z.ordinal()]);
        // if (objId == 0) light.translation(m[A.LX.ordinal()], m[A.LY.ordinal()], -m[A.LZ.ordinal()]);
      }
      state.engine3d.update();
    }
    // static watermark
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
      timecode -= timeCodeStart;
      timecode = (timecode >> 2) * 3 + (timecode & 3);
      timecode = timecode * 3 / 2;
      timecode = timecode / 3 << 2 | timecode % 3;
      i[A.TIMECODE.ordinal()] = timecode;
      i[A.ID.ordinal()] = buffer.get();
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

    this.state = state;
    screenSize = new Dimension(state.screenImage.getWidth(), state.screenImage.getHeight());
    video = new BufferedImage(160, 100, BufferedImage.TYPE_INT_RGB);
    state.engine3d.background(0xFF000000);
    state.engine3d.camera().translation(0, 0, CAMERA_Z - 295);
    light = state.engine3d.light().setColor(-1);
    light.translation(0, 0, 10000);
    Obj gvo = state.gvo("cube", true);
    for (int i = 0; i < cubes.length; i++) {
      cubes[i] = new UnityShape(state.engine3d, gvo);
      cubes[i].shape.setColor(0xFFFFBFFF).translation(0, 0, 10000);
    }
    caption = new Caption(state.fnt("symbols", state.pal("symbpal"), "H."));
    caption.text("H", 257, 118);
    caption.update(0);
  }

  @Override
  public void close() {
    state.engine3d.camera().translation(0, 0, 0);
    state.engine3d.background(0);
    light.connect(null);
    for (int i = 0; i < cubes.length; i++) cubes[i].close();
  }

  @Override
  public byte[] validate(ExCsv csv) {
    // forty cubes, light source for each, zero camera with z=3400
    int x = csv.id("x");
    int y = csv.id("y");
    int z = csv.id("z");
    int a1 = csv.id("a1");
    int a2 = csv.id("a2");
    int a3 = csv.id("a3");
    int l1x = csv.id("l1x");
    int l1y = csv.id("l1y");
    int l1z = csv.id("l1z");
    // manually asserted: zero camera and lights
    OutStream stream = new OutStream();
    List<String> objIds1 = new ArrayList<>();
    Set<String> objIds2 = new HashSet<>();
    for (int i = 0; i < csv.size; i++) {
      String[] cs = csv.s[i];
      if (!"01F7:151B".equals(cs[csv.id("caller")])) continue;
      String objAddress = cs[csv.id("obj")];
      objIds1.add(objAddress);
      objIds2.add(objAddress);
    }
    assert objIds2.size() == 40;
    Map<String, Integer> objIds = new HashMap<>();
    for (int i = 0; i < 40; i++) objIds.put(objIds1.get(i + objIds1.size() - 40), i);
    assert objIds.size() == 40;
    int[] objOrder = objIds.keySet().stream().sorted().mapToInt(k -> objIds.get(k)).toArray();
    for (int i = 0; i < 40; i++) assert objOrder[i] == i; // last 40 elements ordered

    for (int i = 0; i < csv.size; i++) {
      int[] ci = csv.i[i];
      String[] cs = csv.s[i];
      if (!"01F7:151B".equals(cs[csv.id("caller")])) continue;
      assert "02A7:7792".equals(cs[csv.id("view")]);
      assert ci[csv.id("a1")] >= 0 && ci[csv.id("a1")] < 1024;
      assert ci[csv.id("a2")] >= 0 && ci[csv.id("a2")] < 1024;
      assert ci[csv.id("a3")] >= 0 && ci[csv.id("a3")] < 1024;
      assert ci[csv.id("mx")] == 0;
      assert ci[csv.id("my")] == 0;
      assert ci[csv.id("mz")] == CAMERA_Z;
      String[] timecode = cs[csv.id("timecode")].split(":");
      int tcShort = Integer.parseInt(timecode[0], 16) << 8 |
          Integer.parseInt(timecode[1], 16) << 2 | Integer.parseInt(timecode[2]);
      assert tcShort >= 0x4400 && tcShort < 0x4600;
      stream.writeShort(tcShort);
      stream.writeByte(objIds.get(cs[csv.id("obj")]));
      stream.writeShort(ci[a1], ci[a2], ci[a3]);
      stream.writeShort(ci[x], ci[y], ci[z]);
      stream.writeShort(ci[l1x], ci[l1y], ci[l1z]);
    }
    return stream.toByteArray();
  }

}

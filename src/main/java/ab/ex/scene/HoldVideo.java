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
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import ab.ex.Caption;
import ab.ex.ExCsv;
import ab.ex.OutStream;
import ab.ex.State;
import ab.ex.UnityShape;
import ab.nbsnk.Engine3d;

public class HoldVideo implements Scene {

  private static final int[] SCENE_ORDER = new int[]{1, 2, 3, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};

  enum A {TIMECODE, ID, A1, A2, A3, X, Y, Z, LX, LY, LZ}

  State state;
  Dimension screenSize;
  BufferedImage video;
  BufferedImage screen;
  int[][] motion;
  int[][] objPos = new int[3][];
  Engine3d.Light light;
  UnityShape[] cubes = new UnityShape[3];
  int frame;
  int timecode2 = -1;
  Caption caption;

  @Override
  public void run(int timecode, long nano) {

    // move objects
    while (true) {
      objPos[motion[frame][A.ID.ordinal()]] = motion[frame];
      if (frame >= motion.length - 1 || timecode < motion[frame + 1][A.TIMECODE.ordinal()]) break;
      frame++;
    }

    // background
    int timecode8 = timecode >> 8;
    BufferedImage frame = state.video[SCENE_ORDER[timecode8] << 6 | timecode >> 2 & 0x3F];
    if (timecode8 < 2) { // color tint
      video.getGraphics().drawImage(frame, 0, 0, null);
      DataBuffer buffer = video.getRaster().getDataBuffer();
      for (int i = 0; i < buffer.getSize(); i++) {
        int c = buffer.getElem(i);
        c = c - (timecode8 == 0 ? (((c & 0xFF00) / 4) & 0xFF00) : (((c & 0xFF) / 8) & 0xFF));
        buffer.setElem(i, c);
      }
      frame = video;
    } else { // texture update
      int t2 = timecode >> 2;
      if (timecode2 != t2) {
        timecode2 = t2;
        for (int objId = 0; objId < 3; objId++) {
          BufferedImage texture = new BufferedImage(120, 100, BufferedImage.TYPE_INT_ARGB);
          texture.createGraphics().drawImage(state.video[t2 & 0x3F | objId + 1 << 6], -20, 0, null);
          cubes[objId].shape.setDiffuseMap(texture);
        }
      }
    }
    Graphics2D screenGraphics = state.screenImage.createGraphics();
    screenGraphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    int videoHeight = screenSize.width * 3 / 4; // 16x9 wide, 16x10 dosbox, 16x12 crt
    screenGraphics.drawImage(frame, 0, (screenSize.height - videoHeight) / 2, screenSize.width, videoHeight, null);

    // draw objects
    for (int objId = 0; objId < 3; objId++) {
      for (int i = 0; i < 3; i++) cubes[i].shape.setVisible(i == objId);
      int[] m = objPos[objId];
      if (m == null || m[A.TIMECODE.ordinal()] + 4 <= timecode) continue; // one row late
      cubes[objId].rotation(m[A.A1.ordinal()], m[A.A2.ordinal()], m[A.A3.ordinal()])
          .translation(m[A.X.ordinal()], m[A.Y.ordinal()], -m[A.Z.ordinal()]);
      light.translation(m[A.LX.ordinal()], m[A.LY.ordinal()], -m[A.LZ.ordinal()]);
      screen.getGraphics().drawImage(state.screenImage, 0, 0, null);
      state.engine3d.update();
      state.fillback(screen);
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
      if (timeCodeStart < 0) timeCodeStart = (timecode & 0xFF00) - 0x300;
      i[A.TIMECODE.ordinal()] = timecode - timeCodeStart;
      int objId = buffer.getShort();
      i[A.ID.ordinal()] = objId >> 12;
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
    int[] firstFrame = Arrays.copyOf(list.get(0), A.values().length);
    firstFrame[A.X.ordinal()] -= 100;
    list.add(0, firstFrame);
    this.motion = list.toArray(new int[0][]);

    // 3D objects
    this.state = state;
    light = state.engine3d.light().setColor(-1);
    for (int i = 0; i < cubes.length; i++) {
      cubes[i] = new UnityShape(state.engine3d, state.gvo("cube", true));
      cubes[i].shape.setColor(-1);
    }
    video = new BufferedImage(160, 100, BufferedImage.TYPE_INT_RGB);
    screenSize = new Dimension(state.screenImage.getWidth(), state.screenImage.getHeight());
    screen = new BufferedImage(screenSize.width, screenSize.height, BufferedImage.TYPE_INT_RGB);
    caption = new Caption(state.fnt("symbols", state.pal("symbpal"), "H."));
    caption.text("H", 257, 118);
    caption.update(0);
  }

  @Override
  public void close() {
    for (UnityShape cube : cubes) cube.close();
    light.connect(null);
  }

  @Override
  public byte[] validate(ExCsv csv) {
    // three cubes, one independent light source for each, zero camera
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
    for (int i = 0; i < csv.size; i++) {
      int[] ci = csv.i[i];
      String[] cs = csv.s[i];
      if (!"01F7:259B".equals(cs[csv.id("caller")])) continue;
      assert "02A7:7792".equals(cs[csv.id("view")]);
      assert ci[csv.id("a1")] >= 0 && ci[csv.id("a1")] < 1024;
      assert ci[csv.id("a2")] >= 0 && ci[csv.id("a2")] < 1024;
      assert ci[csv.id("a3")] >= 0 && ci[csv.id("a3")] < 1024;
      String[] timecode = cs[csv.id("timecode")].split(":");
      int tcShort = Integer.parseInt(timecode[0], 16) << 8 |
          Integer.parseInt(timecode[1], 16) << 2 | Integer.parseInt(timecode[2]);
      assert tcShort >= 0x4A00 && tcShort < 0x5380;
      stream.writeShort(tcShort);
      int objId = 0;
      switch (cs[csv.id("obj")]) {
        case "02A7:76BA": objId++;
        case "02A7:764E": objId++;
        case "02A7:75E2": break;
        default: assert false;
      }
      stream.writeShort(ci[a1] | objId << 12, ci[a2], ci[a3]);
      stream.writeShort(ci[x], ci[y], ci[z]);
      stream.writeShort(ci[l1x], ci[l1y], ci[l1z]);
    }
    return stream.toByteArray();
  }

}

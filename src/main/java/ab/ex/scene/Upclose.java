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
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import ab.ex.ExCsv;
import ab.ex.Fade;
import ab.ex.OutStream;
import ab.ex.State;
import ab.ex.UnityShape;
import ab.nbsnk.Engine3d;

public class Upclose implements Scene {

  private static final AlphaComposite MOTION_BLUR = AlphaComposite.SrcOver.derive(0.8f); // 0.8=demo 0.9=heavy 0.95=sick
  private static final AlphaComposite TRAIL_FADE_BLUR = AlphaComposite.SrcOver.derive(0.05f); // 0.05=heavy 0.014=sick

  enum A {TIMECODE, A1, A2, A3, X, Y, Z, LX, LY, LZ}

  BufferedImage screen;
  BufferedImage background; // art
  boolean setBackground;
  int[][] motion;
  Engine3d engine3d;
  UnityShape cube;
  UnityShape brightCube;
  Engine3d.Light light;
  BufferedImage[] video;
  int frame;
  int lastTimecode = -1;
  int lastTimecode2 = -1;
  State state;
  BufferedImage blur;
  BufferedImage shade;
  BufferedImage mask;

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
    for (UnityShape shape : new UnityShape[]{cube, brightCube})
      shape.rotation(m[A.A1.ordinal()], m[A.A2.ordinal()], m[A.A3.ordinal()])
          .translation(m[A.X.ordinal()], m[A.Y.ordinal()], -m[A.Z.ordinal()]);
    light.translation(m[A.LX.ordinal()], m[A.LY.ordinal()], -m[A.LZ.ordinal()]);
    int t2 = timecode >> 2;
    if (lastTimecode2 != t2) {
      lastTimecode2 = t2;
      BufferedImage texture = new BufferedImage(120, 100, BufferedImage.TYPE_INT_ARGB);
      texture.createGraphics().drawImage(video[t2 & 0x3F | 0x40], (texture.getWidth() - 160) / 2, 0, null);
      cube.shape.setDiffuseMap(texture);
    }
    if (lastTimecode != timecode) {
      lastTimecode = timecode;

      // draw mask
      cube.shape.setVisible(false);
      brightCube.shape.setVisible(true);
      engine3d.update();
      Graphics2D maskGraphics = mask.createGraphics();
      maskGraphics.setComposite(TRAIL_FADE_BLUR);
      maskGraphics.drawImage(shade, 0, 0, null);
      state.fillback(mask);
      maskGraphics.setComposite(AlphaComposite.SrcOver);
      maskGraphics.drawImage(state.screenImage, 0, 0, null);

      // draw blur
      brightCube.shape.setVisible(false);
      cube.shape.setVisible(true);
      engine3d.update();
      state.fillback(blur);
      Graphics2D screenGraphics = state.screenImage.createGraphics();
      screenGraphics.setComposite(MOTION_BLUR);
      screenGraphics.drawImage(blur, 0, 0, null);
      Graphics2D blurGraphics = blur.createGraphics();
      blurGraphics.drawImage(state.screenImage, 0, 0, null);
      blurGraphics.setComposite(TRAIL_FADE_BLUR);
      blurGraphics.drawImage(shade, 0, 0, null);

      // mix screen with background by mask
      DataBuffer screenBuffer = state.screenImage.getRaster().getDataBuffer();
      DataBuffer maskBuffer = mask.getRaster().getDataBuffer();
      for (int i = 0; i < screenBuffer.getSize(); i++) {
        int alpha = Math.min(Math.max(0, (int) ((maskBuffer.getElem(i) & 0xFF) * 1.1 - 13)), 255);
        screenBuffer.setElem(i, screenBuffer.getElem(i) & 0xFFFFFF | alpha << 24);
      }
      screenGraphics.setComposite(AlphaComposite.DstOver);
      screenGraphics.drawImage(timecode < 0x400 ? shade : background, 0, 0, null);
      // state.screenImage.getGraphics().drawImage(mask, 0, 0, null); // debug mask
    }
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
      i[A.Y.ordinal()] = buffer.getShort();
      i[A.Z.ordinal()] = buffer.getShort();
      i[A.LX.ordinal()] = buffer.getShort();
      i[A.LY.ordinal()] = buffer.getShort();
      i[A.LZ.ordinal()] = buffer.getShort();
      list.add(i);
    }
    int[] lastFrame = Arrays.copyOf(list.get(list.size() - 1), A.values().length);
    lastFrame[A.X.ordinal()] -= 100;
    list.add(lastFrame);
    this.motion = list.toArray(new int[0][]);

    // 3D objects
    this.state = state;
    screen = state.screenImage;
    engine3d = state.engine3d;
    engine3d.setAmbient(-1);
    cube = new UnityShape(engine3d, state.gvo("cube", true));
    cube.shape.setColor(0xFFCC99CC);
    brightCube = new UnityShape(engine3d, state.gvo("cube", true));
    brightCube.shape.setColor(0xFFFFFFFF);
    light = engine3d.light().setColor(-1);

    Graphics2D graphics;
    mask = new BufferedImage(screen.getWidth(), screen.getHeight(), BufferedImage.TYPE_INT_RGB); // TYPE_BYTE_GRAY
    blur = new BufferedImage(screen.getWidth(), screen.getHeight(), BufferedImage.TYPE_INT_RGB);
    graphics = blur.createGraphics();
    graphics.setBackground(new Color(0xFF202020));
    graphics.clearRect(0, 0, screen.getWidth(), screen.getHeight());
    shade = new BufferedImage(screen.getWidth(), screen.getHeight(), BufferedImage.TYPE_INT_RGB);
    // zombie art
    background = new BufferedImage(screen.getWidth(), screen.getHeight(), BufferedImage.TYPE_INT_RGB);
    BufferedImage image = state.image("horrorg");
    int w = image.getWidth() * background.getHeight() / image.getHeight();
    background.createGraphics().drawImage(image, background.getWidth() - w, 0, w, background.getHeight(), null);
    video = state.video;
  }

  @Override
  public void close() {
    cube.close();
    brightCube.close();
    light.connect(null);
  }

  @Override
  public byte[] validate(ExCsv csv) {
    // zero camera, light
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
      int tcShort = Integer.parseInt(timecode[0], 16) << 8 |
          Integer.parseInt(timecode[1], 16) << 2 | Integer.parseInt(timecode[2]);
      stream.writeShort(tcShort);
      stream.writeShort(ci[a1], ci[a2], ci[a3]);
      stream.writeShort(ci[x], ci[y], ci[z]);
      stream.writeShort(ci[l1x], ci[l1y], ci[l1z]);
    }
    return stream.toByteArray();
  }

}

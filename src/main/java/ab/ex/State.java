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

package ab.ex;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import javax.imageio.ImageIO;

import ab.nbsnk.Engine3d;
import ab.nbsnk.EngineFx;
import ab.nbsnk.Obj;

public class State implements AutoCloseable {

  public BufferedImage screenImage = new BufferedImage(640, 360, BufferedImage.TYPE_INT_ARGB);
  public Engine3d engine3d = new EngineFx();

  Map<String, byte[]> data = new LinkedHashMap<>();
  public Fnt font;
  public BufferedImage[] video = new BufferedImage[0x100];

  public State() {

    // load all files
    String wadFileName = "EXPLICIT.WAD";
    if (Files.exists(Paths.get(wadFileName))) data = readWad(readAllBytes(wadFileName));
    String[] lfNames = LUMP_FILE_NAMES;
    for (int i = 0; i < lfNames.length; i += 2) {
      if (Files.exists(Paths.get(lfNames[i + 1]))) data.put(lfNames[i], readAllBytes(lfNames[i + 1]));
      if (!data.containsKey(lfNames[i])) throw new IllegalStateException(wadFileName);
    }
    // data.put("test0", readAllBytes("../../src/test/resources/test0.png"));

    // fix the broken texture
    System.arraycopy(new byte[]{
        -1, 0, 0, 0, 0, -1, -1, 0, 0, -1, -1, -1, -1, -1, 0, -1, 0, 0, -1, -1, 0, 0, -1, 0,
        0, 0, 0, -1, -1, -1, 0, 0, -1, -1, -1, 0, 0, 0, 0, -1, -1, -1, 0, 0, -1, -1, -1, 0,
        -1, -1, -1, 0, 0, 0, -1, -1, 0, 0, 0, -1, -1, 0, 0, 0, 0, -1, -1, 0, 0, -1, -1, -1,
    }, 0, data.get("cube"), 0xF9, 0x48);

    // extract video files
    String[] videoJlibs = {"girls2", "guy100", "guy200", "guy300"};
    int videoFrame = 0;
    for (String lib : videoJlibs) {
      Map<String, byte[]> map = new Jlib().apply(data.get(lib));
      assert map.size() == 64 : "map size " + map.size();
      for (int i = 0; i < 64; i++) {
        String key = String.format("%s%02d.GIF", lib.toUpperCase(), i + 1);
        ByteArrayInputStream stream = new ByteArrayInputStream(Objects.requireNonNull(map.get(key)));
        try {
          video[videoFrame++] = ImageIO.read(stream); // 4 bit indexed
        } catch (IOException e) {
          throw new UncheckedIOException(e);
        }
        assert 160 == video[videoFrame - 1].getWidth() && 100 == video[videoFrame - 1].getHeight();
        // BufferedImage rgb = new BufferedImage(indexed.getWidth(), indexed.getHeight(), BufferedImage.TYPE_INT_ARGB);
        // rgb.createGraphics().drawImage(indexed, 0, 0, null);
      }
    }
    assert videoFrame == 0x100;

    // default font
    int[] pal = {0, 0xFF868686, 0xFF8E8E8E, 0xFF969696, 0xFF9E9E9E, 0xFFA6A6A6, 0xFFAEAEAE, 0xFFB6B6B6,
        0xFFBEBEBE, 0xFFC7C7C7, 0xFFCFCFCF, 0xFFD7D7D7, 0xFFDFDFDF, 0xFFE7E7E7, 0xFFEFEFEF, 0xFFF7F7F7}; // opaque
    pal = new int[]{0, 0xB4BEBEBE, 0xBFBEBEBE, 0xC9BEBEBE, 0xD4BEBEBE, 0xDFBEBEBE, 0xEABEBEBE, 0xF4BEBEBE,
        0xFFBEBEBE, 0xFFC7C7C7, 0xFFCFCFCF, 0xFFD7D7D7, 0xFFDFDFDF, 0xFFE7E7E7, 0xFFEFEFEF, 0xFFF7F7F7}; // transparent
    this.font = new Fnt(pal, data.get("ancientu"), 32,
        " !#$%&'()*,-./0123456789:;?ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz");
    this.font.index['['] = 1; this.font.index[']'] = 1; // patch the missing glyphs
  }

  /**
   * Opens the devices.
   */
  public State open() {
    engine3d.open(screenImage).setFarClip(0x80000).setFocalLength(62).background(0);
    return this;
  }

  @Override
  public void close() {
    engine3d.close();
  }

  public void fit(BufferedImage s, BufferedImage d) {
    int w = Math.min(s.getWidth() * d.getHeight() / s.getHeight(), d.getWidth());
    int h = Math.min(s.getHeight() * d.getWidth() / s.getWidth(), d.getHeight());
    d.createGraphics().drawImage(s, (d.getWidth() - w) / 2, (d.getHeight() - h) / 2, w, h, null);
  }

  public void fill(BufferedImage s, BufferedImage d) {
    int w = Math.max(s.getWidth() * d.getHeight() / s.getHeight(), d.getWidth());
    int h = Math.max(s.getHeight() * d.getWidth() / s.getWidth(), d.getHeight());
    d.createGraphics().drawImage(s, (d.getWidth() - w) / 2, (d.getHeight() - h) / 2, w, h, null);
  }

  /**
   * Draws a background for the transparent engine3d result.
   */
  public void fillback(BufferedImage s) {
    BufferedImage d = screenImage;
    int w = Math.max(s.getWidth() * d.getHeight() / s.getHeight(), d.getWidth());
    int h = Math.max(s.getHeight() * d.getWidth() / s.getWidth(), d.getHeight());
    Graphics2D graphics = d.createGraphics();
    graphics.setComposite(AlphaComposite.DstOver);
    graphics.drawImage(s, (d.getWidth() - w) / 2, (d.getHeight() - h) / 2, w, h, null);
  }

  public BufferedImage diffuseMap(String file) {
    return diffuseMap(image(file), false);
  }

  public BufferedImage diffuseMap(BufferedImage image, boolean mirrored) {
    int w = image.getWidth();
    int h = image.getHeight();
    BufferedImage rgb = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    rgb.createGraphics().drawImage(image, mirrored ? w : 0, 0, mirrored ? -w : w, h, null);
    return rgb;
  }

  @Deprecated
  public byte[] raw(String file) {
    return data.get(file);
  }

  public int[] pal(String file) {
    return Fnt.sixBit(data.get(file));
  }

  public Fnt fnt(String file, int[] pal, String chars) {
    return new Fnt(pal, data.get(file), chars);
  }

  public Obj gvo(String file, boolean flatNormal) {
    Obj obj = Gvo.loadGvo(data.get(file), flatNormal);
    if (obj.normal != null) Obj.normalizeNormal(obj);
    if (obj.texture == null) obj.texture = new double[]{0, 0,};
    // preprocess from Unity to nbsnk coordinates, invert z
    for (int i = 2; i < obj.vertex.length; i += 3) obj.vertex[i] *= -1;
    for (int i = 2; i < obj.normal.length; i += 3) obj.normal[i] *= -1;
    invertCulling(obj);
    return obj;
  }

  public void invertCulling(Obj obj) {
    for (int i = 0; i < obj.face.length; i += 9) {
      int[] a = Arrays.copyOfRange(obj.face, i, i + 3);
      System.arraycopy(obj.face, i + 3, obj.face, i, 3);
      System.arraycopy(a, 0, obj.face, i + 3, 3);
    }
  }

  public BufferedImage image(String file) {
    byte[] bytes = data.get(file);
    if (bytes[0] == 0x0A) return Pcx.loadPcx(bytes);
    try {
      return Objects.requireNonNull(ImageIO.read(new ByteArrayInputStream(bytes)));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  byte[] readAllBytes(String file) {
    try {
      return Files.readAllBytes(Paths.get(file));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  static Map<String, byte[]> readWad(byte[] bytes) {
    // this file format differs from doom wad
    ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
    buffer.position(bytes.length - 8);
    int lumps = buffer.getInt();
    if (buffer.getInt() != bytes.length) throw new IllegalStateException();
    buffer.position(bytes.length - 8 - lumps * 16);
    Map<String, byte[]> map = new LinkedHashMap<>();
    int total = 0;
    byte[] str8 = new byte[8];
    for (int i = 0; i < lumps; i++) {
      buffer.get(str8);
      int sl = 0;
      while (sl < 8) if (str8[sl] != 0) sl++; else break;
      String name = new String(Arrays.copyOf(str8, sl));
      int size = buffer.getInt();
      int o = bytes.length - buffer.getInt();
      map.put(name, Arrays.copyOfRange(bytes, o, o + size));
      total += size;
    }
    if (total + lumps * 16 + 8 != bytes.length) throw new IllegalStateException();
    return map;
  }

  public static final String[] LUMP_FILE_NAMES = {
      "endscren", "ENDSCREN.BIN", "table", "TABLE.DAT", "ancientu", "ANCIENTU.FNT", "excolor", "EXCOLOR.FNT",
      "symbols", "SYMBOLS.FNT", "credits", "CREDITS.GIF", "duckback", "DUCKBACK.GIF", "horrorg", "HORROR.GIF",
      "timeback", "TIMEBACK.GIF", "chrmface", "CHRMFACE.GVO", "cross", "CROSS.GVO", "cube", "CUBE.GVO",
      "duck1", "DUCK1.GVO", "phish0", "PHISH0.GVO", "phish1", "PHISH1.GVO", "phish2", "PHISH2.GVO",
      "phish3", "PHISH3.GVO", "phish4", "PHISH4.GVO", "phish5", "PHISH5.GVO", "phish6", "PHISH6.GVO",
      "phish7", "PHISH7.GVO", "phish8", "PHISH8.GVO", "phish9", "PHISH9.GVO", "phish10", "PHISH10.GVO",
      "phish11", "PHISH11.GVO", "phish12", "PHISH12.GVO", "phish13", "PHISH13.GVO", "phish14", "PHISH14.GVO",
      "phish15", "PHISH15.GVO", "rcube", "RCUBE.GVO", "rock1", "ROCK1.GVO", "romulan", "ROMULAN.GVO",
      "sinecube", "SINECUBE.GVO", "skull", "SKULL.GVO", "sphere", "SPHERE.GVO", "torus", "TORUS.GVO",
      "torusa", "TORUSA.GVO", "torusb", "TORUSB.GVO", "duckit", "DUCKBACK.IT", "juliait", "JULIA.IT",
      "phishit", "PHISH.IT", "timeit", "TIMELINE.IT", "videoit", "VIDEO.IT", "girls2", "GIRLS2.LIB",
      "guy100", "GUY100.LIB", "guy200", "GUY200.LIB", "guy300", "GUY300.LIB", "juliapal", "JULIA.PAL",
      "phishpal", "PHISH.PAL", "symbpal", "SYMBOLS.PAL", "timepal", "TIMELINE.PAL", "bump", "BUMP.PCX",
      "exbw", "EXBW.PCX", "phish", "PHISH.PCX", "tldark", "TLDARK.PCX", "tlearth", "TLEARTH.PCX",
      "tllight", "TLLIGHT.PCX", "tunneltx", "TUNNELTX.PCX", "watertex", "WATERTEX.PCX", "tekremix", "TEKREMIX.S3M",
      "phishtt", "PHISH.TT"};

}

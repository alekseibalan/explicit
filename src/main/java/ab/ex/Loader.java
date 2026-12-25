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

import javax.imageio.ImageIO;

import ab.nbsnk.Obj;

public class Loader {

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

  Map<String, byte[]> data = new LinkedHashMap<>();

  public Loader() {
    String wadFile = "EXPLICIT.WAD";
    if (Files.exists(Paths.get(wadFile))) data = readWad(readAllBytes(wadFile));
    String[] lf = LUMP_FILE_NAMES;
    for (int i = 0; i < lf.length; i += 2) {
      if (Files.exists(Paths.get(lf[i + 1]))) data.put(lf[i], readAllBytes(lf[i + 1]));
      if (!data.containsKey(lf[i])) throw new IllegalStateException(wadFile);
    }
    System.arraycopy(new byte[]{ // cube texture fix
        -1, 0, 0, 0, 0, -1, -1, 0, 0, -1, -1, -1, -1, -1, 0, -1, 0, 0, -1, -1, 0, 0, -1, 0,
        0, 0, 0, -1, -1, -1, 0, 0, -1, -1, -1, 0, 0, 0, 0, -1, -1, -1, 0, 0, -1, -1, -1, 0,
        -1, -1, -1, 0, 0, 0, -1, -1, 0, 0, 0, -1, -1, 0, 0, 0, 0, -1, -1, 0, 0, -1, -1, -1,
    }, 0, data.get("cube"), 0xF9, 0x48);
    // data.put("test0", readAllBytes("../../src/test/resources/maptest.png"));
  }

  @Deprecated
  public byte[] raw(String file) {
    return data.get(file);
  }

  public Obj gvo(String file) {
    Obj obj = Gvo.loadGvo(data.get(file), false);
    if (obj.normal != null) Obj.normalizeNormal(obj);
    if (obj.texture == null) obj.texture = new double[]{0, 0,};
    // preprocess from Unity to nbsnk coordinates, invert z
    for (int i = 2; i < obj.vertex.length; i += 3) obj.vertex[i] *= -1;
    for (int i = 2; i < obj.normal.length; i += 3) obj.normal[i] *= -1;
    for (int i = 0; i < obj.face.length; i += 9) {
      int[] a = Arrays.copyOfRange(obj.face, i, i + 3);
      System.arraycopy(obj.face, i + 3, obj.face, i, 3);
      System.arraycopy(a, 0, obj.face, i + 3, 3);
    }
    return obj;
  }

  public BufferedImage image(String file) {
    byte[] bytes = data.get(file);
    try {
      return ImageIO.read(new ByteArrayInputStream(bytes));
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
}

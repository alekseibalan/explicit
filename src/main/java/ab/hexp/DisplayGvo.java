/*
 * Copyright (C) 2025 Aleksei Balan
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

package ab.hexp;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class DisplayGvo {

  public static DisplayStand.Obj loadObj(byte[] fileBytes) {
    List<Double> v = new ArrayList<>();
    List<Double> vt = new ArrayList<>();
    List<Double> vn = new ArrayList<>();
    List<Integer> f = new ArrayList<>();
    for (String line : new String(fileBytes).split("\r?\n")) {
      String[] s = line.split("\\s+");
      switch (s[0]) {
        case "v": for (int i = 1; i < 4; i++) v.add(Double.parseDouble(s[i])); break;
        case "vt": for (int i = 1; i < 3; i++) vt.add(Double.parseDouble(s[i])); break;
        case "vn": for (int i = 1; i < 4; i++) vn.add(Double.parseDouble(s[i])); break;
        case "f":
          for (int t = 3; t < s.length; t++) // triangle
            for (int tv : new int[]{1, t - 1, t}) { // vertex
              String[] f123 = s[tv].split("/");
              for (int i = 0; i < 3; i++) f.add(f123.length > i && !f123[i].isEmpty() ? Integer.parseInt(f123[i]) : 0);
            }
          break;
        //default:
        //  System.out.println(s);
      }
    }
    double[] vertex = v.stream().mapToDouble(a -> a).toArray();
    double[] normal = vn.stream().mapToDouble(a -> a).toArray();
    double[] texture = vt.stream().mapToDouble(a -> a).toArray();
    int fs = f.size() / 3;
    int[] face = new int[fs * 3];
    for (int i = 0; i < face.length; i += 3) {
      face[i] = f.get(i) - 1; // v
      face[i + 1] = normal.length > 0 ? f.get(i + 2) - 1 : 0; // n
      face[i + 2] = texture.length > 0 ? f.get(i + 1) - 1 : 0; // t
    }
    DisplayStand.Obj obj = new DisplayStand.Obj();
    obj.id = UUID.nameUUIDFromBytes(fileBytes).toString();
    obj.face = face;
    obj.vertex = vertex;
    if (normal.length > 0) obj.normal = normal;
    if (texture.length > 0) obj.texture = texture;

    try {
      obj.image = ImageIO.read(Files.newInputStream(Paths.get("assets/obj/UVGoat.png")));
      //obj.image = ImageIO.read(Files.newInputStream(Paths.get("assets/obj/cottage_diffuse.png")));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return obj;
  }

  public static DisplayStand.Obj loadGvo(byte[] fileBytes) {
    ByteBuffer buffer = ByteBuffer.wrap(fileBytes).order(ByteOrder.LITTLE_ENDIAN);
    byte[] signatureByte = new byte[3];
    buffer.get(signatureByte);
    String signature = new String(signatureByte);
    if (!"GVO".equals(signature)) throw new IllegalStateException("GVO wrong signature: " + signature);
    short format = buffer.getShort();
    if ((format | 0x1F) != 0x1F || (format & 3) != 3) throw new IllegalStateException("GVO wrong format: " + format);
    DisplayStand.Obj obj = new DisplayStand.Obj();
    obj.id = UUID.nameUUIDFromBytes(fileBytes).toString();

    int vs = buffer.getShort() * 3;
    obj.vertex = new double[vs];
    for (int i = 0; i < vs; i++) obj.vertex[i] = buffer.getShort();

    int fs = buffer.getShort() * 3;
    obj.face = new int[fs * 3];
    for (int i = 0; i < fs; i++) obj.face[i * 3] = buffer.getShort();

    if ((format & 0x04) != 0) {
      obj.normal = new double[fs];
      for (int i = 0; i < fs; i++) obj.normal[i] = buffer.getShort();
      for (int i = 0; i < fs; i++) obj.face[i * 3 + 1] = i / 3;
    }
    if ((format & 0x08) != 0) {
      obj.normal = new double[vs];
      for (int i = 0; i < vs; i++) obj.normal[i] = buffer.getShort();
      for (int i = 0; i < fs; i++) obj.face[i * 3 + 1] = obj.face[i * 3];
    }
    if ((format & 0x10) != 0) {
      obj.texture = new double[fs * 2];
      for (int i = 0; i < fs; i++) {
        obj.texture[i * 2] = (buffer.get() & 0xFF) / 200.0;
        obj.texture[i * 2 + 1] = (buffer.get() & 0xFF) / -200.0;
      }
      for (int i = 0; i < fs; i++) obj.face[i * 3 + 2] = i;
    }
    if (buffer.remaining() != 0) throw new IllegalStateException();
    try {
      obj.image = ImageIO.read(Files.newInputStream(Paths.get("assets/CREDITS.GIF")));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return obj;
  }

  public static DisplayStand.Obj loadObj(String fileName) {
    byte[] bytes;
    try {
      bytes = Files.readAllBytes(Paths.get(fileName));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    DisplayStand.Obj obj;
    switch (fileName.substring(fileName.length() - 4)) {
      case ".obj": obj = loadObj(bytes); break;
      case ".GVO": obj = loadGvo(bytes); break;
      default: throw new IllegalStateException(fileName);
    }
    obj.id = (obj.face == null ? "-" : "f") + (obj.vertex == null ? "-" : "v") +
        (obj.normal == null ? "-" : "n") + (obj.texture == null ? "-" : "t") + " " + fileName;
    return obj;
  }

  DisplayStand displayStand;
  List<DisplayStand.Obj> objs;
  int objCursor;

  private void keyListener(String key) {
    switch (key) {
      case "1": displayStand.setObj(objs.get(0)); break;
      case "2": displayStand.setObj(objs.get(1)); break;
      case "Up": objCursor = Math.max(0, objCursor - 1); displayStand.setObj(objs.get(objCursor)); break;
      case "Down": objCursor = Math.min(objCursor + 1, objs.size() - 1); displayStand.setObj(objs.get(objCursor)); break;
    }
  }

  public static List<String> findFiles(String mask) {
    List<String> list = new ArrayList<>();
    Path pathMask = Paths.get(mask);
    try (DirectoryStream<Path> directoryStream = Files.newDirectoryStream(
        pathMask.getParent(), pathMask.getFileName().toString())) {
      for (Path path : directoryStream) list.add(path.toString());
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return list;
  }

  public static void main(String[] args) {
    DisplayGvo displayGvo = new DisplayGvo();
    ArrayList<DisplayStand.Obj> objs = new ArrayList<>();
    DisplayStand.Obj teapot = loadObj("assets/obj/teapot.obj");
    DisplayStand.Obj goat = loadObj("assets/obj/Goat-bl.obj");
    //DisplayStand.Obj cottage = loadObj("assets/obj/cottage_obj.obj");
    DisplayStand.Obj shed = loadObj("assets/obj/Building_dnt_V02.obj");
    objs.addAll(List.of(DisplayStand.Obj.TETRAHEDRON, teapot, goat, shed));
    findFiles("assets/*.GVO").stream().filter(s -> !s.contains("PHISH") || s.contains("PHISH0"))
        .sorted().forEach(s -> objs.add(loadObj(s)));

    displayGvo.objs = objs;
    try (DisplayStand displayStand = new DisplayStand()) {
      displayGvo.displayStand = displayStand;
      displayStand.setKeyListener(displayGvo::keyListener);
      displayStand.setObj(loadObj("assets/CUBE.GVO"));
      displayStand.open();
    }
    System.out.println("exit to dos");
  }

}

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
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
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
    //System.out.println(fileName);
    switch (fileName.substring(fileName.length() - 4)) {
      case ".obj": obj = loadObj(bytes); break;
      case ".GVO": obj = Gvo.loadGvo(bytes); break;
      default: throw new IllegalStateException(fileName);
    }
    obj.id = (obj.face == null ? "-" : "f") + (obj.vertex == null ? "-" : "v") +
        (obj.normal == null ? "-" : "n") + (obj.texture == null ? "-" : "t") + " " + fileName;
    return obj;
  }

  public static BufferedImage loadImage(String fileName) {
    try {
      Path path = Paths.get(fileName);
      if (fileName.endsWith(".PCX")) return Pcx.loadPcx(Files.readAllBytes(path));
      return ImageIO.read(Files.newInputStream(path));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  DisplayStand displayStand;
  List<DisplayStand.Obj> objs;
  List<BufferedImage> images;
  int objCursor;
  int imageCursor;

  private void keyListener(String key) {
    boolean update = false;
    switch (key) {
      case "1": displayStand.setObj(objs.get(0)); break;
      case "2": displayStand.setObj(objs.get(1)); break;
      case "Up": objCursor = Math.max(0, objCursor - 1); update = true; break;
      case "Down": objCursor = Math.min(objCursor + 1, objs.size() - 1); update = true; break;
      case "Left": imageCursor = Math.max(0, imageCursor - 1); update = true; break;
      case "Right": imageCursor = Math.min(imageCursor + 1, images.size()); update = true; break;
    }
    if (update) {
      DisplayStand.Obj obj = objs.get(objCursor);
      obj.image = imageCursor > 0 ? images.get(imageCursor - 1) : null;
      displayStand.setObj(obj);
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
    DisplayStand.Obj maptest = loadObj("src/test/resources/maptest.obj");
    DisplayStand.Obj teapot = loadObj("assets/obj/teapot.obj");
    DisplayStand.Obj goat = loadObj("assets/obj/Goat-bl.obj");
    //DisplayStand.Obj cottage = loadObj("assets/obj/cottage_obj.obj");
    DisplayStand.Obj shed = loadObj("assets/obj/Building_dnt_V02.obj");
    objs.addAll(List.of(DisplayStand.Obj.TETRAHEDRON, maptest, teapot, goat, shed));
    findFiles("assets/*.GVO").stream().filter(s -> !s.contains("PHISH") || s.contains("PHISH0"))
        .sorted().forEach(s -> objs.add(loadObj(s)));

    ArrayList<BufferedImage> images = new ArrayList<>();
    BufferedImage maptestPng = loadImage("src/test/resources/maptest.png");
    BufferedImage copprenv = loadImage("assets/obj/COPPRENV.PCX");
    BufferedImage credits = loadImage("assets/CREDITS.GIF");
    BufferedImage goatPng = loadImage("assets/obj/UVGoat.png");
    //BufferedImage cottagePng = loadImage("assets/obj/cottage_diffuse.png");
    images.addAll(List.of(maptestPng, copprenv, credits, goatPng));
    findFiles("assets/*.PCX").stream().sorted().forEach(s -> images.add(loadImage(s)));

    displayGvo.objs = objs;
    displayGvo.images = images;
    try (DisplayStand displayStand = new DisplayStand()) {
      displayGvo.displayStand = displayStand;
      displayStand.setKeyListener(displayGvo::keyListener);
      displayStand.open();
    }
    System.out.println("exit to dos");
  }

}

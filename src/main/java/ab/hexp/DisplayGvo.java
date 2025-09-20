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
    List<Double> pointList = new ArrayList<>();
    List<Integer> faceList = new ArrayList<>();
    for (String line : new String(fileBytes).split("\r?\n")) {
      String[] s = line.split("\\s+");
      switch (s[0]) {
        case "v":
          for (int i = 1; i < 4; i++) pointList.add(Double.parseDouble(s[i]));
          break;
        case "f":
          for (int t = 3; t < s.length; t++)
            for (int i : new int[]{1, t - 1, t})
              faceList.add(Integer.parseInt(s[i].split("/")[0]));
          break;
        //default:
        //  System.out.println(s);
      }
    }
    int pointSize = pointList.size();
    double[] points = new double[pointSize];
    for (int i = 0; i < pointSize; i++) points[i] = pointList.get(i).floatValue();
    int faceSize = faceList.size();
    int[] faces = new int[faceSize];
    for (int i = 0; i < faceSize; i++) faces[i] = faceList.get(i) - 1;
    return new DisplayStand.Obj(UUID.nameUUIDFromBytes(fileBytes).toString(), points, faces);
  }

  public static DisplayStand.Obj loadGvo(byte[] fileBytes) {
    ByteBuffer buffer = ByteBuffer.wrap(fileBytes).order(ByteOrder.LITTLE_ENDIAN);
    byte[] signatureByte = new byte[3];
    buffer.get(signatureByte);
    String signature = new String(signatureByte);
    if (!"GVO".equals(signature)) throw new IllegalStateException("GVO wrong signature: " + signature);
    short format = buffer.getShort();
    short pointsSize = buffer.getShort();
    double[] points = new double[pointsSize * 3];
    for (int i = 0; i < pointsSize * 3; i++) points[i] = buffer.getShort();
    short facesSize = buffer.getShort();
    int[] faces = new int[facesSize * 3];
    for (int i = 0; i < facesSize * 3; i++) faces[i] = buffer.getShort();
    return new DisplayStand.Obj(UUID.nameUUIDFromBytes(fileBytes).toString(), points, faces);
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
    obj.id = fileName;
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
    DisplayStand.Obj goat = loadObj("assets/obj/goat-3d-model/Goat-bl.obj");
    DisplayStand.Obj shed = loadObj("assets/obj/y82qajfpzeo0-FBX/Building_dnt_V02.obj");
    objs.addAll(List.of(DisplayStand.Obj.TETRAHEDRON, teapot, goat, shed));
    findFiles("assets/*.GVO").stream().sorted().forEach(s -> objs.add(loadObj(s)));

    displayGvo.objs = objs;
    try (DisplayStand displayStand = new DisplayStand()) {
      displayGvo.displayStand = displayStand;
      displayStand.setKeyListener(displayGvo::keyListener);
//      displayStand.setObj(duck1);
      displayStand.open();
    }
    System.out.println("exit to dos");
  }

}

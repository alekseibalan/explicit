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
    List<Double> verticesList = new ArrayList<>();
    List<Integer> facesList = new ArrayList<>();
    for (String line : new String(fileBytes).split("\r?\n")) {
      String[] s = line.split("\\s+");
      switch (s[0]) {
        case "v":
          for (int i = 1; i < 4; i++) verticesList.add(Double.parseDouble(s[i]));
          break;
        case "f":
          for (int t = 3; t < s.length; t++)
            for (int i : new int[]{1, t - 1, t})
              facesList.add(Integer.parseInt(s[i].split("/")[0]));
          break;
        //default:
        //  System.out.println(s);
      }
    }
    int verticesSize = verticesList.size();
    double[] vertices = new double[verticesSize];
    for (int i = 0; i < verticesSize; i++) vertices[i] = verticesList.get(i).floatValue();
    int facesSize = facesList.size();
    int[] faces = new int[facesSize];
    for (int i = 0; i < facesSize; i++) faces[i] = facesList.get(i) - 1;
    return new DisplayStand.Obj(UUID.nameUUIDFromBytes(fileBytes).toString(), vertices, faces);
  }

  public static DisplayStand.Obj loadGvo(byte[] fileBytes) {
    ByteBuffer buffer = ByteBuffer.wrap(fileBytes).order(ByteOrder.LITTLE_ENDIAN);
    byte[] signatureByte = new byte[3];
    buffer.get(signatureByte);
    String signature = new String(signatureByte);
    if (!"GVO".equals(signature)) throw new IllegalStateException("GVO wrong signature: " + signature);
    short format = buffer.getShort();
    if ((format | 0x1F) != 0x1F || (format & 3) != 3) throw new IllegalStateException("GVO wrong format: " + format);
    short verticesSize = buffer.getShort();
    double[] vertices = new double[verticesSize * 3];
    for (int i = 0; i < verticesSize * 3; i++) vertices[i] = buffer.getShort();
    short facesSize = buffer.getShort();
    int[] faces = new int[facesSize * 3];
    for (int i = 0; i < facesSize * 3; i++) faces[i] = buffer.getShort();
    DisplayStand.Obj obj = new DisplayStand.Obj(UUID.nameUUIDFromBytes(fileBytes).toString(), vertices, faces);
    if ((format & 0x04) != 0) {
      obj.normalsFaces = new double[facesSize * 3];
      for (int i = 0; i < facesSize * 3; i++) obj.normalsFaces[i] = buffer.getShort();
    }
    if ((format & 0x08) != 0) {
      obj.normalsVertices = new double[verticesSize * 3];
      for (int i = 0; i < verticesSize * 3; i++) obj.normalsVertices[i] = buffer.getShort();
    }
    if ((format & 0x10) != 0) {
      obj.texture = new int[facesSize * 6];
      for (int i = 0; i < facesSize * 6; i++) obj.texture[i] = buffer.get() & 0xFF;
    }
    if (buffer.remaining() != 0) throw new IllegalStateException();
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
    obj.id = (obj.vertices == null ? "-" : "v") + (obj.faces == null ? "-" : "f") +
        (obj.normalsFaces == null ? "-" : "F") + (obj.normalsVertices == null ? "-" : "V") +
        (obj.texture == null ? "-" : "t") + " " + fileName;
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
    DisplayStand.Obj test = loadObj("assets/RCUBE.GVO");
    DisplayStand.Obj teapot = loadObj("assets/obj/teapot.obj");
    DisplayStand.Obj goat = loadObj("assets/obj/Goat-bl.obj");
    DisplayStand.Obj shed = loadObj("assets/obj/Building_dnt_V02.obj");
    objs.addAll(List.of(DisplayStand.Obj.TETRAHEDRON, teapot, goat, shed));
    findFiles("assets/*.GVO").stream().sorted().forEach(s -> objs.add(loadObj(s)));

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

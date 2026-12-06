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

import ab.ex.Gvo;
import ab.ex.Pcx;
import ab.nbsnk.Obj;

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

public class DisplayGvo {

  public static Obj loadObj(String fileName) {
    byte[] bytes;
    try {
      bytes = Files.readAllBytes(Paths.get(fileName));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    Obj obj;
    //System.out.println(fileName);
    switch (fileName.substring(fileName.length() - 4)) {
      case ".obj": obj = Obj.load(bytes); break;
      case ".GVO": obj = Gvo.loadGvo(bytes); break;
      default: throw new IllegalStateException(fileName);
    }
    //obj.id = (obj.face == null ? "-" : "f") + (obj.vertex == null ? "-" : "v") +
    //    (obj.normal == null ? "-" : "n") + (obj.texture == null ? "-" : "t") + " " + fileName;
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
  List<Obj> objs;
  List<BufferedImage> images;
  int objCursor;
  int imageCursor;

  private void keyListener(String key) {
    boolean update = false;
    switch (key) {
      case "1": displayStand.setObj(objs.get(0), null); break;
      case "2": displayStand.setObj(objs.get(1), null); break;
      case "Up": objCursor = Math.max(0, objCursor - 1); update = true; break;
      case "Down": objCursor = Math.min(objCursor + 1, objs.size() - 1); update = true; break;
      case "Left": imageCursor = Math.max(0, imageCursor - 1); update = true; break;
      case "Right": imageCursor = Math.min(imageCursor + 1, images.size()); update = true; break;
    }
    if (update) displayStand.setObj(objs.get(objCursor), imageCursor > 0 ? images.get(imageCursor - 1) : null);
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

  static void changeOrder(Obj obj) {
    for (int i = 0; i < obj.face.length; i += 9) {
      int i3 = obj.face[i + 3];
      int i4 = obj.face[i + 4];
      int i5 = obj.face[i + 5];
      obj.face[i + 3] = obj.face[i + 6];
      obj.face[i + 4] = obj.face[i + 7];
      obj.face[i + 5] = obj.face[i + 8];
      obj.face[i + 6] = i3;
      obj.face[i + 7] = i4;
      obj.face[i + 8] = i5;
    }
  }

  public static void main(String[] args) {
    //Files.write(Paths.get("assets/hornet_sphere.obj"), Obj.save(loadObj("assets/SPHERE.GVO")));
    DisplayGvo displayGvo = new DisplayGvo();
    ArrayList<Obj> objs = new ArrayList<>();
    Obj spot1 = loadObj("assets/obj/spot_triangulated.obj");
    Obj maptest = loadObj("src/test/resources/maptest.obj");
    Obj teapot = loadObj("assets/obj/teapot.obj");
    Obj goat = loadObj("assets/obj/Goat-bl.obj");
    //Obj cottage = loadObj("assets/obj/cottage_obj.obj");
    Obj shed = loadObj("assets/obj/Building_dnt_V02.obj");
    //changeOrder(teapot);
    objs.addAll(List.of(new DisplayStand.Tetrahedron(), spot1, maptest, teapot, goat, shed));
    findFiles("assets/explicit/*.GVO").stream().filter(s -> !s.contains("PHISH") || s.contains("PHISH0"))
        .sorted().forEach(s -> objs.add(loadObj(s)));

    ArrayList<BufferedImage> images = new ArrayList<>();
    BufferedImage spot2 = loadImage("assets/obj/spot_texture.png");
    BufferedImage maptestPng = loadImage("src/test/resources/maptest.png");
    BufferedImage copprenv = loadImage("assets/obj/COPPRENV.PCX");
    BufferedImage credits = loadImage("assets/explicit/CREDITS.GIF");
    BufferedImage goatPng = loadImage("assets/obj/UVGoat.png");
    //BufferedImage cottagePng = loadImage("assets/obj/cottage_diffuse.png");
    images.addAll(List.of(spot2, maptestPng, copprenv, credits, goatPng));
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

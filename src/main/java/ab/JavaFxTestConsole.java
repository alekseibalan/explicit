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

package ab;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.PointLight;
import javafx.scene.Scene;
import javafx.scene.SceneAntialiasing;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.shape.Sphere;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;
import javafx.stage.Stage;

/**
 * The goal of this program is to run from console or at least run without opening a window,
 * get access to JavaFx hardware 3d renderer, and get a screenshot of generated scene.
 */
public class JavaFxTestConsole {

  public static class JavaFx extends Application {
    @Override
    public void start(Stage stage) {
      int w = 300;
      int h = 200;
      Sphere sphere = new Sphere();

      PointLight light = new PointLight(Color.WHITE);
      light.setTranslateX(-10);
      light.setTranslateY(10);
      light.setTranslateZ(10);

      Group root = new Group(sphere, light);
      Scene scene = new Scene(root, w, h, true, SceneAntialiasing.DISABLED);
      scene.setFill(Color.GRAY);

      PerspectiveCamera camera = new PerspectiveCamera(true);
      camera.getTransforms().addAll(new Rotate(180, Rotate.X_AXIS), new Translate(0, 0, -5));
      scene.setCamera(camera);

      stage.setScene(scene);
      //stage.show(); // do not open a window
      WritableImage image = new WritableImage(w, h);
      scene.snapshot(image);
      StringBuilder s = new StringBuilder();
      for (int y = 0; y < h; y += 10) {
        s.setLength(0);
        for (int x = 0; x < w; x += 5) {
          switch (image.getPixelReader().getArgb(x, y) >> 6 & 3) {
            case 0: s.append(' '); break;
            case 1: s.append('.'); break;
            case 2: s.append('*'); break;
            case 3: s.append('#'); break;
          }
        }
        System.out.println(s.toString());
      }
      Platform.exit();
    }
    public static void main(String[] args) {
      launch();
    }
  }

  public static void main(String[] args) {
    System.setProperty("prism.forceGPU", "true");
    JavaFx.main(args);
  }
}

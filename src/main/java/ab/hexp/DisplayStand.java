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

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.PointLight;
import javafx.scene.Scene;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.shape.VertexFormat;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;
import javafx.stage.Stage;

import java.time.Instant;
import java.util.function.Consumer;

public class DisplayStand implements AutoCloseable {

  public static class Obj {
    public static final Obj TETRAHEDRON = new Obj("tetrahedron",
        new double[]{1, 1, 1, -1, -1, 1, -1, 1, -1, 1, -1, -1}, new int[]{0, 2, 1, 0, 1, 3, 0, 3, 2, 1, 2, 3});
    public String id;
    public double[] vertices;
    public int[] faces;
    public double[] normalsFaces;
    public double[] normalsVertices;
    public int[] texture;
    public Obj(String id, double[] vertices, int[] faces) {
      this.id = id;
      this.vertices = vertices;
      this.faces = faces;
    }
    public Obj() {
      this("", new double[0], new int[0]);
    }
    public double getMaxPoint() {
      double maxPoint = 0;
      for (int i = 0; i < vertices.length;) {
        double x = vertices[i++];
        double y = vertices[i++];
        double z = vertices[i++];
        maxPoint = Math.max(maxPoint, x * x + y * y + z * z);
      }
      return Math.sqrt(maxPoint);
    }
  }

  private final Rotate rd;
  private final Rotate ry;
  private final MeshView meshView;
  private final Text nameText;
  private Consumer<String> keyListener;

  public Scene getScene() {
    PhongMaterial material = new PhongMaterial();
    material.setDiffuseColor(Color.DARKGRAY);
    material.setSpecularColor(Color.WHITE);
    meshView.setMaterial(material);
    meshView.getTransforms().addAll(ry, new Rotate(23.44, Rotate.Z_AXIS), rd);

    Group root = new Group(meshView);

    PerspectiveCamera camera = new PerspectiveCamera(true);
    camera.getTransforms().addAll(
        new Rotate(180, Rotate.X_AXIS), // one line that fixes everything
        new Translate(0, 0, -4));

    PointLight light = new PointLight(Color.WHITE);
    light.setTranslateX(-5);
    light.setTranslateY(3);
    light.setTranslateZ(5);
    root.getChildren().add(light);

    AnimationTimer timer = new AnimationTimer() {
      @Override
      public void handle(long now) {
        long epochMilli = Instant.now().toEpochMilli();
        rd.setAngle(epochMilli / 6_000.0 * 360);
        ry.setAngle(epochMilli / 60_000.0 * 360);
      }
    };
    timer.start();

    SubScene subScene = new SubScene(root, 512, 512, true, SceneAntialiasing.DISABLED);
    subScene.setFill(Color.GRAY);
    subScene.setCamera(camera);

    Text timeText = new Text();
    //timeText.setText("Time: " + Instant.now());
    timeText.setFont(Font.font(20));
    timeText.setFill(Color.WHITE);

    nameText.setFont(Font.font("monospace", 20));
    nameText.setFill(Color.WHITE);

    // Layout container for HUD
    StackPane overlay = new StackPane();
    overlay.setPadding(new Insets(10));
    overlay.setMouseTransparent(true); // clicks pass through
    overlay.getChildren().addAll(timeText, nameText);
    StackPane.setAlignment(timeText, Pos.BOTTOM_LEFT);
    StackPane.setAlignment(nameText, Pos.BOTTOM_LEFT);
    timeText.setTranslateY(-25); // push angle below time
    Scene scene = new Scene(new StackPane(subScene, overlay));
    scene.setOnKeyPressed(this::onKeyEvent);
    return scene;
  }

  public void onKeyEvent(KeyEvent keyEvent) {
    String s = keyEvent.getCode().getName();
    switch (keyEvent.getCode()) {
      case ESCAPE: s = "Esc"; break;
      case LEFT: s = "Left"; break;
      case DOWN: s = "Down"; break;
      case UP: s = "Up"; break;
      case RIGHT: s = "Right"; break;
    }
    if (keyEvent.isShiftDown()) s = "Shift+" + s;
    if (keyEvent.isAltDown()) s = "Alt+" + s;
    if (keyEvent.isControlDown()) s = "Ctrl+" + s;
    if (s.equals("Esc")) close();
    Consumer<String> keyListener = this.keyListener;
    if (keyListener != null) keyListener.accept(s);
  }

  public void setKeyListener(Consumer<String> keyListener) {
    this.keyListener = keyListener;
  }

  public void setObj(Obj obj) {
    // points
    double pointMax = obj.getMaxPoint();
    float[] vertices = new float[obj.vertices.length];
    // manually scaling points because meshView.setScaleX(), .setScaleY() don't work as expected
    for (int i = 0; i < vertices.length; i++) vertices[i] = (float) (obj.vertices[i] / pointMax);

    // faces #1
    int useNormals = (obj.normalsFaces == null ? 0 : 1) | (obj.normalsVertices == null ? 0 : 2);
    if (useNormals == 3) useNormals = 2; // cannot use both
    int faceElements = useNormals > 0 ? 3 : 2;
    int[] faces = new int[obj.faces.length * faceElements];
    for (int i = 0; i < obj.faces.length; i++) faces[i * faceElements] = obj.faces[i];
    // faces #2
    if (useNormals == 1) for (int i = 0; i < obj.faces.length; i++) faces[i * 3 + 1] = i / 3;
    if (useNormals == 2) for (int i = 0; i < obj.faces.length; i++) faces[i * 3 + 1] = faces[i * 3];

    TriangleMesh mesh = new TriangleMesh(useNormals > 0 ? VertexFormat.POINT_NORMAL_TEXCOORD : VertexFormat.POINT_TEXCOORD);
    mesh.getPoints().addAll(vertices);
    mesh.getTexCoords().addAll(0, 0);
    mesh.getFaces().addAll(faces);
    if (useNormals == 1) {
      float[] normals = new float[obj.normalsFaces.length];
      for (int i = 0; i < normals.length; i++) normals[i] = (float) obj.normalsFaces[i];
      mesh.getNormals().addAll(normals);
    }
    if (useNormals == 2) {
      float[] normals = new float[obj.normalsVertices.length];
      for (int i = 0; i < normals.length; i++) normals[i] = (float) obj.normalsVertices[i];
      mesh.getNormals().addAll(normals);
    }
    meshView.setMesh(mesh);
    nameText.setText(obj.id);
  }

  public DisplayStand() {
    System.setProperty("prism.forceGPU", "true");
    meshView = new MeshView(); // MeshView constructor triggers static initializers, so don't create it in field level
    nameText = new Text(); // and this too
    rd = new Rotate(0, Rotate.Y_AXIS);
    ry = new Rotate(0, Rotate.Y_AXIS);
    setObj(Obj.TETRAHEDRON);
  }

  public void open() {
    JavaFx.launch(getScene());
  }

  @Override
  public void close() {
    Platform.exit();
  }

  public static class JavaFx extends Application {
    private static Scene scene;
    @Override
    public void start(Stage stage) {
      stage.setScene(scene);
      stage.show();
    }
    public static void launch(Scene scene) {
      JavaFx.scene = scene;
      launch();
    }
  }

  public static void main(String[] args) {
    new DisplayStand().open();
  }

}

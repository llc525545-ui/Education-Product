package ru.up.pustobaev.service;

import javafx.animation.Animation;
import javafx.animation.RotateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Point3D;
import javafx.geometry.Pos;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.PointLight;
import javafx.scene.Scene;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.transform.Rotate;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

public class ModelViewer3D {

    public static void show(String filePath, String modelName) {
        try {
            TriangleMesh mesh = StlLoader.load(filePath);
            MeshView meshView = new MeshView(mesh);

            // Оранжевый пластик
            PhongMaterial material = new PhongMaterial(Color.web("#ff8c00"));
            material.setSpecularColor(Color.web("#ffd9a0"));
            meshView.setMaterial(material);

            // Автоцентрирование и масштабирование до фиксированного размера
            var bounds = meshView.getBoundsInLocal();
            double w = bounds.getWidth(), h = bounds.getHeight(), d = bounds.getDepth();
            double maxDim = Math.max(w, Math.max(h, d));
            double scale = 200.0 / maxDim;
            meshView.setScaleX(scale);
            meshView.setScaleY(scale);
            meshView.setScaleZ(scale);
            meshView.setTranslateX(-(bounds.getMinX() + w / 2) * scale);
            meshView.setTranslateY(-(bounds.getMinY() + h / 2) * scale);
            meshView.setTranslateZ(-(bounds.getMinZ() + d / 2) * scale);

            // Вращения: X (наклон) и Y (поворот). Базовый наклон 90° — STL ориентирован Z-вверх
            Rotate rotateX = new Rotate(90, Rotate.X_AXIS);
            Rotate rotateY = new Rotate(0, Rotate.Y_AXIS);
            Group modelGroup = new Group(meshView);
            modelGroup.getTransforms().addAll(rotateX, rotateY);

            // Авто-вращение на 360°
            RotateTransition rotation = new RotateTransition(Duration.seconds(8), modelGroup);
            rotation.setAxis(new Point3D(0, 1, 0));
            rotation.setFromAngle(0);
            rotation.setToAngle(360);
            rotation.setCycleCount(Animation.INDEFINITE);
            rotation.setInterpolator(javafx.animation.Interpolator.LINEAR);

            // Свет
            AmbientLight ambient = new AmbientLight(Color.web("#404050"));
            PointLight light1 = new PointLight(Color.WHITE);
            light1.setTranslateX(-300); light1.setTranslateY(-300); light1.setTranslateZ(-300);
            PointLight light2 = new PointLight(Color.web("#8888aa"));
            light2.setTranslateX(300); light2.setTranslateY(200); light2.setTranslateZ(-200);

            Group root3D = new Group(modelGroup, ambient, light1, light2);

            // Камера: дистанция подбирается автоматически по габаритам модели.
            // Радиус описанной сферы после масштабирования + запас, делённый на тангенс полу-угла обзора
            double radius = 0.5 * Math.sqrt(w * w + h * h + d * d) * scale;
            double fovRad = Math.toRadians(30.0 / 2); // PerspectiveCamera по умолчанию FOV 30°
            double cameraDistance = -(radius / Math.tan(fovRad)) * 1.15;

            PerspectiveCamera camera = new PerspectiveCamera(true);
            camera.setTranslateZ(cameraDistance);
            camera.setNearClip(0.1);
            camera.setFarClip(10000);

            SubScene subScene = new SubScene(root3D, 600, 500, true, SceneAntialiasing.BALANCED);
            subScene.setFill(Color.web("#1a1d2e"));
            subScene.setCamera(camera);

            // Зум колесом мыши
            subScene.setOnScroll(e -> {
                double newZ = camera.getTranslateZ() + e.getDeltaY() * 1.5;
                newZ = Math.max(-5000, Math.min(-100, newZ));
                camera.setTranslateZ(newZ);
            });

            // Ручное вращение перетаскиванием: по горизонтали — ось Y, по вертикали — ось X
            final double[] anchor = new double[2];
            subScene.setOnMousePressed(e -> {
                anchor[0] = e.getSceneX();
                anchor[1] = e.getSceneY();
                rotation.pause(); // останавливаем авто-вращение при ручном управлении
            });
            subScene.setOnMouseDragged(e -> {
                double dx = e.getSceneX() - anchor[0];
                double dy = e.getSceneY() - anchor[1];
                rotateY.setAngle(rotateY.getAngle() + dx * 0.3);
                rotateX.setAngle(rotateX.getAngle() - dy * 0.3);
                anchor[0] = e.getSceneX();
                anchor[1] = e.getSceneY();
            });

            // Контейнер, растягивающий 3D-сцену под размер окна
            StackPane root = new StackPane(subScene);
            root.setStyle("-fx-background-color: #1a1d2e;");
            subScene.widthProperty().bind(root.widthProperty());
            subScene.heightProperty().bind(root.heightProperty());

            // Подсказка по управлению
            Label hint = new Label("🖱 Колесо — приближение   •   Перетаскивание — вращение");
            hint.setStyle("-fx-text-fill: #aaaacc; -fx-font-size: 12px; "
                    + "-fx-background-color: rgba(18,21,42,0.75); -fx-padding: 8 16; "
                    + "-fx-background-radius: 8;");
            StackPane.setAlignment(hint, Pos.BOTTOM_CENTER);
            StackPane.setMargin(hint, new Insets(0, 0, 16, 0));
            root.getChildren().add(hint);

            Scene scene = new Scene(root, 600, 500, Color.web("#1a1d2e"));

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("3D просмотр — " + modelName);
            stage.setResizable(true);
            stage.setMinWidth(400);
            stage.setMinHeight(350);
            stage.setScene(scene);

            rotation.play();
            stage.setOnHidden(e -> rotation.stop());
            stage.show();

        } catch (Exception e) {
            java.util.logging.Logger.getLogger(ModelViewer3D.class.getName())
                    .log(java.util.logging.Level.WARNING, "Не удалось открыть STL: " + filePath, e);
            ru.up.pustobaev.ui.Ui.warn("Не удалось открыть 3D-модель:\n" + e.getMessage());
        }
    }
}
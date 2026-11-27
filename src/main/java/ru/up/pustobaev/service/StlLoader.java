package ru.up.pustobaev.service;

import javafx.scene.shape.TriangleMesh;
import javafx.scene.shape.VertexFormat;

import java.io.DataInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;


/**
 * Загрузчик binary STL файлов в TriangleMesh для JavaFX 3D.
 * Формат binary STL: 80 байт заголовок, 4 байта кол-во треугольников,
 * затем по 50 байт на треугольник (нормаль 12б + 3 вершины по 12б + 2б атрибут).
 */
public class StlLoader {

    public static TriangleMesh load(String path) throws IOException {
        try (DataInputStream in = new DataInputStream(new FileInputStream(path))) {
            byte[] header = new byte[80];
            in.readFully(header);

            byte[] countBytes = new byte[4];
            in.readFully(countBytes);
            int triangleCount = ByteBuffer.wrap(countBytes)
                    .order(ByteOrder.LITTLE_ENDIAN).getInt();

            if (triangleCount <= 0 || triangleCount > 5_000_000) {
                throw new IOException("Некорректный STL файл (треугольников: " + triangleCount + ")");
            }

            float[] points = new float[triangleCount * 9];
            int[] faces = new int[triangleCount * 6];

            byte[] tri = new byte[50];
            for (int i = 0; i < triangleCount; i++) {
                in.readFully(tri);
                ByteBuffer bb = ByteBuffer.wrap(tri).order(ByteOrder.LITTLE_ENDIAN);
                bb.position(12); // пропускаем нормаль — JavaFX посчитает сам

                for (int v = 0; v < 3; v++) {
                    points[i * 9 + v * 3]     = bb.getFloat();
                    points[i * 9 + v * 3 + 1] = bb.getFloat();
                    points[i * 9 + v * 3 + 2] = bb.getFloat();
                }
                // Индексы вершин (texCoord ставим 0)
                faces[i * 6]     = i * 3;     faces[i * 6 + 1] = 0;
                faces[i * 6 + 2] = i * 3 + 1; faces[i * 6 + 3] = 0;
                faces[i * 6 + 4] = i * 3 + 2; faces[i * 6 + 5] = 0;
            }

            TriangleMesh mesh = new TriangleMesh(VertexFormat.POINT_TEXCOORD);
            mesh.getPoints().setAll(points);
            mesh.getTexCoords().setAll(0, 0);
            mesh.getFaces().setAll(faces);
            return mesh;
        }
    }
}
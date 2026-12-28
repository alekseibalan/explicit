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

package ab.ex.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import Jama.Matrix;
import ab.ex.ExCsv;
import ab.nbsnk.EngineNbs;

public class PhishiesTest {

  Matrix LEFTHAND = new Matrix(new double[]{1, 0, 0, 0, 0, -1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1}, 4);

  Phishies.RotationSolution r1 = new Phishies.Unity();
  Phishies.RotationSolution r2 = new Phishies.Yzx();
  Phishies.RotationSolution r3 = new Phishies.Zyx();

  // 1. try to find 3 rotations that made this matrix
  // 2. try to find a formula resolving rotations from the matrix
  int[] DATA = new int[]{
      57315,-458,31776,0,-65529,-945,-31779,-826,57309,2421,-94,4961,
      57690,-367,31092,0,-65531,-773,-31094,-680,57686,2377,-77,5026,
      58424,-177,29692,0,-65535,-390,-29692,-348,58423,2286,-39,5156,
      58786, -88,28968,0,-65536,-200,-28968,-179,58786,2238,-20,5221,
      59140,   0,28238,0,-65536,   0,-28238,   0,59140,2189,  0,5285,
      59830, 158,26745,0,-65535, 388,-26745, 354,59829,2087, 39,5411,
      60163, 229,25986,0,-65533, 576,-25987, 529,60161,2035, 58,5474,
      60491, 294,25213,0,-65532, 764,-25215, 705,60487,1981, 77,5536,
      61123, 396,23639,0,-65527,1098,-23642,1024,61114,1870,111,5659,
  };

  int[] dataRow(int row) {
    return Arrays.copyOfRange(DATA, row * 12, row * 12 + 9);
  }

  int[] hMatrix(Matrix nbsMatrix) {
    int[] hMatrix = new int[9];
    for (int i = 0; i < hMatrix.length; i++) hMatrix[i] = (int) (nbsMatrix.get(i / 3, i % 3) * 65536);
    return hMatrix;
  }

  void print(int[] ints) {
    for (int i = 0; i < ints.length; i++) System.out.print(ints[i] + ",");
    System.out.println();
  }

  void assertArrayEquals(int[] expected, int[] actual) {
    // print(expected);
    // print(actual);
    int[] a = Arrays.copyOf(actual, actual.length);
    for (int i = 0; i < a.length; i++) if (Math.abs(a[i] - expected[i]) <= 1) a[i] = expected[i];
    Assertions.assertArrayEquals(expected, a);
  }

  Matrix rotationOrder(double rx, double ry, double rz) {
    Matrix m = LEFTHAND;
    m = EngineNbs.multiply(m, 0, 0, 0, 0, ry, 0);
    m = EngineNbs.multiply(m, 0, 0, 0, rx, 0, 0);
    m = EngineNbs.multiply(m, 0, 0, 0, 0, 0, rz);
    return m;
  }

  double rx(int[] m) {
    return 0.5 + r1.rx(m);
  }

  double ry(int[] m) {
    return 0.5 + r1.ry(m);
  }

  double rz(int[] m) {
    return 0.5;
  }

  @Test
  void testMatrix() {
    assertArrayEquals(new int[]{65536, 0, 0, 0, 65536, 0, 0, 0, 65536}, hMatrix(EngineNbs.IDENTITY));
    assertEquals(0, hMatrix(rotationOrder(0.1, 0.1, 0))[3]);
    int[] m = dataRow(4);
    assertArrayEquals(m, hMatrix(rotationOrder(rx(m), ry(m), rz(m))));
    for (int i = 0; i < 9; i++) {
      m = dataRow(i);
      assertArrayEquals(m, hMatrix(rotationOrder(rx(m), ry(m), rz(m))));
      assertEquals(0, m[3]);
    }
  }

  @Test
  @Disabled
  void testCsv() {
    ExCsv csv = new ExCsv("assets/explicit/exc.csv");
    int m0 = csv.id("m1");
    for (int csvLine = 0; csvLine < csv.size; csvLine++) {
      if (!"02A7:6A34".equals(csv.s[csvLine][csv.id("view")])) continue;
      int[] m = Arrays.copyOfRange(csv.i[csvLine], m0, m0 + 9);
      // assertArrayEquals(m, hMatrix(rotationOrder(rx(m), ry(m), rz(m))));
      System.out.println(String.format("%.4f %.4f", rx(m), ry(m)));
    }
  }
}

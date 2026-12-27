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

package ab.ex;

import ab.nbsnk.Engine3d;
import ab.nbsnk.Obj;

public class UnityShape implements AutoCloseable {
  public final Engine3d.Shape shape;
  private final Engine3d.Group link;
  final Engine3d.Group node;
  public UnityShape(Engine3d engine3d, Obj obj) {
    shape = engine3d.shape(obj);
    link = engine3d.group();
    shape.connect(link);
    node = engine3d.group();
    link.connect(node);
  }
  @Override
  public void close() {
    // shape.connect(null);
    node.connect(null); // node should be enough
  }
  public UnityShape translation(double x, double y, double z) {
    shape.translation(0, 0, 0);
    link.translation(0, 0, 0);
    node.translation(x, y, z);
    return this;
  }
  public UnityShape rotation(int a1, int a2, int a3) {
    // 100 + 001 O- 110 +O 101 O+ 011 __-
    shape.rotation(a2 / -1024.0, 0, 0);
    link.rotation(0, a1 / 1024.0, 0);
    node.rotation(0, 0, a3 / 1024.0);
    return this;
  }
}

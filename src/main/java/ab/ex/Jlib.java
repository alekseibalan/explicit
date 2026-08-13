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

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

public class Jlib implements Function<byte[], Map<String, byte[]>> {

  static String getString(ByteBuffer buffer, int length) {
    byte[] bytes = new byte[length];
    buffer.get(bytes);
    return new String(bytes);
  }

  @Override
  public Map<String, byte[]> apply(byte[] bytes) {
    ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
    if (!"jlibjlib".equals(getString(buffer, 8))) throw new IllegalStateException();
    Map<String, byte[]> map = new LinkedHashMap<>();
    ArrayList<Integer> indexes = new ArrayList<>();

    // The jlib file format has no item size prefix and no terminating item. Instead it includes an index table of
    // integers at the end. The file size minus the index table size can be used as a condition to stop iterations.
    while (buffer.remaining() > map.size() * 4) {
      String key = getString(buffer, buffer.get());
      byte[] value = new byte[buffer.getInt()];
      indexes.add(buffer.position());
      buffer.get(value);
      map.put(key, value);
    }
    for (int index : indexes) if (index != buffer.getInt()) throw new IllegalStateException();
    return map;
  }

  public static void main(String[] args) throws IOException {
    // unit test
    String[] libs = {"GUY100", "GUY200", "GUY300", "GIRLS2"};
    for (String lib : libs) {
      byte[] bytes = Files.readAllBytes(Paths.get(lib + ".LIB"));
      Map<String, byte[]> map = new Jlib().apply(bytes);
      assert map.size() == 64 : "map size " + map.size();
      for (int i = 0; i < 64; i++) {
        String key = String.format("%s%02d.GIF", lib, i + 1);
        assert map.containsKey(key) : "map doesn't contain key " + key;
      }
      for (String key : map.keySet()) System.out.println(key);
      for (Map.Entry<String, byte[]> entry : map.entrySet()) Files.write(Paths.get(entry.getKey()), entry.getValue());
    }
  }
}

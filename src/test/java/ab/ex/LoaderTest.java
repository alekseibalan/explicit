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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

public class LoaderTest {

  @Test
  @Disabled
  void testReadWad() throws IOException {
    Map<String, byte[]> files = State.readWad(Files.readAllBytes(Paths.get("assets/EXPLICIT.WAD")));
    for (Entry<String, byte[]> entry : files.entrySet()) {
      Files.write(Paths.get("assets/wad/" + entry.getKey()), entry.getValue());
    }
  }

  @Test
  @Disabled
  void testLumpFileName() throws IOException {
    String[] mismatch = {"timeit", "horrorg", "tekremix"};
    Set<String> mismatchSet = new HashSet<>(Arrays.asList(mismatch));
    String[] lumpFileNames = State.LUMP_FILE_NAMES;
    for (int i = 0; i < lumpFileNames.length; i += 2) {
      String lumpName = lumpFileNames[i];
      String fileName = lumpFileNames[i + 1];
      if (fileName.isEmpty()) {
        System.out.println(lumpName);
        continue;
      }
      if (mismatchSet.contains(lumpName)) continue;
      assertArrayEquals(
          Files.readAllBytes(Paths.get("assets/wad/" + lumpName)),
          Files.readAllBytes(Paths.get("assets/explicit/" + fileName)), fileName);
    }
  }

}

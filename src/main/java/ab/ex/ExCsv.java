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
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Reads CSV in two public arrays s for Strings and i for ints, keeps a map of column names.
 */
public class ExCsv {
  private static final boolean switchGuard = true;
  final Map<String, Integer> headerId;
  final String[] header;
  public final String[][] s;
  public final int[][] i;
  public final int size;
  public ExCsv() {
    this("exc.csv");
  }
  public ExCsv(String filename) {
    if (switchGuard) throw new Error();
    byte[] csvBytes;
    try {
      csvBytes = Files.readAllBytes(Paths.get(filename));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    String[] csvLines = new String(csvBytes).split("\n");
    header = csvLines[0].split(",");
    int width = header.length;
    int height = csvLines.length;
    size = height - 1;
    headerId = new HashMap<>();
    for (int x = 0; x < width; x++) headerId.put(header[x], x);
    s = new String[size][];
    i = new int[size][];
    for (int row = 1; row < height; row++) {
      String[] line = csvLines[row].split(",");
      if (line.length != width) throw new IllegalStateException();
      int[] lineInt = new int[width];
      for (int x = 0; x < width; x++) if (!line[x].contains(":")) lineInt[x] = Integer.parseInt(line[x]);
      s[row - 1] = line;
      i[row - 1] = lineInt;
    }
  }
  /**
   * Gets the column id by name.
   * String tag = csv.s[row][csv.id("tag")];
   */
  public int id(String s) {
    return Objects.requireNonNull(headerId.get(s));
  }

}

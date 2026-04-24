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

package ab.s3m;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TekremixTest {

  @Disabled
  @Test
  void fromToBytes() throws IOException {
    byte[] bytes = Files.readAllBytes(Paths.get("assets/TEKREMIX.S3M"));
    S3mContainer mod = S3mContainer.fromBytes(bytes);
    assertArrayEquals(bytes, mod.toBytes());
    boolean[] fx = new boolean[256];
    for (S3mPattern pattern : mod.patterns) {
      byte[] b = pattern.bytes;
      boolean[] on = new boolean[32];
      for (int i = 0, p = 0; i < 2048; i++) {
        fx[b[p + 3] & 0xFF] = true;
        for (int j = 0; j < 5; j++) if (b[p++] != S3mPattern.EMPTY[j]) on[i % 32] = true;
      }
      StringBuilder s = new StringBuilder("-");
      for (int i = 0; i < 32; i++) s.append(on[i] ? String.format("%02d", i) : "  ");
      System.out.println(s.toString().trim());
    }
    StringBuilder s = new StringBuilder("fx: ");
    int fx0 = S3mPattern.EMPTY[3] & 0xFF;
    for (int i = 0; i < 256; i++) if (fx0 != i && fx[i]) s.append(String.format("%02X ", i));
    System.out.println(s.toString().trim());

  }

}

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

import static org.junit.jupiter.api.Assertions.*;

class S3mContainerTest {

  @Disabled
  @Test
  void strackerProTxt() throws IOException {
    String fileName = "TECH.DOC";
    byte[] bytes = Files.readAllBytes(Paths.get("assets/" + fileName));
    for (byte b : bytes) assertTrue(b == 9 || b == 0xA || b == 0xD || (b & 0xFF) >= 0x20, String.format("0x%02X", b));
    String s = new String(bytes, Charset.forName("CP437"));
    bytes = s.getBytes(StandardCharsets.UTF_8);
    Files.write(Paths.get("assets/" + fileName + ".txt"), bytes);
  }

  @Disabled
  @Test
  void fromToBytes() throws IOException {
    byte[] bytes = Files.readAllBytes(Paths.get("assets/test.s3m"));
    S3mContainer s3mContainer = S3mContainer.fromBytes(bytes);
    assertArrayEquals(bytes, s3mContainer.toBytes());
  }

}

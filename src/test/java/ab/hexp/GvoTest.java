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

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class GvoTest {

  @Test
  void loadSaveGvo() throws IOException {
    byte[] gvo = getClass().getResourceAsStream("/ROCK1.GVO").readAllBytes();
    for (int texture = 0; texture < 2; texture++) {
      for (int normal = 0; normal < 3; normal++) {
        int mask = texture << 4 | normal << 2 | 3;
        byte[] flat = Gvo.filter(gvo, mask);
        assertArrayEquals(flat, Gvo.filter(Gvo.saveGvo(Gvo.loadGvo(flat)), mask), Integer.toBinaryString(mask));
      }
    }
  }

}

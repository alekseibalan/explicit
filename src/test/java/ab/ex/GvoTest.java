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

package ab.ex;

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
        assertArrayEquals(flat, Gvo.saveGvo(Gvo.loadGvo(flat)), Integer.toBinaryString(mask));
        assertArrayEquals(flat, Gvo.saveGvo(Gvo.loadGvo(flat, false)));
        assertArrayEquals(flat, Gvo.saveGvo(Gvo.loadGvo(flat, true)));
      }
    }
    assertArrayEquals(Gvo.filter(gvo, 0b11011), Gvo.saveGvo(Gvo.loadGvo(gvo, false)));
    assertArrayEquals(Gvo.filter(gvo, 0b10111), Gvo.saveGvo(Gvo.loadGvo(gvo, true)));
  }

}

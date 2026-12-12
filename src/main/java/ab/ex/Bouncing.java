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

import java.util.ArrayList;
import java.util.List;

public class Bouncing {
  public static void validate(ExCsv csv) {
    boolean assertsEnabled = false;
    assert assertsEnabled = true;
    if (!assertsEnabled) throw new AssertionError("java -ea");
    List<Integer> lights = new ArrayList<>();
    for (int i = 2; i <= 8; i++) {
      lights.add(csv.id("l" + i + "x"));
      lights.add(csv.id("l" + i + "y"));
      lights.add(csv.id("l" + i + "z"));
    }
    for (int i = 0; i < csv.size; i++) {
      int[] ci = csv.i[i];
      String[] cs = csv.s[i];
      assert ci[csv.id("m1")] == 65536;
      assert ci[csv.id("m2")] == 0 && ci[csv.id("m3")] == 0 && ci[csv.id("m4")] == 0;
      assert ci[csv.id("m5")] == 65536;
      assert ci[csv.id("m6")] == 0 && ci[csv.id("m7")] == 0 && ci[csv.id("m8")] == 0;
      assert ci[csv.id("m9")] == 65536;
      assert ci[csv.id("ax")] >= 0 && ci[csv.id("ax")] < 1024;
      assert ci[csv.id("ay")] >= 0 && ci[csv.id("ay")] < 1024;
      assert ci[csv.id("az")] >= 0 && ci[csv.id("az")] < 1024;
      for (Integer l : lights) assert ci[l] == 0;
      assert ci[csv.id("my")] == 0;
      switch (cs[csv.id("caller")]) {
        case "0207:09FD":
          assert "02A7:88F2".equals(cs[csv.id("view")]);
          assert "02A7:8886".equals(cs[csv.id("obj")]);
          assert ci[csv.id("mx")] == 0;
          assert ci[csv.id("mz")] == 2000;
          break;
        case "0207:0A0C":
          assert "02A7:8A16".equals(cs[csv.id("view")]);
          assert "02A7:8B3A".equals(cs[csv.id("obj")]);
          break;
        default:
          assert false;
      }
    }
  }

}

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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import javax.sound.midi.MidiMessage;
import javax.sound.midi.Receiver;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

public class Squeaker3mTest {

  void print(List<Integer> r) {
    StringBuilder s = new StringBuilder();
    s.append(r.get(0) >> 6).append(" - ");
    r.forEach(a -> s.append(a & 0x3F).append(","));
    System.out.println(s);
  }

  @Test
  @Disabled
  void getAllRows() throws IOException {
    Squeaker3m player = new Squeaker3m(S3mContainer.fromBytes(Files.readAllBytes(Paths.get("assets/test.s3m"))));
    player.receiver = new Receiver() {
      public void send(MidiMessage message, long timeStamp) {}
      public void close() {}
    };
    Set<Integer> list = new LinkedHashSet<>();
    player.row = 0;
    while (player.isPlaying()) {
      list.add(player.row);
      player.run();
    }
    player.close();
    Queue<Integer> queue = new ArrayDeque<>(list);
    int o = 0;
    List<Integer> rList = new ArrayList<>();
    while (!queue.isEmpty()) {
      int r = queue.remove();
      if (r >> 6 != o) {
        print(rList);
        rList.clear();
        o = r >> 6;
      }
      rList.add(r);
    }
    print(rList);
  }
}

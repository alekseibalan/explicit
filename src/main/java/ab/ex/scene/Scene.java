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

package ab.ex.scene;

import ab.ex.State;
import ab.ex.ExCsv;

public interface Scene extends AutoCloseable {
  /**
   * @return starting timecode of the scene 8.6.2 pattern.row.tick
   */
  int startTimecode();
  /**
   * Draws one frame of the scene.
   * @param timecode 8.6.2 pattern.row.tick
   * @param nano nanosecond from the start timecode
   */
  void run(int timecode, long nano);
  /**
   * Initializes the scene and loads objects to the engine.
   * @param state the demo context
   * @param motion the motion capture data or null
   */
  void open(State state, byte[] motion);
  /**
   * Disposes objects from the engine.
   */
  @Override
  void close();
  /**
   * Filters the input csv, makes assertions, outputs the payload
   * for the later consumption by open(). Assertions enabled, speed is not important.
   * @param csv source raw csv with motion capture
   * @return byte array of useful data or null
   */
  byte[] validate(ExCsv csv);
}

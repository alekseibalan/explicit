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

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

public class OutStream {
  ByteArrayOutputStream bytes = new ByteArrayOutputStream();
  DataOutputStream stream = new DataOutputStream(bytes);
  public void writeByte(int... ints) {
    try {
      for (int i : ints) {
        if (i != (byte) i) throw new IllegalStateException();
        stream.writeByte(i);
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
  public void writeShort(int... ints) {
    try {
      for (int i : ints) {
        if (i != (short) i) throw new IllegalStateException();
        stream.writeShort(i);
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
  public void writeInt(int... ints) {
    try {
      for (int i : ints) stream.writeInt(i);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
  public byte[] toByteArray() {
    return bytes.toByteArray();
  }
}

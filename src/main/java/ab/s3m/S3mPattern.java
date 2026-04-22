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

import java.nio.ByteBuffer;

public class S3mPattern {

  byte[] packed;

  public static S3mPattern fromBytes(ByteBuffer buffer) {
    S3mPattern pattern = new S3mPattern();
    int size = buffer.getShort() & 0xFFFF;
    pattern.packed = new byte[size - 2];
    buffer.get(pattern.packed);
    return pattern;
  }

  public void toBytes(ByteBuffer buffer) {
    buffer.putShort((short) (packed.length + 2));
    buffer.put(packed);
  }

}

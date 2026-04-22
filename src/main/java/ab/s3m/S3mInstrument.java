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
import java.nio.ByteOrder;
import java.util.Arrays;

public class S3mInstrument {

  byte[] header = new byte[0x50];
  byte[] sample;

  public int length() {
    return ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN).position(0x10).getInt();
  }

  public static S3mInstrument fromBytes(ByteBuffer buffer) {
    S3mInstrument ins = new S3mInstrument();
    buffer.get(ins.header);
    String signature = new String(Arrays.copyOfRange(ins.header, 0x4C, 0x50));
    if (!(signature.equals("SCRS") || signature.equals("\0\0\0\0"))) throw new IllegalStateException(signature);
    if (ins.header[0x0D] != 0) throw new IllegalStateException();
    int memseg = ins.header[0x0F] << 12 & 0xFF000 | ins.header[0x0E] << 4 & 0xFF0;
    byte flags = ins.header[0x1F];
    if ((flags | 1) != 1) throw new IllegalStateException();
    if (signature.equals("SCRS")) {
      ins.sample = new byte[ins.length()];
      buffer.position(memseg);
      buffer.get(ins.sample);
    }
    Arrays.fill(ins.header, 0x0E, 0x10, (byte) 0);
    return ins;
  }

  public void toBytes(ByteBuffer buffer) {
    buffer.put(header);
  }

  public void toSample(ByteBuffer buffer) {
    ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN).position(0x0E).putShort((short) (buffer.position() >> 4));
    buffer.put(sample);
  }

}

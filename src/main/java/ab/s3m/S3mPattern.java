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

import java.io.ByteArrayOutputStream;

public class S3mPattern {

  public static final byte[] EMPTY = {-1, 0, -1, -1, 0};
  // note 68 E5 m76 84 E6 m88
  public byte[] bytes;

  public static byte midiNote(int s3mNote) {
    int n = s3mNote & 0x0F;
    if (n >= 12) throw new IllegalStateException();
    return (byte) (((s3mNote >> 4) + 1) * 12 + n);
  }

  static byte[] unpack(byte[] bytes) {
    byte[] u = new byte[10240];
    for (int i = 0; i < u.length;) {
      for (int j = 0; j < 5; j++) u[i++] = EMPTY[j];
    }
    int r = 0;
    int i = 0;
    while (r < 64) {
      byte b = bytes[i++];
      if (b == 0) { r++; continue; }
      int d = (b & 0x1F) * 5 + r * 160;
      u[d] = ((b & 0x20) == 0) ? EMPTY[0] : bytes[i++];
      u[d + 1] = ((b & 0x20) == 0) ? EMPTY[1] : bytes[i++];
      u[d + 2] = ((b & 0x40) == 0) ? EMPTY[2] : bytes[i++];
      u[d + 3] = ((b & 0x80) == 0) ? EMPTY[3] : bytes[i++];
      u[d + 4] = ((b & 0x80) == 0) ? EMPTY[4] : bytes[i++];
    }
    if (i != bytes.length) throw new IllegalStateException();
    return u;
  }

  static byte[] pack(byte[] bytes) {
    byte[] code = {0, 0, 1, 2, 2};
    ByteArrayOutputStream stream = new ByteArrayOutputStream();
    for (int i = 0; i < 10240; i += 5) {
      byte b = 0;
      for (int j = 0; j < 5; j++) if (bytes[i + j] != EMPTY[j]) b |= 1 << code[j];
      if (b > 0) {
        b = (byte) (b << 5 | i / 5 & 0x1F);
        stream.write(b);
        if ((b & 0x20) > 0) {
          stream.write(bytes[i]);
          stream.write(bytes[i + 1]);
        }
        if ((b & 0x40) != 0) {
          stream.write(bytes[i + 2]);
        }
        if ((b & 0x80) != 0) {
          stream.write(bytes[i + 3]);
          stream.write(bytes[i + 4]);
        }
        System.out.print("");
      }
      if (i / 5 % 32 == 31) stream.write(0);
    }
    return stream.toByteArray();
  }

  public static S3mPattern fromBytes(byte[] bytes) {
    S3mPattern pattern = new S3mPattern();
    pattern.bytes = unpack(bytes);
    byte[] test = pack(pattern.bytes);
    if (test.length != bytes.length) throw new IllegalStateException();
    for (int i = 0; i < test.length; i++) if (test[i] != bytes[i]) throw new IllegalStateException("" + i);
    return pattern;
  }

  public byte[] toBytes() {
    return pack(bytes);
  }

}

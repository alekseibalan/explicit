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
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class S3mContainer {

  byte[] header;
  byte[] orders;
  byte[] pan;
  List<S3mInstrument> instruments = new ArrayList<>();
  List<S3mPattern> patterns = new ArrayList<>();

  static byte[] getBytes(ByteBuffer buffer, int size) {
    byte[] bytes = new byte[size];
    buffer.get(bytes);
    return bytes;
  }

  static String asciiz(ByteBuffer buffer, int size) {
    byte[] bytes = getBytes(buffer, size);
    for (int i = 0; i < size; i++) {
      if (bytes[i] == 0) {
        size = i;
        break;
      }
    }
    return new String(Arrays.copyOf(bytes, size), StandardCharsets.UTF_8);
  }

  public static S3mContainer fromBytes(byte[] bytes) {
    S3mContainer container = new S3mContainer();
    container.header = Arrays.copyOf(bytes, 0x60);
    Arrays.fill(container.header, 0x20, 0x26, (byte) 0);
    ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
    String songName = asciiz(buffer, 28);
    int type = buffer.getInt();
    short ordNum = buffer.getShort();
    short insNum = buffer.getShort();
    short patNum = buffer.getShort();
    short flags = buffer.getShort();
    short version = buffer.getShort();
    short ffi = buffer.getShort();
    String signature = asciiz(buffer, 4);
    if (!signature.equals("SCRM")) throw new IllegalStateException("signature");
    if (type != 0x101A) throw new IllegalStateException("type");
    if (ordNum <= 0 || ordNum % 2 > 0) throw new IllegalStateException("ordNum");
    if (insNum <= 0) throw new IllegalStateException("insNum");
    if (patNum <= 0) throw new IllegalStateException("patNum");
    if (flags != 0) throw new IllegalStateException("flags");
    if (version < 0x1301 || version > 0x1320) throw new IllegalStateException("version");
    if (ffi != 2) throw new IllegalStateException("ffi");
    //OrdNum │InsNum │PatNum │ Flags │ Cwt/v │ Ffi   │'S'│'C'│'R'│'M'

    buffer.position(0x60);
    container.orders = getBytes(buffer, ordNum);
    byte[] pointers2 = getBytes(buffer, (insNum + patNum) * 2);
    ByteBuffer pointers = ByteBuffer.wrap(pointers2).order(ByteOrder.LITTLE_ENDIAN);
    container.pan = getBytes(buffer, 0x20);

    for (int i = 0; i < insNum; i++) {
      buffer.position(pointers.getShort() << 4 & 0xFFFF0);
      container.instruments.add(S3mInstrument.fromBytes(buffer));
    }

    for (int i = 0; i < patNum; i++) {
      buffer.position(pointers.getShort() << 4 & 0xFFFF0);
      container.patterns.add(S3mPattern.fromBytes(buffer));
    }

    return container;
  }

  public static int padding(int i) {
    return (16 - i % 16) % 16;
  }

  static void pad80(ByteBuffer buffer) {
    byte[] bytes = new byte[padding(buffer.position())];
    Arrays.fill(bytes, (byte) 0x80);
    buffer.put(bytes);
  }

  public byte[] toBytes() {
    int bufferSize = header.length + orders.length + patterns.size() * 2 + instruments.size() * 0x52 + pan.length;
    for (S3mPattern pattern : patterns) {
      bufferSize += padding(bufferSize) + pattern.packed.length + 2;
    }
    for (S3mInstrument instrument : instruments) {
      if (instrument.sample == null) continue;
      bufferSize += padding(bufferSize) + instrument.sample.length;
    }
    byte[] bytes = new byte[bufferSize];
    ByteBuffer buffer1 = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
    ByteBuffer buffer2 = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
    buffer1.put(header);
    buffer1.put(orders);
    buffer2.position(buffer1.position() + patterns.size() * 2 + instruments.size() * 2);
    buffer2.put(pan);
    pad80(buffer2);
    // skip the instrument table
    int instruments1 = buffer1.position();
    buffer1.position(instruments1 + instruments.size() * 2);
    int instruments2 = buffer2.position();
    buffer2.position(instruments2 + instruments.size() * 0x50);
    // save the patterns
    for (S3mPattern pattern : patterns) {
      pad80(buffer2);
      buffer1.putShort((short) (buffer2.position() >> 4));
      pattern.toBytes(buffer2);
    }
    // saved patterns give samples start address
    for (S3mInstrument instrument : instruments) {
      if (instrument.sample == null) continue;
      pad80(buffer2);
      instrument.toSample(buffer2);
    }
    // saved samples give addresses for instrument table
    buffer1.position(instruments1);
    buffer2.position(instruments2);
    for (S3mInstrument instrument : instruments) {
      buffer1.putShort((short) (buffer2.position() >> 4));
      instrument.toBytes(buffer2);
    }
    buffer1.position(0x20);
    buffer1.putShort((short) orders.length);
    buffer1.putShort((short) instruments.size());
    buffer1.putShort((short) patterns.size());

    return bytes;
  }

}

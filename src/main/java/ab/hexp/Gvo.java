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

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.UUID;

public class Gvo {

  public static DisplayStand.Obj loadGvo(byte[] fileBytes) {
    ByteBuffer buffer = ByteBuffer.wrap(fileBytes).order(ByteOrder.LITTLE_ENDIAN);
    byte[] signatureByte = new byte[3];
    buffer.get(signatureByte);
    String signature = new String(signatureByte);
    if (!"GVO".equals(signature)) throw new IllegalStateException("GVO wrong signature: " + signature);
    int format = buffer.getShort();
    if ((format | 0x1F) != 0x1F || (format & 3) != 3) throw new IllegalStateException("GVO wrong format: " + format);
    DisplayStand.Obj obj = new DisplayStand.Obj();
    obj.id = UUID.nameUUIDFromBytes(fileBytes).toString();

    int vs = buffer.getShort() * 3;
    obj.vertex = new double[vs];
    for (int i = 0; i < vs; i++) obj.vertex[i] = buffer.getShort();

    int fs = buffer.getShort() * 3;
    obj.face = new int[fs * 3];
    for (int i = 0; i < fs; i++) obj.face[i * 3] = buffer.getShort();

    if ((format & 0x04) != 0) {
      obj.normal = new double[fs];
      for (int i = 0; i < fs; i++) obj.normal[i] = buffer.getShort();
      for (int i = 0; i < fs; i++) obj.face[i * 3 + 1] = i / 3;
    }
    if ((format & 0x08) != 0) {
      obj.normal = new double[vs];
      for (int i = 0; i < vs; i++) obj.normal[i] = buffer.getShort();
      for (int i = 0; i < fs; i++) obj.face[i * 3 + 1] = obj.face[i * 3];
    }
    if ((format & 0x10) != 0) {
      int minx = Integer.MAX_VALUE;
      int maxx = Integer.MIN_VALUE;
      int miny = Integer.MAX_VALUE;
      int maxy = Integer.MIN_VALUE;
      obj.texture = new double[fs * 2];
      for (int i = 0; i < fs; i++) {
        int x = buffer.get() & 0xFF;
        int y = buffer.get() & 0xFF;
        if (minx > x) minx = x;
        if (maxx < x) maxx = x;
        if (miny > y) miny = y;
        if (maxy < y) maxy = y;
        obj.texture[i * 2] = x / 255.0;
        obj.texture[i * 2 + 1] = (255 - y) / 255.0; // FIXME: verify the texture position
      }
      for (int i = 0; i < fs; i++) obj.face[i * 3 + 2] = i;
      //System.out.println(String.format("%d - %d, %d - %d", minx, maxx, miny, maxy));
    }
    if (buffer.hasRemaining()) throw new IllegalStateException();
    return obj;
  }

  public static byte[] saveGvo(DisplayStand.Obj obj) {
    int format = 3;
    if (obj.normal != null) format |= 0x0C;
    if (obj.texture != null) format |= 0x10;
    int vs = obj.vertex.length;
    int fs = obj.face.length / 3;
    int size = 3 + 2 + 2 + 2 * vs + 2 + 2 * fs;
    if ((format & 0x04) != 0) size += 2 * fs;
    if ((format & 0x08) != 0) size += 2 * vs;
    if ((format & 0x10) != 0) size += 2 * fs;

    byte[] fileBytes = new byte[size];
    ByteBuffer buffer = ByteBuffer.wrap(fileBytes).order(ByteOrder.LITTLE_ENDIAN);
    buffer.put("GVO".getBytes());
    buffer.putShort((short) format);

    buffer.putShort((short) (vs / 3));
    for (int i = 0; i < vs; i++) buffer.putShort((short) Math.round(obj.vertex[i]));

    buffer.putShort((short) (fs / 3));
    for (int i = 0; i < fs; i++) buffer.putShort((short) obj.face[i * 3]);

    if ((format & 0x04) != 0) {
      for (int i = 0; i < fs / 3; i++) {
        int j = obj.face[i * 9 + 1] * 3;
        buffer.putShort((short) obj.normal[j++]);
        buffer.putShort((short) obj.normal[j++]);
        buffer.putShort((short) obj.normal[j++]);
      }
    }

    if ((format & 0x08) != 0) {
      short[] normal = new short[vs];
      Arrays.fill(normal, (short) 1);
      for (int i = 0; i < fs; i++) {
        int nd = obj.face[i * 3 + 1] * 3;
        int ns = obj.face[i * 3] * 3;
        normal[ns++] = (short) Math.round(obj.normal[nd++]);
        normal[ns++] = (short) Math.round(obj.normal[nd++]);
        normal[ns++] = (short) Math.round(obj.normal[nd++]);
      }
      for (int i = 0; i < vs; i++) buffer.putShort(normal[i]);
    }

    if ((format & 0x10) != 0) {
      byte[] texture = new byte[fs * 2];
      for (int i = 0; i < fs; i++) {
        int j = obj.face[i * 3 + 2] * 2;
        texture[i * 2] = (byte) Math.round(obj.texture[j++] * 255);
        texture[i * 2 + 1] = (byte) (255 - Math.round(obj.texture[j] * 255));
      }
      buffer.put(texture);
    }
    if (buffer.hasRemaining()) throw new IllegalStateException();
    return fileBytes;
  }

  public static byte[] filter(byte[] fileBytes, int mask) {
    // validate, get vertex and face size
    if ((mask | 0x1F) != 0x1F || (mask & 3) != 3) throw new IllegalArgumentException();
    ByteBuffer buffer = ByteBuffer.wrap(fileBytes).order(ByteOrder.LITTLE_ENDIAN);
    byte[] signatureByte = new byte[3];
    buffer.get(signatureByte);
    String signature = new String(signatureByte);
    if (!"GVO".equals(signature)) throw new IllegalStateException("GVO wrong signature: " + signature);
    int format = buffer.getShort();
    if ((format | 0x1F) != 0x1F || (format & 3) != 3) throw new IllegalStateException("GVO wrong format: " + format);
    int vs = buffer.getShort() * 3;
    int fs = buffer.getShort(buffer.position() + 2 * vs) * 3;

    // copy parts of the array
    mask &= format;
    int[] size = new int[]{9 + 2 * vs, 2 * fs, 2 * fs, 2 * vs, 2 * fs};
    int ssize = 0;
    int dsize = 0;
    for (int i = 0; i < 5; i++) {
      int ib = 1 << i;
      if ((format & ib) != 0) ssize += size[i];
      if ((mask & ib) != 0) dsize += size[i];
    }
    if (fileBytes.length != ssize) throw new IllegalArgumentException();

    byte[] bytes = new byte[dsize];
    for (int i = 0, is = 0, id = 0; i < 5; i++) {
      int ib = 1 << i;
      if ((mask & ib) != 0) System.arraycopy(fileBytes, is, bytes, id, size[i]);
      if ((mask & ib) != 0) id += size[i];
      if ((format & ib) != 0) is += size[i];
    }
    bytes[3] = (byte) mask;
    return bytes;
  }

}

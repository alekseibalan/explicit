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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.UUID;

import ab.ex.Caption;
import ab.ex.ExCsv;
import ab.ex.State;

public class Placeholder implements Scene {

  int startTimecode;
  String message;
  BufferedImage image;
  Graphics2D graphics;
  Caption caption;

  public Placeholder(int startTimecode, String message) {
    this.startTimecode = startTimecode;
    this.message = message;
  }

  @Override
  public int startTimecode() {
    return startTimecode;
  }

  @Override
  public void run(int timecode, long nano) {
    graphics.clearRect(0, 0, image.getWidth(), image.getHeight());
    caption.texts[0].string = String.format("%02X.%X", timecode >> 8, timecode >> 4 & 0x0F);
    caption.update(0);
    caption.drawImage(image);
  }

  @Override
  public void open(State state, byte[] motion) {
    image = state.screenImage;
    graphics = image.createGraphics();
    graphics.setBackground(new Color(0x7F7F7F &
        (int) UUID.nameUUIDFromBytes(message.getBytes()).getLeastSignificantBits()));
    caption = new Caption(state.font);
    caption.text(message, 160, 100);
    caption.text(message, 80, 40);
  }

  @Override
  public void close() {
  }

  @Override
  public byte[] validate(ExCsv csv) {
    return null;
  }

}

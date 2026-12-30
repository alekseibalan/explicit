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

import java.awt.image.BufferedImage;

import ab.ex.Caption;
import ab.ex.ExCsv;
import ab.ex.Fade;
import ab.ex.State;

public class AsmCode implements Scene {

  private static final String TEXT = "XLoop:\nMov bx,bp\nMov bl,dh\nAdd edx,DeltaI\nMov ch,ss:[bx]\n\n" +
      "Mov bx,si\nMov bl,ah\nAdd esi,DeltaV\nMov cl,fs:[bx]\nMov bh,ch\n\n" +
      "Mov bl,cl\nAdd eax,DeltaU\nMov ch,gs:[bx]\nAdd ebp,DeltaP\n\nKnowledge is\nworthless\nif you can't\napply it.";
  BufferedImage image;
  Caption[] caption = new Caption[3];

  @Override
  public void run(int timecode, long nano) {
    for (int brightness = 0; brightness < caption.length; brightness++) {
      Fade.fill(image, brightness == 0 ? 1.0 : 0.5, 0xFF000000);
      caption[brightness].update(timecode >> 2);
      caption[brightness].drawImage(image);
    }
    if (timecode >= 0x3C0 && timecode < 0x400 && (timecode & 0x08) > 0) Fade.fill(image, 0.5, -1);
  }

  @Override
  public void open(State state, byte[] motion) {
    image = state.screenImage;
    String[] texts = TEXT.split("\n\n");
    for (int brightness = 0; brightness < caption.length; brightness++) {
      caption[brightness] = new Caption(state.font);
      for (int i = 0; i < texts.length; i++) caption[brightness].text(texts[i], 10, 1)
          .appears(0x40 * i + brightness / 2, 12 - brightness * 2);
    }
  }

  @Override
  public void close() {
  }

  @Override
  public byte[] validate(ExCsv csv) {
    return null;
  }

}

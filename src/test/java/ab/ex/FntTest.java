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

import ab.jnc3.Screen;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Image;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

class FntTest {

  boolean open;

  void idle(Screen screen) {
    screen.update();
    screen.keyListener = k -> open = k.startsWith("Mouse");
    open = true;
    while (open) try { Thread.sleep(100); } catch (InterruptedException e) {}
    screen.close();
  }

  @Test
  @Disabled
  void symbols() throws IOException {
    byte[] bytes = Files.readAllBytes(Paths.get("assets/fnt/SYMBOLS.FNT"));
    BufferedImage image = ImageIO.read(Files.newInputStream(Paths.get("assets/symbols.png")));
    byte[] pal = Files.readAllBytes(Paths.get("assets/pal/SYMBOLS.PAL"));
    Fnt fnt = new Fnt(Fnt.sixBit(pal), bytes, "H.");
    Screen screen = new Screen();
    screen.image.getGraphics().drawImage(image, 0, 0, null);
    fnt.print(screen.image, "H", new Point(257, 118));
    idle(screen);
  }

  @Test
  @Disabled
  void loading() throws IOException {
    byte[] bytes = Files.readAllBytes(Paths.get("assets/fnt/ANCIENTU.FNT"));
    BufferedImage loading = ImageIO.read(getClass().getResourceAsStream("loading.png"));
    byte[] pal = {0, 0, 0,
        (byte) 0x11, (byte) 0x11, (byte) 0x11,
        (byte) 0x22, (byte) 0x22, (byte) 0x22,
        (byte) 0x33, (byte) 0x33, (byte) 0x33,
        (byte) 0x44, (byte) 0x44, (byte) 0x44,
        (byte) 0x55, (byte) 0x55, (byte) 0x55,
        (byte) 0x66, (byte) 0x66, (byte) 0x66,
        (byte) 0x77, (byte) 0x77, (byte) 0x77,
        (byte) 0x88, (byte) 0x88, (byte) 0x88,
        (byte) 0x99, (byte) 0x99, (byte) 0x99,
        (byte) 0xAA, (byte) 0xAA, (byte) 0xAA,
        (byte) 0xBB, (byte) 0xBB, (byte) 0xBB,
        (byte) 0xCC, (byte) 0xCC, (byte) 0xCC,
        (byte) 0xDD, (byte) 0xDD, (byte) 0xDD,
        (byte) 0xEE, (byte) 0xEE, (byte) 0xEE,
        (byte) 0xFF, (byte) 0xFF, (byte) 0xFF,
      };
    Fnt fnt = new Fnt(pal, bytes, " !#$%&'()*,-./0123456789:;?ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz");
    Screen screen = new Screen();
    screen.image.getGraphics().drawImage(loading, 0, 0, null);
    fnt.print(screen.image, "Loading and Decrunching...\n%99.2", new Rectangle(2, -19, 0, 22));
    fnt.print(screen.image, "Please wait...", new Point(2, 48));
    idle(screen);
  }

  @Test
  @Disabled
  void xloop() throws IOException {
    byte[] bytes = getClass().getResourceAsStream("ANCIENTU.FNT").readAllBytes();
    BufferedImage loading = ImageIO.read(getClass().getResourceAsStream("XLoop.png"));
    byte[] pal = Files.readAllBytes(Paths.get("assets/explicit/JULIA.PAL")); // wrong
    Fnt fnt = new Fnt(Fnt.sixBit(pal), bytes, " !#$%&'()*,-./0123456789:;?ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz[]");
    Screen screen = new Screen();
    screen.image.getGraphics().drawImage(loading, 0, 0, null);
    fnt.print(screen.image, "XLoop:\nMov bx,bp\nMov bl,dh\nAdd edx,DeltaI\nMov ch,ss:bx", new Rectangle(10, 1, 0, 32));
    idle(screen);
  }

  @Test
  @Disabled
  void excolor1() throws IOException {
    byte[] fnt = Files.readAllBytes(Paths.get("assets/explicit/EXCOLOR0.FNT"));
    for (byte color = 1; color < 10; color++) {
      for (int i = 0; i < fnt.length; i++) {
        if (fnt[i] == 0) continue;
        int w = fnt[i++];
        int h = fnt[i++];
        i += 2;
        for (int j = 0; j < w * h; j++) if (fnt[i + j] != 0) fnt[i + j] = color;
        i += w * h;
      }
      Files.write(Paths.get("assets/explicit/EXCOLOR" + color + ".FNT"), fnt);
    }
  }

  @Test
  // @Disabled
  void explicit() throws IOException {
    byte[] bytes = getClass().getResourceAsStream("EXCOLOR.FNT").readAllBytes();
    // BufferedImage loading = ImageIO.read(getClass().getResourceAsStream("explicit.png"));
    BufferedImage loading = Pcx.loadPcx(Files.readAllBytes(Paths.get("assets/explicit/EXBW.PCX")));
    byte[] pal = {0, 0, 0,
        (byte) 0x51, (byte) 0x2C, (byte) 0xA6,
        (byte) 0x51, (byte) 0x2C, (byte) 0x96,
        (byte) 0x51, (byte) 0x51, (byte) 0x8E,
        (byte) 0x65, (byte) 0x61, (byte) 0xA6,
        (byte) 0x7D, (byte) 0x6D, (byte) 0xC3,
        (byte) 0x9E, (byte) 0x79, (byte) 0xDF,
      };
    Fnt fnt = new Fnt(pal, bytes, "CEILPXit");
    Screen screen = new Screen();
    screen.image.getGraphics().drawImage(loading, 0, 0, null);
    fnt.print(screen.image, "E", new Point(1, 32));
    fnt.print(screen.image, "X", new Point(48, 51));
    fnt.print(screen.image, "P", new Point(103, 42));
    fnt.print(screen.image, "L", new Point(145, 33));
    fnt.print(screen.image, "I", new Point(182, 43));
    fnt.print(screen.image, "C", new Point(212, 38));
    fnt.print(screen.image, "i", new Point(254, 57));
    fnt.print(screen.image, "t", new Point(289, 38));
    idle(screen);
  }

}

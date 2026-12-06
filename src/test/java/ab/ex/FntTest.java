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
import java.awt.image.BufferedImage;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class FntTest {

  boolean open;

  @Test
  @Disabled
  void loading() throws InterruptedException, IOException {
    byte[] bytes = getClass().getResourceAsStream("ANCIENTU.FNT").readAllBytes();
    BufferedImage loading = ImageIO.read(getClass().getResourceAsStream("loading.png"));
    Fnt fnt = new Fnt(bytes, " !#$%&'()*,-./0123456789:;?ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz");
    Screen screen = new Screen();
    screen.image.getGraphics().drawImage(loading, 0, 0, null);
    fnt.print(screen.image, "Loading and Decrunching...\n%99.2", new Point(11, 10));
    fnt.print(screen.image, "Please wait...", new Point(1, 68));
    screen.update();
    screen.keyListener = k -> open = k.startsWith("Mouse");
    open = true;
    while (open) Thread.sleep(100);
    screen.close();
  }

  @Test
  @Disabled
  void explicit() throws InterruptedException, IOException {
    byte[] bytes = getClass().getResourceAsStream("EXCOLOR.FNT").readAllBytes();
    BufferedImage loading = ImageIO.read(getClass().getResourceAsStream("explicit.png"));
    Fnt fnt = new Fnt(bytes, "CEILPXit");
    Screen screen = new Screen();
    screen.image.getGraphics().drawImage(loading, 0, 0, null);
    fnt.print(screen.image, "EXPLICit", new Point(0, 100));
    screen.update();
    screen.keyListener = k -> open = k.startsWith("Mouse");
    open = true;
    while (open) Thread.sleep(100);
    screen.close();
  }

}

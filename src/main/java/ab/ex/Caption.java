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
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.Arrays;

/**
 * Caption contains the transparent image for writing texts. Texts can appear and move by timecode.
 */
public class Caption {

  public class Text {
    public String string;
    int x;
    int y;
    int lineSpacing;
    int appears;
    int disappears;
    int divider = 1;
    boolean moves;
    public Text(String string, int x, int y) {
      this.string = string;
      this.x = x;
      this.y = y;
    }
    public Text appears(int appears, int disappears) {
      this.appears = appears;
      this.disappears = disappears;
      return this;
    }
    public Text moves(int appears) {
      this.appears = appears;
      moves = true;
      return this;
    }
    public Text slow(int divider) {
      this.divider = divider;
      return this;
    }
  }

  BufferedImage screen = new BufferedImage(320, 200, BufferedImage.TYPE_INT_ARGB);
  Graphics graphics;
  Fnt fnt;
  public Text[] texts = new Text[0];

  public Caption(Fnt fnt) {
    this.fnt = fnt;
    Graphics2D graphics = screen.createGraphics();
    graphics.setBackground(new Color(0, true));
    this.graphics = graphics;
  }

  public Text text(String s, int x, int y) {
    int i = texts.length;
    texts = Arrays.copyOf(texts, i + 1); // manual ArrayList
    texts[i] = new Text(s, x, y);
    return texts[i];
  }

  public void update(int time) {
    graphics.clearRect(0, 0, screen.getWidth(), screen.getHeight());
    for (Text text : texts) {
      Point p = new Point(text.x, text.y);
      if (text.moves) {
        p.x += text.appears - time;
        fnt.print(screen, text.string, p);
      } else for (int i = 0; i < text.string.length(); i++) {
        fnt.print(screen, p, text.string.charAt(i), text.disappears == 0 ||
            text.appears <= time - i * text.divider && time - i * text.divider < text.appears + text.disappears);
        if (p.x == 0) p.x = text.x; // newline
      }
      // fnt.print(screen, "Boing.", new Point(4, 153));
    }
  }

  public void drawImage(Image dst) {
    int width = dst.getWidth(null);
    int height = dst.getHeight(null);
    int w = height * 8 / 5; // 320 / 200
    dst.getGraphics().drawImage(screen, (width - w) / 2, 0, w, height, null);
  }

}

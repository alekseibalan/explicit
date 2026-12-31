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

import ab.tns.DiligentSoundFont;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.Receiver;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.Synthesizer;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Squeaker3m implements Runnable, AutoCloseable {

  public static final int[] MCH = {0, 1, 2, 3, 4, 5, 6, 7, 12, 13, 14, 15};
  public static final int CC_PORTAMENTO_TIME = 5;
  public static final int CC_DATA_MSB = 6;
  public static final int CC_VOLUME = 7;
  public static final int CC_PAN = 10;
  public static final int CC_DATA_LSB = 38;
  public static final int CC_PORTAMENTO_ON = 65;
  public static final int CC_VIBRATO_DEPTH = 77;
  public static final int CC_REVERB = 91;
  public static final int CC_CHORUS = 93;
  public static final int CC_RPN_LSB = 100;
  public static final int CC_RPN_MSB = 101;
  public static final int CC_MONO_MODE = 126;
  public static final int FX_NULL = -1;
  public static final int FX_BREAK = 3; // C
  public static final int FX_VOLUME_SLIDE = 4; // D
  public static final int FX_PITCH_DOWN = 5; // E
  public static final int FX_PITCH_UP = 6; // F
  public static final int FX_SLIDE_NOTE = 7; // G Tone portamento, speed xx
  public static final int FX_VIBRATO = 8; // H
  public static final int FX_SAMPLE_OFFSET = 0x0F; // O
  public static final int FX_PAN_ETC = 0x13; // S8 - pan, SD - note delay
  public static final int FX_UNUSED = 0x18; // X unused amiga command 8xx
  public static final int VOL_DROP = 90; // 64-127
  S3mContainer mod;
  List<S3mInstrument> instruments;
  Map<Integer, Integer> sampleOffset = new HashMap<>();
  Receiver receiver;
  private final ScheduledExecutorService executorService;
  int[][] last = new int[16][5];
  int[] vibrato = new int[16];
  int[] volume256 = new int[16];
  int[] pitch = new int[16];
  int[][] fxLast = new int[25][16];
  public int row = -64 / 8; //78 * 64;
  public int tick;

  public Squeaker3m(S3mContainer mod) {
    this.mod = mod;
    instruments = new ArrayList<>(mod.instruments);
    for (int so : new int[]{0x229, 0x248, 0x27B, 0x27C, 0x1823, 0x1836, 0x186D}) {
      sampleOffset.put(so, instruments.size());
      S3mInstrument i = new S3mInstrument(instruments.get(so >> 8));
      i.sample = Arrays.copyOfRange(i.sample, so << 8 & 0xFF00, i.sample.length);
      instruments.add(i);
    }

    int n = instruments.size();
    byte[][] pcm8s = new byte[n][];
    String[] names = new String[n];
    Map.Entry<Integer, Integer>[] loops = new Map.Entry[n];
    int[] c4spds = new int[n];
    for (int i = 0; i < n; i++) {
      S3mInstrument instrument = instruments.get(i);
      byte[] pcm8u = instrument.sample == null ? new byte[0] : instrument.sample;
      pcm8s[i] = new byte[pcm8u.length];
      for (int j = 0; j < pcm8u.length; j++) pcm8s[i][j] = (byte) (pcm8u[j] ^ 0x80);
      names[i] = instrument.name();
      if (instrument.isLoop()) loops[i] = Map.entry(instrument.loopBeg(), instrument.loopSize());
      c4spds[i] = instrument.c4spd();
    }
    byte[] soundbank = DiligentSoundFont.toSf2(mod.name(), pcm8s, names, loops, c4spds);
    try {
      Synthesizer synthesizer = MidiSystem.getSynthesizer();
      synthesizer.open();
      synthesizer.loadAllInstruments(MidiSystem.getSoundbank(new ByteArrayInputStream(soundbank)));
      receiver = synthesizer.getReceiver();
    } catch (MidiUnavailableException | IOException | InvalidMidiDataException e) {
      throw new IllegalStateException(e);
    }
    for (int i = 0; i < 16; i++) {
      receiver.send(newShortMessage(ShortMessage.CONTROL_CHANGE, i, CC_PAN, (i % 4 + 1) / 2 % 2 * 127), -1); // pan
      receiver.send(newShortMessage(ShortMessage.CONTROL_CHANGE, i, CC_REVERB, 0), -1);
      receiver.send(newShortMessage(ShortMessage.CONTROL_CHANGE, i, CC_CHORUS, 0), -1);
      receiver.send(newShortMessage(ShortMessage.CONTROL_CHANGE, i, CC_MONO_MODE, 1), -1);
      // set RPN 00 = 40 00
      receiver.send(newShortMessage(ShortMessage.CONTROL_CHANGE, i, CC_RPN_MSB, 0), -1);
      receiver.send(newShortMessage(ShortMessage.CONTROL_CHANGE, i, CC_RPN_LSB, 0), -1);
      receiver.send(newShortMessage(ShortMessage.CONTROL_CHANGE, i, CC_DATA_MSB, 64), -1);
      receiver.send(newShortMessage(ShortMessage.CONTROL_CHANGE, i, CC_DATA_LSB, 0), -1);
    }
//    LockSupport.parkNanos(1_000_000_000L); // FIXME: 2026-04-24 idk how long it takes for Gervill to warm up
    executorService = Executors.newScheduledThreadPool(1);
  }

  public static ShortMessage newShortMessage(int command, int channel, int data1, int data2) {
    try {
      return new ShortMessage(command, channel, data1, data2);
    } catch (InvalidMidiDataException e) {
      throw new IllegalArgumentException(e);
    }
  }

  void log(String s) {
    java.util.logging.Logger.getAnonymousLogger().severe(s);
  }

  void on(byte[] bytes) {
    int n = bytes[0];
    int i = bytes[1];
    int v = bytes[2];
    int fx = bytes[3];
    int fv = bytes[4] & 0xFF;
    int c = MCH[bytes[5]];
//    if (c == 5) return; // FIXME: 2026-04-24
    if (n < 0 ^ i == 0) throw new IllegalStateException();
    int velocity = 0x40;
    if (i > 0) {
      if (fx == FX_SAMPLE_OFFSET) { // use another instrument with the sample offset
        Integer instrument = sampleOffset.get(i - 1 << 8 | fv);
        if (instrument != null) {
          i = instrument + 1;
          fx = FX_NULL;
        }
      }
      n = S3mPattern.midiNote(n);
      int o = last[c][0];
      receiver.send(newShortMessage(
          ShortMessage.CONTROL_CHANGE, c, CC_PORTAMENTO_ON, fx == FX_SLIDE_NOTE ? 127 : 0), -1);
      if (fx == FX_SLIDE_NOTE && fv == 0xFF) {
        receiver.send(newShortMessage(ShortMessage.CONTROL_CHANGE, c, CC_PORTAMENTO_TIME, 0x7), -1);
        fx = FX_NULL;
      }
      if (fx == FX_SLIDE_NOTE && (fv == 0x0A || fv == 0x07)) {
        receiver.send(newShortMessage(ShortMessage.CONTROL_CHANGE, c, CC_PORTAMENTO_TIME, 0x40), -1);
        fx = FX_NULL;
      }
      // no slide, note off
      if (fx != FX_SLIDE_NOTE) receiver.send(newShortMessage(ShortMessage.NOTE_OFF, c, o, velocity), -1);
      if (last[c][1] != i) receiver.send(newShortMessage(ShortMessage.PROGRAM_CHANGE, c, i - 1, 0), -1);
      receiver.send(newShortMessage(ShortMessage.NOTE_ON, c, n, velocity), -1);
      last[c][0] = n;
      last[c][1] = i;
      if (v < 0) v = instruments.get(i - 1).volume();
    }
    if (v >= 0) {
      // TODO: 2026-04-24 justify the order of note off, volume, note on
      volume256[c] = v * 4;
      if (pitch[c] != 0) { pitch[c] = 0; receiver.send(newShortMessage(ShortMessage.PITCH_BEND, c, 0, 64), -1); }
      int midiVolume = 127 - (64 - v) * VOL_DROP / 64;
      if (v < 2) midiVolume = 0;
      receiver.send(newShortMessage(ShortMessage.CONTROL_CHANGE, c, CC_VOLUME, midiVolume), -1);
    }
    if (fx == FX_PAN_ETC && fv >> 4 == 8) { // coarse pan
      receiver.send(newShortMessage(ShortMessage.CONTROL_CHANGE, c, CC_PAN, (fv & 15) * 127 / 15), -1);
      fx = FX_NULL;
    }
    if (fx == FX_SLIDE_NOTE && fv == 0) fx = FX_NULL;
    if (fx == FX_BREAK) { row = (row | 0x3F) + fv; fx = FX_NULL; }
    if (fx == FX_PAN_ETC && fv >> 4 == 0x0D) fx = FX_NULL; // note delay
    if (fx != FX_VIBRATO && vibrato[c] > 0) {
      receiver.send(newShortMessage(ShortMessage.CONTROL_CHANGE, c, CC_VIBRATO_DEPTH, 64), -1);
      vibrato[c] = 0;
    }
    if (fx == FX_VIBRATO) {
      if (fv > 0) {
        receiver.send(newShortMessage(ShortMessage.CONTROL_CHANGE, c, CC_VIBRATO_DEPTH, (fv & 15) * 2 + 64), -1);
        vibrato[c] = fv;
      }
      fx = FX_NULL;
    }
    switch (fx) {
      case FX_NULL: break;
      case FX_VOLUME_SLIDE: break; // D volume slide
      case FX_PITCH_DOWN: break;
      case FX_PITCH_UP: break;
      case FX_UNUSED: break;
      //default: log(String.format("fx %02X %02X %d.%d.%d", fx & 0xFF, fv, row >> 6, row & 0x3F, bytes[5]));
    }
  }

  void tick(byte[] bytes) {
    int fx = bytes[3];
    int fv = bytes[4] & 0xFF;
    int noteDelay = fx == FX_PAN_ETC && (fv & 0xF0) == 0xD0 ? fv & 0x0F : 0;
    if (tick == noteDelay) on(bytes);
    int c = MCH[bytes[5]];
    if (fx != S3mPattern.EMPTY[3]) { if (fv == 0) fv = fxLast[fx][c]; else fxLast[fx][c] = fv; }
    if (fx == FX_VOLUME_SLIDE) {
      int vu = fv >> 4;
      int vd = fv & 15;
      if (vu == 0) vd *= 4; else if (vd == 0) vu *= 4; else if (vu == 0x0F) vu = 0; else if (vd == 0x0F) vd = 0;
        else throw new IllegalStateException("vol " + fv);
      volume256[c] = Math.min(Math.max(0, volume256[c] + vu - vd), 256);
      receiver.send(newShortMessage(ShortMessage.CONTROL_CHANGE, c, CC_VOLUME, 127 - (256 - volume256[c]) * VOL_DROP / 256), -1);
    }
    if (fx == FX_PITCH_DOWN || fx == FX_PITCH_UP) {
      pitch[c] += (fx == FX_PITCH_DOWN ? -1 : 1) * fv;
      int p = Math.min(Math.max(0, pitch[c] * 4 + 0x2000), 0x3FFF);
      receiver.send(newShortMessage(ShortMessage.PITCH_BEND, c, p & 0x7F, p >> 7), -1);
    }
  }

  @Override
  public void run() {
    try {
      int o = row < 0 ? mod.orders.length : row >> 6;
      o = o < mod.orders.length ? mod.orders[o] : -1; // -1 end of order list
      if (o >= 0) {
        S3mPattern p = mod.patterns.get(o);
        int ip = (row & 0x3F) * 32 * 5;
        byte[] b = new byte[6];
        for (byte i = 0; i < 32; i++) {
          System.arraycopy(p.bytes, ip + i * 5, b, 0, 5);
          boolean off = true;
          for (int j = 0; j < 5; j++) if (S3mPattern.EMPTY[j] != b[j]) off = false;
          if (off) continue; // no note or effect
          b[5] = i;
          tick(b);
        }
      }
      tick = (tick + 1) % mod.speed();
      if (tick == 0) row++;
    } catch (Exception e) {
      log(e.getMessage());
    }
  }

  public boolean isPlaying() {
    return row >= 0 && row >> 6 < mod.orders.length;
  }

  public void open() {
    executorService.scheduleAtFixedRate(this, 0, 60_000_000 / 24 / mod.tempo(), TimeUnit.MICROSECONDS);
  }

  @Override
  public void close() {
    executorService.shutdown();
  }

  public static void main(String[] args) throws IOException {
    byte[] bytes = Files.readAllBytes(Paths.get("assets/test.s3m"));
    Squeaker3m squeaker = new Squeaker3m(S3mContainer.fromBytes(bytes));
    squeaker.open();
    System.out.println("[enter]");
    System.in.read();
    squeaker.close();
  }

}

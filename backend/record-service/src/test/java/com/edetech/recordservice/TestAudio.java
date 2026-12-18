package com.edetech.recordservice;

import org.springframework.mock.web.MockMultipartFile;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/** Fabrique de vrais fichiers WAV ; {@code seed} rend chaque contenu unique. */
public final class TestAudio {

    private TestAudio() { }

    public static MockMultipartFile wav(double seconds, int seed) {
        int rate = 8_000;
        byte[] pcm = new byte[(int) (seconds * rate) * 2];
        pcm[0] = (byte) seed;
        AudioFormat format = new AudioFormat(rate, 16, 1, true, false);
        try (var stream = new AudioInputStream(new ByteArrayInputStream(pcm), format, pcm.length / 2);
             var out = new ByteArrayOutputStream()) {
            AudioSystem.write(stream, AudioFileFormat.Type.WAVE, out);
            return new MockMultipartFile("file", "oral.wav", "audio/wav", out.toByteArray());
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}

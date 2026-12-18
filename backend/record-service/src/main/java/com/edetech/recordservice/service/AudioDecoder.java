package com.edetech.recordservice.service;

import com.edetech.recordservice.exception.InvalidRecordingException;
import org.springframework.stereotype.Component;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Décode les fichiers WAV, MP3 et OGG Vorbis, et mesure leur durée réelle. */
@Component
public class AudioDecoder {

    public static final int SAMPLE_RATE = 16_000;

    /** Format attendu par Vosk : PCM 16 bits, mono, 16 kHz. */
    private static final AudioFormat TARGET = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

    @FunctionalInterface
    public interface PcmConsumer {
        void accept(byte[] buffer, int length) throws IOException;
    }

    /** Vérifie que le contenu correspond à l'extension (un .pdf renommé en .wav est refusé). */
    public void checkSignature(byte[] content, String extension) {
        boolean valid = switch (extension) {
            case "wav" -> hasAscii(content, 0, "RIFF") && hasAscii(content, 8, "WAVE");
            case "ogg" -> hasAscii(content, 0, "OggS");
            case "mp3" -> hasAscii(content, 0, "ID3")
                    || (content.length > 1 && (content[0] & 0xFF) == 0xFF && (content[1] & 0xE0) == 0xE0);
            default -> false;
        };
        if (!valid) {
            throw new InvalidRecordingException("Le contenu du fichier n'est pas un vrai ." + extension);
        }
    }

    /** Durée en secondes, obtenue en décodant tout le fichier (les en-têtes peuvent mentir). */
    public double measureSeconds(Path file) {
        long[] bytes = {0};
        try {
            decode(file, (buffer, length) -> bytes[0] += length);
        } catch (IOException ex) {
            throw new InvalidRecordingException("Fichier audio illisible ou codec non supporte");
        }
        return bytes[0] / (SAMPLE_RATE * 2.0);
    }

    /** Décode le fichier en PCM 16 kHz mono, bloc par bloc. */
    public void decode(Path file, PcmConsumer consumer) throws IOException {
        try (InputStream raw = new BufferedInputStream(Files.newInputStream(file));
             AudioInputStream source = AudioSystem.getAudioInputStream(raw);
             AudioInputStream pcm = toPcm(source);
             AudioInputStream target = AudioSystem.getAudioInputStream(TARGET, pcm)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = target.read(buffer)) > 0) {
                consumer.accept(buffer, read);
            }
        } catch (UnsupportedAudioFileException | RuntimeException ex) {
            // Les decodeurs lancent des RuntimeException variees sur un fichier corrompu
            throw new IOException("Audio illisible : " + ex.getMessage(), ex);
        }
    }

    private AudioInputStream toPcm(AudioInputStream source) {
        AudioFormat format = source.getFormat();
        String encoding = format.getEncoding().toString();
        if (encoding.startsWith("PCM") || encoding.equals("ULAW") || encoding.equals("ALAW")) {
            return source;
        }
        return AudioSystem.getAudioInputStream(new AudioFormat(
                format.getSampleRate(), 16, format.getChannels(), true, false), source);
    }

    private boolean hasAscii(byte[] content, int offset, String expected) {
        return content.length >= offset + expected.length()
                && new String(content, offset, expected.length(), StandardCharsets.US_ASCII).equals(expected);
    }
}

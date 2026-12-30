package com.edetech.recordservice.service;

import com.edetech.recordservice.entity.Recording;
import com.edetech.recordservice.exception.RecordingNotFoundException;
import com.edetech.recordservice.repository.RecordingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;

/** Donne acces au fichier audio d'un enregistrement (lecture seule). */
@Service
public class RecordingAudioService {

    private final RecordingRepository recordingRepository;

    public RecordingAudioService(RecordingRepository recordingRepository) {
        this.recordingRepository = recordingRepository;
    }

    /**
     * @throws RecordingNotFoundException si l'id est inconnu ou si le fichier n'existe plus sur le disque
     */
    @Transactional(readOnly = true)
    public Path audioPath(Long id) {
        Recording recording = recordingRepository.findById(id)
                .orElseThrow(() -> new RecordingNotFoundException(id));
        Path path = Path.of(recording.getFilePath()).toAbsolutePath().normalize();
        if (!Files.isRegularFile(path)) {
            throw new RecordingNotFoundException(id);
        }
        return path;
    }
}
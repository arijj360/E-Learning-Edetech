package com.edetech.recordservice.repository;

import com.edetech.recordservice.entity.Recording;
import com.edetech.recordservice.entity.RecordingMode;
import com.edetech.recordservice.entity.RecordingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RecordingRepository extends JpaRepository<Recording, Long> {

    Page<Recording> findByUserId(Long userId, Pageable pageable);

    Optional<Recording> findByUserIdAndContentHash(Long userId, String contentHash);

    int countByUserIdAndSessionIdAndMode(Long userId, Long sessionId, RecordingMode mode);

    List<Recording> findTop50ByStatusInAndEventPublishedFalseOrderByIdAsc(List<RecordingStatus> statuses);

    List<Recording> findByStatusInAndCreatedAtBeforeOrderByIdAsc(List<RecordingStatus> statuses, LocalDateTime before);

    /** Propriétaire d'un enregistrement, pour le contrôle d'accès. */
    @Query("select r.userId from Recording r where r.id = :id")
    Optional<Long> findOwnerId(Long id);

    /** Lecture avec verrou de ligne : une seule transition ou modification à la fois. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Recording r where r.id = :id")
    Optional<Recording> findByIdForUpdate(Long id);
}

package com.edetech.recordservice.repository;

import com.edetech.recordservice.entity.StatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StatusHistoryRepository extends JpaRepository<StatusHistory, Long> {

    List<StatusHistory> findByRecordingIdOrderByIdAsc(Long recordingId);

    void deleteByRecordingId(Long recordingId);
}

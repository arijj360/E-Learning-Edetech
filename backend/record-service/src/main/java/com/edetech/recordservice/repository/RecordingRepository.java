package com.edetech.recordservice.repository;
import com.edetech.recordservice.entity.Recording;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
public interface RecordingRepository extends JpaRepository<Recording, Long> { Page<Recording> findByUserId(Long userId, Pageable pageable); }

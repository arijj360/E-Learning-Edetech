package com.edetech.recordservice.repository;
import com.edetech.recordservice.entity.Transcript;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TranscriptRepository extends JpaRepository<Transcript, Long> { }

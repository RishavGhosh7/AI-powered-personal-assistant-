package com.productivity.agent.repository;

import com.productivity.agent.model.StudyLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface StudyLogRepository extends JpaRepository<StudyLog, Long> {

    List<StudyLog> findByUserIdAndLogDateBetween(Long userId, LocalDate from, LocalDate to);

    List<StudyLog> findByUserIdOrderByLogDateDesc(Long userId, Pageable pageable);
}

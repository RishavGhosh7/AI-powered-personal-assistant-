package com.productivity.agent.repository;

import com.productivity.agent.model.UserPreferences;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserPreferencesRepository extends JpaRepository<UserPreferences, Long> {

    Optional<UserPreferences> findByEmail(String email);

    Optional<UserPreferences> findByUserId(Long userId);

    Optional<UserPreferences> findFirstByOrderByIdAsc(); // legacy single-user default
}

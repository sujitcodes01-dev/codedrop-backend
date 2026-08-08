package com.sujitCodes01.CodeDrop.Repository;

import com.sujitCodes01.CodeDrop.Entity.Code;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface CodeRepository extends JpaRepository<Code, Long> {

    Optional<Code> findByAccessCode(String accessCode);

    boolean existsByAccessCode(String accessCode);

    void deleteByExpiresAtBefore(Instant instant);
}

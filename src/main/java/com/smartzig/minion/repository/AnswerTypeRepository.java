package com.smartzig.minion.repository;

import com.smartzig.minion.persistence.AnswerTypeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AnswerTypeRepository extends JpaRepository<AnswerTypeEntity, Long> {

    Optional<AnswerTypeEntity> findByCode(String code);
}

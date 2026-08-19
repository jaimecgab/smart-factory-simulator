package com.smartfactory.simulator.repository;

import com.smartfactory.simulator.model.FailureRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FailureRepository extends JpaRepository<FailureRecord, Long> {
}

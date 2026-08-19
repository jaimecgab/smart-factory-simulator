package com.smartfactory.simulator.repository;

import com.smartfactory.simulator.model.EventRecord;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<EventRecord, Long> {
    List<EventRecord> findAllByOrderByEventTimeDesc(Pageable pageable);
}

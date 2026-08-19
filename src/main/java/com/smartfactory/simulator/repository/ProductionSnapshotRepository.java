package com.smartfactory.simulator.repository;

import com.smartfactory.simulator.model.ProductionSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductionSnapshotRepository extends JpaRepository<ProductionSnapshot, Long> {
}

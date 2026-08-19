package com.smartfactory.simulator.controller;

import com.smartfactory.simulator.dto.ProductionStatsDto;
import com.smartfactory.simulator.service.FactorySimulationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/production")
public class ProductionController {

    private final FactorySimulationService factoryService;

    public ProductionController(FactorySimulationService factoryService) {
        this.factoryService = factoryService;
    }

    @GetMapping("/stats")
    public ProductionStatsDto stats() {
        return factoryService.productionStats();
    }
}

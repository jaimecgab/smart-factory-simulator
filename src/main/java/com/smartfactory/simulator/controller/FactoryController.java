package com.smartfactory.simulator.controller;

import com.smartfactory.simulator.dto.EventDto;
import com.smartfactory.simulator.dto.FactoryStatusDto;
import com.smartfactory.simulator.service.FactorySimulationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/factory")
public class FactoryController {

    private final FactorySimulationService factoryService;

    public FactoryController(FactorySimulationService factoryService) {
        this.factoryService = factoryService;
    }

    @GetMapping("/status")
    public FactoryStatusDto status() {
        return factoryService.status();
    }

    @PostMapping("/start")
    public FactoryStatusDto start() {
        return factoryService.start();
    }

    @PostMapping("/stop")
    public FactoryStatusDto stop() {
        return factoryService.stop();
    }

    @PostMapping("/reset")
    public FactoryStatusDto reset() {
        return factoryService.reset();
    }

    @PostMapping("/failure")
    public EventDto failure() {
        return factoryService.injectFailure();
    }
}

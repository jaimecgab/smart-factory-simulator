package com.smartfactory.simulator.controller;

import com.smartfactory.simulator.dto.EventDto;
import com.smartfactory.simulator.service.FactorySimulationService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final FactorySimulationService factoryService;

    public EventController(FactorySimulationService factoryService) {
        this.factoryService = factoryService;
    }

    @GetMapping
    public List<EventDto> events(@RequestParam(defaultValue = "50") int limit) {
        return factoryService.recentEvents(limit);
    }
}

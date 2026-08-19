package com.smartfactory.simulator.controller;

import com.smartfactory.simulator.dto.MachineDto;
import com.smartfactory.simulator.dto.RobotDto;
import com.smartfactory.simulator.service.FactorySimulationService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class MachineController {

    private final FactorySimulationService factoryService;

    public MachineController(FactorySimulationService factoryService) {
        this.factoryService = factoryService;
    }

    @GetMapping("/machines")
    public List<MachineDto> machines() {
        return factoryService.machines();
    }

    @GetMapping("/robot")
    public RobotDto robot() {
        return factoryService.robot();
    }
}

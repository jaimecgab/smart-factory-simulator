package com.smartfactory.simulator.service;

import com.smartfactory.simulator.dto.EventDto;
import com.smartfactory.simulator.dto.FactoryStatusDto;
import com.smartfactory.simulator.dto.MachineDto;
import com.smartfactory.simulator.dto.ProductionStatsDto;
import com.smartfactory.simulator.dto.RobotDto;
import com.smartfactory.simulator.exception.FactoryNotRunningException;
import com.smartfactory.simulator.model.EquipmentState;
import com.smartfactory.simulator.model.EventRecord;
import com.smartfactory.simulator.model.EventSeverity;
import com.smartfactory.simulator.model.FactoryState;
import com.smartfactory.simulator.model.FailureRecord;
import com.smartfactory.simulator.model.FailureType;
import com.smartfactory.simulator.model.PartWorkItem;
import com.smartfactory.simulator.model.ProductionSnapshot;
import com.smartfactory.simulator.model.StationType;
import com.smartfactory.simulator.repository.EventRepository;
import com.smartfactory.simulator.repository.FailureRepository;
import com.smartfactory.simulator.repository.ProductionSnapshotRepository;
import com.smartfactory.simulator.simulation.RandomProvider;
import com.smartfactory.simulator.simulation.StationRuntime;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class FactorySimulationService {

    static final double AUTOMATIC_FAILURE_PROBABILITY = 0.008;
    static final double REJECTION_PROBABILITY = 0.08;

    private final EventRepository eventRepository;
    private final FailureRepository failureRepository;
    private final ProductionSnapshotRepository snapshotRepository;
    private final RandomProvider random;
    private final Clock clock;
    private final long tickMillis;
    private final Map<StationType, StationRuntime> stations = new EnumMap<>(StationType.class);
    private final List<Deque<PartWorkItem>> stationQueues = new ArrayList<>();

    private boolean running;
    private Instant startedAt;
    private long nextPartSequence = 1;
    private long totalParts;
    private long goodParts;
    private long rejectedParts;
    private long failureCount;
    private long operatingTimeMillis;
    private long downtimeMillis;

    @Autowired
    public FactorySimulationService(EventRepository eventRepository,
                                    FailureRepository failureRepository,
                                    ProductionSnapshotRepository snapshotRepository,
                                    RandomProvider random,
                                    @Value("${factory.simulation.tick-ms:1000}") long tickMillis) {
        this(eventRepository, failureRepository, snapshotRepository, random, Clock.systemUTC(), tickMillis);
    }

    FactorySimulationService(EventRepository eventRepository,
                             FailureRepository failureRepository,
                             ProductionSnapshotRepository snapshotRepository,
                             RandomProvider random,
                             Clock clock,
                             long tickMillis) {
        this.eventRepository = eventRepository;
        this.failureRepository = failureRepository;
        this.snapshotRepository = snapshotRepository;
        this.random = random;
        this.clock = clock;
        this.tickMillis = tickMillis;
        Arrays.stream(StationType.values()).forEach(type -> {
            stations.put(type, new StationRuntime(type));
            stationQueues.add(new ArrayDeque<>());
        });
    }

    public synchronized FactoryStatusDto start() {
        if (!running) {
            running = true;
            startedAt = clock.instant();
            stations.values().forEach(station -> station.state(EquipmentState.RUNNING));
            recordEvent(EventSeverity.SUCCESS, null, "Factory started");
        }
        return status();
    }

    public synchronized FactoryStatusDto stop() {
        if (running) {
            running = false;
            stations.values().forEach(station -> station.state(EquipmentState.STOPPED));
            recordEvent(EventSeverity.WARNING, null, "Factory stopped");
            saveSnapshot();
        }
        return status();
    }

    public synchronized FactoryStatusDto reset() {
        running = false;
        startedAt = null;
        nextPartSequence = 1;
        totalParts = 0;
        goodParts = 0;
        rejectedParts = 0;
        failureCount = 0;
        operatingTimeMillis = 0;
        downtimeMillis = 0;
        stations.values().forEach(StationRuntime::reset);
        stationQueues.forEach(Deque::clear);
        eventRepository.deleteAllInBatch();
        failureRepository.deleteAllInBatch();
        snapshotRepository.deleteAllInBatch();
        recordEvent(EventSeverity.INFO, null, "Factory reset");
        return status();
    }

    public synchronized EventDto injectFailure() {
        if (!running) {
            throw new FactoryNotRunningException();
        }
        FailureType type = FailureType.values()[random.nextInt(FailureType.values().length)];
        return createFailure(type, true);
    }

    @Scheduled(fixedRateString = "${factory.simulation.tick-ms:1000}")
    public synchronized void runSimulationTick() {
        if (!running) {
            return;
        }

        operatingTimeMillis += tickMillis;
        if (stations.values().stream().anyMatch(this::isUnavailable)) {
            downtimeMillis += tickMillis;
        }

        recoverFailedStations();
        if (random.chance(AUTOMATIC_FAILURE_PROBABILITY)) {
            FailureType type = FailureType.values()[random.nextInt(FailureType.values().length)];
            createFailure(type, false);
        }

        processActiveStations();
        assignWaitingParts();
    }

    public synchronized FactoryStatusDto status() {
        int activeParts = stationQueues.stream().mapToInt(Deque::size).sum()
                + (int) stations.values().stream().filter(station -> station.currentPart() != null).count();
        return new FactoryStatusDto(factoryState(), running, startedAt,
                operatingTimeMillis / 1000, activeParts);
    }

    public synchronized ProductionStatsDto productionStats() {
        double rate = operatingTimeMillis == 0 ? 0 : totalParts * 60_000.0 / operatingTimeMillis;
        double quality = totalParts == 0 ? 100 : goodParts * 100.0 / totalParts;
        double availability = operatingTimeMillis == 0 ? 1
                : Math.max(0, (operatingTimeMillis - downtimeMillis) / (double) operatingTimeMillis);
        double performance = operatingTimeMillis == 0 ? 0
                : Math.min(1, totalParts * StationType.RAW_MATERIAL.cycleTicks()
                        * (double) tickMillis / operatingTimeMillis);
        double oee = availability * performance * (quality / 100.0) * 100;
        return new ProductionStatsDto(totalParts, goodParts, rejectedParts, round(rate),
                operatingTimeMillis / 1000, failureCount, round(oee), round(quality));
    }

    public synchronized List<MachineDto> machines() {
        return stations.values().stream().map(StationRuntime::toDto).toList();
    }

    public synchronized RobotDto robot() {
        MachineDto robot = stations.get(StationType.ROBOT).toDto();
        return new RobotDto(robot.name(), robot.state(), robot.cyclesCompleted(), robot.currentPart(),
                robot.activeTimeSeconds(), robot.failureCount());
    }

    public List<EventDto> recentEvents(int requestedLimit) {
        int limit = Math.max(1, Math.min(requestedLimit, 200));
        return eventRepository.findAllByOrderByEventTimeDesc(PageRequest.of(0, limit)).stream()
                .map(EventDto::from)
                .toList();
    }

    private void processActiveStations() {
        StationType[] types = StationType.values();
        for (int index = types.length - 1; index >= 0; index--) {
            StationRuntime station = stations.get(types[index]);
            if (station.state() != EquipmentState.RUNNING || station.currentPart() == null) {
                continue;
            }
            station.addActiveTime(tickMillis);
            if (!station.advanceCycle()) {
                continue;
            }
            PartWorkItem completed = station.completeCycle();
            completeStationOperation(index, completed);
        }
    }

    private void completeStationOperation(int stationIndex, PartWorkItem part) {
        StationType type = StationType.values()[stationIndex];
        if (type == StationType.INSPECTION && random.chance(REJECTION_PROBABILITY)) {
            rejectedParts++;
            totalParts++;
            recordEvent(EventSeverity.WARNING, type, part.label() + " rejected by inspection");
            saveSnapshot();
            return;
        }
        if (type == StationType.INSPECTION) {
            recordEvent(EventSeverity.SUCCESS, type, "Inspection passed for " + part.label());
        }
        if (type == StationType.PACKAGING) {
            goodParts++;
            totalParts++;
            recordEvent(EventSeverity.SUCCESS, type, part.label() + " production completed");
            saveSnapshot();
            return;
        }
        stationQueues.get(stationIndex + 1).addLast(part);
    }

    private void assignWaitingParts() {
        StationType[] types = StationType.values();
        for (int index = 0; index < types.length; index++) {
            StationRuntime station = stations.get(types[index]);
            if (station.state() != EquipmentState.RUNNING || station.currentPart() != null) {
                continue;
            }
            PartWorkItem part = index == 0
                    ? new PartWorkItem(nextPartSequence++, clock.instant())
                    : stationQueues.get(index).pollFirst();
            if (part == null) {
                continue;
            }
            station.assign(part);
            recordEvent(EventSeverity.INFO, types[index], operationMessage(types[index], part));
        }
    }

    private void recoverFailedStations() {
        for (StationRuntime station : stations.values()) {
            if (station.state() != EquipmentState.ERROR && station.state() != EquipmentState.MAINTENANCE) {
                continue;
            }
            int remaining = station.decrementRecovery();
            if (station.state() == EquipmentState.ERROR && remaining <= 2) {
                station.state(EquipmentState.MAINTENANCE);
                recordEvent(EventSeverity.WARNING, station.type(), "Automatic maintenance in progress");
            }
            if (remaining <= 0) {
                station.state(EquipmentState.RUNNING);
                recordEvent(EventSeverity.SUCCESS, station.type(), station.type().displayName() + " recovered");
            }
        }
    }

    private EventDto createFailure(FailureType type, boolean manual) {
        StationType target = stationForFailure(type);
        StationRuntime station = stations.get(target);
        station.fail(6 + random.nextInt(5));
        failureCount++;
        Instant now = clock.instant();
        failureRepository.save(new FailureRecord(now, type, target, manual));
        EventRecord event = new EventRecord(now, EventSeverity.ERROR, target.name(),
                type.description() + (manual ? " [manually injected]" : ""));
        return EventDto.from(eventRepository.save(event));
    }

    private StationType stationForFailure(FailureType type) {
        return switch (type) {
            case OVERTEMPERATURE -> StationType.CNC;
            case ROBOT_STOPPED -> StationType.ROBOT;
            case MATERIAL_STARVATION -> StationType.RAW_MATERIAL;
            case BLOCKED_SENSOR -> StationType.INSPECTION;
            case MAINTENANCE_REQUIRED -> StationType.values()[random.nextInt(StationType.values().length)];
        };
    }

    private FactoryState factoryState() {
        if (stations.values().stream().anyMatch(station -> station.state() == EquipmentState.ERROR)) {
            return FactoryState.ERROR;
        }
        return running ? FactoryState.RUNNING : FactoryState.STOPPED;
    }

    private boolean isUnavailable(StationRuntime station) {
        return station.state() == EquipmentState.ERROR || station.state() == EquipmentState.MAINTENANCE;
    }

    private void recordEvent(EventSeverity severity, StationType station, String message) {
        eventRepository.save(new EventRecord(clock.instant(), severity,
                station == null ? null : station.name(), message));
    }

    private void saveSnapshot() {
        snapshotRepository.save(new ProductionSnapshot(clock.instant(), totalParts, goodParts,
                rejectedParts, failureCount, operatingTimeMillis));
    }

    private String operationMessage(StationType type, PartWorkItem part) {
        return switch (type) {
            case RAW_MATERIAL -> "Feeding raw material for " + part.label();
            case CNC -> "CNC machining " + part.label();
            case ROBOT -> "Robot loading " + part.label();
            case INSPECTION -> "Inspecting " + part.label();
            case PACKAGING -> "Packaging " + part.label();
        };
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}

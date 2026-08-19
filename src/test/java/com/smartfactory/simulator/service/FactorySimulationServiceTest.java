package com.smartfactory.simulator.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartfactory.simulator.dto.MachineDto;
import com.smartfactory.simulator.dto.ProductionStatsDto;
import com.smartfactory.simulator.exception.FactoryNotRunningException;
import com.smartfactory.simulator.model.EquipmentState;
import com.smartfactory.simulator.model.EventRecord;
import com.smartfactory.simulator.model.FactoryState;
import com.smartfactory.simulator.model.FailureRecord;
import com.smartfactory.simulator.model.ProductionSnapshot;
import com.smartfactory.simulator.repository.EventRepository;
import com.smartfactory.simulator.repository.FailureRepository;
import com.smartfactory.simulator.repository.ProductionSnapshotRepository;
import com.smartfactory.simulator.simulation.RandomProvider;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FactorySimulationServiceTest {

    @Mock
    private EventRepository eventRepository;
    @Mock
    private FailureRepository failureRepository;
    @Mock
    private ProductionSnapshotRepository snapshotRepository;
    @Mock
    private RandomProvider random;

    private FactorySimulationService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-08-18T12:00:00Z"), ZoneOffset.UTC);
        lenient().when(eventRepository.save(any(EventRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        service = new FactorySimulationService(eventRepository, failureRepository, snapshotRepository,
                random, clock, 1_000);
    }

    @Test
    void startsFactoryAndAllStations() {
        var status = service.start();

        assertThat(status.running()).isTrue();
        assertThat(status.state()).isEqualTo(FactoryState.RUNNING);
        assertThat(service.machines()).allMatch(machine -> machine.state() == EquipmentState.RUNNING);
        verify(eventRepository).save(any(EventRecord.class));
    }

    @Test
    void stopsFactoryAndPersistsSnapshot() {
        service.start();

        var status = service.stop();

        assertThat(status.running()).isFalse();
        assertThat(status.state()).isEqualTo(FactoryState.STOPPED);
        assertThat(service.machines()).allMatch(machine -> machine.state() == EquipmentState.STOPPED);
        verify(snapshotRepository).save(any(ProductionSnapshot.class));
    }

    @Test
    void producesGoodPartThroughCompleteLine() {
        service.start();
        runTicks(13);

        ProductionStatsDto stats = service.productionStats();

        assertThat(stats.totalParts()).isEqualTo(1);
        assertThat(stats.goodParts()).isEqualTo(1);
        assertThat(stats.rejectedParts()).isZero();
        assertThat(service.machines()).extracting(MachineDto::cyclesCompleted)
                .allMatch(cycles -> cycles >= 1);
    }

    @Test
    void generatesAutomaticFailure() {
        when(random.chance(FactorySimulationService.AUTOMATIC_FAILURE_PROBABILITY)).thenReturn(true);
        when(random.nextInt(5)).thenReturn(0);
        service.start();

        service.runSimulationTick();

        assertThat(service.status().state()).isEqualTo(FactoryState.ERROR);
        assertThat(service.productionStats().failureCount()).isEqualTo(1);
        verify(failureRepository).save(any(FailureRecord.class));
    }

    @Test
    void rejectsPartAtInspection() {
        when(random.chance(anyDouble())).thenAnswer(invocation ->
                invocation.<Double>getArgument(0) == FactorySimulationService.REJECTION_PROBABILITY);
        service.start();

        runTicks(11);

        ProductionStatsDto stats = service.productionStats();
        assertThat(stats.totalParts()).isEqualTo(1);
        assertThat(stats.goodParts()).isZero();
        assertThat(stats.rejectedParts()).isEqualTo(1);
        assertThat(stats.qualityPercent()).isZero();
    }

    @Test
    void calculatesProductionRateQualityAndOee() {
        service.start();
        runTicks(13);

        ProductionStatsDto stats = service.productionStats();

        assertThat(stats.productionPerMinute()).isEqualTo(4.62);
        assertThat(stats.qualityPercent()).isEqualTo(100.0);
        assertThat(stats.oeePercent()).isEqualTo(15.38);
        assertThat(stats.operatingTimeSeconds()).isEqualTo(13);
    }

    @Test
    void refusesInjectedFailureWhileStopped() {
        assertThat(org.assertj.core.api.Assertions.catchThrowable(service::injectFailure))
                .isInstanceOf(FactoryNotRunningException.class);
    }

    private void runTicks(int count) {
        for (int tick = 0; tick < count; tick++) {
            service.runSimulationTick();
        }
    }
}

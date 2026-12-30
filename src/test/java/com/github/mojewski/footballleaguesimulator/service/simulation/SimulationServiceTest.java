package com.github.mojewski.footballleaguesimulator.service.simulation;

import com.github.mojewski.footballleaguesimulator.model.league.League;
import com.github.mojewski.footballleaguesimulator.model.league.LeagueRules;
import com.github.mojewski.footballleaguesimulator.model.league.schedule.LeagueSchedule;
import com.github.mojewski.footballleaguesimulator.model.league.tables.LeagueLeaderboards;
import com.github.mojewski.footballleaguesimulator.model.simulation.SimulationStats;
import com.github.mojewski.footballleaguesimulator.model.team.Formation;
import com.github.mojewski.footballleaguesimulator.model.team.MatchLineup;
import com.github.mojewski.footballleaguesimulator.model.team.Team;
import com.github.mojewski.footballleaguesimulator.service.league.LeagueEngine;
import com.github.mojewski.footballleaguesimulator.service.player.StaminaService;
import com.github.mojewski.footballleaguesimulator.service.team.LineupGenerator;
import com.github.mojewski.footballleaguesimulator.service.team.TransferService;
import com.github.mojewski.footballleaguesimulator.service.utils.Calendar;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SimulationServiceTest {

    @Mock private Calendar calendar;
    @Mock private TransferService transferService;
    @Mock private StaminaService staminaService;
    @Mock private LineupGenerator lineupGenerator;
    @Mock private LeagueEngine engine;
    @Mock private League league;
    @Mock private LeagueSchedule schedule;

    private SimulationService service;

    @BeforeEach
    void setUp() {
        service = new SimulationService(
                new SimulationStats(),
                calendar,
                transferService,
                staminaService,
                lineupGenerator
        );
        service.addLeagueEngine(engine);
    }

    @Test
    void shouldSimulateNextDayRegenerateStaminaFixLineupAndRunTransfers() {
        LocalDate today = LocalDate.of(2026, 7, 15);
        Team team = mock(Team.class);
        MatchLineup generatedLineup = mock(MatchLineup.class);

        when(calendar.getCurrentDate()).thenReturn(today);
        when(engine.getLeague()).thenReturn(league);
        when(league.getTeams()).thenReturn(List.of(team));
        when(team.hasValidActiveLineup()).thenReturn(false);
        when(team.getFormation()).thenReturn(Formation.F_4_3_3);
        when(lineupGenerator.generateAutoLineup(team)).thenReturn(generatedLineup);
        when(calendar.isTransferWindowActive()).thenReturn(true);
        when(transferService.isClubAbleToTransfer(calendar, team)).thenReturn(true);
        when(team.getPlayerList()).thenReturn(List.of());

        service.simulateNextDay();

        verify(staminaService).regenerateForTeams(List.of(team), 1);
        verify(team).setActiveLineup(generatedLineup);
        verify(engine).playMatchesOnDate(today);
        verify(transferService).doTransfer(anyList(), eq(team), eq(calendar), any());
        verify(calendar).advanceDay();
    }

    @Test
    void shouldRejectMoreThan366Days() {
        assertThrows(IllegalArgumentException.class, () -> service.simulateDays(367));
    }

    @Test
    void shouldSimulateSeasonContractsAndRestartLeague() {
        LeagueRules rules = mock(LeagueRules.class);
        Team team = mock(Team.class);

        when(calendar.getCurrentDate()).thenReturn(LocalDate.of(2026, 5, 20));
        when(engine.getLeague()).thenReturn(league);
        when(league.getSchedule()).thenReturn(schedule);
        when(schedule.isSeasonFinished()).thenReturn(false, true);
        when(league.getTeams()).thenReturn(List.of(team));
        when(team.hasValidActiveLineup()).thenReturn(true);
        when(calendar.isTransferWindowActive()).thenReturn(false);
        when(league.getRules()).thenReturn(rules);

        service.simulateSeason();

        verify(transferService).processEndOfSeasonContracts(List.of(team));
        verify(calendar).startNextSeason();
        verify(engine).startSeason(eq(calendar), eq(rules), any(LeagueLeaderboards.class));
    }
}
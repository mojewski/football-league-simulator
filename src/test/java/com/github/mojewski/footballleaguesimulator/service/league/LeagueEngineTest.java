package com.github.mojewski.footballleaguesimulator.service.league;

import com.github.mojewski.footballleaguesimulator.model.league.League;
import com.github.mojewski.footballleaguesimulator.model.league.LeagueRules;
import com.github.mojewski.footballleaguesimulator.model.league.schedule.LeagueSchedule;
import com.github.mojewski.footballleaguesimulator.model.league.schedule.Matchday;
import com.github.mojewski.footballleaguesimulator.model.league.tables.LeagueLeaderboards;
import com.github.mojewski.footballleaguesimulator.model.match.Match;
import com.github.mojewski.footballleaguesimulator.model.match.MatchOutcome;
import com.github.mojewski.footballleaguesimulator.model.match.MatchStats;
import com.github.mojewski.footballleaguesimulator.model.simulation.SimulationStats;
import com.github.mojewski.footballleaguesimulator.model.team.Team;
import com.github.mojewski.footballleaguesimulator.service.match.MatchSimulator;
import com.github.mojewski.footballleaguesimulator.service.player.PlayerStatsService;
import com.github.mojewski.footballleaguesimulator.service.team.TeamStatsService;
import com.github.mojewski.footballleaguesimulator.service.utils.Calendar;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeagueEngineTest {

    @Mock
    private League league;

    @Mock
    private LeagueSchedule schedule;

    @Mock
    private MatchSimulator matchSimulator;

    @Mock
    private PlayerStatsService playerStatsService;

    @Mock
    private TeamStatsService teamStatsService;

    private SimulationStats simulationStats;
    private LeagueEngine engine;

    @BeforeEach
    void setUp() {
        simulationStats = new SimulationStats();
        engine = new LeagueEngine(league, matchSimulator, playerStatsService, teamStatsService, simulationStats);
    }

    @Test
    void shouldReturnEmptyWhenSeasonFinished() {
        when(league.getSchedule()).thenReturn(schedule);
        when(schedule.isSeasonFinished()).thenReturn(true);

        Optional<LocalDate> nextDate = engine.getNextMatchDate();

        assertTrue(nextDate.isEmpty());
    }

    @Test
    void shouldReturnEarliestUnplayedMatchDate() {
        LocalDate d1 = LocalDate.of(2026, 9, 12);
        LocalDate d2 = LocalDate.of(2026, 9, 14);

        Match playedMatch = mock(Match.class);
        when(playedMatch.isPlayed()).thenReturn(true);

        Match unplayedLater = mock(Match.class);
        when(unplayedLater.isPlayed()).thenReturn(false);
        when(unplayedLater.getMatchDate()).thenReturn(d2);

        Match unplayedEarlier = mock(Match.class);
        when(unplayedEarlier.isPlayed()).thenReturn(false);
        when(unplayedEarlier.getMatchDate()).thenReturn(d1);

        Matchday matchday = new Matchday(1, List.of(playedMatch, unplayedLater, unplayedEarlier));

        when(league.getSchedule()).thenReturn(schedule);
        when(schedule.isSeasonFinished()).thenReturn(false);
        when(schedule.getCurrentMatchday()).thenReturn(matchday);

        Optional<LocalDate> nextDate = engine.getNextMatchDate();

        assertEquals(Optional.of(d1), nextDate);
    }

    @Test
    void shouldPlayOnlyMatchesForRequestedDateAndUpdateStats() {
        LocalDate today = LocalDate.of(2026, 9, 12);
        LocalDate otherDay = LocalDate.of(2026, 9, 13);

        Team home = new Team("Home FC");
        Team away = new Team("Away FC");

        Match todayMatch = mock(Match.class);
        when(todayMatch.isPlayed()).thenReturn(false);
        when(todayMatch.getMatchDate()).thenReturn(today);

        Match tomorrowMatch = mock(Match.class);
        when(tomorrowMatch.isPlayed()).thenReturn(false);
        when(tomorrowMatch.getMatchDate()).thenReturn(otherDay);

        Matchday matchday = new Matchday(1, List.of(todayMatch, tomorrowMatch));

        MatchOutcome outcome = mock(MatchOutcome.class);
        MatchStats stats = new MatchStats(outcome, List.of());
        when(matchSimulator.simulateMatch(todayMatch)).thenReturn(stats);

        when(league.getSchedule()).thenReturn(schedule);
        when(schedule.isSeasonFinished()).thenReturn(false);
        when(schedule.getCurrentMatchday()).thenReturn(matchday);

        List<MatchStats> result = engine.playMatchesOnDate(today);

        assertEquals(1, result.size());
        verify(matchSimulator).simulateMatch(todayMatch);
        verify(matchSimulator, never()).simulateMatch(tomorrowMatch);
        verify(teamStatsService).updateAfterMatch(todayMatch, stats);
        verify(playerStatsService).updateAfterMatch(todayMatch, stats);
        verify(schedule, never()).advanceToNextMatchday();
    }

    @Test
    void shouldAdvanceMatchdayAndRecordSeasonWhenFinished() {
        LocalDate endDate = LocalDate.of(2026, 5, 20);
        Team champion = new Team("FC Champion");

        Matchday matchday = mock(Matchday.class);
        when(matchday.matches()).thenReturn(List.of());
        when(matchday.isFinished()).thenReturn(true);

        when(league.getSchedule()).thenReturn(schedule);
        when(schedule.getCurrentMatchday()).thenReturn(matchday);
        when(schedule.isSeasonFinished()).thenReturn(false, true);
        when(league.getName()).thenReturn("Ekstraklasa");
        when(league.getChampion()).thenReturn(champion);
        when(league.getRelegatedTeams()).thenReturn(List.of());
        when(league.getPromotedTeams()).thenReturn(List.of());

        List<MatchStats> result = engine.playMatchesOnDate(endDate);

        assertTrue(result.isEmpty());
        verify(schedule).advanceToNextMatchday();
        assertEquals(1, simulationStats.getSeasonHistory().size());
        assertEquals(champion, simulationStats.getSeasonHistory().getFirst().champion());
    }

    @Test
    void shouldDelegateStartSeasonToLeague() {
        Calendar calendar = mock(Calendar.class);
        LeagueRules rules = mock(LeagueRules.class);
        LeagueLeaderboards leaderboards = mock(LeagueLeaderboards.class);

        engine.startSeason(calendar, rules, leaderboards);

        verify(league).startNewSeason(eq(leaderboards), eq(rules), any(ScheduleGenerator.class));
    }
}
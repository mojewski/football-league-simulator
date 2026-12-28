package com.github.mojewski.footballleaguesimulator.service.league;

import com.github.mojewski.footballleaguesimulator.model.league.League;
import com.github.mojewski.footballleaguesimulator.model.league.LeagueRules;
import com.github.mojewski.footballleaguesimulator.model.league.schedule.LeagueSchedule;
import com.github.mojewski.footballleaguesimulator.model.league.schedule.Matchday;
import com.github.mojewski.footballleaguesimulator.model.league.tables.LeagueLeaderboards;
import com.github.mojewski.footballleaguesimulator.model.match.Match;
import com.github.mojewski.footballleaguesimulator.model.match.MatchStats;
import com.github.mojewski.footballleaguesimulator.model.simulation.SimulationStats;
import com.github.mojewski.footballleaguesimulator.service.match.MatchSimulator;
import com.github.mojewski.footballleaguesimulator.service.player.PlayerStatsService;
import com.github.mojewski.footballleaguesimulator.service.team.TeamStatsService;
import com.github.mojewski.footballleaguesimulator.service.utils.Calendar;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class LeagueEngine {

    private final League league;
    private final MatchSimulator matchSimulator;
    private final PlayerStatsService playerStatsService;
    private final TeamStatsService teamStatsService;
    private final SimulationStats simulationStats;

    public LeagueEngine(
            League league,
            MatchSimulator matchSimulator,
            PlayerStatsService playerStatsService,
            TeamStatsService teamStatsService,
            SimulationStats simulationStats
    ) {
        this.league = league;
        this.matchSimulator = matchSimulator;
        this.playerStatsService = playerStatsService;
        this.teamStatsService = teamStatsService;
        this.simulationStats = simulationStats;
    }

    public void startSeason(Calendar calendar, LeagueRules rules, LeagueLeaderboards leaderboards) {
        league.startNewSeason(leaderboards, rules, new ScheduleGenerator(calendar));
    }

    public Optional<LocalDate> getNextMatchDate() {
        LeagueSchedule schedule = league.getSchedule();
        if (schedule.isSeasonFinished()) {
            return Optional.empty();
        }
        return schedule.getCurrentMatchday().matches().stream()
                .filter(match -> !match.isPlayed())
                .map(Match::getMatchDate)
                .min(Comparator.naturalOrder());
    }

    public List<MatchStats> playMatchesOnDate(LocalDate date) {
        LeagueSchedule schedule = league.getSchedule();
        if (schedule.isSeasonFinished()) {
            return List.of();
        }

        Matchday currentMatchday = schedule.getCurrentMatchday();
        List<Match> matchesToday = currentMatchday.matches().stream()
                .filter(match -> !match.isPlayed() && match.getMatchDate().equals(date))
                .toList();

        List<MatchStats> stats = new ArrayList<>();
        for (Match match : matchesToday) {
            MatchStats matchStats = matchSimulator.simulateMatch(match);
            stats.add(matchStats);
            teamStatsService.updateAfterMatch(match, matchStats);
            playerStatsService.updateAfterMatch(match, matchStats);
        }

        if (currentMatchday.isFinished()) {
            schedule.advanceToNextMatchday();
        }

        if (schedule.isSeasonFinished()) {
            finishSeason(date);
        }

        return stats;
    }

    private void finishSeason(LocalDate date) {
        SimulationStats.SeasonRecord seasonRecord = new SimulationStats.SeasonRecord(
                date.getYear(),
                league.getName(),
                league.getChampion(),
                league.getRelegatedTeams(),
                league.getPromotedTeams(),
                league.getTable()
        );
        simulationStats.recordSeason(seasonRecord);
    }

    public League getLeague() {
        return league;
    }
}

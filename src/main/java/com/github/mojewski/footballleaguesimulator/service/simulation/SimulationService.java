package com.github.mojewski.footballleaguesimulator.service.simulation;

import com.github.mojewski.footballleaguesimulator.model.league.League;
import com.github.mojewski.footballleaguesimulator.model.league.tables.LeagueLeaderboards;
import com.github.mojewski.footballleaguesimulator.model.player.Position;
import com.github.mojewski.footballleaguesimulator.model.simulation.SimulationStats;
import com.github.mojewski.footballleaguesimulator.model.team.Team;
import com.github.mojewski.footballleaguesimulator.service.league.LeagueEngine;
import com.github.mojewski.footballleaguesimulator.service.player.StaminaService;
import com.github.mojewski.footballleaguesimulator.service.team.LineupGenerator;
import com.github.mojewski.footballleaguesimulator.service.team.TransferService;
import com.github.mojewski.footballleaguesimulator.service.utils.Calendar;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class SimulationService {

    private final SimulationStats simulationStats;
    private final Calendar calendar;
    private final TransferService transferService;
    private final StaminaService staminaService;
    private final LineupGenerator lineupGenerator;
    private final List<LeagueEngine> leagueEngines = new ArrayList<>();

    public SimulationService(
            SimulationStats simulationStats,
            Calendar calendar,
            TransferService transferService,
            StaminaService staminaService,
            LineupGenerator lineupGenerator
    ) {
        this.simulationStats = Objects.requireNonNull(simulationStats);
        this.calendar = Objects.requireNonNull(calendar);
        this.transferService = Objects.requireNonNull(transferService);
        this.staminaService = Objects.requireNonNull(staminaService);
        this.lineupGenerator = Objects.requireNonNull(lineupGenerator);
    }

    public void addLeagueEngine(LeagueEngine engine) {
        Objects.requireNonNull(engine, "engine must not be null");
        if (!leagueEngines.contains(engine)) {
            leagueEngines.add(engine);
        }
    }

    public void simulateNextDay() {
        LocalDate today = calendar.getCurrentDate();

        List<Team> allTeams = getAllTeams();
        staminaService.regenerateForTeams(allTeams, 1);

        for (Team team : allTeams) {
            if (!team.hasValidActiveLineup() && team.getFormation() != null) {
                team.setActiveLineup(lineupGenerator.generateAutoLineup(team));
            }
        }

        for (LeagueEngine engine : leagueEngines) {
            engine.playMatchesOnDate(today);
        }

        if (calendar.isTransferWindowActive()) {
            processDailyTransfers(allTeams);
        }

        calendar.advanceDay();
    }

    public void simulateDays(int amount) {
        if (amount <= 0) {
            return;
        }
        if (amount > 366) {
            throw new IllegalArgumentException("Max daily step is 366");
        }
        for (int i = 0; i < amount; i++) {
            simulateNextDay();
        }
    }

    public void simulateSeason() {
        if (leagueEngines.isEmpty()) {
            return;
        }

        while (!areAllSeasonsFinished()) {
            simulateNextDay();
        }

        transferService.processEndOfSeasonContracts(getAllTeams());
        calendar.startNextSeason();

        for (LeagueEngine engine : leagueEngines) {
            League league = engine.getLeague();
            engine.startSeason(calendar, league.getRules(), new LeagueLeaderboards(league));
        }
    }

    private void processDailyTransfers(List<Team> allTeams) {
        List<League> leagues = getLeagues();
        Position[] positions = Position.values();

        for (Team team : allTeams) {
            if (!transferService.isClubAbleToTransfer(calendar, team)) {
                continue;
            }
            Position neededPosition = positions[team.getPlayerList().size() % positions.length];
            transferService.doTransfer(leagues, team, calendar, neededPosition);
        }
    }

    private boolean areAllSeasonsFinished() {
        return leagueEngines.stream()
                .allMatch(engine -> engine.getLeague().getSchedule().isSeasonFinished());
    }

    private List<Team> getAllTeams() {
        return leagueEngines.stream()
                .flatMap(engine -> engine.getLeague().getTeams().stream())
                .distinct()
                .toList();
    }

    public List<League> getLeagues() {
        return leagueEngines.stream()
                .map(LeagueEngine::getLeague)
                .toList();
    }

    public SimulationStats getSimulationStats() {
        return simulationStats;
    }

    public Calendar getCalendar() {
        return calendar;
    }
}
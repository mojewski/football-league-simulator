package com.github.mojewski.footballleaguesimulator.model.simulation;

import com.github.mojewski.footballleaguesimulator.model.league.tables.LeagueLeaderboards;
import com.github.mojewski.footballleaguesimulator.model.league.tables.LeagueTable;
import com.github.mojewski.footballleaguesimulator.model.player.Player;
import com.github.mojewski.footballleaguesimulator.model.team.Team;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class SimulationStats {

    private final List<SeasonRecord> seasonHistory = new ArrayList<>();

    public record SeasonRecord(
            int seasonYear,
            String leagueName,
            Team champion,
            List<Team> relegatedTeams,
            List<Team> promotedTeams,
            LeagueTable finalTable
    ) {}

    public void recordSeason(SeasonRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("SeasonRecord cannot be null");
        }
        seasonHistory.add(record);
    }

    public List<SeasonRecord> getSeasonHistory() {
        return Collections.unmodifiableList(seasonHistory);
    }

    public Map<Team, Long> getChampionshipCounts() {
        return seasonHistory.stream()
                .collect(Collectors.groupingBy(SeasonRecord::champion, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<Team, Long>comparingByValue(Comparator.reverseOrder()))
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (a, b) -> a,
                        LinkedHashMap::new
                ));
    }

    public Optional<Team> getMostSuccessfulTeam() {
        return getChampionshipCounts().keySet().stream().findFirst();
    }

    public List<Integer> getTitleYearsForTeam(Team team) {
        return seasonHistory.stream()
                .filter(record -> record.champion().equals(team))
                .map(SeasonRecord::seasonYear)
                .toList();
    }
}

package com.github.mojewski.footballleaguesimulator.service.team;

import com.github.mojewski.footballleaguesimulator.model.match.EventType;
import com.github.mojewski.footballleaguesimulator.model.match.Match;
import com.github.mojewski.footballleaguesimulator.model.match.MatchEvent;
import com.github.mojewski.footballleaguesimulator.model.match.MatchStats;
import com.github.mojewski.footballleaguesimulator.model.player.Player;
import com.github.mojewski.footballleaguesimulator.model.team.Team;
import com.github.mojewski.footballleaguesimulator.model.team.TeamStats;

import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class TeamStatsService {

    public void updateAfterMatch(Match match, MatchStats matchStats) {
        updateSingleTeam(match, matchStats, true);
        updateSingleTeam(match, matchStats, false);
    }

    private void updateSingleTeam(Match match, MatchStats matchStats, boolean isHomeTeam) {
        Team team = isHomeTeam ? match.getHomeTeam() : match.getAwayTeam();
        int goalsFor = isHomeTeam ? matchStats.getHomeGoals() : matchStats.getAwayGoals();
        int goalsAgainst = isHomeTeam ? matchStats.getAwayGoals() : matchStats.getHomeGoals();
        int yellowCards = isHomeTeam ? matchStats.getHomeYellowCards() : matchStats.getAwayYellowCards();
        int redCards = isHomeTeam ? matchStats.getHomeRedCards() : matchStats.getAwayRedCards();

        TeamStats stats = team.getTeamStats();

        stats.addMatchesPlayed();
        stats.addGoals(goalsFor);
        stats.addGoalsConceded(goalsAgainst);

        if (goalsAgainst == 0) {
            stats.addCleanSheet();
        }

        if (goalsFor > goalsAgainst) {
            stats.addWin();
        } else if (goalsFor == goalsAgainst) {
            stats.addDraw();
        } else {
            stats.addLoss();
        }

        for (int i = 0; i < yellowCards; i++) {
            stats.addYellowCard();
        }
        for (int i = 0; i < redCards; i++) {
            stats.addRedCard();
        }

        int assists = (int) matchStats.getEvents().stream()
                .filter(e -> e.isHomeTeam() == isHomeTeam && e.type() == EventType.GOAL)
                .filter(e -> e.secondaryPlayer() != null)
                .count();
        stats.addAssists(assists);

        double teamRating = calculateTeamMatchRating(match, matchStats, isHomeTeam);

        stats.addMatchRating(teamRating);
    }

    private double calculateTeamMatchRating(Match match, MatchStats matchStats, boolean isHomeTeam) {
        Set<Player> participants = new HashSet<>(
                isHomeTeam ? match.getHomeStartingEleven() : match.getAwayStartingEleven()
        );

        for (MatchEvent event : matchStats.getEvents()) {
            if (event.isHomeTeam() == isHomeTeam
                    && event.type() == EventType.SUBSTITUTION
                    && event.secondaryPlayer() != null) {
                participants.add(event.secondaryPlayer());
            }
        }

        Map<Player, Double> ratings = matchStats.getPlayerRatings();
        return participants.stream()
                .map(ratings::get)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(6.0);
    }
}
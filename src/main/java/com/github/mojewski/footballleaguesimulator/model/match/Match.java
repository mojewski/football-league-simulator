package com.github.mojewski.footballleaguesimulator.model.match;

import com.github.mojewski.footballleaguesimulator.model.player.Player;
import com.github.mojewski.footballleaguesimulator.model.team.MatchLineup;
import com.github.mojewski.footballleaguesimulator.model.team.Team;

import java.time.LocalDate;
import java.util.List;

public class Match {
    private final Team homeTeam;
    private final Team awayTeam;

    private boolean isPlayed;

    private List<Player> homeStartingEleven = List.of();
    private List<Player> homeBench = List.of();
    private List<Player> awayStartingEleven = List.of();
    private List<Player> awayBench = List.of();

    private MatchStats stats;
    private LocalDate matchDate;

    public Match(Team homeTeam, Team awayTeam) {
        this.homeTeam = homeTeam;
        this.awayTeam = awayTeam;
    }

    public void lockLineups() {
        MatchLineup homeLineup = homeTeam.getActiveLineup();
        MatchLineup awayLineup = awayTeam.getActiveLineup();

        this.homeStartingEleven = homeLineup != null ? List.copyOf(homeLineup.getStartingEleven()) : List.of();
        this.homeBench = homeLineup != null ? List.copyOf(homeLineup.getBench()) : List.of();
        this.awayStartingEleven = awayLineup != null ? List.copyOf(awayLineup.getStartingEleven()) : List.of();
        this.awayBench = awayLineup != null ? List.copyOf(awayLineup.getBench()) : List.of();
    }

    public void setMatchDate(LocalDate date) {
        this.matchDate = date;
    }

    public void setPlayed() {
        this.isPlayed = true;
    }

    public void setStats(MatchStats stats) {
        this.stats = stats;
    }

    public Team getHomeTeam() { return homeTeam; }
    public Team getAwayTeam() { return awayTeam; }
    public boolean isPlayed() { return isPlayed; }
    public int getHomeGoals() { return stats.getHomeGoals(); }
    public int getAwayGoals() { return stats.getAwayGoals(); }
    public List<Player> getHomeStartingEleven() { return homeStartingEleven; }
    public List<Player> getHomeBench() { return homeBench; }
    public List<Player> getAwayStartingEleven() { return awayStartingEleven; }
    public List<Player> getAwayBench() { return awayBench; }
    public MatchStats getMatchStats() { return stats; }
    public LocalDate getMatchDate() { return matchDate; }
}
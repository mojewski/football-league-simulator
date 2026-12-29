package com.github.mojewski.footballleaguesimulator.service.player;

import com.github.mojewski.footballleaguesimulator.model.match.EventType;
import com.github.mojewski.footballleaguesimulator.model.match.Match;
import com.github.mojewski.footballleaguesimulator.model.match.MatchEvent;
import com.github.mojewski.footballleaguesimulator.model.match.MatchStats;
import com.github.mojewski.footballleaguesimulator.model.player.Player;
import com.github.mojewski.footballleaguesimulator.model.player.PlayerStats;
import com.github.mojewski.footballleaguesimulator.model.player.Position;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PlayerStatsService {

    private static final int FULL_MATCH_MINUTES = 90;

    private final StaminaService staminaService;

    public PlayerStatsService(StaminaService staminaService) {
        this.staminaService = staminaService;
    }

    public void updateAfterMatch(Match match, MatchStats matchStats) {
        boolean homeCleanSheet = matchStats.getAwayGoals() == 0;
        boolean awayCleanSheet = matchStats.getHomeGoals() == 0;

        Map<Player, Integer> minutesMap = new HashMap<>();

        initializeStartingEleven(match.getHomeStartingEleven(), minutesMap, homeCleanSheet);
        initializeStartingEleven(match.getAwayStartingEleven(), minutesMap, awayCleanSheet);

        for (MatchEvent event : matchStats.getEvents()) {
            Player primary = event.primaryPlayer();
            if (primary == null) {
                continue;
            }

            PlayerStats stats = primary.getStats();
            EventType type = event.type();

            switch (type) {
                case GOAL -> {
                    stats.addGoals(1);
                    Player assistPlayer = event.secondaryPlayer();
                    if (assistPlayer != null) {
                        assistPlayer.getStats().addAssists(1);
                    }
                }
                case YELLOW_CARD -> stats.addYellowCard();
                case RED_CARD -> stats.addRedCard();
                case SUBSTITUTION -> handleSubstitution(event, minutesMap);
                default -> { }
            }
        }

        matchStats.getPlayerRatings().forEach((player, rating) ->
                player.getStats().recordMatchPerformance(rating)
        );

        minutesMap.forEach((player, minutes) -> {
            player.getStats().addMinutesPlayed(minutes);
            staminaService.applyMatchFatigue(player, minutes);
        });


    }

    private void initializeStartingEleven(List<Player> startingEleven,
                                          Map<Player, Integer> minutesMap,
                                          boolean cleanSheet) {
        for (Player player : startingEleven) {
            PlayerStats stats = player.getStats();
            stats.addMatchesPlayed();
            minutesMap.put(player, FULL_MATCH_MINUTES);

            if (cleanSheet && isDefensivePosition(player.getPosition())) {
                stats.addCleanSheet();
            }
        }
    }

    private void handleSubstitution(MatchEvent event, Map<Player, Integer> minutesMap) {
        Player playerOut = event.primaryPlayer();
        Player playerIn = event.secondaryPlayer();
        int minute = Math.min(event.minute(), FULL_MATCH_MINUTES);

        if (playerOut != null && minutesMap.containsKey(playerOut)) {
            minutesMap.put(playerOut, minute);
        }

        if (playerIn != null) {
            playerIn.getStats().addMatchesPlayed();
            int minutesPlayed = Math.max(1, FULL_MATCH_MINUTES - minute);
            minutesMap.put(playerIn, minutesPlayed);
        }
    }

    private boolean isDefensivePosition(Position position) {
        return position == Position.GOALKEEPER || position == Position.DEFENDER;
    }
}
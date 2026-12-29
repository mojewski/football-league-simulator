package com.github.mojewski.footballleaguesimulator.service.player;

import com.github.mojewski.footballleaguesimulator.model.player.Player;
import com.github.mojewski.footballleaguesimulator.model.team.Team;

import java.util.List;

public class StaminaService {

    private static final int FULL_MATCH_MINUTES = 90;
    private static final int BASE_DAILY_RECOVERY = 5;

    public void applyMatchFatigue(Player player, int minutesPlayed) {
        if (minutesPlayed <= 0) {
            return;
        }

        double positionDrainPer90 = switch (player.getPosition()) {
            case GOALKEEPER -> 8.0;
            case DEFENDER -> 18.0;
            case MIDFIELDER -> 24.0;
            case FORWARD -> 20.0;
        };

        int drain = (int) Math.round(positionDrainPer90 * (minutesPlayed / (double) FULL_MATCH_MINUTES));
        player.drainStamina(Math.max(1, drain));
    }

    public void regenerateForTeams(List<Team> teams, long daysPassed) {
        if (daysPassed <= 0) {
            return;
        }

        for (Team team : teams) {
            for (Player player : team.getPlayerList()) {
                int dailyRecovery = (player.getAge() >= 33) ? BASE_DAILY_RECOVERY - 2 : BASE_DAILY_RECOVERY;
                player.regenerateStamina((int) (dailyRecovery * daysPassed));
            }
        }
    }
}

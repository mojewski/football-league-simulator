package com.github.mojewski.footballleaguesimulator.model.team;

import com.github.mojewski.footballleaguesimulator.model.player.Player;
import com.github.mojewski.footballleaguesimulator.model.player.PlayerAttributes;
import com.github.mojewski.footballleaguesimulator.model.player.PlayerBuilder;
import com.github.mojewski.footballleaguesimulator.model.player.Position;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TeamTest {

    @Test
    void shouldCalculateTeamRatingCorrectly() {
        Team team = new Team("FC Test", 1_000, 50, 4, Formation.F_3_5_2);

        Player gk = new PlayerBuilder()
                .setGoalkeeperAttributes(80, 80, 70, 60, 75, 85)
                .build();
        team.addPlayer(gk);

        for (int i = 0; i < 3; i++) {
            Player p = new PlayerBuilder()
                    .setPosition(Position.FORWARD)
                    .setAttributes(new PlayerAttributes(90, 20, 50, 90, 90, 90, 99))
                    .build();
            team.addPlayer(p);
        }
        for (int i = 0; i < 6; i++) {
            Player p = new PlayerBuilder()
                    .setPosition(Position.MIDFIELDER)
                    .setAttributes(new PlayerAttributes(50, 20, 90, 90, 90, 90, 99))
                    .build();
            team.addPlayer(p);
        }
        for (int i = 0; i < 5; i++) {
            Player p = new PlayerBuilder()
                    .setPosition(Position.DEFENDER)
                    .setAttributes(new PlayerAttributes(20, 90, 50, 90, 50, 90, 99))
                    .build();
            team.addPlayer(p);
        }

        double attackRating = team.calculateTeamAttackRating();
        double midfieldRating = team.calculateTeamMidfieldRating();
        double defenseRating = team.calculateTeamDefenseRating();
        double overallRating = team.calculateTeamRating();

        assertAll(
                () -> assertTrue(attackRating > 0.0, "Attack rating should be positive"),
                () -> assertTrue(midfieldRating > 0.0, "Midfield rating should be positive"),
                () -> assertTrue(defenseRating > 0.0, "Defense rating should be positive"),
                () -> assertTrue(overallRating > 0.0, "Overall rating should be positive"),
                () -> assertEquals(team.calculateEffectiveTeamRating(), overallRating * team.getCurrentState().getMoraleModifier(), 0.01)
        );
    }
}
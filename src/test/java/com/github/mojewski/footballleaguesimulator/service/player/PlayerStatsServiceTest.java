package com.github.mojewski.footballleaguesimulator.service.player;

import com.github.mojewski.footballleaguesimulator.model.match.EventType;
import com.github.mojewski.footballleaguesimulator.model.match.Match;
import com.github.mojewski.footballleaguesimulator.model.match.MatchEvent;
import com.github.mojewski.footballleaguesimulator.model.match.MatchOutcome;
import com.github.mojewski.footballleaguesimulator.model.match.MatchStats;
import com.github.mojewski.footballleaguesimulator.model.player.Player;
import com.github.mojewski.footballleaguesimulator.model.player.PlayerStats;
import com.github.mojewski.footballleaguesimulator.model.player.Position;
import com.github.mojewski.footballleaguesimulator.model.team.Team;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlayerStatsServiceTest {

    @Mock
    private StaminaService staminaService;

    private PlayerStatsService service;

    @BeforeEach
    void setUp() {
        service = new PlayerStatsService(staminaService);
    }

    @Test
    void shouldUpdateGoalsAssistsCardsMinutesCleanSheetAndRatings() {
        Team homeTeam = new Team("Home FC");
        Team awayTeam = new Team("Away FC");

        Player gk = createPlayer("GK Home", Position.GOALKEEPER);
        Player def = createPlayer("DEF Home", Position.DEFENDER);
        Player fwd = createPlayer("FWD Home", Position.FORWARD);
        Player subIn = createPlayer("SUB Home", Position.MIDFIELDER);

        Player awayFwd = createPlayer("FWD Away", Position.FORWARD);
        Player awayMid = createPlayer("MID Away", Position.MIDFIELDER);

        Match match = mock(Match.class);
        when(match.getHomeStartingEleven()).thenReturn(List.of(gk, def, fwd));
        when(match.getAwayStartingEleven()).thenReturn(List.of(awayFwd, awayMid));

        MatchOutcome outcome = mock(MatchOutcome.class);
        lenient().when(outcome.getHomeGoals()).thenReturn(2);
        when(outcome.getAwayGoals()).thenReturn(0);

        MatchEvent goalEvent = new MatchEvent(30, EventType.GOAL, homeTeam, fwd, def, true);
        MatchEvent yellowEvent = new MatchEvent(55, EventType.YELLOW_CARD, awayTeam, awayMid, null, false);
        MatchEvent subEvent = new MatchEvent(70, EventType.SUBSTITUTION, homeTeam, def, subIn, true);

        MatchStats stats = new MatchStats(outcome, List.of(goalEvent, yellowEvent, subEvent));
        stats.addPlayerRating(gk, 7.5);
        stats.addPlayerRating(def, 7.0);
        stats.addPlayerRating(fwd, 8.5);
        stats.addPlayerRating(subIn, 6.8);
        stats.addPlayerRating(awayFwd, 5.9);
        stats.addPlayerRating(awayMid, 5.5);

        service.updateAfterMatch(match, stats);

        assertEquals(1, fwd.getStats().getGoals());
        assertEquals(1, def.getStats().getAssists());
        assertEquals(1, awayMid.getStats().getYellowCards());

        assertEquals(1, gk.getStats().getCleanSheets());
        assertEquals(1, def.getStats().getCleanSheets());
        assertEquals(0, fwd.getStats().getCleanSheets());

        assertEquals(90, gk.getStats().getMinutesPlayed());
        assertEquals(70, def.getStats().getMinutesPlayed());
        assertEquals(20, subIn.getStats().getMinutesPlayed());
        assertEquals(1, subIn.getStats().getMatchesPlayed());

        assertEquals(8.5, fwd.getStats().getAverageRating(), 0.01);
        assertEquals(6.8, subIn.getStats().getAverageRating(), 0.01);

        verify(staminaService).applyMatchFatigue(gk, 90);
        verify(staminaService).applyMatchFatigue(def, 70);
        verify(staminaService).applyMatchFatigue(subIn, 20);
    }

    @Test
    void shouldNotFailWhenEventHasNullPrimaryPlayer() {
        Team homeTeam = new Team("Home FC");

        Match match = mock(Match.class);
        when(match.getHomeStartingEleven()).thenReturn(List.of());
        when(match.getAwayStartingEleven()).thenReturn(List.of());

        MatchOutcome outcome = mock(MatchOutcome.class);
        MatchEvent walkoverEvent = new MatchEvent(90, EventType.HOME_WALKOVER, homeTeam, null, null, true);
        MatchStats stats = new MatchStats(outcome, List.of(walkoverEvent));

        assertDoesNotThrow(() -> service.updateAfterMatch(match, stats));
    }

    private Player createPlayer(String name, Position position) {
        Player player = mock(Player.class);
        PlayerStats stats = new PlayerStats();
        lenient().when(player.getName()).thenReturn(name);
        lenient().when(player.getPosition()).thenReturn(position);
        when(player.getStats()).thenReturn(stats);
        return player;
    }
}
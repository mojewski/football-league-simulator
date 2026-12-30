package com.github.mojewski.footballleaguesimulator.service.match;

import com.github.mojewski.footballleaguesimulator.model.match.EventType;
import com.github.mojewski.footballleaguesimulator.model.match.MatchEvent;
import com.github.mojewski.footballleaguesimulator.model.player.Player;
import com.github.mojewski.footballleaguesimulator.model.team.MatchLineup;
import com.github.mojewski.footballleaguesimulator.model.team.Team;
import com.github.mojewski.footballleaguesimulator.service.match.event.MatchEventGenerator;
import com.github.mojewski.footballleaguesimulator.service.utils.RandomNumberGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchSimulatorTest {

    @Mock
    private MatchEventGenerator eventGenerator;
    @Mock
    private MatchStatsGenerator statsGenerator;
    @Mock
    private MatchRatingGenerator ratingGenerator;
    @Mock
    private RandomNumberGenerator random;

    @InjectMocks
    private MatchSimulator matchSimulator;

    private Team homeTeam;
    private Team awayTeam;
    private Player homeStarter1;
    private Player homeBench1;

    @BeforeEach
    void setUp() {
        homeTeam = mock(Team.class);
        awayTeam = mock(Team.class);

        MatchLineup homeLineup = mock(MatchLineup.class);
        MatchLineup awayLineup = mock(MatchLineup.class);

        List<Player> homeStarters = IntStream.range(0, 11)
                .mapToObj(i -> mock(Player.class))
                .toList();
        List<Player> awayStarters = IntStream.range(0, 11)
                .mapToObj(i -> mock(Player.class))
                .toList();

        homeStarter1 = homeStarters.getFirst();
        homeBench1 = mock(Player.class);

        lenient().when(homeTeam.getActiveLineup()).thenReturn(homeLineup);
        lenient().when(homeLineup.getStartingEleven()).thenReturn(homeStarters);
        lenient().when(homeLineup.getBench()).thenReturn(List.of(homeBench1));

        lenient().when(awayTeam.getActiveLineup()).thenReturn(awayLineup);
        lenient().when(awayLineup.getStartingEleven()).thenReturn(awayStarters);
        lenient().when(awayLineup.getBench()).thenReturn(List.of());
    }

    @Test
    void shouldRemovePlayerFromActiveAfterRedCard() {
        MatchEvent redCard = new MatchEvent(30, EventType.RED_CARD, homeTeam, homeStarter1, null, true);
        List<MatchEvent> events = List.of(redCard);

        List<Player> activeBefore = matchSimulator.getActivePlayersForMinute(25, homeTeam, List.of(homeStarter1), events);
        List<Player> activeAfter = matchSimulator.getActivePlayersForMinute(35, homeTeam, List.of(homeStarter1), events);

        assertThat(activeBefore).contains(homeStarter1);
        assertThat(activeAfter).doesNotContain(homeStarter1);
    }

    @Test
    void shouldReplacePlayersAfterSubstitution() {
        MatchEvent sub = new MatchEvent(60, EventType.SUBSTITUTION, homeTeam, homeStarter1, homeBench1, true);
        List<MatchEvent> events = List.of(sub);

        List<Player> activeAfter = matchSimulator.getActivePlayersForMinute(65, homeTeam, List.of(homeStarter1), events);

        assertThat(activeAfter).contains(homeBench1);
        assertThat(activeAfter).doesNotContain(homeStarter1);
    }

    @Test
    void newPlayerShouldBeActiveAfterSubstitution() {
        MatchEvent sub = new MatchEvent(60, EventType.SUBSTITUTION, homeTeam, homeStarter1, homeBench1, true);

        List<Player> activePlayers = matchSimulator.getActivePlayersForMinute(70, homeTeam, List.of(homeStarter1), List.of(sub));

        assertThat(activePlayers).contains(homeBench1);
    }

    @Test
    void shouldGenerateSubstitutionWhenPlayerIsInjured() {
        StoppageTime stoppage = new StoppageTime(1, 3);

        when(random.getRandomInt(0, 5)).thenReturn(0, 0);
        when(random.getRandomInt(1, 100)).thenReturn(1, 100, 1, 100);
        when(random.getRandomInt(3, 5)).thenReturn(0, 0);

        MatchEvent injuryEvent = new MatchEvent(40, EventType.INJURY, homeTeam, homeStarter1, null, true);
        MatchEvent subEvent = new MatchEvent(40, EventType.SUBSTITUTION, homeTeam, homeStarter1, homeBench1, true);

        when(eventGenerator.generateEventMinute(stoppage)).thenReturn(40);
        when(eventGenerator.generateInjuryEvent(eq(homeTeam), eq(40), eq(true), anyList()))
                .thenReturn(injuryEvent);
        when(eventGenerator.generateSubstitutionEvent(eq(homeTeam), eq(40), eq(true), anyList(), anyList()))
                .thenReturn(subEvent);

        List<MatchEvent> events = matchSimulator.simulateMatchEvents(0, 0, homeTeam, awayTeam, stoppage);

        assertThat(events).contains(injuryEvent, subEvent);
    }
}
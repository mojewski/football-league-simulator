package com.github.mojewski.footballleaguesimulator.model.simulation;

import com.github.mojewski.footballleaguesimulator.model.league.League;

import java.util.ArrayList;
import java.util.List;

public class Simulation {

    private final SimulationStats simulationStats = new SimulationStats();

    public List<League> leagues = new ArrayList<>();

    public List<League> getLeagues() { return leagues; }

    public SimulationStats getSimulationStats() {
        return simulationStats;
    }
}

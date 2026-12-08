package edu.usc.cis2103.poker;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PlayerRegistry<T extends Player> {
    private final List<T> players = new ArrayList<>();

    public void add(T player) {
        if (player == null) throw new IllegalArgumentException("Player cannot be null.");
        if (players.size() >= 8) throw new IllegalStateException("A Hold'em table supports at most 8 players.");
        if (players.stream().anyMatch(existing -> existing.getId().equals(player.getId()))) {
            throw new IllegalArgumentException("A player with that ID is already at the table.");
        }
        if (findByName(player.getName()).isPresent()) {
            throw new IllegalArgumentException("A player with that name is already at the table.");
        }
        players.add(player);
    }
    public Optional<T> findByName(String name) {
        return players.stream().filter(p -> p.getName().equalsIgnoreCase(name)).findFirst();
    }
    public List<T> getAll() { return List.copyOf(players); }
    void clearForChecks() { players.clear(); }
}

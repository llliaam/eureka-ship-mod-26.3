package org.valkyrienskies.mod.mixinducks.feature.teleport_reconnected_player_to_ship;

public interface ReconnectedPlayerDuck {

    /**
     * @return true if loading this player's data moved them to the ship they disconnected on
     */
    boolean vs$isReconnectedToShip();
}

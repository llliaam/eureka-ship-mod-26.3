package org.valkyrienskies.mod.mixinducks.feature.teleport_reconnected_player_to_ship;

public interface ReconnectedPlayerDuck {

    /**
     * @return true if loading this player's data moved them to the ship they disconnected on
     */
    boolean vs$isReconnectedToShip();

    /**
     * Called when the client of this player has loaded the world: sends it to its spot on the ship it reconnected to.
     */
    void vs$onClientLoaded();
}

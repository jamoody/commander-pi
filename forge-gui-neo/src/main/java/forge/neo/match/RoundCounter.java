package forge.neo.match;

import java.util.ArrayList;
import java.util.List;

import forge.game.GameView;
import forge.game.player.PlayerView;

/**
 * Tracks trips around the table using seat order, including when a seat is
 * eliminated. The player view flags extra turns, and local games also expose
 * the current direction.
 * A view first seen mid-game uses an estimate for earlier rounds.
 */
public final class RoundCounter {

    private final List<Integer> order = new ArrayList<>();
    private int lastTurn = -1;
    private int lastSeat = -1;
    private int round;

    /**
     * La ronda del turno que dice el {@code GameView}, o 0 si no se sabe.
     * Llamarlo con cada turno nuevo (o mas a menudo: el mismo turno no cuenta
     * dos veces).
     */
    public synchronized int round(final GameView gv) {
        if (gv == null || gv.getTurn() <= 0) {
            return 0;
        }
        final int turn = gv.getTurn();
        if (turn == lastTurn) {
            return round;
        }
        final PlayerView active = gv.getPlayerTurn();
        if (active == null) {
            return round;
        }
        if (turn < lastTurn) {
            order.clear();
            lastSeat = -1;
            lastTurn = -1;
        }
        if (order.isEmpty()) {
            start(gv, active);
        }
        final int seat = order.indexOf(active.getId());
        final var game = gv.getGame();
        final boolean extra = active.getIsExtraTurn();
        if (lastTurn < 0) {
            final int players = Math.max(1, order.size());
            round = (turn + players - 1) / players;
        } else if (!extra && seat >= 0 && lastSeat >= 0) {
            final boolean reverse = game != null && !game.getTurnOrder().isDefaultDirection();
            if (reverse ? seat >= lastSeat : seat <= lastSeat) {
                round++;
            }
        }
        lastTurn = turn;
        if (!extra && seat >= 0) {
            lastSeat = seat;
        }
        return round;
    }

    /**
     * El orden de juego, empezando por quien tiene el turno: los jugadores van
     * en {@code getPlayers()} en orden de asiento, y se juega en ese orden a
     * partir de quien empieza.
     */
    private void start(final GameView gv, final PlayerView active) {
        final List<PlayerView> seats = new ArrayList<>();
        if (gv.getPlayers() != null) {
            for (final PlayerView p : gv.getPlayers()) {
                seats.add(p);
            }
        }
        final int first = Math.max(0, seats.indexOf(active));
        for (int i = 0; i < seats.size(); i++) {
            order.add(seats.get((first + i) % seats.size()).getId());
        }
    }
}

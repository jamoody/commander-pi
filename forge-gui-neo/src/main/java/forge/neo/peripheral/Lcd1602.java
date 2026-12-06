package forge.neo.peripheral;

import forge.game.GameView;
import forge.game.phase.PhaseType;
import forge.game.player.PlayerView;
import forge.neo.match.PlayerName;
import java.text.Normalizer;
import javafx.animation.Animation;
import javafx.animation.PauseTransition;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.util.Duration;

/** Latest two-row character display state, published on the JavaFX thread. */
public final class Lcd1602 {
    public record Frame(String firstRow, String secondRow) {
        public Frame {
            firstRow = row(firstRow);
            secondRow = row(secondRow);
        }

        /** Two fixed-width ASCII lines, ready for a future display transport. */
        public String text() {
            return firstRow + "\n" + secondRow + "\n";
        }
    }

    private static final Frame READY = new Frame("Commander Pi", "Ready");
    private static final ReadOnlyObjectWrapper<Frame> CURRENT = new ReadOnlyObjectWrapper<>(READY);
    private static Frame status = READY;
    private static final PauseTransition DAMAGE_HOLD = new PauseTransition(Duration.seconds(3));
    static {
        DAMAGE_HOLD.setOnFinished(event -> publish(status));
    }

    private Lcd1602() { }

    public static ReadOnlyObjectProperty<Frame> frameProperty() {
        return CURRENT.getReadOnlyProperty();
    }

    public static Frame currentFrame() {
        return CURRENT.get();
    }

    public static void update(final GameView game, final PlayerView localPlayer) {
        final Frame next;
        if (game == null) {
            next = READY;
        } else if (game.isGameOver()) {
            next = new Frame("Game over", "");
        } else if (game.getPlayerTurn() == null || game.getTurn() <= 0) {
            next = new Frame("Commander Pi", "Starting game");
        } else {
            final PlayerView active = game.getPlayerTurn();
            final String name = active.equals(localPlayer) ? "You" : PlayerName.of(active);
            next = new Frame("Turn: " + name, phase(game.getPhase()));
        }
        status = next;
        if (game == null || game.isGameOver()) {
            DAMAGE_HOLD.stop();
        }
        if (DAMAGE_HOLD.getStatus() != Animation.Status.RUNNING) {
            publish(status);
        }
    }

    public static void ready() {
        DAMAGE_HOLD.stop();
        status = READY;
        publish(status);
    }

    public static void gameOver() {
        DAMAGE_HOLD.stop();
        status = new Frame("Game over", "");
        publish(status);
    }

    /** Latest actual damage event, held briefly while turn/phase updates continue. */
    public static void damage(final int amount, final String target) {
        if (amount <= 0) {
            return;
        }
        publish(new Frame("Dmg: " + amount, "To: " + (target == null ? "?" : target)));
        DAMAGE_HOLD.playFromStart();
    }

    private static void publish(final Frame next) {
        if (!next.equals(CURRENT.get())) {
            CURRENT.set(next);
        }
    }

    private static String phase(final PhaseType phase) {
        if (phase == null) {
            return "Waiting";
        }
        return switch (phase) {
            case UNTAP -> "Untap";
            case UPKEEP -> "Upkeep";
            case DRAW -> "Draw";
            case MAIN1 -> "Main 1";
            case COMBAT_BEGIN -> "Begin combat";
            case COMBAT_DECLARE_ATTACKERS -> "Attackers";
            case COMBAT_DECLARE_BLOCKERS -> "Blockers";
            case COMBAT_FIRST_STRIKE_DAMAGE -> "1st strike dmg";
            case COMBAT_DAMAGE -> "Combat damage";
            case COMBAT_END -> "End combat";
            case MAIN2 -> "Main 2";
            case END_OF_TURN -> "End step";
            case CLEANUP -> "Cleanup";
        };
    }

    private static String row(final String value) {
        final String plain = Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFKD)
                .replaceAll("\\p{M}+", "").replaceAll("\\s+", " ").trim();
        final StringBuilder result = new StringBuilder(16);
        plain.codePoints().limit(16).forEach(code -> result.append(code >= 32 && code <= 126 ? (char) code : '?'));
        while (result.length() < 16) {
            result.append(' ');
        }
        return result.toString();
    }
}

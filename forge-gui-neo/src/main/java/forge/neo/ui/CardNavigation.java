package forge.neo.ui;

import forge.neo.card.CardNode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.css.PseudoClass;
import javafx.scene.layout.Region;

/** Card focus driven by logical controller events, independent of the transport. */
public final class CardNavigation {
    public enum Input { ROTATE_LEFT, ROTATE_RIGHT, UP, DOWN, LEFT, RIGHT, SELECT }

    public record Area(String id, Region node, int column, int row, List<CardNode> cards) { }
    private record Position(int cardId, int index) { }

    private static final PseudoClass FOCUSED = PseudoClass.getPseudoClass("controller-focused");
    private static final PseudoClass AREA = PseudoClass.getPseudoClass("controller-area");
    private final Supplier<List<Area>> source;
    private final BooleanSupplier blocked;
    private final Consumer<CardNode> inspect;
    private final Consumer<CardNode> select;
    private final Map<String, Position> positions = new HashMap<>();
    private String areaId = "hand";
    private boolean active;
    private Region markedArea;
    private CardNode markedCard;
    private double previousViewOrder;

    public CardNavigation(final Supplier<List<Area>> source, final BooleanSupplier blocked,
                          final Consumer<CardNode> inspect, final Consumer<CardNode> select) {
        this.source = source;
        this.blocked = blocked;
        this.inspect = inspect;
        this.select = select;
    }

    /** Called on the JavaFX thread for each encoder detent or button press. */
    public boolean handle(final Input input) {
        if (blocked.getAsBoolean()) {
            return false;
        }
        final boolean hadFocus = active;
        active = true;
        final List<Area> areas = source.get();
        final Area current = current(areas);
        if (current == null) {
            return false;
        }
        final CardNode card = focused(current);
        switch (input) {
            case ROTATE_LEFT, ROTATE_RIGHT -> {
                final int count = current.cards().size();
                if (count > 0) {
                    final int step = input == Input.ROTATE_RIGHT ? 1 : -1;
                    final int index = hadFocus
                            ? Math.floorMod(current.cards().indexOf(card) + step, count)
                            : step > 0 ? 0 : count - 1;
                    remember(current, index);
                }
            }
            case SELECT -> {
                if (hadFocus && card != null) {
                    paint(current, card);
                    // Fire the existing pointer selection path, including grouped cards.
                    select.accept(card);
                    refresh();
                    return true;
                }
            }
            default -> {
                final Area next = adjacent(areas, current, input);
                if (next != null) {
                    areaId = next.id();
                }
            }
        }
        refresh();
        return true;
    }

    private Area current(final List<Area> areas) {
        if (areas.isEmpty()) {
            return null;
        }
        for (final Area area : areas) {
            if (area.id().equals(areaId)) {
                return area;
            }
        }
        areaId = areas.get(0).id();
        return areas.get(0);
    }

    private CardNode focused(final Area area) {
        if (area.cards().isEmpty()) {
            return null;
        }
        final Position saved = positions.get(area.id());
        int index = saved == null ? 0 : Math.min(saved.index(), area.cards().size() - 1);
        if (saved != null) {
            for (int i = 0; i < area.cards().size(); i++) {
                if (area.cards().get(i).getCard().getId() == saved.cardId()) {
                    index = i;
                    break;
                }
            }
        }
        remember(area, index);
        return area.cards().get(index);
    }

    private void remember(final Area area, final int index) {
        positions.put(area.id(), new Position(area.cards().get(index).getCard().getId(), index));
    }

    private static Area adjacent(final List<Area> areas, final Area current, final Input direction) {
        final int dx = direction == Input.LEFT ? -1 : direction == Input.RIGHT ? 1 : 0;
        final int dy = direction == Input.UP ? -1 : direction == Input.DOWN ? 1 : 0;
        Area best = null;
        int bestScore = Integer.MAX_VALUE;
        for (final Area candidate : areas) {
            final int x = candidate.column() - current.column();
            final int y = candidate.row() - current.row();
            final int forward = x * dx + y * dy;
            if (forward <= 0) {
                continue;
            }
            final int sideways = Math.abs(x * dy - y * dx);
            final int score = sideways * 10 + forward;
            if (score < bestScore) {
                best = candidate;
                bestScore = score;
            }
        }
        return best;
    }

    /** Rebind focus after the engine changes cards or rebuilds their nodes. */
    public void refresh() {
        if (!active) {
            return;
        }
        if (blocked.getAsBoolean()) {
            clearMarks();
            return;
        }
        final Area area = current(source.get());
        if (area != null) {
            paint(area, focused(area));
        }
    }

    private void paint(final Area area, final CardNode card) {
        final boolean changed = markedArea != area.node() || markedCard != card;
        if (changed) {
            clearMarks();
            markedArea = area.node();
            markedCard = card;
            previousViewOrder = card == null ? 0 : card.getViewOrder();
        }
        markedArea.pseudoClassStateChanged(AREA, true);
        if (card != null) {
            if (!changed && card.getViewOrder() != -100) {
                previousViewOrder = card.getViewOrder();
            }
            card.pseudoClassStateChanged(FOCUSED, true);
            card.setViewOrder(-100);
            if (changed) {
                inspect.accept(card);
            }
        }
    }

    public void suspend() {
        active = false;
        clearMarks();
    }

    public CardNode focusedCard() {
        return markedCard;
    }

    public void reset() {
        suspend();
        positions.clear();
        areaId = "hand";
    }

    private void clearMarks() {
        if (markedArea != null) {
            markedArea.pseudoClassStateChanged(AREA, false);
        }
        if (markedCard != null) {
            markedCard.pseudoClassStateChanged(FOCUSED, false);
            markedCard.setViewOrder(previousViewOrder);
        }
        markedArea = null;
        markedCard = null;
    }
}

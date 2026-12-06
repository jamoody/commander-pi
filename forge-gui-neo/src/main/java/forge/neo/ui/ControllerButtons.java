package forge.neo.ui;

import java.util.ArrayList;
import java.util.List;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;

/** Explicit dialog actions for controller shortcuts, independent of text and default focus. */
public final class ControllerButtons {
    private static final String ACCEPT = "neo.controller.accept";
    private static final String DECLINE = "neo.controller.decline";

    private ControllerButtons() { }

    public static void bind(final Button accept, final Button decline) {
        if (accept != null) { accept.getProperties().put(ACCEPT, true); }
        if (decline != null) { decline.getProperties().put(DECLINE, true); }
    }

    public static boolean fire(final Node content, final boolean accept) {
        final List<Button> buttons = new ArrayList<>();
        collect(content, buttons);
        final String role = accept ? ACCEPT : DECLINE;
        final List<Button> explicit = buttons.stream()
                .filter(button -> Boolean.TRUE.equals(button.getProperties().get(role))).toList();
        if (!explicit.isEmpty()) { return fireOne(explicit); }
        // Arbitrary choices are never guessed from default/highlighted styling.
        if (containsChoice(content)) { return false; }
        return fireOne(buttons.stream().filter(button -> accept
                ? button.isDefaultButton() || button.getStyleClass().contains("btn-primary")
                : button.isCancelButton()).toList());
    }

    private static boolean fireOne(final List<Button> buttons) {
        if (buttons.size() != 1 || buttons.get(0).isDisabled()) { return false; }
        buttons.get(0).fire();
        return true;
    }

    private static boolean containsChoice(final Node node) {
        if (node instanceof ConfirmDialog || node instanceof CardPromptDialog) { return true; }
        return node instanceof Parent parent
                && parent.getChildrenUnmodifiable().stream().anyMatch(ControllerButtons::containsChoice);
    }

    private static void collect(final Node node, final List<Button> buttons) {
        if (node == null || !node.isVisible()) { return; }
        if (node instanceof Button button) { buttons.add(button); }
        if (node instanceof Parent parent) {
            parent.getChildrenUnmodifiable().forEach(child -> collect(child, buttons));
        }
    }
}

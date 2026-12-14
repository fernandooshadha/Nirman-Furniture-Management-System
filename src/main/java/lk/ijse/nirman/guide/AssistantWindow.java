package lk.ijse.nirman.guide;

import java.net.URL;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.Effect;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.util.Duration;

import lk.ijse.nirman.util.SessionManager;
import lk.ijse.nirman.util.UserRole;
import lk.ijse.nirman.util.UserRole.Page;

/**
 * The assistant: a small floating card in the bottom-right corner of the application window.
 *
 * It is its own (borderless, owned) window, not part of any page, so it stays in place while the user
 * clicks around the system. It lights up the sidebar buttons it is talking about, and it closes itself
 * when the user logs out. Nothing in here can block the user: it never takes over the main window.
 */
final class AssistantWindow {

    private static final String CSS = "/lk/ijse/nirman/css/Assistant.css";
    private static final double CARD_WIDTH = 360;
    private static final double MARGIN = 18;

    /** Sidebar button for each page: the fx:id first, the visible text as a fallback. */
    private static final Map<Page, String[]> SIDEBAR = new EnumMap<>(Page.class);
    static {
        SIDEBAR.put(Page.HOME, new String[]{"homeMenu", "Dashboard"});
        SIDEBAR.put(Page.CATEGORY, new String[]{"categoryBtn", "Category"});
        SIDEBAR.put(Page.SUPPLIER, new String[]{"supplierBtn", "Supplier"});
        SIDEBAR.put(Page.FURNITURE, new String[]{"furnitureBtn", "Furniture"});
        SIDEBAR.put(Page.CUSTOMER, new String[]{"customerBtn", "Customer"});
        SIDEBAR.put(Page.PURCHASE, new String[]{"purchaseBtn", "Purchase"});
        SIDEBAR.put(Page.ORDER, new String[]{"orderBtn", "Order"});
        SIDEBAR.put(Page.PAYMENT, new String[]{"paymentBtn", "Payment"});
        SIDEBAR.put(Page.INVENTORY, new String[]{"inventoryBtn", "Inventory"});
        SIDEBAR.put(Page.REPORT, new String[]{"reportBtn", "Report"});
        SIDEBAR.put(Page.DELIVERY, new String[]{"deliveryBtn", "Delivery"});
        SIDEBAR.put(Page.EXPENSES, new String[]{"expensesBtn", "Expenses"});
        SIDEBAR.put(Page.SETTINGS, new String[]{"settingsBtn", "Settings"});
        SIDEBAR.put(Page.PROFILE, new String[]{"profileBtn", "Profile"});
    }

    private final Scene mainScene;
    private final Window owner;
    private final UserRole role;
    private final List<GuideStep> steps;
    private final Consumer<Boolean> onFinished;   // true = reached the end, false = skipped

    private final Stage stage = new Stage(StageStyle.TRANSPARENT);
    private final VBox card = new VBox();
    private final VBox bodyBox = new VBox(8);
    private final HBox footer = new HBox(8);
    private final Label stepTitle = new Label();
    private final Label message = new Label();
    private final Label progress = new Label();
    private final HBox dots = new HBox(5);
    private final TextField askField = new TextField();
    private final VBox answerBox = new VBox(6);
    private final Label answerLabel = new Label();
    private final Button backBtn = new Button("Back");
    private final Button nextBtn = new Button("Next");
    private final Button skipBtn = new Button("Skip tour");
    private final Button collapseBtn = new Button("\u2013");

    private int index;
    private boolean collapsed;
    private boolean closed;
    private boolean userMoved;
    private double dragOffsetX;
    private double dragOffsetY;

    private final List<Highlight> highlights = new ArrayList<>();
    private final InvalidationListener placer = o -> place();
    private final ChangeListener<Parent> rootListener = (o, oldRoot, newRoot) -> Platform.runLater(this::onPageChanged);

    AssistantWindow(Scene mainScene, UserRole role, List<GuideStep> steps, Consumer<Boolean> onFinished) {
        this.mainScene = mainScene;
        this.owner = mainScene.getWindow();
        this.role = role;
        this.steps = steps;
        this.onFinished = onFinished;
        build();
    }

    // ============================================================ build

    private void build() {
        // ---- header ----
        Circle disc = new Circle(17, Color.web("#F5E8D8"));
        Label initial = new Label("N");
        initial.getStyleClass().add("assistant-avatar-text");
        StackPane avatar = new StackPane(disc, initial);

        Label name = new Label("Nirman Assistant");
        name.getStyleClass().add("assistant-name");
        Label sub = new Label("Your guide to the system");
        sub.getStyleClass().add("assistant-sub");
        VBox titles = new VBox(1, name, sub);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        collapseBtn.getStyleClass().add("assistant-icon-btn");
        collapseBtn.setOnAction(e -> toggleCollapsed());
        Button closeBtn = new Button("\u2715");
        closeBtn.getStyleClass().add("assistant-icon-btn");
        closeBtn.setOnAction(e -> finish(false));

        HBox header = new HBox(10, avatar, titles, spacer, collapseBtn, closeBtn);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("assistant-header");
        header.setOnMousePressed(e -> {
            dragOffsetX = e.getScreenX() - stage.getX();
            dragOffsetY = e.getScreenY() - stage.getY();
        });
        header.setOnMouseDragged(e -> {
            userMoved = true;
            stage.setX(e.getScreenX() - dragOffsetX);
            stage.setY(e.getScreenY() - dragOffsetY);
        });

        // ---- body ----
        stepTitle.getStyleClass().add("assistant-step-title");
        wrap(stepTitle);
        message.getStyleClass().add("assistant-message");
        wrap(message);
        progress.getStyleClass().add("assistant-progress");
        dots.setAlignment(Pos.CENTER_LEFT);
        HBox progressRow = new HBox(8, progress, dots);
        progressRow.setAlignment(Pos.CENTER_LEFT);

        askField.setPromptText("Ask me, e.g. how do I print a bill?");
        askField.getStyleClass().add("assistant-ask-field");
        askField.setOnAction(e -> ask());
        Button askBtn = new Button("Ask");
        askBtn.getStyleClass().add("assistant-btn-secondary");
        askBtn.setOnAction(e -> ask());
        HBox.setHgrow(askField, Priority.ALWAYS);
        HBox askRow = new HBox(8, askField, askBtn);
        askRow.setAlignment(Pos.CENTER_LEFT);

        answerLabel.getStyleClass().add("assistant-message");
        wrap(answerLabel);
        Button backToTour = new Button("Back to the tour");
        backToTour.getStyleClass().add("assistant-link");
        backToTour.setOnAction(e -> hideAnswer());
        answerBox.getChildren().addAll(answerLabel, backToTour);
        answerBox.getStyleClass().add("assistant-answer");
        setShown(answerBox, false);

        bodyBox.getStyleClass().add("assistant-body");
        bodyBox.getChildren().addAll(stepTitle, message, progressRow, askRow, answerBox);

        // ---- footer ----
        backBtn.getStyleClass().add("assistant-btn-secondary");
        backBtn.setOnAction(e -> go(index - 1));
        nextBtn.getStyleClass().add("assistant-btn-primary");
        nextBtn.setOnAction(e -> {
            if (index >= steps.size() - 1) {
                finish(true);
            } else {
                go(index + 1);
            }
        });
        skipBtn.getStyleClass().add("assistant-link");
        skipBtn.setOnAction(e -> finish(false));
        Region footerSpacer = new Region();
        HBox.setHgrow(footerSpacer, Priority.ALWAYS);
        footer.getChildren().addAll(skipBtn, footerSpacer, backBtn, nextBtn);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.getStyleClass().add("assistant-footer");

        // ---- card + window ----
        card.getStyleClass().add("assistant-card");
        card.setPrefWidth(CARD_WIDTH);
        card.setMinWidth(CARD_WIDTH);
        card.setMaxWidth(CARD_WIDTH);
        card.getChildren().addAll(header, bodyBox, footer);
        card.setEffect(new DropShadow(BlurType.GAUSSIAN, Color.rgb(0, 0, 0, 0.35), 18, 0.1, 0, 4));

        StackPane wrapper = new StackPane(card);
        wrapper.getStyleClass().add("assistant-wrap");
        wrapper.setPadding(new Insets(14));

        Scene scene = new Scene(wrapper);
        scene.setFill(Color.TRANSPARENT);
        URL css = AssistantWindow.class.getResource(CSS);
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }

        stage.initOwner(owner);
        stage.initModality(Modality.NONE);
        stage.setTitle("Nirman Assistant");
        stage.setScene(scene);
    }

    private static void wrap(Label label) {
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setMinHeight(Region.USE_PREF_SIZE);   // otherwise long text is cut off with "..."
    }

    private static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    // ============================================================ show / close

    void show() {
        owner.xProperty().addListener(placer);
        owner.yProperty().addListener(placer);
        owner.widthProperty().addListener(placer);
        owner.heightProperty().addListener(placer);
        stage.widthProperty().addListener(placer);
        stage.heightProperty().addListener(placer);
        mainScene.rootProperty().addListener(rootListener);

        go(0);
        stage.show();
        Platform.runLater(this::place);
    }

    void close() {
        if (closed) {
            return;
        }
        closed = true;
        clearHighlights();
        owner.xProperty().removeListener(placer);
        owner.yProperty().removeListener(placer);
        owner.widthProperty().removeListener(placer);
        owner.heightProperty().removeListener(placer);
        stage.widthProperty().removeListener(placer);
        stage.heightProperty().removeListener(placer);
        mainScene.rootProperty().removeListener(rootListener);
        stage.close();
    }

    private void finish(boolean completed) {
        close();
        if (onFinished != null) {
            onFinished.accept(completed);
        }
    }

    /** Keeps the card in the bottom-right corner of the main window (until the user drags it elsewhere). */
    private void place() {
        if (closed || userMoved) {
            return;
        }
        double w = stage.getWidth();
        double h = stage.getHeight();
        if (Double.isNaN(w) || Double.isNaN(h) || w <= 0 || h <= 0) {
            return;
        }
        stage.setX(owner.getX() + owner.getWidth() - w - MARGIN);
        stage.setY(owner.getY() + owner.getHeight() - h - MARGIN - 8);
    }

    /** The user clicked to another page (the scene root was swapped), or logged out. */
    private void onPageChanged() {
        if (closed) {
            return;
        }
        if (!SessionManager.isLoggedIn()) {
            close();            // logged out: the guide belongs to that session
            return;
        }
        applyHighlight(steps.get(index), 0);
    }

    // ============================================================ steps

    private void go(int target) {
        if (target < 0 || target >= steps.size()) {
            return;
        }
        index = target;
        GuideStep step = steps.get(index);
        boolean last = index == steps.size() - 1;

        stepTitle.setText(step.getTitle());
        message.setText(step.getMessage());
        progress.setText("Step " + (index + 1) + " of " + steps.size());
        dots.getChildren().clear();
        for (int i = 0; i < steps.size(); i++) {
            dots.getChildren().add(new Circle(3, Color.web(i == index ? "#5A3A24" : "#E0D0BC")));
        }
        backBtn.setDisable(index == 0);
        nextBtn.setText(last ? "Finish" : "Next");
        setShown(skipBtn, !last);
        hideAnswer();

        FadeTransition fade = new FadeTransition(Duration.millis(220), bodyBox);
        fade.setFromValue(0.2);
        fade.setToValue(1);
        fade.play();

        applyHighlight(step, 0);
        refit();
    }

    private void refit() {
        Platform.runLater(() -> {
            if (!closed) {
                stage.sizeToScene();
                place();
            }
        });
    }

    // ============================================================ collapse / ask

    private void toggleCollapsed() {
        collapsed = !collapsed;
        setShown(bodyBox, !collapsed);
        setShown(footer, !collapsed);
        collapseBtn.setText(collapsed ? "+" : "\u2013");
        if (collapsed) {
            card.getStyleClass().add("assistant-collapsed");
        } else {
            card.getStyleClass().remove("assistant-collapsed");
        }
        refit();
    }

    private void ask() {
        String question = askField.getText() == null ? "" : askField.getText().trim();
        if (question.isEmpty()) {
            return;
        }
        answerLabel.setText(GuideContent.answer(role, question));
        setShown(answerBox, true);
        askField.clear();
        refit();
    }

    private void hideAnswer() {
        setShown(answerBox, false);
        refit();
    }

    // ============================================================ sidebar highlight

    private static final class Highlight {
        final Node node;
        final Effect previous;
        final Timeline pulse;

        Highlight(Node node, Effect previous, Timeline pulse) {
            this.node = node;
            this.previous = previous;
            this.pulse = pulse;
        }
    }

    /**
     * Lights up the sidebar buttons of this step with a pulsing glow. A page that has only just been
     * shown may not be fully built yet, so a few short retries are made before giving up quietly.
     */
    private void applyHighlight(GuideStep step, int attempt) {
        clearHighlights();
        Parent root = mainScene.getRoot();
        if (root == null || step.getHighlights().isEmpty()) {
            return;
        }
        root.applyCss();

        boolean allFound = true;
        for (Page page : step.getHighlights()) {
            Node button = findSidebarButton(root, page);
            if (button == null) {
                allFound = false;
                continue;
            }
            Effect previous = button.getEffect();
            DropShadow glow = new DropShadow(BlurType.GAUSSIAN, Color.web("#FFC857"), 8.0, 0.65, 0, 0);
            button.setEffect(glow);
            Timeline pulse = new Timeline(
                    new KeyFrame(Duration.ZERO, new KeyValue(glow.radiusProperty(), 6.0)),
                    new KeyFrame(Duration.millis(700), new KeyValue(glow.radiusProperty(), 20.0)));
            pulse.setAutoReverse(true);
            pulse.setCycleCount(Animation.INDEFINITE);
            pulse.play();
            highlights.add(new Highlight(button, previous, pulse));
        }

        if (!allFound && attempt < 5) {
            final int next = attempt + 1;
            PauseTransition wait = new PauseTransition(Duration.millis(150));
            wait.setOnFinished(e -> {
                if (!closed && steps.get(index) == step) {
                    applyHighlight(step, next);
                }
            });
            wait.play();
        }
    }

    private Node findSidebarButton(Parent root, Page page) {
        String[] keys = SIDEBAR.get(page);
        if (keys == null) {
            return null;
        }
        Node byId = root.lookup("#" + keys[0]);
        if (byId != null && byId.isVisible()) {
            return byId;
        }
        for (Node n : root.lookupAll(".sidebar-btn")) {
            if (n instanceof Button && n.isVisible() && keys[1].equalsIgnoreCase(((Button) n).getText())) {
                return n;
            }
        }
        return null;
    }

    private void clearHighlights() {
        for (Highlight h : highlights) {
            h.pulse.stop();
            h.node.setEffect(h.previous);
        }
        highlights.clear();
    }
}

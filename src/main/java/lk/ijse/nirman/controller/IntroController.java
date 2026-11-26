package lk.ijse.nirman.controller;

import java.net.URL;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

public class IntroController {

    private static final String VIDEO_PATH = "/lk/ijse/nirman/videos/showroom.mp4";
    private static final String MENU_FXML = "/lk/ijse/nirman/view/MainMenu.fxml";

    @FXML private StackPane root;
    @FXML private MediaView mediaView;
    @FXML private VBox content;
    @FXML private ImageView logoImage;
    @FXML private Region accentLine;
    @FXML private Label eyebrowLabel;
    @FXML private Label heroTitle;
    @FXML private Label sloganLabel;
    @FXML private Button continueBtn;
    @FXML private Label footerLabel;

    private MediaPlayer player;
    private double videoWidth = 1920;
    private double videoHeight = 1080;
    private boolean leaving = false;

    @FXML
    public void initialize() {

        // Keep the oversized video from spilling outside the window
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(root.widthProperty());
        clip.heightProperty().bind(root.heightProperty());
        root.setClip(clip);

        root.widthProperty().addListener((obs, oldV, newV) -> fitVideo());
        root.heightProperty().addListener((obs, oldV, newV) -> fitVideo());

        setupVideo();
        playEntranceAnimation();
    }

    // ---------- Video ----------

    private void setupVideo() {
        try {
            URL url = getClass().getResource(VIDEO_PATH);

            if (url == null) {
                throw new IllegalStateException("Video not found: " + VIDEO_PATH);
            }

            Media media = new Media(url.toExternalForm());
            player = new MediaPlayer(media);

            player.setCycleCount(MediaPlayer.INDEFINITE);
            player.setMute(true);
            player.setAutoPlay(true);

            player.setOnReady(() -> {
                videoWidth = media.getWidth();
                videoHeight = media.getHeight();
                fitVideo();
            });

            player.setOnError(() -> useFallbackBackground(player.getError()));
            media.setOnError(() -> useFallbackBackground(media.getError()));

            mediaView.setMediaPlayer(player);
            fitVideo();

            // Slow cinematic zoom
            ScaleTransition zoom = new ScaleTransition(Duration.seconds(18), mediaView);
            zoom.setFromX(1.0);
            zoom.setFromY(1.0);
            zoom.setToX(1.07);
            zoom.setToY(1.07);
            zoom.setAutoReverse(true);
            zoom.setCycleCount(Animation.INDEFINITE);
            zoom.play();

        } catch (Exception e) {
            useFallbackBackground(e);
        }
    }

    // "Cover" behaviour: fill the window and crop the extra edges
    private void fitVideo() {
        double w = root.getWidth();
        double h = root.getHeight();

        if (w <= 0 || h <= 0) {
            return;
        }

        if (w / h > videoWidth / videoHeight) {
            mediaView.setFitWidth(w);
            mediaView.setFitHeight(0);
        } else {
            mediaView.setFitHeight(h);
            mediaView.setFitWidth(0);
        }
    }

    // If the video cannot play, show the static showroom photo instead
    private void useFallbackBackground(Throwable error) {
        System.err.println("Intro video unavailable: " + error);
        mediaView.setVisible(false);

        if (!root.getStyleClass().contains("intro-fallback")) {
            root.getStyleClass().add("intro-fallback");
        }
    }

    private void stopVideo() {
        if (player != null) {
            player.stop();
            player.dispose();
            player = null;
        }
        mediaView.setMediaPlayer(null);
    }

    // ---------- Animations ----------

    private void playEntranceAnimation() {
        Node[] items = {logoImage, accentLine, eyebrowLabel, heroTitle,
                sloganLabel, continueBtn, footerLabel};

        ParallelTransition all = new ParallelTransition();

        for (int i = 0; i < items.length; i++) {
            Node node = items[i];
            node.setOpacity(0);
            node.setTranslateY(26);

            Duration delay = Duration.millis(350 + i * 200L);

            FadeTransition fade = new FadeTransition(Duration.millis(700), node);
            fade.setToValue(1);
            fade.setDelay(delay);

            TranslateTransition slide = new TranslateTransition(Duration.millis(700), node);
            slide.setToY(0);
            slide.setDelay(delay);

            all.getChildren().addAll(fade, slide);
        }

        all.play();
    }

    // ---------- Navigation ----------

    @FXML
    private void handleContinue(ActionEvent event) {
        if (leaving) {
            return;
        }
        leaving = true;

        try {
            URL resource = getClass().getResource(MENU_FXML);

            if (resource == null) {
                throw new IllegalStateException("FXML file not found: " + MENU_FXML);
            }

            Parent menu = FXMLLoader.load(resource);
            Scene scene = root.getScene();

            FadeTransition fadeOut = new FadeTransition(Duration.millis(500), root);
            fadeOut.setToValue(0);

            fadeOut.setOnFinished(e -> {
                stopVideo();

                menu.setOpacity(0);
                scene.setRoot(menu);

                FadeTransition fadeIn = new FadeTransition(Duration.millis(500), menu);
                fadeIn.setToValue(1);
                fadeIn.play();
            });

            fadeOut.play();

        } catch (Exception e) {
            leaving = false;
            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Navigation Error");
            alert.setHeaderText("Cannot open the main menu");
            alert.setContentText(e.getClass().getSimpleName() + ": " + e.getMessage());
            alert.showAndWait();
        }
    }
}
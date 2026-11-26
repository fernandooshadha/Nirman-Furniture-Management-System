package lk.ijse.nirman.util;

import java.net.URL;

import javafx.animation.Animation;
import javafx.animation.ScaleTransition;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * Puts a muted, looping video behind the content of a StackPane.
 *
 * - The video fills the pane ("cover") and the extra edges are cropped.
 * - If the video cannot be played, the pane gets the "video-fallback" style
 *   class (a static photo defined in VideoPanel.css).
 * - The player is released automatically when the page is removed from the
 *   window, so no controller needs to stop it.
 */
public final class VideoBackground {

    public static final String DEFAULT_VIDEO = "/lk/ijse/nirman/videos/showroom.mp4";

    private final StackPane host;
    private final MediaView mediaView = new MediaView();

    private MediaPlayer player;
    private ScaleTransition zoom;

    private double videoWidth = 1920;
    private double videoHeight = 1080;
    private boolean disposed = false;

    private VideoBackground(StackPane host) {
        this.host = host;
    }

    public static VideoBackground install(StackPane host) {
        return install(host, DEFAULT_VIDEO);
    }

    public static VideoBackground install(StackPane host, String resourcePath) {
        VideoBackground background = new VideoBackground(host);
        background.start(resourcePath);
        return background;
    }

    private void start(String resourcePath) {

        mediaView.setPreserveRatio(true);
        mediaView.setMouseTransparent(true);

        // Unmanaged: the (large) video must never change the pane's layout size
        mediaView.setManaged(false);
        host.getChildren().add(0, mediaView);

        // Crop whatever sticks out of the pane
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(host.widthProperty());
        clip.heightProperty().bind(host.heightProperty());
        host.setClip(clip);

        host.widthProperty().addListener((obs, oldV, newV) -> fit());
        host.heightProperty().addListener((obs, oldV, newV) -> fit());

        watchLifecycle();

        try {
            URL url = getClass().getResource(resourcePath);

            if (url == null) {
                throw new IllegalStateException("Video not found: " + resourcePath);
            }

            Media media = new Media(url.toExternalForm());
            player = new MediaPlayer(media);

            player.setCycleCount(MediaPlayer.INDEFINITE);
            player.setMute(true);
            player.setAutoPlay(true);

            player.setOnReady(() -> {
                videoWidth = media.getWidth();
                videoHeight = media.getHeight();
                fit();
            });

            player.setOnError(() -> useFallback(player == null ? null : player.getError()));
            media.setOnError(() -> useFallback(media.getError()));

            mediaView.setMediaPlayer(player);
            fit();

            // Slow cinematic zoom
            zoom = new ScaleTransition(Duration.seconds(18), mediaView);
            zoom.setFromX(1.0);
            zoom.setFromY(1.0);
            zoom.setToX(1.07);
            zoom.setToY(1.07);
            zoom.setAutoReverse(true);
            zoom.setCycleCount(Animation.INDEFINITE);
            zoom.play();

        } catch (Exception e) {
            useFallback(e);
        }
    }

    // "Cover" fit: fill the pane, keep the ratio, centre, crop the rest
    private void fit() {
        double w = host.getWidth();
        double h = host.getHeight();

        if (w <= 0 || h <= 0) {
            return;
        }

        double videoRatio = videoWidth / videoHeight;
        double fitW;
        double fitH;

        if (w / h > videoRatio) {
            fitW = w;
            fitH = w / videoRatio;
        } else {
            fitH = h;
            fitW = h * videoRatio;
        }

        mediaView.setFitWidth(fitW);
        mediaView.setFitHeight(fitH);
        mediaView.setLayoutX((w - fitW) / 2);
        mediaView.setLayoutY((h - fitH) / 2);
    }

    private void useFallback(Throwable error) {
        System.err.println("Background video unavailable: " + error);
        mediaView.setVisible(false);

        if (!host.getStyleClass().contains("video-fallback")) {
            host.getStyleClass().add("video-fallback");
        }
    }

    // Release the video when the page leaves the window
    // (covers both scene.setRoot(...) and stage.setScene(...))
    private void watchLifecycle() {
        host.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                dispose();
            } else {
                watchWindow(newScene);
            }
        });

        if (host.getScene() != null) {
            watchWindow(host.getScene());
        }
    }

    private void watchWindow(Scene scene) {
        scene.windowProperty().addListener((obs, oldWindow, newWindow) -> {
            if (newWindow == null) {
                dispose();
            }
        });
    }

    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;

        if (zoom != null) {
            zoom.stop();
        }
        if (player != null) {
            player.stop();
            player.dispose();
            player = null;
        }
        mediaView.setMediaPlayer(null);
    }
}
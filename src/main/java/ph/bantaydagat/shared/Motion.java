package ph.bantaydagat.shared;

import java.util.List;
import java.util.function.LongFunction;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.beans.property.SimpleLongProperty;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.CubicCurveTo;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

// Reusable UI animations; pass -Dbantaydagat.motion=off to disable animations
public final class Motion {
    public static final Duration FAST = Duration.millis(150);
    public static final Duration NORMAL = Duration.millis(220);
    public static final Duration SLOW = Duration.millis(300);
    public static final Duration COUNT = Duration.millis(700);
    public static final Duration STAGGER = Duration.millis(60);
    public static final Interpolator EASE_OUT = Interpolator.SPLINE(0.16, 1, 0.3, 1);
    public static final Interpolator EASE_IN_OUT = Interpolator.SPLINE(0.65, 0, 0.35, 1);
    public static final double ENTER_OFFSET = 10;

    public static final boolean ENABLED = !"off".equalsIgnoreCase(System.getProperty("bantaydagat.motion"));

    private Motion() {}

    // Fades a node in while sliding it upward slightly
    public static void enter(Node node) {
        enter(node, Duration.ZERO);
    }

    public static void enter(Node node, Duration delay) {
        if (!ENABLED) {
            return;
        }
        node.setOpacity(0);
        node.setTranslateY(ENTER_OFFSET);
        FadeTransition fade = new FadeTransition(SLOW, node);
        fade.setToValue(1);
        TranslateTransition rise = new TranslateTransition(SLOW, node);
        rise.setToY(0);
        ParallelTransition both = new ParallelTransition(fade, rise);
        both.setInterpolator(EASE_OUT);
        both.setDelay(delay);
        both.play();
    }

    // Plays the entrance animation on a list of nodes one after another
    public static void stagger(List<? extends Node> nodes) {
        for (int i = 0; i < nodes.size(); i++) {
            enter(nodes.get(i), STAGGER.multiply(i));
        }
    }

    // Slightly lifts a card while hovered
    public static void hoverLift(Node node) {
        if (!ENABLED) {
            return;
        }
        TranslateTransition lift = new TranslateTransition(FAST, node);
        lift.setInterpolator(EASE_OUT);
        node.setOnMouseEntered(event -> {
            lift.stop();
            lift.setToY(-3);
            lift.playFromStart();
        });
        node.setOnMouseExited(event -> {
            lift.stop();
            lift.setToY(0);
            lift.playFromStart();
        });
    }

    // Scales a button down slightly while pressed
    public static void pressable(Node node) {
        if (!ENABLED) {
            return;
        }
        ScaleTransition scale = new ScaleTransition(FAST, node);
        scale.setInterpolator(EASE_OUT);
        node.pressedProperty().addListener((obs, was, pressed) -> {
            scale.stop();
            scale.setToX(pressed ? 0.97 : 1);
            scale.setToY(pressed ? 0.97 : 1);
            scale.playFromStart();
        });
    }

    // Shakes a node horizontally to signal invalid input
    public static void shake(Node node) {
        if (!ENABLED) {
            return;
        }
        Timeline shake = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(node.translateXProperty(), 0)),
                new KeyFrame(Duration.millis(60), new KeyValue(node.translateXProperty(), -8)),
                new KeyFrame(Duration.millis(120), new KeyValue(node.translateXProperty(), 7)),
                new KeyFrame(Duration.millis(180), new KeyValue(node.translateXProperty(), -5)),
                new KeyFrame(Duration.millis(240), new KeyValue(node.translateXProperty(), 3)),
                new KeyFrame(SLOW, new KeyValue(node.translateXProperty(), 0, EASE_OUT)));
        shake.play();
    }

    // Animates a numeric label smoothly from one value to another
    public static void countUp(Label label, long from, long to, LongFunction<String> format) {
        Timeline previous = (Timeline) label.getProperties().get("bd.countUp");
        if (previous != null) {
            previous.stop();
        }
        if (!ENABLED || from == to) {
            label.setText(format.apply(to));
            return;
        }
        SimpleLongProperty value = new SimpleLongProperty(from);
        value.addListener((obs, old, now) -> label.setText(format.apply(now.longValue())));
        label.setText(format.apply(from));
        Timeline timeline = new Timeline(new KeyFrame(COUNT, new KeyValue(value, to, EASE_OUT)));
        label.getProperties().put("bd.countUp", timeline);
        timeline.play();
    }

    // Creates three layered ocean waves that drift across the bottom of a container
    public static Pane waves() {
        Pane layer = new Pane();
        layer.setMinSize(0, 0);
        layer.setPrefSize(0, 0);
        layer.setMouseTransparent(true);
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(layer.widthProperty());
        clip.heightProperty().bind(layer.heightProperty());
        layer.setClip(clip);

        TranslateTransition[] drift = {
                wave(layer, "wave-back", 520, 150, 26, Duration.seconds(18), false),
                wave(layer, "wave-mid", 420, 110, 20, Duration.seconds(13), true),
                wave(layer, "wave-front", 340, 72, 14, Duration.seconds(9), false)
        };
        // Pause waves when detached from the scene
        layer.sceneProperty().addListener((obs, old, scene) -> {
            for (TranslateTransition t : drift) {
                if (scene != null && ENABLED) {
                    t.play();
                } else {
                    t.pause();
                }
            }
        });
        return layer;
    }

    // Builds one seamlessly looping wave band shifted by a single wavelength
    private static TranslateTransition wave(Pane layer, String styleClass, double wavelength,
                                            double height, double amplitude, Duration period, boolean reverse) {
        int count = 12;
        double depth = 400;
        Path path = new Path();
        path.getElements().add(new MoveTo(0, amplitude));
        for (int i = 0; i < count; i++) {
            double x = i * wavelength;
            double q = wavelength / 4;
            path.getElements().add(new CubicCurveTo(x + q, 0, x + q, 0, x + 2 * q, amplitude));
            path.getElements().add(new CubicCurveTo(x + 3 * q, 2 * amplitude, x + 3 * q, 2 * amplitude,
                    x + wavelength, amplitude));
        }
        path.getElements().addAll(new LineTo(count * wavelength, depth), new LineTo(0, depth), new ClosePath());
        path.getStyleClass().addAll("wave", styleClass);
        path.setManaged(false);
        path.layoutYProperty().bind(layer.heightProperty().subtract(height));
        layer.getChildren().add(path);

        TranslateTransition drift = new TranslateTransition(period, path);
        drift.setFromX(reverse ? -wavelength : 0);
        drift.setToX(reverse ? 0 : -wavelength);
        drift.setInterpolator(Interpolator.LINEAR);
        drift.setCycleCount(Animation.INDEFINITE);
        return drift;
    }
}

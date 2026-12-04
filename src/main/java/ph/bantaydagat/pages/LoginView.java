package ph.bantaydagat.pages;

import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;
import javafx.beans.property.BooleanProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import ph.bantaydagat.AuthService;
import ph.bantaydagat.CitizenUser;
import ph.bantaydagat.User;
import ph.bantaydagat.shared.Icons;
import ph.bantaydagat.shared.Motion;
import ph.bantaydagat.shared.ViewSupport;

// Split-screen login page with an animated ocean hero and sign-in/registration card
public final class LoginView extends HBox {
    private final TextField username = new TextField();
    private final PasswordField password = new PasswordField();
    private final VBox feedback = new VBox();
    private VBox card;

    public LoginView(AuthService auth, BooleanProperty darkMode, Consumer<User> signedIn, Runnable anonymous) {
        StackPane hero = createHero();
        card = createCard(auth, signedIn, anonymous);
        Motion.enter(card, Motion.STAGGER.multiply(2));

        Button theme = ViewSupport.themeToggle(darkMode);
        StackPane.setAlignment(theme, Pos.TOP_RIGHT);
        StackPane.setMargin(theme, new Insets(18, 22, 0, 0));

        StackPane formSide = new StackPane(card, theme);
        formSide.setPadding(new Insets(32));
        formSide.getStyleClass().add("page");
        HBox.setHgrow(hero, Priority.ALWAYS);
        HBox.setHgrow(formSide, Priority.ALWAYS);
        hero.setPrefWidth(520);
        formSide.setPrefWidth(520);
        getChildren().addAll(hero, formSide);
    }

    // Left hero panel with branding, feature highlights, and drifting waves
    private StackPane createHero() {
        StackPane mark = ViewSupport.styled(new StackPane(Icons.of(Icons.WAVE_EMBLEM, 28, "icon-brand")),
                "brand-mark");
        Label badge = ViewSupport.styled(new Label("MARINE WASTE REPORTING SYSTEM"), "hero-badge");
        HBox topRow = new HBox(12, mark, badge);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label title = ViewSupport.styled(new Label("BantayDagat"), "hero-title");
        Label text = ViewSupport.styled(new Label(
                "Report marine waste, coordinate coastal cleanups and keep our seas safe."), "hero-text");
        text.setWrapText(true);
        text.setMaxWidth(420);

        VBox points = new VBox(12,
                heroPoint("Report plastic, oil spills, fishing gear and more"),
                heroPoint("Attach photos or videos as verifiable evidence"),
                heroPoint("Track every incident from dispatch to resolution"));

        VBox copy = new VBox(18, topRow, title, text, points);
        copy.setAlignment(Pos.CENTER_LEFT);
        copy.setPadding(new Insets(52));
        Motion.stagger(List.of(topRow, title, text, points));
        StackPane hero = new StackPane(Motion.waves(), copy);
        hero.getStyleClass().add("login-hero");
        return hero;
    }

    private HBox heroPoint(String text) {
        StackPane check = ViewSupport.styled(new StackPane(Icons.of(Icons.CHECK, 12, "icon-brand")), "hero-check");
        Label label = ViewSupport.styled(new Label(text), "hero-point");
        label.setWrapText(true);
        HBox row = new HBox(12, check, label);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private VBox createCard(AuthService auth, Consumer<User> signedIn, Runnable anonymous) {
        username.setPromptText("Enter your username");
        password.setPromptText("Enter your password");
        VBox card = ViewSupport.card(
                ViewSupport.header("Welcome back", "Sign in to submit and track your reports."),
                ViewSupport.field("Username", username),
                ViewSupport.field("Password", password),
                createActions(auth, signedIn, anonymous),
                feedback,
                createDemoHint());
        card.getStyleClass().add("card-elevated");
        card.setSpacing(16);
        card.setPadding(new Insets(32));
        card.setMaxWidth(420);
        card.setMaxHeight(VBox.USE_PREF_SIZE);
        return card;
    }

    // Quick-fill buttons for the built-in demo accounts
    private VBox createDemoHint() {
        Label title = ViewSupport.styled(new Label("QUICK DEMO FILL"), "demo-hint-title");
        Button fillAdmin = demoChip("Admin", "admin", "change-admin-password");
        Button fillCitizen = demoChip("Citizen", "citizen", "change-citizen-password");
        HBox chips = new HBox(8, fillAdmin, fillCitizen);
        Label note = ViewSupport.styled(
                new Label("admin / change-admin-password  ·  citizen / change-citizen-password"), "muted");
        note.setWrapText(true);
        VBox box = ViewSupport.styled(new VBox(8, title, chips, note), "demo-hint");
        return box;
    }

    private Button demoChip(String label, String user, String pass) {
        Button chip = ViewSupport.styled(new Button(label), "demo-chip");
        chip.setOnAction(event -> {
            username.setText(user);
            password.setText(pass);
            feedback.getChildren().clear();
        });
        return chip;
    }

    private VBox createActions(AuthService auth, Consumer<User> signedIn, Runnable anonymous) {
        Button login = ViewSupport.primaryButton("Log in");
        Button register = new Button("Create citizen account");
        Button guest = ViewSupport.ghostButton("Report anonymously  →");
        login.setDefaultButton(true);
        login.setMaxWidth(Double.MAX_VALUE);
        register.setMaxWidth(Double.MAX_VALUE);
        guest.setMaxWidth(Double.MAX_VALUE);
        login.setOnAction(event -> logIn(auth, signedIn));
        register.setOnAction(event -> register(auth));
        guest.setOnAction(event -> anonymous.run());
        return new VBox(10, login, register, new Separator(), guest);
    }

    // Verifies credentials or shakes the card on failure
    private void logIn(AuthService auth, Consumer<User> signedIn) {
        String entered = password.getText();
        password.clear();
        auth.login(username.getText(), entered).ifPresentOrElse(signedIn, () -> {
            feedback.getChildren().setAll(ViewSupport.banner("danger", "Invalid username or password."));
            Motion.shake(card);
        });
    }

    private void register(AuthService auth) {
        try {
            CitizenUser user = auth.register(username.getText(), password.getText());
            username.setText(user.getUsername());
            password.clear();
            feedback.getChildren().setAll(ViewSupport.banner("success",
                    "Account created. Enter your password and log in."));
        } catch (IllegalArgumentException | IOException e) {
            feedback.getChildren().setAll(ViewSupport.banner("danger", e.getMessage()));
        }
    }
}

package ph.bantaydagat;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import ph.bantaydagat.pages.AdminView;
import ph.bantaydagat.pages.DashboardView;
import ph.bantaydagat.pages.HotlinesView;
import ph.bantaydagat.pages.LoginView;
import ph.bantaydagat.pages.MyReportsView;
import ph.bantaydagat.pages.ReportFormView;
import ph.bantaydagat.shared.Icons;
import ph.bantaydagat.shared.Motion;
import ph.bantaydagat.shared.ViewSupport;

// JavaFX entry point and main application shell
public final class Main extends Application {
    private final BorderPane root = new BorderPane();
    private final BooleanProperty darkMode = new SimpleBooleanProperty(false);
    private Label topBarTitle;
    private IncidentManager manager;
    private AuthService auth;

    private record NavItem(String label, String icon, Node view) {}

    // Loads saved data, wires theme toggling, and shows the login screen
    @Override
    public void start(Stage stage) {
        try {
            manager = new IncidentManager(Path.of("."));
            auth = new AuthService(manager);
        } catch (IOException e) {
            ViewSupport.error("Could not open BantayDagat's data: " + e.getMessage());
            Platform.exit();
            return;
        }
        darkMode.addListener((obs, old, dark) -> ViewSupport.applyTheme(root, dark));
        showLogin();
        showWindow(stage);
    }

    // Configures the main window and loads all CSS stylesheets in order
    private void showWindow(Stage stage) {
        stage.setTitle("BantayDagat: Marine Waste Reporting & Incident Management System");
        stage.setMinWidth(980);
        stage.setMinHeight(640);
        Scene scene = new Scene(root, 1220, 780);
        for (String sheet : new String[] {
                "styles/shared/tokens.css", "styles/shared/base.css", "styles/shared/shell.css",
                "styles/shared/reports.css", "styles/pages/login.css", "styles/pages/dashboard.css",
                "styles/pages/admin.css", "styles/pages/report-form.css", "styles/pages/my-reports.css",
                "styles/pages/hotlines.css"}) {
            scene.getStylesheets().add(Main.class.getResource(sheet).toExternalForm());
        }
        stage.setScene(scene);
        stage.show();
    }

    private void showLogin() {
        root.setTop(null);
        root.setLeft(null);
        root.setCenter(new LoginView(auth, darkMode, this::showSession, () -> showSession(null)));
    }

    // Builds the navigation items and shell layout based on the signed-in user's role
    private void showSession(User user) {
        List<NavItem> items = new ArrayList<>();
        String role;
        if (user == null) {
            role = "Guest";
            items.add(new NavItem("New report", Icons.REPORT_ADD, new ReportFormView(manager, null, () -> {})));
            items.add(hotlines());
        } else if (user.getPermissions().contains(User.MANAGE)) {
            role = "Administrator";
            addAdminItems(items);
        } else {
            role = "Citizen";
            addCitizenItems(items, user);
        }
        root.setTop(topBar(user, role));
        root.setLeft(sidebar(items, role));
    }

    private void addAdminItems(List<NavItem> items) {
        DashboardView dashboard = new DashboardView(manager);
        items.add(new NavItem("Dashboard", Icons.DASHBOARD, dashboard));
        items.add(new NavItem("Incident queue", Icons.QUEUE, new AdminView(manager, dashboard::refresh)));
        items.add(hotlines());
    }

    private void addCitizenItems(List<NavItem> items, User user) {
        MyReportsView history = new MyReportsView(manager, user.getId());
        if (user.getPermissions().contains(User.REPORT)) {
            items.add(new NavItem("New report", Icons.REPORT_ADD,
                    new ReportFormView(manager, user.getId(), history::refresh)));
        }
        if (user.getPermissions().contains(User.MY_REPORTS)) {
            items.add(new NavItem("My reports", Icons.HISTORY, history));
        }
        items.add(hotlines());
    }

    private NavItem hotlines() {
        return new NavItem("Hotlines", Icons.PHONE,
                new HotlinesView(new HotlinesDirectory(), getHostServices()::showDocument));
    }

    // Builds the top header bar with screen title, theme toggle, user badge, and sign-out
    private HBox topBar(User user, String role) {
        topBarTitle = ViewSupport.styled(new Label("BantayDagat"), "top-bar-title");
        Label subtitle = ViewSupport.styled(new Label("Marine Waste Reporting & Incident Management"),
                "top-bar-subtitle");
        VBox titleBox = new VBox(1, topBarTitle, subtitle);

        String who = user == null ? "Anonymous reporting" : user.getUsername() + "  ·  " + role;
        Label pill = ViewSupport.styled(new Label(who), "user-pill");
        Button theme = ViewSupport.themeToggle(darkMode);
        Button leave = ViewSupport.styled(new Button(user == null ? "Back to login" : "Sign out"), "btn-sm");
        leave.setGraphic(Icons.of(Icons.LOGOUT, 14, "icon-primary"));
        leave.setOnAction(event -> showLogin());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox bar = new HBox(10, titleBox, spacer, theme, pill, leave);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(12, 24, 12, 24));
        bar.getStyleClass().add("top-bar");
        return bar;
    }

    // Builds the left navigation sidebar and selects the first screen
    private VBox sidebar(List<NavItem> items, String role) {
        StackPane mark = ViewSupport.styled(new StackPane(Icons.of(Icons.WAVE_EMBLEM, 22, "icon-brand")),
                "brand-mark");
        Label brand = ViewSupport.styled(new Label("BantayDagat"), "brand");
        Label tagline = ViewSupport.styled(new Label("Guarding our seas"), "brand-tagline");
        HBox brandLockup = new HBox(10, mark, new VBox(1, brand, tagline));
        brandLockup.setAlignment(Pos.CENTER_LEFT);

        VBox nav = new VBox(4, brandLockup);
        VBox.setMargin(brandLockup, new Insets(0, 0, 24, 2));
        nav.getChildren().add(ViewSupport.styled(new Label(role.toUpperCase()), "nav-section"));
        ToggleGroup group = new ToggleGroup();
        for (NavItem item : items) {
            ToggleButton button = ViewSupport.styled(new ToggleButton(item.label()), "nav-button");
            button.setGraphic(Icons.of(item.icon(), 16, "icon-nav"));
            button.setMaxWidth(Double.MAX_VALUE);
            button.setToggleGroup(group);
            button.setOnAction(event -> showScreen(item.label(), item.view()));
            nav.getChildren().add(button);
        }
        // Prevent deselecting the active navigation button
        group.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) {
                old.setSelected(true);
            }
        });
        if (!group.getToggles().isEmpty()) {
            group.getToggles().get(0).setSelected(true);
            showScreen(items.get(0).label(), items.get(0).view());
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        VBox footer = ViewSupport.styled(
                new VBox(2, ViewSupport.styled(new Label("Ocean Design System · v1.0"), "sidebar-footer-text")),
                "sidebar-footer");
        nav.getChildren().addAll(spacer, footer);

        nav.setPadding(new Insets(22, 14, 18, 14));
        nav.setPrefWidth(232);
        nav.getStyleClass().add("sidebar");
        return nav;
    }

    // Switches the active view with a brief entrance animation
    private void showScreen(String title, Node view) {
        if (topBarTitle != null) {
            topBarTitle.setText(title);
        }
        if (root.getCenter() == view) {
            return;
        }
        root.setCenter(view);
        Motion.enter(view);
    }

    public static void main(String[] args) {
        launch(args);
    }
}

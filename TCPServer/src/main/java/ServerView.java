import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import javafx.application.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class ServerView extends Application {
    private ChatServer server;
    private final TextArea log = new TextArea();
    private final ListView<String> users = new ListView<>();
    private final Map<String, String> colors = new HashMap<>();

    public void start(Stage stage) {
        log.setEditable(false);
        users.setPrefWidth(150);
        users.setCellFactory(list -> new ListCell<>() {
            protected void updateItem(String name, boolean empty) {
                super.updateItem(name, empty);
                setText(empty ? null : name);
                setStyle(empty ? "" : "-fx-background-color: " + colors.get(name) + "; -fx-text-fill: #162329;");
            }
        });
        GridPane grid = new GridPane();
        grid.addRow(0, new Label("Server activity"), new Label("Connected users"));
        grid.addRow(1, log, users);
        GridPane.setHgrow(log, Priority.ALWAYS);
        GridPane.setVgrow(log, Priority.ALWAYS);
        Scene scene = new Scene(grid, 610, 320);
        scene.getStylesheets().add(getClass().getResource("/chat.css").toExternalForm());
        stage.setTitle("TCP Chat | Server");
        stage.setScene(scene);
        stage.show();
        try {
            server = new ChatServer(new ChatServer.Events() {
                public void log(String text) {
                    Platform.runLater(() -> log.appendText(text + System.lineSeparator()));
                }
                public void users(List<String> names) {
                    Platform.runLater(() -> {
                        colors.keySet().retainAll(names);
                        for (String name : names) colors.computeIfAbsent(name, key -> randomColor());
                        users.getItems().setAll(names);
                    });
                }
            });
            server.start(Endpoint.load(List.of()));
        } catch (Exception ex) { log.appendText("Startup failed: " + ex.getMessage()); }
    }

    private String randomColor() {
        var random = ThreadLocalRandom.current();
        return String.format("#%02x%02x%02x", random.nextInt(170, 246), random.nextInt(190, 246), random.nextInt(180, 246));
    }

    public void stop() throws Exception { if (server != null) server.close(); }
}

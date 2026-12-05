import java.io.IOException;
import java.util.concurrent.*;
import javafx.application.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;

public class ClientView extends Application {
    private final GridPane grid = new GridPane();
    private final TextArea history = new TextArea();
    private final TextArea message = new TextArea();
    private final Label status = new Label("Offline");
    private final Circle lamp = new Circle(6, Color.GRAY);
    private final Button send = new Button("SEND");
    private final Button leave = new Button("LEAVE");
    private final ExecutorService writer = Executors.newSingleThreadExecutor(Thread.ofVirtual().factory());
    private ChatClient client;
    private Stage stage;

    public void start(Stage window) {
        start(window, getParameters().getRaw());
    }

    void start(Stage window, java.util.List<String> arguments) {
        stage = window;
        TextField name = new TextField();
        name.setPromptText("Username (blank for read-only)");
        Button join = new Button("Join");
        Label feedback = new Label();
        grid.add(new Label("Join group chat"), 0, 0);
        grid.addRow(1, name, join);
        grid.add(feedback, 0, 2, 2, 1);
        join.setDefaultButton(true);
        join.setOnAction(e -> {
            String requested = name.getText().strip();
            join.setDisable(true);
            feedback.setText("Connecting...");
            ChatClient connection = new ChatClient();
            client = connection;
            Thread.startVirtualThread(() -> {
                try {
                    Endpoint endpoint = Endpoint.load(arguments);
                    String assigned = connection.connect(endpoint, requested);
                    Platform.runLater(() -> showChat(assigned, requested.isEmpty()));
                    connection.receive(line -> Platform.runLater(() -> append(line)));
                    Platform.runLater(() -> offline("Disconnected"));
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        feedback.setText(ex.getMessage());
                        join.setDisable(false);
                        if (history.getParent() != null) offline(ex.getMessage());
                    });
                } finally {
                    try { connection.close(); } catch (IOException ignored) { }
                }
            });
        });
        Scene scene = new Scene(grid, 500, 335);
        scene.getStylesheets().add(getClass().getResource("/chat.css").toExternalForm());
        stage.setScene(scene);
        stage.setTitle("TCP Chat | Sign in");
        stage.show();
    }

    private void showChat(String name, boolean readOnly) {
        grid.getChildren().clear();
        status.setText("Online");
        lamp.setFill(Color.SEAGREEN);
        history.setEditable(false);
        history.setWrapText(true);
        message.setPrefRowCount(1);
        message.setPromptText(readOnly ? "READ-ONLY MODE" : "Message or allUsers");
        message.setDisable(readOnly);
        send.setDisable(readOnly);
        grid.addRow(0, new HBox(8, lamp, status), new Label(name));
        grid.add(history, 0, 1, 3, 1);
        grid.addRow(2, message, send, leave);
        GridPane.setVgrow(history, Priority.ALWAYS);
        GridPane.setHgrow(message, Priority.ALWAYS);
        stage.setTitle("TCP Chat | " + name);
        if (readOnly) append("READ-ONLY MODE");
        send.setOnAction(e -> submit());
        message.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) { e.consume(); submit(); }
        });
        leave.setOnAction(e -> queue("bye"));
        message.requestFocus();
    }

    private void submit() {
        String line = message.getText().replaceAll("\\R+", " ").strip();
        if (line.isEmpty()) return;
        message.clear();
        queue(line);
    }

    private void queue(String line) {
        if (line.equalsIgnoreCase("bye") || line.equalsIgnoreCase("end")) {
            disableInput();
        }
        writer.execute(() -> {
            try { client.send(line); }
            catch (IOException ex) { Platform.runLater(() -> offline(ex.getMessage())); }
        });
    }

    private void append(String text) { history.appendText(text + System.lineSeparator()); }
    private void disableInput() {
        send.setDisable(true);
        message.setDisable(true);
        leave.setDisable(true);
    }
    private void offline(String reason) {
        disableInput();
        status.setText("Offline");
        lamp.setFill(Color.GRAY);
        append(reason);
    }
    public void stop() throws IOException {
        writer.shutdownNow();
        if (client != null) client.close();
    }
}

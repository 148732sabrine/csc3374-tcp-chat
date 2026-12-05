import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

// UTF-8 protocol: username first, then one command or chat message per line.
final class ChatServer implements AutoCloseable {
    interface Events {
        void log(String text);
        void users(List<String> names);
    }

    private final Events events;
    private final Map<String, Peer> users = new LinkedHashMap<>();
    private final Set<Socket> sockets = ConcurrentHashMap.newKeySet();
    private final ServerSocket listener = new ServerSocket();
    private int guestNumber;

    ChatServer(Events events) throws IOException { this.events = events; }

    void start(Endpoint endpoint) throws IOException {
        listener.bind(new InetSocketAddress(endpoint.host(), endpoint.port()));
        events.log("Server Started at " + listener.getLocalSocketAddress());
        events.log("Waiting for Client");
        Thread.startVirtualThread(this::acceptLoop);
    }

    private void acceptLoop() {
        try {
            while (!listener.isClosed()) {
                Socket socket = listener.accept();
                sockets.add(socket);
                if (listener.isClosed()) socket.close();
                Thread.startVirtualThread(() -> serve(socket));
            }
        } catch (IOException ex) {
            if (!listener.isClosed()) events.log("Accept failed: " + ex.getMessage());
        }
    }

    private record Peer(Socket socket, PrintWriter out) {
        synchronized void send(String line) {
            out.println(line);
            if (out.checkError()) {
                try { socket.close(); } catch (IOException ignored) { }
            }
        }
    }

    private synchronized String register(String requested, Peer peer) {
        String name = requested;
        if (name.isEmpty()) {
            do { name = "Guest-" + ++guestNumber; } while (users.containsKey(name));
        }
        if (users.containsKey(name)) {
            peer.send("ERROR Name already in use");
            return null;
        }
        peer.send("OK " + name);
        users.put(name, peer);
        events.log("Welcome " + name);
        events.users(List.copyOf(users.keySet()));
        return name;
    }

    private synchronized void remove(String name) {
        users.remove(name);
        events.log(name + " disconnected");
        events.users(List.copyOf(users.keySet()));
    }

    private synchronized String roster() {
        return "Active users: " + String.join(", ", users.keySet());
    }

    private synchronized List<Peer> recipients() { return List.copyOf(users.values()); }

    private void serve(Socket socket) {
        String name = null;
        try (socket;
             var input = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             var output = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8)) {
            var peer = new Peer(socket, output);
            String first = input.readLine();
            if (first == null) return;
            first = first.strip();
            name = register(first, peer);
            if (name == null) return;
            String line;
            while ((line = input.readLine()) != null) {
                line = line.strip();
                if (line.equalsIgnoreCase("end") || line.equalsIgnoreCase("bye")) break;
                if (line.equals("allUsers")) peer.send(roster());
                else if (first.isEmpty()) peer.send("READ-ONLY MODE");
                else if (!line.isEmpty()) {
                    String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
                    String message = "[" + time + "] " + name + ": " + line;
                    for (Peer recipient : recipients()) recipient.send(message);
                }
            }
        } catch (IOException ex) {
            if (!listener.isClosed()) events.log("Connection closed: " + ex.getMessage());
        } finally {
            if (name != null) remove(name);
            sockets.remove(socket);
        }
    }

    public void close() throws IOException {
        listener.close();
        for (Socket socket : sockets) socket.close();
    }
}

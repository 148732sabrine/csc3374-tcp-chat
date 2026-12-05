import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

final class ChatClient implements AutoCloseable {
    private final Socket socket = new Socket();
    private PrintWriter output;
    private BufferedReader input;

    String connect(Endpoint endpoint, String name) throws IOException {
        socket.connect(new InetSocketAddress(endpoint.host(), endpoint.port()), 5000);
        input = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        output = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
        send(name.strip());
        String reply = input.readLine();
        if (reply == null) throw new EOFException("Server closed the connection");
        if (!reply.startsWith("OK ")) throw new IOException(reply);
        return reply.substring(3);
    }

    void receive(Consumer<String> display) throws IOException {
        String line;
        while ((line = input.readLine()) != null) display.accept(line);
    }

    void send(String line) throws IOException {
        output.println(line);
        if (output.checkError()) throw new IOException("Could not send to server");
    }

    public void close() throws IOException { socket.close(); }
}

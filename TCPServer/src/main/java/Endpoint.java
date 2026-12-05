import java.io.*;
import java.nio.file.*;
import java.util.*;

record Endpoint(String host, int port) {
    static Endpoint load(List<String> args) throws IOException {
        Properties settings = new Properties();
        try (Reader input = Files.newBufferedReader(Path.of("chat.properties"))) {
            settings.load(input);
        }
        if (!args.isEmpty() && args.size() != 2)
            throw new IllegalArgumentException("Supply both host and port, or neither.");
        String host = args.isEmpty() ? settings.getProperty("host", "").strip() : args.get(0);
        int port = Integer.parseInt(args.isEmpty() ? settings.getProperty("port", "") : args.get(1));
        if (host.isBlank() || port < 1 || port > 65535)
            throw new IllegalArgumentException("Check the host and port.");
        return new Endpoint(host, port);
    }
}

# Multi-client TCP chat

Project 1 for CSC 3374, Advanced Distributed Programming Paradigms. Two independent Java applications share a group chat through a central TCP server. Each application has a JavaFX interface.

## Run the supplied applications

Install a 64-bit JDK 21 or newer. The supplied JARs include JavaFX for Windows x64. Open three terminals in the extracted `run` folder. Run one command per terminal.

```text
java -jar TCPServer.jar
java -jar TCPClient.jar localhost 3000
java -jar TCPClient.jar localhost 3000
```

Enter a different name in each client and choose **Join**. Send a message with **SEND** or Enter. The server adds the sender and local time, and every connected client receives one copy. Type `allUsers` to see the active roster in the requesting window. An empty name joins as a numbered guest who can read broadcasts. Type `bye` or `end`, use **LEAVE**, or close the window to disconnect. Guests can use **LEAVE**.

## Configure the endpoint

Each program reads `chat.properties` from the current working directory. The server binds the configured host and port. The client uses both values unless two command-line arguments override them. The supplied file uses 127.0.0.1 and port 3000 for a single-computer demo. For a LAN demo, use the server computer's LAN address in the server configuration and give that address to the clients. The clients must be able to reach that port.

## Build and run from source

Set `JAVA_HOME` to JDK 21 or newer and install Maven. From the root folder run:

```text
mvn -f TCPServer/pom.xml clean package
mvn -f TCPClient/pom.xml clean package
```

Each build produces a JAR named after the project under its own `target` directory. Maven resolves the JavaFX dependencies for the build platform. For macOS or Linux, rebuild on the target platform. To run in IntelliJ IDEA, open each project's `pom.xml` as a Maven project, choose a JDK 21+ project SDK, and launch the corresponding main class with the module folder as its working directory. The client accepts program arguments such as `localhost 3000`.

## How a message reaches the group

1. `ChatClient.connect` opens a TCP socket and sends one UTF-8 line containing the username. A blank line requests guest access. The server sends an acknowledgement before chat messages. A duplicate name receives an error.
2. `ChatServer.acceptLoop` accepts each socket and starts a virtual thread that reads that connection. A blocked reader never prevents the server from accepting the next client.
3. `ChatServer.serve` handles one line at a time. It answers `allUsers` on the requesting socket, checks guest permissions, and broadcasts ordinary messages to a snapshot of the connected peers. Writes to each peer are synchronized so simultaneous senders cannot interleave characters.
4. `ServerView` receives log and roster callbacks. `ClientView` receives message lines. Both views post updates to the JavaFX application thread with `Platform.runLater`. The models have no JavaFX imports. The interfaces use GridPane and an external stylesheet.
5. A disconnect command or end of stream ends the reader. The server removes that peer in a finally block, closes the socket, and refreshes the roster.

## Review material

The architecture folder contains the UML class and deployment diagrams and their editable PlantUML sources. The demo walks through the implementation, then shows the server and three JavaFX clients exchanging messages on loopback. The video uses captions. The local Git bundle includes the source history and README. To inspect the history, run `git clone source-history.bundle chat-history` and then `git -C chat-history log --oneline`.

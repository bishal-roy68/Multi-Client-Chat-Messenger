
# RoyChat | Installation and User Guide

**Version:** 2.0.0  
**Developer:** Bishal Roy

This guide explains how to install, configure, launch, and use the RoyChat multi-client desktop messaging application.

---

## 1. System Requirements

| Requirement | Specification |
|---|---|
| Java Development Kit | JDK 21 |
| Build Tool | Apache Maven 3.9+ recommended |
| JavaFX | 21.0.9 |
| Version Control | Git |
| Operating System | macOS, Windows, or Linux |
| Network | Local TCP connection |
| Server Port | 1234 |

RoyChat was developed and manually tested on macOS.

Windows and Linux are intended to be supported through Java and Maven, but have not been independently verified for this release.

An IDE is optional. IntelliJ IDEA is recommended for developers who want to explore or modify the source code.

---

## 2. Install Required Software

### Java Development Kit

Download and install JDK 21:

https://adoptium.net/

Select the appropriate installer for your operating system and processor architecture.

Verify the installation:

```bash
java -version
```

```bash
javac -version
```

Both commands should report Java 21.

### Apache Maven

Download Maven:

https://maven.apache.org/download.cgi

Verify the installation:

```bash
mvn -version
```

Ensure Maven is configured to use Java 21.

On macOS, Maven can also be installed through Homebrew:

```bash
brew install maven
```

### Git

Download Git:

https://git-scm.com/downloads

Verify the installation:

```bash
git --version
```

### JavaFX

A separate JavaFX SDK installation is not required.

Maven automatically downloads the JavaFX dependencies defined in the project's pom.xml file.

---

## 3. Download the Project

Open a terminal and clone the GitHub repository:

```bash
git clone https://github.com/bishal-roy68/Multi-Client-Chat-Messenger.git
```

Navigate to the project directory:

```bash
cd Multi-Client-Chat-Messenger
```

## 3. Download the Project

Open a terminal and clone the GitHub repository:

```bash
git clone https://github.com/bishal-roy68/Multi-Client-Chat-Messenger.git
```

Navigate to the project directory:

```bash
cd Multi-Client-Chat-Messenger
```

All remaining commands should be executed from the project root directory.

All remaining commands should be executed from the project root directory.

---

## 4. Build the Application

Compile the project using Maven:

```bash
mvn clean compile
```

Maven will download the required dependencies and compile the Java source files.

A successful compilation should display:

```text
BUILD SUCCESS
```

Compiled Java classes are generated inside:

```text
target/classes/
```

The initial build may take longer because Maven needs to download dependencies.

---

## 5. Start the Server

Open a terminal in the project directory and run:

```bash
java -cp target/classes server.ChatServer
```

The server listens on:

```text
Host: 127.0.0.1
Port: 1234
```

Keep this terminal running while using the application.

The server must be running before clients can successfully connect.

---

## 6. Launch the First Client

Open a second terminal in the same project directory.

Run:

```bash
mvn javafx:run
```

The RoyChat graphical interface will launch.

Enter a username when prompted.

Example:

```text
Bishal
```

After successful registration, the application will display:

- Connected server status.
- Current username.
- Online user count.
- General Chat conversation.
- Enabled message input.

---

## 7. Launch Additional Clients

Open another terminal in the project directory and run:

```bash
mvn javafx:run
```

Enter a different username.

Example:

```text
Alex
```

Repeat this process to launch additional independent client instances.

Example:

```text
Jordan
```

Each client connects to the same centralized TCP server.

Messages sent from one client are broadcast to other connected clients.

![Multi-Client Messaging](screenshots/multi-client-messaging.png)

---

## 8. Application Interface

### General Chat

General Chat is the shared public conversation available to all connected clients.

Incoming messages appear on the left side of the conversation, while outgoing messages appear on the right.

Messages include timestamps and sender information.

### Online Users

The sidebar displays:

- Connected usernames.
- Current online user count.
- User avatars.
- Online status indicators.
- Identification of the current user.

The online user list updates when clients join or leave.

### Connection Status

The bottom status bar displays the current server connection state.

The Reconnect button becomes available when the connection is lost.

---

## 9. Sending Messages

1. Select the message input field.
2. Enter a message.
3. Click Send or press Enter.

Messages are displayed locally and transmitted to the server for broadcasting.

The application prevents empty message submission and limits messages to 1,000 UTF-16 code units.

The character counter provides visual feedback as the input approaches the maximum length.

![Message Input Validation](screenshots/message-validation.png)

An outgoing message bubble indicates local submission, not confirmed delivery to another client.

---

## 10. Switching Themes

RoyChat provides two interface themes:

- Light Mode
- Dark Mode

Select the theme toggle button in the upper-right corner of the application to switch between themes.

The selected theme is stored locally using the Java Preferences API and restored when the application is launched again.

### Light Mode

![Light Mode](screenshots/light-mode.png)

### Dark Mode

![Dark Mode](screenshots/dark-mode.png)

---

## 11. Online Presence

When a new client connects, RoyChat updates the online user list and displays a system notification.

When a client disconnects, the server removes that client from the online user registry.

Duplicate usernames are automatically assigned unique numeric suffixes.

Example:

```text
Bishal
Bishal (2)
Bishal (3)
```

![Online Presence](screenshots/online-presence.png)

Usernames represent local session identities and are not authenticated accounts.

---

## 12. Reconnecting to the Server

If the server becomes unavailable, RoyChat detects the connection loss and updates the graphical interface.

During disconnection:

- Message input is disabled.
- The Send button is disabled.
- Online user information is cleared.
- A system notification is displayed.
- The Reconnect button becomes available.

To restore the connection:

1. Ensure the server is running.
2. Select Reconnect.
3. Wait for successful registration.
4. Verify the connected status.
5. Resume messaging.

![Connection Recovery](screenshots/connection-management.png)

Messages displayed before disconnection remain visible in the running client.

Messages sent by other users during the disconnected period are not automatically recovered.

---

## 13. Stop the Application

### Stop a Client

Close the RoyChat application window.

The client closes its network connection, and the server updates the online user registry.

### Stop the Server

Navigate to the terminal running ChatServer and press:

```text
Ctrl + C
```

Connected clients will detect the connection loss.

Restart the server using:

```bash
java -cp target/classes server.ChatServer
```

Existing client windows can reconnect using the Reconnect button.

---

## 14. Troubleshooting

### Java Command Not Found

Verify that JDK 21 is installed and that Java is available through your system PATH.

```bash
java -version
```

### Maven Command Not Found

Verify that Maven is installed and configured correctly.

```bash
mvn -version
```

### Unsupported Java Version

RoyChat requires Java 21.

Check both the Java runtime and the Java version used by Maven.

```bash
java -version
mvn -version
```

Update JAVA_HOME if Maven is using an incompatible JDK.

### Compilation Failure

Ensure the terminal is located in the project root directory containing pom.xml.

Run:

```bash
mvn clean compile
```

Review any reported compilation errors.

### Address Already in Use

Another application or RoyChat server instance may already be using port 1234.

On macOS or Linux, inspect the port using:

```bash
lsof -iTCP:1234 -sTCP:LISTEN
```

On Windows:

```powershell
netstat -ano | findstr :1234
```

Stop the existing server if it belongs to you, or resolve the port conflict before restarting RoyChat.

### Connection Failed

Verify that:

- ChatServer is running.
- The server started without errors.
- Port 1234 is available.
- The client and server are running on the same computer.

Select Reconnect after resolving the issue.

### JavaFX Launch Failure

Verify that Maven is using JDK 21 and that the required dependencies have downloaded successfully.

Run:

```bash
mvn clean compile
mvn javafx:run
```

### Client Cannot Connect from Another Computer

This is expected behavior.

RoyChat V2.0 binds the server to the local loopback interface and is intended for communication between client instances running on the same computer.

Remote network connections are not supported by the default configuration.

---

## 15. Quick Start Reference

Build the project:

```bash
mvn clean compile
```

Terminal 1 — Server:

```bash
java -cp target/classes server.ChatServer
```

Terminal 2 — Client A:

```bash
mvn javafx:run
```

Terminal 3 — Client B:

```bash
mvn javafx:run
```

Terminal 4 — Client C:

```bash
mvn javafx:run
```

Keep the server terminal running while using the clients.

---

## 16. Security and Usage Limitations

RoyChat V2.0 is intended for educational use, local development, and technical demonstrations.

The application does not currently provide:

- User authentication.
- Encrypted network communication.
- Persistent message storage.
- Private messaging.
- Guaranteed application-level message delivery.
- Automatic recovery of missed messages.

Messages are transmitted as plaintext over TCP.

Do not expose the server to public networks or use the application to exchange confidential information.

---

## Additional Documentation

- [Project README](../README.md)
- [System Architecture](ARCHITECTURE.md)

---

## Developer

**Bishal Roy**  
Computer and Information Science  
University of Michigan-Dearborn

GitHub: [bishal-roy68](https://github.com/bishal-roy68)

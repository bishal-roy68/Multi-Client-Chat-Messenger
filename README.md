
# RoyChat | Multi-Client Chat Messenger

![Version](https://img.shields.io/badge/Version-2.0.0-blue)
![Java](https://img.shields.io/badge/Java-21-orange)
![JavaFX](https://img.shields.io/badge/JavaFX-21.0.9-blue)
![Maven](https://img.shields.io/badge/Build-Maven-red)
![Networking](https://img.shields.io/badge/Networking-TCP-green)
![Platform](https://img.shields.io/badge/Platform-Desktop-lightgrey)
![RoyChat V2.0 Desktop Application](docs/screenshots/dark-mode.png)

## Overview

RoyChat is a multi-client desktop messaging application built using Java, JavaFX, TCP socket programming, and multithreading. The application allows multiple users to connect to a centralized server and exchange messages in real time through a modern graphical interface.

Originally developed as a team-based academic project, RoyChat has since been independently expanded into a more comprehensive software application with improved networking, connection management, user experience, input validation, and application reliability.

The project explores how real-time communication systems operate, how servers manage concurrent client connections, and how frontend interfaces interact with backend networking infrastructure.

---

## Key Features

### Real-Time Communication

- Multi-client messaging through a centralized TCP server.
- Real-time message broadcasting between connected users.
- Multithreaded server architecture for concurrent connections.
- Incoming and outgoing message bubbles with timestamps.
- System notifications for users joining and leaving the conversation.

### Modern Desktop Interface

- JavaFX-based graphical user interface.
- Light and dark themes.
- Persistent theme preferences.
- Responsive window layouts and message bubbles.
- Styled conversation area, sidebar, and scrollbars.

### Online User Management

- Real-time online user list.
- Dynamic online user count.
- Unique username assignment.
- User avatars and online presence indicators.
- Automatic presence updates when users connect or disconnect.

### Connection Management

- Background connection and message listener threads.
- Connection status indicators.
- Manual reconnection without restarting the application.
- Connection timeout handling.
- Graceful socket cleanup and disconnection handling.

### Chat Usability

- Automatic message scrolling.
- Intelligent scrolling that preserves the user's reading position.
- New message counter.
- Jump-to-latest-message functionality.
- Live character counter.
- Keyboard-based message sending.
- Dynamic Send button validation.

### Input Validation and Reliability

- Client-side and server-side message validation.
- Maximum message length of 1,000 UTF-16 code units.
- Maximum username length of 24 UTF-16 code units.
- Bounded network input reading.
- Maximum of 50 simultaneous client connections.
- Explicit UTF-8 network encoding.
- Localhost-only server configuration.
- Reduced logging of conversation contents.

---

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Core application development |
| JavaFX 21.0.9 | Desktop graphical user interface |
| JavaFX CSS | Application styling and theme management |
| TCP Sockets | Client-server network communication |
| Multithreading | Concurrent client and connection management |
| Java Collections | Active client and online user management |
| Java Preferences API | Persistent theme preferences |
| Apache Maven | Dependency management and build automation |
| Git and GitHub | Version control and development workflow |
| IntelliJ IDEA | Development environment |

---

## System Architecture

For a detailed explanation of the application architecture, networking protocol, multithreading model, connection lifecycle, input validation, and design decisions, see the [System Architecture Documentation](docs/ARCHITECTURE.md).

RoyChat follows a centralized client-server architecture.

Each connected client communicates with the server through an independent TCP socket connection. The server manages active connections, validates incoming messages, maintains online user information, and broadcasts messages to other connected clients.

```mermaid
flowchart TD
    A["JavaFX Client A"]
    B["JavaFX Client B"]
    C["JavaFX Client C"]

    A <-->|TCP Socket| S["RoyChat Server"]
    B <-->|TCP Socket| S
    C <-->|TCP Socket| S

    S --- H["Client Handler Threads"]
    H --- V["Input Validation"]
    H --- U["Online User Management"]
    H --- M["Message Broadcasting"]
```

### Server Components

**ChatServer.java**

- Initializes the TCP server.
- Accepts incoming client connections.
- Manages active client connections.
- Enforces the simultaneous connection limit.
- Creates dedicated client handler threads.

**ClientHandler.java**

- Manages individual client sessions.
- Registers and validates usernames.
- Validates incoming messages.
- Broadcasts messages and system notifications.
- Synchronizes online user information.
- Handles client disconnections and socket cleanup.

### Client Components

**ChatWindow.java**

- Builds and manages the JavaFX user interface.
- Establishes TCP socket connections.
- Sends and receives messages.
- Displays online users and connection status.
- Handles theme preferences and reconnection.
- Manages message scrolling and input validation.

---

## Project Structure

```text
Multi-Client-Chat-Messenger/
│
├── docs/
│   ├── ARCHITECTURE.md
│   ├── USER_GUIDE.md
│   └── screenshots/
│       ├── legacy/
│       │   ├── img_11.png
│       │   └── img_12.png
│       ├── light-mode.png
│       ├── dark-mode.png
│       ├── multi-client-messaging.png
│       ├── online-presence.png
│       ├── connection-management.png
│       └── message-validation.png
│
├── resources/
│   └── css/
│       ├── light-theme.css
│       └── dark-theme.css
│
├── src/
│   ├── server/
│   │   ├── ChatServer.java
│   │   └── ClientHandler.java
│   │
│   └── theClient/
│       └── ChatWindow.java
│
├── .gitignore
├── pom.xml
└── README.md
```

---


---

## Getting Started

For complete installation instructions, application usage, connection recovery, and troubleshooting, see the [Installation and User Guide](docs/USER_GUIDE.md).

### Prerequisites

Before running RoyChat, ensure the following are installed:

- Java Development Kit (JDK) 21
- Apache Maven 3.9 or later (recommended)
- Git
- A graphical desktop environment

IntelliJ IDEA is recommended but is not required.

Verify your Java and Maven installations:

```bash
java -version
mvn -version
```

### 1. Clone the Repository

```bash
git clone https://github.com/bishal-roy68/Multi-Client-Chat-Messenger.git
```

Navigate to the project directory:

```bash
cd Multi-Client-Chat-Messenger
```

### 2. Build the Project

```bash
mvn clean package
```

Maven downloads the required dependencies, compiles the application, and generates the project JAR artifact.

### 3. Start the Server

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

### 4. Launch the Client

Open a separate terminal in the project directory and run:

```bash
mvn javafx:run
```

Enter a username when prompted.

### 5. Launch Additional Clients

Open additional terminal windows and repeat:

```bash
mvn javafx:run
```

Each client runs as a separate application instance and connects to the same server.

Users can exchange messages, view online participants, switch themes, and reconnect if the server connection is interrupted.

---


## Application Screenshots

The following screenshots demonstrate RoyChat V2.0 running locally with multiple connected clients and a sample conversation.

### Light Mode

A clean and responsive desktop interface featuring real-time messaging, online user indicators, timestamps, and conversation management.

![RoyChat Light Mode](docs/screenshots/light-mode.png)

### Dark Mode

An alternative dark interface with consistent styling and persistent theme preferences.

![RoyChat Dark Mode](docs/screenshots/dark-mode.png)

### Multi-Client Communication

Two independent JavaFX client instances connected to the same TCP server, demonstrating concurrent connections, real-time message broadcasting, and responsive layouts.

![Multi-Client Communication](docs/screenshots/multi-client-messaging.png)

### Online User Management

Real-time online presence updates, active user counts, and system notifications when users join or leave the conversation.

![Online Presence](docs/screenshots/online-presence.png)

### Connection Management and Recovery

Connection loss detection, manual reconnection, and restoration of online user information following a server restart.

![Connection Management](docs/screenshots/connection-management.png)

### Message Input Validation

Live character counting, dynamic input validation, and visual feedback when the maximum message length is reached.

![Message Input Validation](docs/screenshots/message-validation.png)

Original Version 1.0 screenshots are preserved in the [legacy screenshots directory](docs/screenshots/legacy/).

---

## Application Configuration

| Configuration | Default Value |
|---|---|
| Server address | 127.0.0.1 |
| Server port | 1234 |
| Maximum connections | 50 |
| Maximum username length | 24 |
| Maximum message length | 1,000 |
| Maximum raw network line length | 2,048 |
| Client connection timeout | 5 seconds |
| Server registration inactivity timeout | 10 seconds |
| Network encoding | UTF-8 |

The server configuration is maintained in `ChatServer.java`, while input validation and network limits are maintained in `ClientHandler.java`.

Client connection settings are maintained in `ChatWindow.java`.

---

## Development History

### Version 1.0: Original Academic Project

The original application was developed as a team-based academic project to explore Java networking, TCP socket programming, multithreading, and client-server communication.

The initial implementation established the foundation for multi-client communication and message broadcasting.

### Version 2.0: RoyChat

Version 2.0 represents an independent development effort focused on expanding the original application into a more complete desktop messaging system.

| Development Phase | Improvements |
|---|---|
| Phase 1 | Maven configuration and project organization |
| Phase 2 | Modern JavaFX interface and RoyChat branding |
| Phase 3 | Light and dark themes with persistent preferences |
| Phase 4 | Real-time online user management |
| Phase 5 | Connection management and reconnection |
| Phase 6 | Intelligent scrolling, responsive layouts, and input usability |
| Phase 7 | Code cleanup, input validation, reliability, and release preparation |

---

## Security and Current Limitations

RoyChat is designed as a local desktop messaging application for educational, development, and portfolio purposes.

The current implementation includes input validation, bounded network reading, connection limits, localhost-only network binding, and reduced conversation logging.

However, the application does not currently provide:

- User authentication or account management.
- End-to-end encryption or TLS communication.
- Persistent message history.
- Private messaging or separate chat rooms.
- Guaranteed message delivery or acknowledgments.
- Comprehensive rate limiting or denial-of-service protection.
- Internet-based deployment.

Messages are exchanged through unencrypted TCP connections. The application should not be used to exchange sensitive or confidential information.

---

## Future Development

Potential improvements for future versions include:

- User authentication and account management.
- Private messaging and group conversations.
- Persistent message history using a database.
- Encrypted client-server communication.
- Configurable server addresses and ports.
- Improved concurrency and asynchronous message delivery.
- Automated unit and integration testing.
- Cross-platform application packaging.
- File and media sharing.

---

## Project Contributions

The original Version 1.0 application was developed collaboratively as part of the CIS 296 academic software development project.

Version 2.0 (RoyChat) represents an independent continuation and expansion of the original project by Bishal Roy. Original contributor references and academic acknowledgments remain preserved within the source code.

Original contributor references are preserved within the source code.

### Bishal Roy

Independent Version 2.0 development, including:

- Application architecture and Maven configuration.
- JavaFX interface redesign and RoyChat branding.
- Theme management and persistent preferences.
- Real-time online presence functionality.
- Client-server connection management.
- Message input validation and usability improvements.
- Server-side reliability improvements.
- Repository organization and technical documentation.

---

## Author

**Bishal Roy**

Computer and Information Science  
University of Michigan-Dearborn

GitHub: [bishal-roy68](https://github.com/bishal-roy68)

---

RoyChat is an ongoing personal software development project focused on networking, concurrent systems, desktop application development, and practical software engineering.


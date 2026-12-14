
# RoyChat | System Architecture

**Version:** 2.0.0  
**V2.0 Developer:** Bishal Roy  
**Application Type:** Multi-Client Desktop Messaging System

---

## 1. Architecture Overview

RoyChat follows a centralized client-server architecture in which multiple independent JavaFX clients communicate with a central Java server through TCP socket connections.

The server is responsible for managing client connections, validating incoming data, maintaining online user information, and broadcasting messages.

The client is responsible for presenting the graphical interface, managing user interactions, establishing network connections, and displaying incoming messages.

This separation allows networking operations and graphical interface responsibilities to remain logically independent.

```mermaid
flowchart TD
    A["JavaFX Client A"]
    B["JavaFX Client B"]
    C["JavaFX Client C"]

    A <-->|TCP Socket| S["ChatServer"]
    B <-->|TCP Socket| S
    C <-->|TCP Socket| S

    S --> H1["ClientHandler Thread A"]
    S --> H2["ClientHandler Thread B"]
    S --> H3["ClientHandler Thread C"]

    H1 --> R["Shared Client Registry"]
    H2 --> R
    H3 --> R

    R --> P["Online Presence"]
    R --> M["Message Broadcasting"]
```

The server listens on the local loopback interface at 127.0.0.1:1234.

---

## 2. Application Components

### 2.1 ChatServer.java

Location: `src/server/ChatServer.java`

ChatServer acts as the main entry point for the server application.

Responsibilities:

- Initialize the TCP server socket.
- Accept incoming client connections.
- Enforce the maximum simultaneous connection limit.
- Assign client identifiers.
- Create and start individual ClientHandler threads.
- Maintain a shared registry of connected clients.
- Coordinate online presence synchronization.

A Semaphore limits the number of simultaneous client connections to 50, including connections that have not completed registration.

A CopyOnWriteArrayList maintains registered client handlers and supports safe iteration during concurrent operations.

### 2.2 ClientHandler.java

Location: `src/server/ClientHandler.java`

Each accepted client connection is assigned an independent ClientHandler thread.

Responsibilities:

- Read incoming network data.
- Register and validate usernames.
- Assign unique usernames.
- Validate incoming chat messages.
- Broadcast messages to other registered clients.
- Synchronize online user information.
- Generate join and leave notifications.
- Handle connection failures.
- Close sockets and release connection slots.

### 2.3 ChatWindow.java

Location: `src/theClient/ChatWindow.java`

ChatWindow is the main JavaFX application class.

Responsibilities:

- Construct the graphical user interface.
- Manage user input and message composition.
- Establish TCP socket connections.
- Process incoming server messages.
- Display incoming and outgoing message bubbles.
- Maintain online user indicators.
- Manage connection status and reconnection.
- Preserve theme preferences.
- Manage scrolling and unread message indicators.

Network connection establishment and incoming message processing are handled through background threads.

JavaFX Platform.runLater is used to schedule graphical interface updates on the JavaFX Application Thread.

### 2.4 Theme Resources

Locations:

- `resources/css/light-theme.css`
- `resources/css/dark-theme.css`

The application separates visual styling from Java application logic through JavaFX CSS.

The Java Preferences API stores the selected theme locally so that the preference can be restored when the application is launched again.

---

## 3. Network Communication

RoyChat uses TCP as its transport protocol.

TCP provides an ordered and reliable byte stream between the client and server while a connection remains active.

Application messages are represented as newline-delimited text using UTF-8 encoding.

### Network Configuration

| Parameter | Value |
|---|---|
| Transport protocol | TCP |
| Server interface | 127.0.0.1 |
| Server port | 1234 |
| Network encoding | UTF-8 |
| Message framing | Newline-delimited text |
| Maximum simultaneous connections | 50 |
| Client connection timeout | 5 seconds |
| Server registration inactivity timeout | 10 seconds |

The loopback-only configuration restricts connections to the local computer.

TCP transport reliability does not guarantee that a message has been displayed or processed by another RoyChat client.

---

## 4. Application Communication Protocol

RoyChat implements a lightweight text-based application protocol over TCP.

### Client-to-Server Messages

| Message Type | Format | Purpose |
|---|---|---|
| Registration | Bishal | Request a username |
| Chat message | Hello, RoyChat! | Send a message to other clients |

The first line sent by a newly connected client is interpreted as its requested username.

Subsequent lines are interpreted as chat messages.

### Server-to-Client Messages

| Message Type | Example | Purpose |
|---|---|---|
| Username assignment | `[NAME]Bishal` | Confirm assigned username |
| Online user list | `[USERS]Bishal\|Alex\|Jordan` | Synchronize connected users |
| System notification | `[System] Alex joined the chat.` | Communicate application events |
| Chat message | `Alex: Hello!` | Deliver a message from another user |

The client identifies protocol messages through their prefixes and processes them accordingly.

Reserved username characters are removed to reduce conflicts with protocol delimiters.

---

## 5. Client Connection Lifecycle

```mermaid
sequenceDiagram
    participant C as JavaFX Client
    participant S as ChatServer
    participant H as ClientHandler
    participant O as Other Clients

    C->>S: Establish TCP connection
    S->>S: Check connection capacity
    S->>H: Start client handler
    C->>H: Send requested username
    H->>H: Validate and assign unique username
    H-->>C: NAME confirmation
    H->>H: Register client
    H-->>C: Join notification
    H-->>O: Join notification
    H-->>C: Updated USERS list
    H-->>O: Updated USERS list
```

A client is considered connected by the graphical application after receiving the username confirmation from the server.

If the connection cannot be established or registration fails, the application updates its connection status and enables manual reconnection.

---

## 6. Message Delivery Workflow

```mermaid
sequenceDiagram
    participant A as Client A
    participant H as ClientHandler A
    participant R as Client Registry
    participant B as Client B
    participant C as Client C

    A->>A: Validate message input
    A->>H: Send message through TCP
    A->>A: Display outgoing message locally

    H->>H: Read bounded network input
    H->>H: Validate message

    H->>R: Iterate registered clients
    H-->>B: Broadcast message
    H-->>C: Broadcast message

    B->>B: Update JavaFX interface
    C->>C: Update JavaFX interface
```

The sending client displays its outgoing message locally.

The server broadcasts accepted messages to other registered clients rather than sending a duplicate message back to the original sender.

Receiving clients process incoming messages through background listener threads and schedule interface updates on the JavaFX Application Thread.

The outgoing message bubble is not a delivery acknowledgment.

---

## 7. Multithreading and Concurrency

RoyChat uses multithreading to support concurrent connections and maintain interface responsiveness.

### Server Thread Model

The main server thread accepts incoming connections.

Each accepted connection receives a dedicated ClientHandler thread responsible for registration, message reading, validation, and disconnection handling.

Shared client information is maintained through a thread-safe collection.

Presence-related operations are coordinated using a shared synchronization lock.

Individual client output operations are synchronized to reduce concurrent writes to the same connection.

### Client Thread Model

The client uses separate execution contexts for:

- JavaFX interface rendering and user interactions.
- Background connection establishment.
- Background incoming message listening.

```mermaid
flowchart TD
    A["JavaFX Application Thread"]
    B["Background Connection Thread"]
    C["Background Listener Thread"]
    D["TCP Socket"]
    E["RoyChat Server"]

    A -->|Connect or Reconnect| B
    B --> D
    A -->|Send Message| D
    D --> C
    C -->|Platform.runLater| A
    D <-->|TCP| E
```

Outgoing socket writes currently occur on the JavaFX Application Thread.

Moving outgoing writes to a dedicated asynchronous queue is a potential future improvement.

---

## 8. Online Presence Management

The server maintains a registry of registered clients.

When a client successfully registers or disconnects, the server generates an updated list of online usernames and distributes it to connected clients.

The graphical interface uses this information to display:

- Current online user count.
- Connected usernames.
- User avatars.
- Online presence indicators.
- Identification of the current user.

Duplicate usernames receive a numeric suffix.

For example:

| Requested Username | Assigned Username |
|---|---|
| Bishal | Bishal |
| Bishal | Bishal (2) |
| Bishal | Bishal (3) |

Username assignment is coordinated with the shared client registry to reduce naming conflicts during concurrent registration.

Online presence represents the server's registered connections rather than authenticated user identities.

---

## 9. Connection Management and Recovery

RoyChat supports manual reconnection following connection loss.

```mermaid
stateDiagram-v2
    [*] --> Connecting
    Connecting --> Connected: Registration successful
    Connecting --> Disconnected: Connection or registration failure
    Connected --> Disconnected: Connection lost
    Disconnected --> Connecting: Reconnect selected
    Connected --> [*]: Application closed
    Disconnected --> [*]: Application closed
```

When a connection is lost, the client:

1. Updates its connection status.
2. Disables message composition and sending.
3. Clears outdated online user information.
4. Displays a system notification.
5. Enables the Reconnect button.

When the user selects Reconnect, the client attempts to establish a new TCP connection and register its requested username again.

Successful reconnection restores messaging functionality and online presence information.

Previously displayed messages remain in the running client interface, but the server does not store or replay messages missed during disconnection.

---

## 10. Input Validation and Reliability

RoyChat applies validation at both the client and server levels.

### Client-Side Validation

- Prevents empty message submission.
- Limits message input to 1,000 UTF-16 code units.
- Displays a live character counter.
- Provides visual feedback near the message limit.
- Disables sending when disconnected.

### Server-Side Validation

- Validates and sanitizes usernames.
- Limits usernames to 24 UTF-16 code units.
- Assigns unique usernames.
- Ignores blank messages.
- Rejects messages exceeding the configured limit after trimming.
- Rejects unsupported control characters in validated messages.
- Restricts raw network input length.
- Limits simultaneous client connections.

```mermaid
flowchart TD
    A["Incoming Network Data"] --> B["Bounded Line Reader"]
    B --> C{"Raw Line Within Limit?"}

    C -->|No| D["Close Connection"]
    C -->|Yes| E["Trim and Validate Message"]

    E --> F{"Message Valid?"}

    F -->|No| G["Ignore or Reject Message"]
    F -->|Yes| H["Broadcast to Other Clients"]
```

The bounded network reader prevents a single excessively large input line from causing unrestricted StringBuilder growth.

These controls improve application reliability but do not constitute comprehensive security protection.

---

## 11. User Interface Architecture

The graphical interface is implemented programmatically using JavaFX.

The main application layout is organized around a BorderPane.

```mermaid
flowchart TD
    A["Main BorderPane"]
    A --> B["Left: Sidebar"]
    A --> C["Center: Conversation Area"]
    A --> D["Bottom: Connection Status Bar"]

    B --> E["Application Branding"]
    B --> F["Conversation Navigation"]
    B --> G["Online Users"]
    B --> H["User Profile"]

    C --> I["Chat Header"]
    C --> J["Scrollable Messages"]
    C --> K["Message Composer"]

    I --> L["Theme Toggle"]
    J --> M["Message Bubbles"]
    J --> N["System Notifications"]
    J --> O["Jump to Latest Message"]

    K --> P["Message Input"]
    K --> Q["Send Button"]
    K --> R["Character Counter"]

    D --> S["Connection Indicator"]
    D --> T["Reconnect Button"]
    D --> U["Application Version"]
```

Responsive sizing allows the sidebar and message bubbles to adjust to changes in window dimensions.

The application also preserves the user's reading position when new messages arrive while the conversation is scrolled away from the bottom.

---

## 12. Resource Management

RoyChat manages application resources through:

- Socket cleanup during disconnection.
- Connection slot release after client handler termination.
- Background listener thread interruption during application shutdown.
- Removal of disconnected clients from the shared registry.
- Server socket cleanup through try-with-resources.
- Connection and registration timeout handling.

These mechanisms reduce unnecessary resource retention and allow clients to reconnect without restarting the graphical application.

---

## 13. Security Considerations

RoyChat V2.0 is intended for local development, educational use, and software engineering demonstrations.

Current safeguards include:

- Loopback-only server binding.
- Server-side input validation.
- Bounded network input.
- Simultaneous connection limits.
- Username sanitization.
- Reduced logging of conversation contents.

The application does not implement authentication, authorization, TLS, end-to-end encryption, or comprehensive rate limiting.

Messages are transmitted as plaintext over TCP.

Usernames should not be interpreted as verified identities.

The application should not be exposed to public networks or used to exchange confidential information.

---

## 14. Architectural Limitations and Future Improvements

| Current Implementation | Potential Future Improvement |
|---|---|
| Thread per client connection | Executor-based or non-blocking networking |
| Synchronous server broadcasting | Asynchronous outbound message queues |
| Client writes on JavaFX thread | Background message sending |
| In-memory client message display | Persistent message storage |
| Single public conversation | Private messaging and multiple chat rooms |
| Plaintext TCP communication | TLS-based encrypted communication |
| Username-based identification | Authentication and account management |
| Hardcoded network configuration | External configuration management |
| Manual reconnection | Automatic reconnection with backoff |
| Unbounded conversation history in UI | Bounded history and message pagination |
| Registration inactivity timeout | Strict registration deadline |
| Manual regression testing | Automated unit and integration testing |

Slow or unresponsive clients may delay synchronous server broadcasts.

The current connection limit is a configured resource boundary rather than a measured scalability benchmark.

---

## 15. Design Decisions

### TCP Socket Programming

TCP was selected to explore persistent client-server communication and reliable, ordered data transmission.

### Thread-per-Client Architecture

A dedicated handler thread provides a straightforward model for managing multiple independent client connections.

### Lightweight Text Protocol

Newline-delimited messages simplify protocol implementation, debugging, and local testing.

### JavaFX

JavaFX provides desktop interface components, event handling, CSS styling, and application lifecycle management.

### Maven

Maven provides consistent dependency management, compilation, and project packaging.

### Localhost-Only Configuration

Restricting the server to the loopback interface reduces unnecessary network exposure during development and demonstrations.

---

## 16. Development Context

RoyChat originated from a collaborative academic Java networking project.

Version 2.0 was independently developed by Bishal Roy to expand the original implementation with modern interface design, connection management, online presence, input validation, reliability improvements, and technical documentation.

Original contributor references remain preserved within the source code.

---

## Developer

**Bishal Roy**  
Computer and Information Science  
University of Michigan-Dearborn

GitHub: [bishal-roy68](https://github.com/bishal-roy68)

[Return to Project README](../README.md)

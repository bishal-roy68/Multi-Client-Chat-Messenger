/**
 Final day update by Mashud
 * Reference: used partial  code idea from textbook.
 */

package theClient;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ScrollPane;

import javafx.scene.layout.*;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.InetSocketAddress;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import javafx.scene.Scene;

import javafx.scene.control.TextField;
import javafx.scene.control.Button;
import java.util.prefs.Preferences;

import javafx.beans.binding.Bindings;



// class for chat Window
public class ChatWindow extends Application {

    private VBox messageBox;
    private TextField inputInField;
    private ScrollPane scrollPane;
    private Button sendtheButton;

    // message input configuration
    private static final int MAX_MESSAGE_LENGTH = 1000;
    private Label characterCountLabel;

    // intelligent scrolling management
    private static final double SCROLL_THRESHOLD = 40.0;

    // responsive layout configuration
    private static final double MIN_SIDEBAR_WIDTH = 180.0;
    private static final double MAX_SIDEBAR_WIDTH = 250.0;

    private static final double MIN_BUBBLE_WIDTH = 180.0;
    private static final double MAX_BUBBLE_WIDTH = 600.0;

    // new message notification management
    private int unreadMessageCount = 0;
    private Button newMessageButton;

    // network connection management
    private volatile Socket clientSocket;
    private volatile Socket pendingSocket;
    private PrintWriter out;
    private Thread listenerThread;

    // application shutdown management
    private volatile boolean isShuttingDown = false;
    private final Object connectionLock = new Object();

    // server configuration
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 1234;
    private static final int CONNECTION_TIMEOUT = 5000;

    // connection state
    private boolean isConnected = false;
    private boolean isConnecting = false;
    private String requestedUsername = "Anonymous user";


    // new UI components for V2.0
    private Label profileName;
    private Label connectionStatus;
    private VBox onlineUsersBox;
    private Button reconnectButton;

    // online user management
    private Label onlineCount;
    private String currentUsername = "";

    // theme management
    private Scene viewScence;
    private Button themeToggleButton;
    private boolean isDarkMode = false;

    // storing user preferences
    private final Preferences preferences =
            Preferences.userNodeForPackage(ChatWindow.class);
    @Override
    public void start(Stage theStage) {


// chat bubble container
        messageBox = new VBox(12);
        messageBox.setPadding(new Insets(20));
        messageBox.getStyleClass().add("message-area");
// scrollpane
        scrollPane = new ScrollPane(messageBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("chat-scroll");
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);


// button for jumping to the latest messages
        newMessageButton = new Button("↓ Jump to latest");

        newMessageButton.getStyleClass().add("new-message-button");

        newMessageButton.setVisible(false);
        newMessageButton.setManaged(false);

        newMessageButton.setOnAction(e -> scrollToBottom());

// message input field
        inputInField = new TextField();
        inputInField.setPromptText("Type a message...");
        inputInField.setPrefHeight(44);
        inputInField.getStyleClass().add("message-input");
        // limit the maximum message length
        inputInField.setTextFormatter(
                new TextFormatter<String>(change -> {

                    if (change.getControlNewText().length()
                            <= MAX_MESSAGE_LENGTH) {

                        return change;
                    }

                    return null;
                })
        );

        sendtheButton = new Button("Send");
        sendtheButton.setPrefSize(85, 44);
        sendtheButton.getStyleClass().add("send-button");

        // message character counter
        characterCountLabel = new Label(
                "0 / " + MAX_MESSAGE_LENGTH
        );

        characterCountLabel.getStyleClass().add("character-count");


// limit the maximum message length
        inputInField.setTextFormatter(
                new TextFormatter<String>(change -> {

                    if (change.getControlNewText().length()
                            <= MAX_MESSAGE_LENGTH) {

                        return change;
                    }

                    return null;
                })
        );

// message input area
        HBox inputArea = new HBox(10, inputInField, sendtheButton);
        inputArea.setPadding(new Insets(15));
        inputArea.setAlignment(Pos.CENTER);
        inputArea.getStyleClass().add("input-area");

        HBox.setHgrow(inputInField, Priority.ALWAYS);

// send message using the Enter key
        inputInField.setOnAction(e -> sendtheButton.fire());

// main application layout
        BorderPane layout = new BorderPane();

// chat section
        BorderPane chatSection = new BorderPane();
        chatSection.setTop(createChatHeader());

// combine the conversation area and new message button
        StackPane conversationContainer = new StackPane();

        conversationContainer.getChildren().addAll(
                scrollPane,
                newMessageButton
        );

// position the button at the bottom of the conversation
        StackPane.setAlignment(
                newMessageButton,
                Pos.BOTTOM_CENTER
        );

        StackPane.setMargin(
                newMessageButton,
                new Insets(0, 0, 15, 0)
        );

        chatSection.setCenter(conversationContainer);


// monitor manual conversation scrolling
        scrollPane.vvalueProperty().addListener(
                (observable, oldValue, newValue) -> {

                    if (isNearBottom()) {

                        clearUnreadMessages();

                    } else {

                        updateNewMessageButton();
                    }
                }
        );

// update the notification when the viewport is resized
        scrollPane.viewportBoundsProperty().addListener(
                (observable, oldBounds, newBounds) -> {

                    updateNewMessageButton();
                }
        );


        // character counter alignment
        HBox counterRow = new HBox(characterCountLabel);

        counterRow.setAlignment(Pos.CENTER_RIGHT);
        counterRow.setPadding(new Insets(0, 15, 8, 15));

// combine the input field and character counter
        VBox messageComposer = new VBox(0);

        messageComposer.getStyleClass().add("message-composer");

        messageComposer.getChildren().addAll(
                inputArea,
                counterRow
        );

        chatSection.setBottom(messageComposer);

// adding sections to the main layout
        VBox sidebar = createSidebar();
        layout.setLeft(sidebar);

        layout.setCenter(chatSection);
        layout.setBottom(createStatusBar());

        // application window
        viewScence = new Scene(layout, 1000, 700);


// automatically adjust sidebar width when the window resizes
        sidebar.prefWidthProperty().bind(
                Bindings.createDoubleBinding(
                        () -> Math.max(
                                MIN_SIDEBAR_WIDTH,
                                Math.min(
                                        MAX_SIDEBAR_WIDTH,
                                        viewScence.getWidth() * 0.23
                                )
                        ),
                        viewScence.widthProperty()
                )
        );


// load the previously saved theme preference
        isDarkMode = preferences.getBoolean("darkMode", false);

// apply the saved theme
        applyTheme();

        theStage.setTitle("RoyChat | Messenger");
        theStage.setMinWidth(750);
        theStage.setMinHeight(500);
        theStage.setScene(viewScence);
        theStage.setAlwaysOnTop(false);
        theStage.show();

        addDateBanner(); // date and time banner



// disable messaging until connected
        inputInField.setDisable(true);
        sendtheButton.setDisable(true);

// connect the Send button to the new method
        sendtheButton.setOnAction(e -> sendMessage());

        // monitor message input changes
        inputInField.textProperty().addListener(
                (observable, oldText, newText) -> {

                    updateMessageInputState();
                }
        );

// initialize the message input state
        updateMessageInputState();

// display the username dialog
        TextInputDialog newMessageDialogBox = new TextInputDialog();

        newMessageDialogBox.setTitle("Welcome to RoyChat");

        newMessageDialogBox.setHeaderText(
                "Connect. Chat. Stay Connected."
        );

        newMessageDialogBox.setContentText(
                "Enter your username:"
        );

// remember the requested username
        requestedUsername = newMessageDialogBox
                .showAndWait()
                .orElse("Anonymous user")
                .trim();

// prevent an empty username
        if (requestedUsername.isBlank()) {
            requestedUsername = "Anonymous user";
        }

// update the initial profile
        currentUsername = requestedUsername;
        profileName.setText(requestedUsername);

// establish the server connection
        connectToServer();



    }


    // establishing a connection to the server
    private void connectToServer() {

        // prevent multiple connection attempts
        if (isConnected || isConnecting || isShuttingDown) {
            return;
        }

        isConnecting = true;

        inputInField.setPromptText("Connecting to server...");

        // update the connection status
        connectionStatus.setText("● Connecting to server...");
        connectionStatus.getStyleClass().removeAll(
                "status-connected",
                "status-disconnected",
                "status-connecting"
        );
        connectionStatus.getStyleClass().add("status-connecting");

        // disable messaging while connecting
        inputInField.setDisable(true);
        sendtheButton.setDisable(true);

        if (reconnectButton != null) {
            reconnectButton.setDisable(true);
        }

        // establish the connection on a background thread
        Thread connectionThread = new Thread(() -> {

            Socket newSocket = new Socket();

            // track the socket during the connection attempt
            synchronized (connectionLock) {

                if (isShuttingDown) {
                    closeSocket(newSocket);
                    return;
                }

                pendingSocket = newSocket;
            }

            try {

                // connect with a five-second timeout
                newSocket.connect(
                        new InetSocketAddress(SERVER_HOST, SERVER_PORT),
                        CONNECTION_TIMEOUT
                );

                // wait up to ten seconds for registration confirmation
                newSocket.setSoTimeout(10000);

                PrintWriter newOut = new PrintWriter(
                        newSocket.getOutputStream(), true
                );

                BufferedReader newReader = new BufferedReader(
                        new InputStreamReader(
                                newSocket.getInputStream()
                        )
                );

                // register the username with the server
                newOut.println(requestedUsername);

                if (newOut.checkError()) {
                    throw new IOException("Username registration failed");
                }

                // update the application on the JavaFX thread

                Platform.runLater(() -> {

                    synchronized (connectionLock) {

                        // ignore connections completed during shutdown
                        if (isShuttingDown) {
                            closeSocket(newSocket);
                            return;
                        }

                        pendingSocket = null;
                        clientSocket = newSocket;
                        out = newOut;
                    }

                    // wait for server registration confirmation
                    listenForMessages(newReader);

                });


            } catch (IOException ex) {

                // close the unsuccessful connection
                closeSocket(newSocket);

                synchronized (connectionLock) {
                    if (pendingSocket == newSocket) {
                        pendingSocket = null;
                    }
                }

                Platform.runLater(() -> {

                    // ignore connection failures during shutdown
                    if (isShuttingDown) {
                        return;
                    }

                    isConnecting = false;
                    isConnected = false;

                    connectionStatus.setText("● Connection failed");
                    connectionStatus.getStyleClass().removeAll(
                            "status-connecting",
                            "status-connected"
                    );
                    connectionStatus.getStyleClass().add(
                            "status-disconnected"
                    );

                    inputInField.setDisable(true);
                    sendtheButton.setDisable(true);

                    updateOnlineUsers("");

                    inputInField.setPromptText("Disconnected from server");

                    if (reconnectButton != null) {
                        reconnectButton.setDisable(false);
                    }

                    addCenterMessage(
                            "[System] Unable to connect to the server."
                    );
                });

                System.out.println(
                        "Connection failed: " + ex.getMessage()
                );
            }
        });

        connectionThread.setName("RoyChat-Connection");
        connectionThread.setDaemon(true);
        connectionThread.start();
    }


    // listening for incoming messages from the server
    private void listenForMessages(BufferedReader reader) {

        // remember the socket associated with this listener
        Socket activeSocket = clientSocket;

        listenerThread = new Thread(() -> {

            try {

                String serverMessage;

                while ((serverMessage = reader.readLine()) != null) {

                    // receive the assigned username
                    if (serverMessage.startsWith("[NAME]")) {

                        // remove the read timeout after successful registration
                        activeSocket.setSoTimeout(0);

                        String assignedName = serverMessage
                                .substring("[NAME]".length());

                        Platform.runLater(() -> {

                            if (clientSocket != activeSocket) {
                                return;
                            }

                            currentUsername = assignedName;
                            profileName.setText(assignedName);

// confirm successful server registration
                            isConnecting = false;
                            isConnected = true;

                            // disable reconnection while connected
                            if (reconnectButton != null) {
                                reconnectButton.setDisable(true);
                            }

// update connection status
                            connectionStatus.setText("● Connected to server");

                            connectionStatus.getStyleClass().removeAll(
                                    "status-connecting",
                                    "status-disconnected",
                                    "status-connected"
                            );

                            connectionStatus.getStyleClass().add(
                                    "status-connected"
                            );

// enable messaging
                            inputInField.setDisable(false);
                            updateMessageInputState();

                            inputInField.setPromptText("Type a message...");

                            inputInField.requestFocus();

                        });

                        continue;
                    }

                    // receive the updated online user list
                    if (serverMessage.startsWith("[USERS]")) {

                        String users = serverMessage
                                .substring("[USERS]".length());

                        Platform.runLater(() -> {

                            if (clientSocket == activeSocket) {
                                updateOnlineUsers(users);
                            }
                        });

                        continue;
                    }

                    // add timestamp to incoming messages
                    String timeNow = LocalTime.now()
                            .format(DateTimeFormatter.ofPattern("hh:mm a"));

                    String msgWithTime =
                            serverMessage + "  (" + timeNow + ")";

                    boolean isSystemMessage =
                            serverMessage.startsWith("[System]")
                                    || serverMessage.startsWith("[Delivered");

                    Platform.runLater(() -> {

                        if (clientSocket != activeSocket) {
                            return;
                        }

                        if (isSystemMessage) {

                            addCenterMessage(msgWithTime);

                        } else {

                            addTheMessage(msgWithTime, false);
                        }
                    });
                }

            } catch (IOException ex) {

                System.out.println(
                        "Connection interrupted: " + ex.getMessage()
                );

            } finally {

                // handle both normal and unexpected disconnections
                Platform.runLater(() -> {

                    if (clientSocket == activeSocket) {

                        handleDisconnection(
                                "Connection to the server was lost."
                        );
                    }
                });
            }

        });

        listenerThread.setName("RoyChat-MessageListener");
        listenerThread.setDaemon(true);
        listenerThread.start();
    }



    // handling a lost server connection
    private void handleDisconnection(String reason) {

        // prevent duplicate disconnection notifications
        if (isShuttingDown || (!isConnected && !isConnecting)) {
            return;
        }

        isConnected = false;
        isConnecting = false;

        // close the existing socket
        Socket oldSocket = clientSocket;

        clientSocket = null;
        out = null;

        closeSocket(oldSocket);

        // update the connection status
        connectionStatus.setText("● Disconnected from server");

        connectionStatus.getStyleClass().removeAll(
                "status-connected",
                "status-connecting",
                "status-disconnected"
        );

        connectionStatus.getStyleClass().add(
                "status-disconnected"
        );

        // disable messaging
        inputInField.setDisable(true);
        sendtheButton.setDisable(true);

        inputInField.setPromptText("Disconnected from server");

        // clear outdated online users
        updateOnlineUsers("");

        // enable reconnection when the button is available
        if (reconnectButton != null) {
            reconnectButton.setDisable(false);
        }

        // display a notification inside the conversation
        String timeNow = LocalTime.now()
                .format(DateTimeFormatter.ofPattern("hh:mm a"));

        addCenterMessage(
                "[System] " + reason + "  (" + timeNow + ")"
        );
    }


    // update message input controls
    private void updateMessageInputState() {

        String currentText = inputInField.getText();

        int characterCount = currentText.length();

        characterCountLabel.setText(
                characterCount + " / " + MAX_MESSAGE_LENGTH
        );

        // reset character counter styling
        characterCountLabel.getStyleClass().removeAll(
                "character-count-warning",
                "character-count-limit"
        );

        // update styling as the character limit approaches
        if (characterCount >= MAX_MESSAGE_LENGTH) {

            characterCountLabel.getStyleClass().add(
                    "character-count-limit"
            );

        } else if (characterCount >= MAX_MESSAGE_LENGTH * 0.9) {

            characterCountLabel.getStyleClass().add(
                    "character-count-warning"
            );
        }

        // disable sending when disconnected or input is empty
        sendtheButton.setDisable(
                !isConnected || currentText.isBlank()
        );
    }


    // send a message to the server
    private void sendMessage() {

        // validate the server connection
        if (!isConnected || out == null) {
            return;
        }

        // validate the message content
        String messageFor = inputInField.getText().strip();

        if (messageFor.isBlank()
                || messageFor.length() > MAX_MESSAGE_LENGTH) {

            return;
        }

        // send the message to the server
        out.println(messageFor);

        // check for connection errors
        if (out.checkError()) {

            handleDisconnection(
                    "Unable to send message. Connection lost."
            );

            return;
        }

        // display the outgoing message
        addTheMessage("Me: " + messageFor, true);

        System.out.println("Sent: " + messageFor);

        // reset the message input
        inputInField.clear();
        inputInField.requestFocus();
    }



    // reconnecting to the server
    private void reconnectToServer() {

        // prevent unnecessary connection attempts
        if (isConnected || isConnecting) {
            return;
        }

        // disable the reconnect button during the attempt
        reconnectButton.setDisable(true);

        // notify the user
        String timeNow = LocalTime.now()
                .format(DateTimeFormatter.ofPattern("hh:mm a"));

        addCenterMessage(
                "[System] Attempting to reconnect...  ("
                        + timeNow + ")"
        );

        // establish a new server connection
        connectToServer();
    }


    // safely closing a network socket
    private void closeSocket(Socket socket) {

        if (socket == null) {
            return;
        }

        try {

            socket.close();

        } catch (IOException ex) {

            System.out.println(
                    "Socket cleanup failed: " + ex.getMessage()
            );
        }
    }


    // releasing resources when the application closes
    @Override
    public void stop() {

        Socket activeSocket;
        Socket connectingSocket;

        synchronized (connectionLock) {

            isShuttingDown = true;
            isConnected = false;
            isConnecting = false;

            activeSocket = clientSocket;
            connectingSocket = pendingSocket;

            clientSocket = null;
            pendingSocket = null;
            out = null;
        }

        // close the active and pending connections
        closeSocket(activeSocket);
        closeSocket(connectingSocket);

        // interrupt the background listener
        if (listenerThread != null) {
            listenerThread.interrupt();
            listenerThread = null;
        }

        System.out.println("RoyChat closed successfully.");
    }


    // creating the left sidebar
    private VBox createSidebar() {

        VBox sidebar = new VBox(18);
        // responsive sidebar dimensions
        sidebar.setMinWidth(MIN_SIDEBAR_WIDTH);
        sidebar.setPrefWidth(230);
        sidebar.setMaxWidth(MAX_SIDEBAR_WIDTH);

        sidebar.setPadding(new Insets(20));
        sidebar.getStyleClass().add("sidebar");

        Label appName = new Label("RoyChat");
        appName.getStyleClass().add("app-name");

        Label conversations = new Label("CONVERSATIONS");
        conversations.getStyleClass().add("section-title");

        Label generalChat = new Label("#  General Chat");
        generalChat.setMaxWidth(Double.MAX_VALUE);
        generalChat.getStyleClass().add("active-conversation");

        // online users section
        Label onlineTitle = new Label("ONLINE USERS");
        onlineTitle.getStyleClass().add("section-title");

        onlineCount = new Label("0 online");
        onlineCount.getStyleClass().add("online-count");

        Region onlineSpacer = new Region();
        HBox.setHgrow(onlineSpacer, Priority.ALWAYS);

        HBox onlineHeader = new HBox(
                5, onlineTitle, onlineSpacer, onlineCount
        );

        onlineHeader.setAlignment(Pos.CENTER_LEFT);

        // dynamic online user list
        onlineUsersBox = new VBox(10);

        Label placeholder = new Label("No users online");
        placeholder.getStyleClass().add("secondary-text");
        onlineUsersBox.getChildren().add(placeholder);

        // pushes the profile section to the bottom
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        profileName = new Label("Guest");
        profileName.getStyleClass().add("profile-name");

        Label profileText = new Label("My profile");
        profileText.getStyleClass().add("secondary-text");

        VBox profileBox = new VBox(4, profileName, profileText);

        sidebar.getChildren().addAll(
                appName,
                new Separator(),
                conversations,
                generalChat,
                new Separator(),
                onlineHeader,
                onlineUsersBox,
                spacer,
                new Separator(),
                profileBox
        );

        return sidebar;
    }




    // updating the online user list
    private void updateOnlineUsers(String users) {

        // remove the previous user list
        onlineUsersBox.getChildren().clear();

        // handle an empty user list
        if (users.isBlank()) {

            onlineCount.setText("0 online");

            Label placeholder = new Label("No users online");
            placeholder.getStyleClass().add("secondary-text");

            onlineUsersBox.getChildren().add(placeholder);

            return;
        }

        // separate usernames received from the server
        String[] usernames = users.split("\\|");

        // update the active user count
        onlineCount.setText(usernames.length + " online");

        // create a row for each connected user
        for (String name : usernames) {

            onlineUsersBox.getChildren().add(
                    createOnlineUserRow(name)
            );
        }
    }



    // creating an individual online user row
    private HBox createOnlineUserRow(String name) {

        // create avatar using the first initial
        String initial = name.isBlank()
                ? "?"
                : name.substring(0, 1).toUpperCase();

        Label avatar = new Label(initial);
        avatar.setMinSize(28, 28);
        avatar.setMaxSize(28, 28);
        avatar.setAlignment(Pos.CENTER);
        avatar.getStyleClass().add("online-avatar");

        // identify the current user
        String displayName = name;

        if (name.equals(currentUsername)) {
            displayName += " (You)";
        }

        Label userName = new Label(displayName);
        userName.getStyleClass().add("online-username");
        userName.setMaxWidth(Double.MAX_VALUE);

        HBox.setHgrow(userName, Priority.ALWAYS);

        // green online status indicator
        Region onlineIndicator = new Region();
        onlineIndicator.setMinSize(8, 8);
        onlineIndicator.setMaxSize(8, 8);
        onlineIndicator.getStyleClass().add("online-indicator");

        // combine all user components
        HBox userRow = new HBox(
                8, avatar, userName, onlineIndicator
        );

        userRow.setAlignment(Pos.CENTER_LEFT);
        userRow.getStyleClass().add("online-user-row");

        return userRow;
    }



    // creating the chat header
    private HBox createChatHeader() {

        Label chatTitle = new Label("General Chat");
        chatTitle.getStyleClass().add("chat-title");

        Label chatDescription = new Label("Public conversation");
        chatDescription.getStyleClass().add("chat-description");

        VBox titleBox = new VBox(5, chatTitle, chatDescription);

        // pushes the theme button to the right
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // light and dark mode toggle button
        themeToggleButton = new Button("Dark Mode");
        themeToggleButton.getStyleClass().add("theme-toggle");

        themeToggleButton.setOnAction(e -> toggleTheme());

        HBox header = new HBox(
                15, titleBox, spacer, themeToggleButton
        );

        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(18, 20, 18, 20));
        header.getStyleClass().add("chat-header");

        return header;
    }




    // creating the bottom status bar
    private HBox createStatusBar() {

        connectionStatus = new Label("Connecting to server...");
        connectionStatus.getStyleClass().add("status-connecting");

        // reconnect button
        reconnectButton = new Button("Reconnect");
        reconnectButton.getStyleClass().add("reconnect-button");

// disable reconnection until needed
        reconnectButton.setDisable(true);

// reconnect to the server when clicked
        reconnectButton.setOnAction(e -> reconnectToServer());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label version = new Label("RoyChat V2.0");
        version.getStyleClass().add("secondary-text");
        version.setStyle("-fx-font-size: 12;");

        HBox statusBar = new HBox(
                10, connectionStatus, reconnectButton, spacer, version
        );

        statusBar.setAlignment(Pos.CENTER_LEFT);
        statusBar.setPadding(new Insets(8, 15, 8, 15));
        statusBar.getStyleClass().add("status-bar");

        return statusBar;
    }



    // switching between light and dark mode
    private void toggleTheme() {

        isDarkMode = !isDarkMode;

        // save the selected theme preference
        preferences.putBoolean("darkMode", isDarkMode);

        // apply the selected theme
        applyTheme();
    }

    // applying the selected theme to the application
    private void applyTheme() {

        String themeFile;

        if (isDarkMode) {

            themeFile = "/css/dark-theme.css";
            themeToggleButton.setText("Light Mode");

        } else {

            themeFile = "/css/light-theme.css";
            themeToggleButton.setText("Dark Mode");
        }

        // remove the previous theme
        viewScence.getStylesheets().clear();

        // load the selected theme
        viewScence.getStylesheets().add(
                getClass().getResource(themeFile).toExternalForm()
        );
    }


    // updating the new message notification button
    private void updateNewMessageButton() {

        if (newMessageButton == null) {
            return;
        }

        if (unreadMessageCount == 1) {

            newMessageButton.setText("↓ 1 new message");

        } else if (unreadMessageCount > 1) {

            newMessageButton.setText(
                    "↓ " + unreadMessageCount + " new messages"
            );

        } else {

            newMessageButton.setText("↓ Jump to latest");
        }

        boolean shouldShow =
                unreadMessageCount > 0 || !isNearBottom();

        newMessageButton.setVisible(shouldShow);
        newMessageButton.setManaged(shouldShow);
    }

    // registering a new unread message
    private void registerUnreadMessage() {

        unreadMessageCount++;

        updateNewMessageButton();
    }

    // clearing the unread message counter
    private void clearUnreadMessages() {

        unreadMessageCount = 0;

        updateNewMessageButton();
    }


    // dynamically adjust message bubble width
    private void configureResponsiveBubble(Label bubble) {

        bubble.setWrapText(true);
        bubble.setMinWidth(0);

        bubble.maxWidthProperty().bind(
                Bindings.createDoubleBinding(
                        () -> Math.max(
                                MIN_BUBBLE_WIDTH,
                                Math.min(
                                        MAX_BUBBLE_WIDTH,
                                        (
                                                scrollPane.getViewportBounds()
                                                        .getWidth() - 50
                                        ) * 0.65
                                )
                        ),
                        scrollPane.viewportBoundsProperty()
                )
        );
    }


    // checking whether the user is near the bottom
    private boolean isNearBottom() {

        double contentHeight =
                messageBox.getLayoutBounds().getHeight();

        double viewportHeight =
                scrollPane.getViewportBounds().getHeight();

        double scrollableHeight =
                Math.max(0, contentHeight - viewportHeight);

        // no scrolling needed when all messages fit
        if (scrollableHeight == 0) {
            return true;
        }

        double scrollRange =
                scrollPane.getVmax() - scrollPane.getVmin();

        if (scrollRange <= 0) {
            return true;
        }

        double scrollProgress =
                (scrollPane.getVvalue() - scrollPane.getVmin())
                        / scrollRange;

        double distanceFromBottom =
                (1.0 - scrollProgress) * scrollableHeight;

        return distanceFromBottom <= SCROLL_THRESHOLD;
    }



    // automatically scroll to the latest message
    private void scrollToBottom() {

        Platform.runLater(() -> {

            // update the message container layout
            messageBox.applyCss();
            messageBox.layout();
            scrollPane.layout();

            // move the scrollbar to the bottom
            scrollPane.setVvalue(scrollPane.getVmax());

            // clear new message notifications
            clearUnreadMessages();
        });
    }



    // preserving the current conversation reading position
    private void preserveScrollPosition(double previousOffset) {

        Platform.runLater(() -> {

            messageBox.applyCss();
            messageBox.layout();
            scrollPane.layout();

            double contentHeight =
                    messageBox.getLayoutBounds().getHeight();

            double viewportHeight =
                    scrollPane.getViewportBounds().getHeight();

            double scrollableHeight =
                    Math.max(0, contentHeight - viewportHeight);

            if (scrollableHeight == 0) {
                return;
            }

            double scrollRange =
                    scrollPane.getVmax() - scrollPane.getVmin();

            double newValue = scrollPane.getVmin()
                    + (previousOffset / scrollableHeight)
                    * scrollRange;

            scrollPane.setVvalue(
                    Math.max(
                            scrollPane.getVmin(),
                            Math.min(scrollPane.getVmax(), newValue)
                    )
            );
        });
    }


    // calculating the current vertical scroll offset
    private double getScrollOffset() {

        double contentHeight =
                messageBox.getLayoutBounds().getHeight();

        double viewportHeight =
                scrollPane.getViewportBounds().getHeight();

        double scrollableHeight =
                Math.max(0, contentHeight - viewportHeight);

        double scrollRange =
                scrollPane.getVmax() - scrollPane.getVmin();

        if (scrollRange <= 0) {
            return 0;
        }

        double scrollProgress =
                (scrollPane.getVvalue() - scrollPane.getVmin())
                        / scrollRange;

        return scrollProgress * scrollableHeight;
    }


    // this makes a banner that shows the date in the middle
    private void addDateBanner() {

        String dateText = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("EEEE, MMMM d"));

        Label banner = new Label(dateText);
        banner.getStyleClass().add("date-banner");

        Separator leftLine = new Separator();
        Separator rightLine = new Separator();

        HBox.setHgrow(leftLine, Priority.ALWAYS);
        HBox.setHgrow(rightLine, Priority.ALWAYS);

        HBox centerBox = new HBox(12, leftLine, banner, rightLine);
        centerBox.setAlignment(Pos.CENTER);
        centerBox.setPadding(new Insets(10, 0, 15, 0));

        messageBox.getChildren().add(centerBox);
    }




    // normal message bubble (right = mine, left = others)
    private void addTheMessage(String enterText, boolean isMine) {

        // remember the user's position before adding a message
        boolean shouldAutoScroll = isMine || isNearBottom();
        double previousOffset = getScrollOffset();

        String sender = "";
        String message = enterText;

        String time = LocalTime.now()
                .format(DateTimeFormatter.ofPattern("hh:mm a"));

        // separate the timestamp from incoming messages
        int timeIndex = message.lastIndexOf("  (");

        if (!isMine && timeIndex >= 0 && message.endsWith(")")) {
            time = message.substring(timeIndex + 3, message.length() - 1);
            message = message.substring(0, timeIndex);
        }

        // separate the sender name from the message
        int nameIndex = message.indexOf(": ");

        if (nameIndex >= 0) {
            sender = message.substring(0, nameIndex);
            message = message.substring(nameIndex + 2);
        }

        Label bubble = new Label(message);

        // allow long messages to wrap
        configureResponsiveBubble(bubble);

        Label timestamp = new Label(time);
        timestamp.getStyleClass().add("timestamp");

        VBox messageContent = new VBox(5);

        HBox containerForBubble = new HBox(10);
        containerForBubble.setPadding(new Insets(3, 0, 3, 0));

        if (isMine) {

            // outgoing message
            bubble.getStyleClass().add("outgoing-bubble");

            messageContent.setAlignment(Pos.CENTER_RIGHT);
            messageContent.getChildren().addAll(bubble, timestamp);

            containerForBubble.setAlignment(Pos.CENTER_RIGHT);
            containerForBubble.getChildren().add(messageContent);

        } else {

            // incoming message
            bubble.getStyleClass().add("incoming-bubble");

            Label senderName = new Label(sender);
            senderName.getStyleClass().add("sender-name");

            // create an avatar using the sender's first initial
            String initial = sender.isBlank()
                    ? "?"
                    : sender.substring(0, 1).toUpperCase();

            Label avatar = new Label(initial);
            avatar.setMinSize(36, 36);
            avatar.setMaxSize(36, 36);
            avatar.setAlignment(Pos.CENTER);
            avatar.getStyleClass().add("avatar");

            messageContent.setAlignment(Pos.CENTER_LEFT);
            messageContent.getChildren().addAll(
                    senderName, bubble, timestamp
            );

            containerForBubble.setAlignment(Pos.TOP_LEFT);
            containerForBubble.getChildren().addAll(
                    avatar, messageContent
            );
        }


        messageBox.getChildren().add(containerForBubble);

// intelligent message scrolling
        if (shouldAutoScroll) {

            scrollToBottom();

        } else {

            preserveScrollPosition(previousOffset);

            // count incoming messages while reading older messages
            if (!isMine) {

                registerUnreadMessage();
            }
        }

    }




    // system messages - centered
    private void addCenterMessage(String text) {

        // remember the current reading position
        boolean shouldAutoScroll = isNearBottom();
        double previousOffset = getScrollOffset();

        // remove the system prefix from the displayed message
        if (text.startsWith("[System]")) {
            text = text.substring("[System]".length()).trim();
        }

        Label msg = new Label(text);
        msg.setWrapText(true);

        msg.maxWidthProperty().bind(
                Bindings.createDoubleBinding(
                        () -> Math.max(
                                0,
                                Math.min(
                                        500,
                                        scrollPane.getViewportBounds()
                                                .getWidth() * 0.85
                                )
                        ),
                        scrollPane.viewportBoundsProperty()
                )
        );

        msg.getStyleClass().add("system-message");

        HBox box = new HBox(msg);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(5));

        messageBox.getChildren().add(box);

// intelligent system message scrolling
        if (shouldAutoScroll) {

            scrollToBottom();

        } else {

            preserveScrollPosition(previousOffset);
        }
    }


    // lunch the javafx app...
    public static void main(String[] args) {
        launch();
    }
}
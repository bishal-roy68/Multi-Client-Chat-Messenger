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
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import javafx.scene.Scene;

import javafx.scene.control.TextField;
import javafx.scene.control.Button;
import java.util.prefs.Preferences;

// class for chat Window
public class ChatWindow extends Application {
    private VBox messageBox;
    private TextField inputInField;
    private PrintWriter out;
    private ScrollPane scrollPane;

    // new UI components for V2.0
    private Label profileName;
    private Label connectionStatus;
    private VBox onlineUsersBox;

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
// message input field
        inputInField = new TextField();
        inputInField.setPromptText("Type a message...");
        inputInField.setPrefHeight(44);
        inputInField.getStyleClass().add("message-input");
        Button sendtheButton = new Button("Send");
        sendtheButton.setPrefSize(85, 44);
        sendtheButton.getStyleClass().add("send-button");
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
        chatSection.setCenter(scrollPane);
        chatSection.setBottom(inputArea);

// adding sections to the main layout
        layout.setLeft(createSidebar());
        layout.setCenter(chatSection);
        layout.setBottom(createStatusBar());

        // application window
        viewScence = new Scene(layout, 1000, 700);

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


        //connect to server
        try {
            // local host and connect the server
            Socket newSock = new Socket("localhost", 1234);
            out = new PrintWriter(newSock.getOutputStream(), true);

            BufferedReader inFromServer = new BufferedReader(
                    new InputStreamReader(newSock.getInputStream()));

            // it will pop dialog box before starting the chatWindow
            TextInputDialog newMessageDialogBox = new TextInputDialog();
            newMessageDialogBox.setTitle("Welcome to RoyChat");
            newMessageDialogBox.setHeaderText("Connect. Chat. Stay Connected.");
            newMessageDialogBox.setContentText("Enter your username:");

            String username;
                    username = newMessageDialogBox.showAndWait().orElse("Anonymous user");
            currentUsername = username;
            out.println(username);

            // update the profile and connection status
            profileName.setText(username);
            connectionStatus.setText("● Connected to server");
            connectionStatus.getStyleClass().remove("status-connecting");
            connectionStatus.getStyleClass().add("status-connected");


// Listen for messages from the server
            Thread listenTheThread = new Thread(() -> {

                try {

                    String serverMessage;

                    while ((serverMessage = inFromServer.readLine()) != null) {

                        // receive the assigned username from the server
                        if (serverMessage.startsWith("[NAME]")) {

                            String assignedName = serverMessage
                                    .substring("[NAME]".length());

                            Platform.runLater(() -> {
                                currentUsername = assignedName;
                                profileName.setText(assignedName);
                            });

                            continue;
                        }

                        // receive the updated online user list
                        if (serverMessage.startsWith("[USERS]")) {

                            String users = serverMessage
                                    .substring("[USERS]".length());

                            Platform.runLater(() -> updateOnlineUsers(users));

                            continue;
                        }

                        // add timestamp to normal and system messages
                        String timeNow = LocalTime.now()
                                .format(DateTimeFormatter.ofPattern("hh:mm a"));

                        String msgWithTime =
                                serverMessage + "  (" + timeNow + ")";

                        // center system/delivered messages
                        if (serverMessage.startsWith("[System]")
                                || serverMessage.startsWith("[Delivered")) {

                            Platform.runLater(
                                    () -> addCenterMessage(msgWithTime)
                            );

                        } else {

                            // normal messages go left side
                            Platform.runLater(
                                    () -> addTheMessage(msgWithTime, false)
                            );
                        }
                    }

                } catch (Exception ex) {

                    System.out.println("Disconnected...");
                }
            });




            // after clicking send -- it will print
            sendtheButton.setOnAction(e -> {
                String messageFor = inputInField.getText();
                if(!messageFor.isEmpty()){
                    addTheMessage("Me: " + messageFor, true);
                    out.println(messageFor);

                    System.out.println("Sent: " + messageFor);
                    inputInField.clear();
                }
            });

            // thread
            listenTheThread.setDaemon(true);
            listenTheThread.start();

        } catch (Exception e) {
            System.out.println("Cannot connect... something is not right");

            connectionStatus.setText("● Connection failed");
            connectionStatus.getStyleClass().removeAll(
                    "status-connecting", "status-connected"
            );
            connectionStatus.getStyleClass().add("status-disconnected");

            inputInField.setDisable(true);
            sendtheButton.setDisable(true);
        }
    }



    // creating the left sidebar
    private VBox createSidebar() {

        VBox sidebar = new VBox(18);
        sidebar.setPrefWidth(230);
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

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label version = new Label("RoyChat V2.0");
        version.getStyleClass().add("secondary-text");
        version.setStyle("-fx-font-size: 12;");

        HBox statusBar = new HBox(10, connectionStatus, spacer, version);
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
        bubble.setWrapText(true);
        bubble.setMaxWidth(380);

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
    }




    // system messages - centered
    private void addCenterMessage(String text) {

        // remove the system prefix from the displayed message
        if (text.startsWith("[System]")) {
            text = text.substring("[System]".length()).trim();
        }

        Label msg = new Label(text);
        msg.setWrapText(true);
        msg.setMaxWidth(400);
        msg.getStyleClass().add("system-message");

        HBox box = new HBox(msg);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(5));

        messageBox.getChildren().add(box);
    }


    // lunch the javafx app...
    public static void main(String[] args) {
        launch();
    }
}
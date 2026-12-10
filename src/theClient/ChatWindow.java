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

    @Override
    public void start(Stage theStage) {


// chat bubble container
        messageBox = new VBox(12);
        messageBox.setPadding(new Insets(20));
        messageBox.setStyle("-fx-background-color: #FFFFFF;");

// scrollpane
        scrollPane = new ScrollPane(messageBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle(
                "-fx-background: #FFFFFF;" +
                        "-fx-background-color: #FFFFFF;" +
                        "-fx-border-color: transparent;"
        );

// message input field
        inputInField = new TextField();
        inputInField.setPromptText("Type a message...");
        inputInField.setPrefHeight(44);
        inputInField.setStyle(
                "-fx-background-color: #F1F5F9;" +
                        "-fx-background-radius: 10;" +
                        "-fx-padding: 12;" +
                        "-fx-font-size: 14;"
        );

        Button sendtheButton = new Button("Send");
        sendtheButton.setPrefSize(85, 44);
        sendtheButton.setStyle(
                "-fx-background-color: #2563EB;" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 10;" +
                        "-fx-font-weight: bold;" +
                        "-fx-cursor: hand;"
        );

// message input area
        HBox inputArea = new HBox(10, inputInField, sendtheButton);
        inputArea.setPadding(new Insets(15));
        inputArea.setAlignment(Pos.CENTER);
        inputArea.setStyle("-fx-background-color: #FFFFFF;");

        HBox.setHgrow(inputInField, Priority.ALWAYS);

// send message using the Enter key
        inputInField.setOnAction(e -> sendtheButton.fire());

// main application layout
        BorderPane layout = new BorderPane();
        layout.setStyle("-fx-background-color: #FFFFFF;");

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
        Scene viewScence = new Scene(layout, 1000, 700);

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
            out.println(username);

            // update the profile and connection status
            profileName.setText(username);
            connectionStatus.setText("● Connected to server");
            connectionStatus.setStyle(
                    "-fx-text-fill: #16A34A;" +
                            "-fx-font-size: 12;"
            );

            // Listen for message from server
            Thread listenTheThread = new Thread(() -> {
                try {
                    String serverMessage;
                    while ((serverMessage = inFromServer.readLine()) != null) {
                        String timeNow = LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a"));
                        String msgWithTime = serverMessage + "  (" + timeNow + ")";

                        // center system/delivered messages
                        if (serverMessage.startsWith("[System]") || serverMessage.startsWith("[Delivered")) {
                            Platform.runLater(() -> addCenterMessage(msgWithTime));
                        } else {
                            // normal messages go left side
                            Platform.runLater(() -> addTheMessage(msgWithTime, false));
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
            connectionStatus.setStyle(
                    "-fx-text-fill: #DC2626;" +
                            "-fx-font-size: 12;"
            );

            inputInField.setDisable(true);
            sendtheButton.setDisable(true);
        }
    }


    // creating the left sidebar
    private VBox createSidebar() {

        VBox sidebar = new VBox(18);
        sidebar.setPrefWidth(230);
        sidebar.setPadding(new Insets(20));
        sidebar.setStyle("-fx-background-color: #F1F5F9;");

        Label appName = new Label("RoyChat");
        appName.setStyle(
                "-fx-font-size: 26;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #2563EB;"
        );

        Label conversations = new Label("CONVERSATIONS");
        conversations.setStyle(
                "-fx-font-size: 11;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #64748B;"
        );

        Label generalChat = new Label("#  General Chat");
        generalChat.setMaxWidth(Double.MAX_VALUE);
        generalChat.setStyle(
                "-fx-background-color: #DBEAFE;" +
                        "-fx-background-radius: 8;" +
                        "-fx-padding: 12;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #2563EB;"
        );

        Label onlineTitle = new Label("ONLINE USERS");
        onlineTitle.setStyle(
                "-fx-font-size: 11;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #64748B;"
        );

        // online users will be implemented on Day 4
        onlineUsersBox = new VBox(10);

        Label placeholder = new Label("Coming soon");
        placeholder.setStyle("-fx-text-fill: #64748B;");
        onlineUsersBox.getChildren().add(placeholder);

        // pushes the profile section to the bottom
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        profileName = new Label("Guest");
        profileName.setStyle(
                "-fx-font-size: 14;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #1E293B;"
        );

        Label profileText = new Label("My profile");
        profileText.setStyle("-fx-text-fill: #64748B;");

        VBox profileBox = new VBox(4, profileName, profileText);

        sidebar.getChildren().addAll(
                appName,
                new Separator(),
                conversations,
                generalChat,
                new Separator(),
                onlineTitle,
                onlineUsersBox,
                spacer,
                new Separator(),
                profileBox
        );

        return sidebar;
    }


    // creating the chat header
    private VBox createChatHeader() {

        Label chatTitle = new Label("General Chat");
        chatTitle.setStyle(
                "-fx-font-size: 22;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #0F172A;"
        );

        Label chatDescription = new Label("Public conversation");
        chatDescription.setStyle(
                "-fx-font-size: 12;" +
                        "-fx-text-fill: #64748B;"
        );

        VBox header = new VBox(5, chatTitle, chatDescription);
        header.setPadding(new Insets(18, 20, 18, 20));

        header.setStyle(
                "-fx-background-color: #FFFFFF;" +
                        "-fx-border-color: #E2E8F0;" +
                        "-fx-border-width: 0 0 1 0;"
        );

        return header;
    }


    // creating the bottom status bar
    private HBox createStatusBar() {

        connectionStatus = new Label("Connecting to server...");
        connectionStatus.setStyle(
                "-fx-text-fill: #64748B;" +
                        "-fx-font-size: 12;"
        );

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label version = new Label("RoyChat V2.0");
        version.setStyle(
                "-fx-text-fill: #64748B;" +
                        "-fx-font-size: 12;"
        );

        HBox statusBar = new HBox(10, connectionStatus, spacer, version);
        statusBar.setAlignment(Pos.CENTER_LEFT);
        statusBar.setPadding(new Insets(8, 15, 8, 15));

        statusBar.setStyle(
                "-fx-background-color: #F8FAFC;" +
                        "-fx-border-color: #E2E8F0;" +
                        "-fx-border-width: 1 0 0 0;"
        );

        return statusBar;
    }



    // this makes a banner that shows the date in the middle
    private void addDateBanner() {

        String dateText = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("EEEE, MMMM d"));

        Label banner = new Label(dateText);

        banner.setStyle(
                "-fx-font-size: 12;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #64748B;"
        );

        Separator leftLine = new Separator();
        Separator rightLine = new Separator();

        HBox.setHgrow(leftLine, Priority.ALWAYS);
        HBox.setHgrow(rightLine, Priority.ALWAYS);

        HBox centerBox = new HBox(12, leftLine, banner, rightLine);
        centerBox.setAlignment(Pos.CENTER);
        centerBox.setPadding(new Insets(10, 0, 15, 0));

        // adding the banner before any chat messages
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
        timestamp.setStyle(
                "-fx-font-size: 10;" +
                        "-fx-text-fill: #94A3B8;"
        );

        VBox messageContent = new VBox(5);

        HBox containerForBubble = new HBox(10);
        containerForBubble.setPadding(new Insets(3, 0, 3, 0));

        if (isMine) {

            // outgoing message
            bubble.setStyle(
                    "-fx-padding: 12 16;" +
                            "-fx-background-color: #2563EB;" +
                            "-fx-background-radius: 16 16 4 16;" +
                            "-fx-text-fill: white;" +
                            "-fx-font-size: 14;"
            );

            messageContent.setAlignment(Pos.CENTER_RIGHT);
            messageContent.getChildren().addAll(bubble, timestamp);

            containerForBubble.setAlignment(Pos.CENTER_RIGHT);
            containerForBubble.getChildren().add(messageContent);

        } else {

            // incoming message
            bubble.setStyle(
                    "-fx-padding: 12 16;" +
                            "-fx-background-color: #F1F5F9;" +
                            "-fx-background-radius: 16 16 16 4;" +
                            "-fx-text-fill: #1E293B;" +
                            "-fx-font-size: 14;"
            );

            Label senderName = new Label(sender);
            senderName.setStyle(
                    "-fx-font-size: 12;" +
                            "-fx-font-weight: bold;" +
                            "-fx-text-fill: #475569;"
            );

            // create an avatar using the sender's first initial
            String initial = sender.isBlank()
                    ? "?"
                    : sender.substring(0, 1).toUpperCase();

            Label avatar = new Label(initial);
            avatar.setMinSize(36, 36);
            avatar.setMaxSize(36, 36);
            avatar.setAlignment(Pos.CENTER);

            avatar.setStyle(
                    "-fx-background-color: #DBEAFE;" +
                            "-fx-background-radius: 50;" +
                            "-fx-text-fill: #2563EB;" +
                            "-fx-font-size: 15;" +
                            "-fx-font-weight: bold;"
            );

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


    // system/delivered messages - centered
    private void addCenterMessage(String text) {

        // remove the system prefix from the displayed message
        if (text.startsWith("[System]")) {
            text = text.substring("[System]".length()).trim();
        }

        Label msg = new Label(text);
        msg.setWrapText(true);
        msg.setMaxWidth(400);

        msg.setStyle(
                "-fx-padding: 6 14;" +
                        "-fx-background-color: #F1F5F9;" +
                        "-fx-background-radius: 20;" +
                        "-fx-text-fill: #64748B;" +
                        "-fx-font-size: 11;"
        );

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
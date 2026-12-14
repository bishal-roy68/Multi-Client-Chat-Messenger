
/*
 * Final day updated the code from Bishal
 Reference: used partial code idea from textbook...
 * */

package server;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.StringJoiner;
import java.nio.charset.StandardCharsets;

public class ClientHandler extends Thread {

    private final Socket clientSocket;
    private final int clientId;
    private PrintWriter out;
    private String username;

    // maximum time allowed for username registration
    private static final int REGISTRATION_TIMEOUT = 10000;

    // server-side input limits
    private static final int MAX_USERNAME_LENGTH = 24;
    private static final int MAX_MESSAGE_LENGTH = 1000;

    // maximum raw network line length
    private static final int MAX_NETWORK_LINE_LENGTH = 2048;

    // tracks whether this client has successfully joined
    private boolean registered = false;

    // setting up the socket for this client and saving its ID
    public ClientHandler(Socket socket, int id) {
        this.clientSocket = socket;
        this.clientId = id;
    }

    private String getTime() {
        return LocalTime.now()
                .format(DateTimeFormatter.ofPattern("hh:mm a"));
    }


    // sending to only one client
    public synchronized void sendMessage(String msg)
            throws IOException {

        // verify that the connection is available
        if (out == null || clientSocket.isClosed()) {
            throw new IOException("Client connection unavailable");
        }

        // send the message
        out.println(msg);

        // detect failed socket writes
        if (out.checkError()) {
            throw new IOException("Failed to send message");
        }
    }



    // safely closing the client connection
    private void closeConnection() {

        try {

            clientSocket.close();

        } catch (IOException ex) {

            System.out.println(
                    "[Error] Could not close Client "
                            + clientId + ": " + ex.getMessage()
            );
        }
    }


    // getting the username of this client
    public String getUsername() {
        return username;
    }

    // checking if a username is already being used
    private boolean isUsernameTaken(String name) {

        for (ClientHandler handler : ChatServer.clientList) {

            if (name.equalsIgnoreCase(handler.getUsername())) {
                return true;
            }
        }

        return false;
    }

    // truncate text without splitting a surrogate pair
    private String truncateText(String text, int maxLength) {

        if (text.length() <= maxLength) {
            return text;
        }

        int end = maxLength;

        if (Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }

        return text.substring(0, end);
    }

    // create a valid and unique username
    private String createUniqueUsername(String requestedName) {

        String baseName = requestedName.strip();

        // remove reserved protocol characters and control characters
        baseName = baseName.replaceAll(
                "[|:\\[\\]\\p{Cntrl}]", ""
        ).strip();

        if (baseName.isBlank()) {
            baseName = "Anonymous user";
        }

        // enforce the username length limit
        baseName = truncateText(baseName, MAX_USERNAME_LENGTH);

        String uniqueName = baseName;
        int number = 2;

        // ensure duplicate usernames remain unique
        while (isUsernameTaken(uniqueName)) {

            String suffix = " (" + number + ")";

            int availableLength =
                    MAX_USERNAME_LENGTH - suffix.length();

            uniqueName =
                    truncateText(baseName, availableLength) + suffix;

            number++;
        }

        return uniqueName;
    }


    // read a network line with a strict length limit
    private String readLimitedLine(BufferedReader reader)
            throws IOException {

        StringBuilder line = new StringBuilder();

        int character;

        while ((character = reader.read()) != -1) {

            // end of line
            if (character == '\n') {

                // support Windows-style CRLF line endings
                int length = line.length();

                if (length > 0
                        && line.charAt(length - 1) == '\r') {

                    line.deleteCharAt(length - 1);
                }

                return line.toString();
            }

            // prevent excessively large network input
            if (line.length() >= MAX_NETWORK_LINE_LENGTH) {

                throw new IOException(
                        "Maximum network line length exceeded."
                );
            }

            line.append((char) character);
        }

        // end of connection
        return line.length() == 0 ? null : line.toString();
    }


    @Override
    public void run() {

        try {

            // limit how long an unregistered client can remain connected
            clientSocket.setSoTimeout(REGISTRATION_TIMEOUT);

            // sending messages back to this client
            out = new PrintWriter(
                    clientSocket.getOutputStream(),
                    true,
                    StandardCharsets.UTF_8
            );

            // reading messages coming from the client
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(
                            clientSocket.getInputStream(),
                            StandardCharsets.UTF_8
                    )
            );

            // first message from client should be the username
            String requestedName = readLimitedLine(in);

            // client disconnected before entering a username
            if (requestedName == null) {
                return;
            }

            // remove the read timeout after username submission
            clientSocket.setSoTimeout(0);

            // register the client after username setup
            synchronized (ChatServer.presenceLock) {

                username = createUniqueUsername(requestedName);

                // inform the client of its assigned username
                sendMessage("[NAME]" + username);

                ChatServer.clientList.add(this);
                registered = true;

                System.out.println(
                        "[" + getTime() + "] Client "
                                + clientId + " joined as: "
                                + username
                );

                // letting everyone know someone joined
                broadcastToEveryone(
                        "[System] " + username + " joined the chat."
                );

                // send the updated online user list
                broadcastOnlineUsers();
            }

            String message;


// read and validate incoming messages
            while ((message = readLimitedLine(in)) != null) {

                message = message.strip();

                // ignore empty messages
                if (message.isBlank()) {
                    continue;
                }

                // reject messages exceeding the server limit
                if (message.length() > MAX_MESSAGE_LENGTH) {

                    sendMessage(
                            "[System] Message rejected: maximum length is "
                                    + MAX_MESSAGE_LENGTH + " characters."
                    );

                    continue;
                }

                // reject unsupported control characters
                if (message.matches("(?s).*\\p{Cntrl}.*")) {

                    sendMessage(
                            "[System] Message rejected: unsupported characters."
                    );

                    continue;
                }

                // log activity without exposing message contents
                System.out.println(
                        "[" + getTime() + "] Client "
                                + clientId + " sent a message."
                );

                // broadcast the validated message
                broadcastToOthers(username + ": " + message);
            }



        } catch (SocketTimeoutException ex) {

            System.out.println(
                    "[" + getTime() + "] Client "
                            + clientId
                            + " registration timed out."
            );

        } catch (IOException ex) {

            System.out.println(
                    "[" + getTime() + "] Client "
                            + clientId + " (" + username
                            + ") connection closed: "
                            + ex.getMessage()
            );

        } catch (Exception ex) {

            System.out.println(
                    "[" + getTime() + "] Unexpected error for Client "
                            + clientId + ": " + ex.getMessage()
            );

        } finally {


            synchronized (ChatServer.presenceLock) {

                // only remove clients that successfully joined
                if (registered) {

                    ChatServer.clientList.remove(this);
                    registered = false;

                    // tell everyone someone left
                    broadcastToEveryone(
                            "[System] " + username + " left the chat."
                    );

                    // update the remaining online users
                    broadcastOnlineUsers();
                }
            }

            // close the client socket and release its connection slot
            try {
                closeConnection();
            } finally {
                ChatServer.releaseConnectionSlot();
            }
        }
    }

    // broadcasting the current online user list
    private void broadcastOnlineUsers() {

        StringJoiner users = new StringJoiner("|");

        for (ClientHandler handler : ChatServer.clientList) {
            users.add(handler.getUsername());
        }

        // send a special message containing all online usernames
        broadcastToEveryone("[USERS]" + users.toString());

        System.out.println(
                "[Online Users] " + ChatServer.clientList.size()
        );
    }



    // sending message to all clients
    private void broadcastToEveryone(String msg) {

        for (ClientHandler handler : ChatServer.clientList) {

            try {

                handler.sendMessage(msg);

            } catch (IOException ex) {

                System.out.println(
                        "[Error] Could not send to Client "
                                + handler.clientId
                                + ": " + ex.getMessage()
                );

                // close the failed connection
                handler.closeConnection();
            }
        }
    }





    // sending chat messages to everyone except the sender
    private void broadcastToOthers(String msg) {

        for (ClientHandler handler : ChatServer.clientList) {

            if (handler != this) {

                try {

                    handler.sendMessage(msg);

                } catch (IOException ex) {

                    System.out.println(
                            "[Error] Could not send to Client "
                                    + handler.clientId
                                    + ": " + ex.getMessage()
                    );

                    // close the failed connection
                    handler.closeConnection();
                }
            }
        }
    }


}

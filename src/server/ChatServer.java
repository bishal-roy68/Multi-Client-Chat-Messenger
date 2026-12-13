/*
* Final day updated the code from Bishal
*  Reference: used partial  code idea from textbook...
* */

package server;


import java.net.ServerSocket;
import java.net.Socket;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChatServer {

    // thread-safe list of all connected clients
    public static final CopyOnWriteArrayList<ClientHandler> clientList =
            new CopyOnWriteArrayList<>();

    // counting clients for IDs
    public static int clientCount = 0;

    // synchronizing user registration and presence updates
    public static final Object presenceLock = new Object();

    // just making time format for logs
    static String getTime() {
        return LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a"));
    }

    public static void main(String[] args) {
        int port = 1234;

        try (ServerSocket server = new ServerSocket(port)) {
            System.out.println("=====================================");
            System.out.println("Server is ON!! (Port " + port + ") - " + getTime());
            System.out.println("=====================================");

            // this will keep the server running forever and accept every new client
            while (true) {

                // when a new client connects
                Socket theClient = server.accept();
                clientCount++;

                // simple join log
                System.out.println("[" + getTime() + "] New client (" + clientCount + ") connecting...");

                //making a handler for this client
                ClientHandler handler = new ClientHandler(theClient, clientCount);

                // starting thread for this client
                // the handler will register after receiving the username
                handler.start();
            }

        } catch (IOException ex) {

            System.out.println(
                    "[ERROR] Server connection error: "
                            + ex.getMessage()
            );

        } catch (Exception ex) {

            System.out.println(
                    "[ERROR] Unexpected server error: "
                            + ex.getMessage()
            );
        }
    }
}

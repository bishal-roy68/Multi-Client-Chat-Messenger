/*
* Final day updated the code from Bishal
*  Reference: used partial  code idea from textbook...
* */

package server;


import java.net.ServerSocket;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.concurrent.Semaphore;

import java.net.Socket;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChatServer {

    // server configuration
    private static final String SERVER_HOST = "127.0.0.1";
    private static final int SERVER_PORT = 1234;
    private static final int MAX_CLIENTS = 50;

    // limit simultaneous client connections
    private static final Semaphore connectionSlots =
            new Semaphore(MAX_CLIENTS);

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

    // release a connection slot when a client disconnects
    static void releaseConnectionSlot() {
        connectionSlots.release();
    }

    public static void main(String[] args) {
        try (ServerSocket server = new ServerSocket()) {

            // bind the server to the local machine
            server.bind(
                    new InetSocketAddress(
                            InetAddress.getByName(SERVER_HOST),
                            SERVER_PORT
                    )
            );
            System.out.println("=====================================");
            System.out.println(
                    "RoyChat Server is running at "
                            + SERVER_HOST + ":" + SERVER_PORT
                            + " - " + getTime()
            );
            System.out.println("=====================================");

            // this will keep the server running forever and accept every new client
            while (true) {

                // when a new client connects
                Socket theClient = server.accept();

// reject connections when the server is full
                if (!connectionSlots.tryAcquire()) {

                    System.out.println(
                            "[" + getTime() + "] Connection rejected: server is full."
                    );

                    try {
                        theClient.close();
                    } catch (IOException ex) {
                        System.out.println("[ERROR] Failed to close rejected connection.");
                    }

                    continue;
                }

                clientCount++;

                // simple join log
                System.out.println("[" + getTime() + "] New client (" + clientCount + ") connecting...");

                //making a handler for this client
                ClientHandler handler = new ClientHandler(theClient, clientCount);

                // starting thread for this client
                // the handler will register after receiving the username
                try {

                    handler.start();

                } catch (RuntimeException | Error ex) {

                    releaseConnectionSlot();

                    try {
                        theClient.close();
                    } catch (IOException closeException) {
                        System.out.println("[ERROR] Socket cleanup failed.");
                    }

                    throw ex;
                }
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

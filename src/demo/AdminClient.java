package demo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

public class AdminClient {

    static final String HOST = "localhost";
    static final int PORT = 5000;

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.println("\n===== ParkSync Admin Portal =====");
            System.out.println("1. View All Parking Slots");
            System.out.println("2. Exit");
            System.out.print("Enter choice: ");
            String choice = sc.nextLine().trim();

            if (choice.equals("1")) {
                sendRequest("ADMIN", "VIEW_ALL");
            } else if (choice.equals("2")) {
                System.out.println("Admin logged out. Goodbye!");
                break;
            } else {
                System.out.println("Invalid choice. Please enter 1 or 2.");
            }
        }
        sc.close();
    }

    static void sendRequest(String... lines) {
        try (Socket socket = new Socket(HOST, PORT);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            socket.setSoTimeout(10000);

            for (String line : lines) {
                out.println(line);
            }

            System.out.println();
            String response;
            while ((response = in.readLine()) != null) {
                System.out.println(response);
            }
        } catch (IOException e) {
            System.out.println("Could not communicate with server: " + e.getMessage());
            System.out.println("Make sure ParkSyncServer is running.");
        }
    }
}

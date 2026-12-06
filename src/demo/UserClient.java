package demo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

public class UserClient {

    static final String HOST = "localhost";
    static final int PORT = 5000;

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        while (true) { // menu repeats until Exit
            System.out.println("\n===== ParkSync User Portal =====");
            System.out.println("1. View Available Parking Slots");
            System.out.println("2. Book Parking Slot");
            System.out.println("3. Release Parking Slot");
            System.out.println("4. Exit");
            System.out.print("Enter choice: ");
            String choice = sc.nextLine().trim();

            if (choice.equals("1")) {
                sendRequest("USER", "VIEW");

            } else if (choice.equals("2")) {
                System.out.print("Enter slot number (1-10): ");
                String slot = sc.nextLine().trim();
                System.out.print("Enter username: ");
                String username = sc.nextLine().trim();
                System.out.print("Enter vehicle number: ");
                String vehicle = sc.nextLine().trim();
                sendRequest("USER", "BOOK", slot, username, vehicle);

            } else if (choice.equals("3")) {
                System.out.print("Enter slot number to release (1-10): ");
                String slot = sc.nextLine().trim();
                System.out.print("Enter your username: ");
                String username = sc.nextLine().trim();
                sendRequest("USER", "RELEASE", slot, username);

            } else if (choice.equals("4")) {
                System.out.println("Thank you for using ParkSync. Goodbye!");
                break;

            } else {
                System.out.println("Invalid choice. Please enter 1-4.");
            }
        }
        sc.close();
    }

    // Opens a connection, sends the lines in order, prints the reply, closes.
    static void sendRequest(String... lines) {
        try (Socket socket = new Socket(HOST, PORT);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true); // auto-flush
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            socket.setSoTimeout(10000); // don't hang forever

            for (String line : lines) {
                out.println(line);
            }

            System.out.println("\n--- Server Response ---");
            String response;
            while ((response = in.readLine()) != null) { // server closes the connection when done
                System.out.println(response);
            }
        } catch (IOException e) {
            System.out.println("Could not communicate with server: " + e.getMessage());
            System.out.println("Make sure ParkSyncServer is running.");
        }
    }
}

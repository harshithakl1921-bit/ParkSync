package demo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;

public class ParkSyncServer {

    static final int PORT = 5000;
    static final int TOTAL_SLOTS = 10;

    // Parking data (shared by all client threads)
    static HashMap<Integer, Boolean> slotOccupied = new HashMap<>();
    static HashMap<Integer, String> slotUser = new HashMap<>();
    static HashMap<Integer, String> slotVehicle = new HashMap<>();

    // Only one thread at a time may change/read the parking data
    static final Object LOCK = new Object();

    public static void main(String[] args) {
        for (int i = 1; i <= TOTAL_SLOTS; i++) {
            slotOccupied.put(i, false);
        }

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("ParkSync Server started on port " + PORT);
            System.out.println("Waiting for clients...");

            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("New client connected!");
                new Thread(new ClientHandler(socket)).start(); // one thread per client
            }
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }

    // ---------------- Client handler (one per connection) ----------------
    static class ClientHandler implements Runnable {
        private final Socket socket;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        public void run() {
            try (Socket s = socket;
                 BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                 PrintWriter out = new PrintWriter(s.getOutputStream(), true)) { // true = auto-flush

                s.setSoTimeout(30000); // never wait forever for input

                String role = in.readLine();
                if (role == null) return;
                role = role.trim().toUpperCase();
                System.out.println("Client Role: " + role);

                if (role.equals("USER")) {
                    handleUser(in, out);
                } else if (role.equals("ADMIN")) {
                    handleAdmin(in, out);
                } else {
                    out.println("ERROR: Unknown role.");
                }
            } catch (IOException e) {
                System.out.println("Client error: " + e.getMessage());
            }
            System.out.println("Client disconnected.");
        }

        // USER protocol (client sends, in this exact order):
        //   VIEW    -> USER, VIEW
        //   BOOK    -> USER, BOOK, slot, username, vehicle
        //   RELEASE -> USER, RELEASE, slot, username
        private void handleUser(BufferedReader in, PrintWriter out) throws IOException {
            String action = in.readLine();
            if (action == null) return;
            action = action.trim().toUpperCase();
            System.out.println("User Action: " + action);

            if (action.equals("VIEW")) {
                out.println(viewAvailable());

            } else if (action.equals("BOOK")) {
                String slotText = in.readLine();
                String username = in.readLine();
                String vehicle = in.readLine();
                out.println(bookSlot(slotText, username, vehicle));

            } else if (action.equals("RELEASE")) {
                String slotText = in.readLine();
                String username = in.readLine();
                out.println(releaseSlot(slotText, username));

            } else {
                out.println("ERROR: Unknown action.");
            }
        }

        // ADMIN protocol: ADMIN, VIEW_ALL
        private void handleAdmin(BufferedReader in, PrintWriter out) throws IOException {
            String action = in.readLine();
            if (action == null) return;
            action = action.trim().toUpperCase();
            System.out.println("Admin Action: " + action);

            if (action.equals("VIEW_ALL")) {
                out.println(viewAll());
            } else {
                out.println("ERROR: Unknown admin action.");
            }
        }
    }

    // ---------------- Parking logic ----------------

    static String viewAvailable() {
        synchronized (LOCK) {
            StringBuilder sb = new StringBuilder("Available Parking Slots:\n");
            int count = 0;
            for (int i = 1; i <= TOTAL_SLOTS; i++) {
                if (!slotOccupied.get(i)) {
                    sb.append("Slot ").append(i).append("\n");
                    count++;
                }
            }
            if (count == 0) sb.append("No slots available.\n");
            return sb.toString().trim();
        }
    }

    static String bookSlot(String slotText, String username, String vehicle) {
        int slot = parseSlot(slotText);
        if (slot == -1) return "ERROR: Invalid slot number. Enter 1 to " + TOTAL_SLOTS + ".";
        if (username == null || username.trim().isEmpty()) return "ERROR: Username is required.";
        if (vehicle == null || vehicle.trim().isEmpty()) return "ERROR: Vehicle number is required.";
        username = username.trim();
        vehicle = vehicle.trim().toUpperCase();

        synchronized (LOCK) { // prevents two users booking the same slot
            if (slotOccupied.get(slot)) {
                return "ERROR: Slot " + slot + " is already booked.";
            }
            slotOccupied.put(slot, true);
            slotUser.put(slot, username);
            slotVehicle.put(slot, vehicle);
        }
        System.out.println("Slot " + slot + " booked by " + username);
        return "SUCCESS: Slot " + slot + " booked for " + username + " (Vehicle: " + vehicle + ").";
    }

    static String releaseSlot(String slotText, String username) {
        int slot = parseSlot(slotText);
        if (slot == -1) return "ERROR: Invalid slot number. Enter 1 to " + TOTAL_SLOTS + ".";
        if (username == null || username.trim().isEmpty()) return "ERROR: Username is required.";
        username = username.trim();

        synchronized (LOCK) {
            if (!slotOccupied.get(slot)) {
                return "ERROR: Slot " + slot + " is not booked.";
            }
            if (!slotUser.get(slot).equalsIgnoreCase(username)) {
                return "ERROR: Slot " + slot + " was booked by another user. You cannot release it.";
            }
            slotOccupied.put(slot, false);
            slotUser.remove(slot);
            slotVehicle.remove(slot);
        }
        System.out.println("Slot " + slot + " released by " + username);
        return "SUCCESS: Slot " + slot + " released by " + username + ".";
    }

    static String viewAll() {
        synchronized (LOCK) {
            StringBuilder sb = new StringBuilder("===== ALL PARKING SLOTS =====\n");
            int occupied = 0;
            for (int i = 1; i <= TOTAL_SLOTS; i++) {
                if (slotOccupied.get(i)) {
                    occupied++;
                    sb.append("Slot ").append(i).append(": OCCUPIED  | User: ")
                      .append(slotUser.get(i)).append(" | Vehicle: ")
                      .append(slotVehicle.get(i)).append("\n");
                } else {
                    sb.append("Slot ").append(i).append(": AVAILABLE\n");
                }
            }
            sb.append("-----------------------------\n");
            sb.append("Total Slots    : ").append(TOTAL_SLOTS).append("\n");
            sb.append("Available Slots: ").append(TOTAL_SLOTS - occupied).append("\n");
            sb.append("Occupied Slots : ").append(occupied);
            return sb.toString();
        }
    }

    // Returns slot number 1..10, or -1 if invalid
    static int parseSlot(String text) {
        if (text == null) return -1;
        try {
            int slot = Integer.parseInt(text.trim());
            if (slot >= 1 && slot <= TOTAL_SLOTS) return slot;
        } catch (NumberFormatException e) {
            // fall through
        }
        return -1;
    }
}

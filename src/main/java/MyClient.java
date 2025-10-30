import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class MyClient {

    public static String encrypt(String alphabet, String msg, int pwd) {
        // If the pwd is greater than 26, circle back to the start
        int encryption_step = pwd % alphabet.length();
        char[] charMsg = msg.toUpperCase().toCharArray();
        StringBuilder builder = new StringBuilder();
        // Encrypt each character
        for (int i = 0; i < msg.length(); i++) {
            // Keep the space
            if (charMsg[i] == ' ') {
                builder.append(" ");
                continue;
            }
            // Calculate the new index
            int index = alphabet.indexOf(charMsg[i]);
            // If the result is greater than 26, circle back to the start
            int cipherIndex = (index + encryption_step) % alphabet.length();
            // Encrypt
            builder.append(alphabet.charAt(cipherIndex));
        }
        return builder.toString();
    }

    public static void main(String[] args) {
        // For testing encrypt method
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

        if (args.length != 2) {
            System.err.println("Invalid arguments, exiting...");
            System.exit(1);
        }

        String ip = args[0];
        int port = (int) Double.parseDouble(args[1]);

        if (ip.equals("127.0.0.1") || ip.equals("::1") || ip.equalsIgnoreCase("localhost")) {
            System.err.println("Can't connect to localhost, must connect to a different machine");
            return;
        }
        System.out.println("Connecting to " + ip + ":" + port + "\n");

        boolean ifStop = false;
        // Instantiate Socket connection
        try (Socket client = new Socket(ip, port)) {
            System.out.println("Session has been established.");
            // Instantiate the scanner
            Scanner scanner = new Scanner(System.in);
            // Prepare an input reader
            try(BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(client.getInputStream()))) {
                // Prepare an output writer
                try(BufferedWriter bufferedWriter = new BufferedWriter(new OutputStreamWriter(client.getOutputStream()))) {
                    // Start sending commands
                    String input;
                    while(!ifStop) {

                        System.out.print(">");
                        input = scanner.nextLine();

                        bufferedWriter.write(input.trim());
                        // Since the server is using readLine() to read, so we must add
                        // the newLine() here to avoid the block.
                        bufferedWriter.newLine();
                        bufferedWriter.flush();

                        // Read the response from the server
                        String response = bufferedReader.readLine();
                        System.out.println(response);
                        // Quit
                        if(response.equals("Server: BYE") ||
                                response.equals("Connection rejected: connection from same host")) {
                            ifStop = true;
                        }

                    }
                    System.out.println("Session is terminated.");
                } catch (IOException e) {
                    System.err.println("Failed to open the writer");
                }
            } catch (IOException e) {
                System.err.println("Failed to open the reader");
            }
        } catch (IOException e) {
            System.err.println("Failed to connect to the server");
        }
        // I'm using try-with-resources grammar, all resources will be closed automatically.
    }
}

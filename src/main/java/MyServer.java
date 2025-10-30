import java.io.*;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.UnknownHostException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class MyServer {

    // A logger to log the messages into a log file
    private static class Logger implements Closeable{

        private final BufferedWriter writer;

        public Logger(String file) throws IOException {
            this.writer = new BufferedWriter(new FileWriter(new File(file)));
        }

        public void log(String message, boolean time) {
            // Use formatted time
            LocalDateTime now = LocalDateTime.now();
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            String formatted = now.format(formatter);
            try {
                // Some logs don't need the timestamp
                if (time) {
                    writer.write(message + " at: " + formatted);
                } else{
                    writer.write(message);
                }
                writer.newLine();
                writer.flush();
            } catch (IOException e) {
                System.err.println("Failed to log: " + message);
            }
        }

        // Close the resource
        @Override
        public void close() throws IOException {
            try {
                writer.close();
            } catch (IOException e) {
                System.err.println("Failed to close the writer");
            }
        }
    }

    public static void main(String[] args) {

        // Prepare the alphabet
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

        if (args.length != 1) {
            System.err.println("No ports given, exiting...");
            System.exit(1);
        }

        int port = (int) Double.parseDouble(args[0]);
        // Cipher default password
        int pwd = 3;

        // Decrypted messages
        // Encryption as the key, decryption as the value
        Map<String, String> messages = new HashMap<>();

        // Initialize the loggers
        Logger operationsLogger = null;
        Logger archiveLogger = null;


        // Initialize
        try {
            operationsLogger = new Logger("operations.txt");
            archiveLogger = new Logger("archive.txt");
        } catch (IOException e) {
            System.err.println("Failed to open Logger: " + e.getMessage());
            System.exit(1);
        }

        try {
           InetAddress localHost = InetAddress.getLocalHost();
           System.out.println("Server name: " + localHost.getHostName());
           System.out.println("Server IP: " + localHost.getHostAddress() + "\n");

            // Instantiate the Server Socket
            try (ServerSocket server = new ServerSocket(port)) {
               while (true) {
                   // Start listening
                   Socket socket = server.accept();

                   // Get the client info
                   // Use substring because Socket returns the hostname with the IP address with a "/"
                   // We must Extract the IP address from that string
                   String IP = String.valueOf(socket.getInetAddress());
                   int index = IP.indexOf("/");
                   String clientIP = IP.substring(index + 1);
                   if (
                       clientIP.equals(localHost.getHostAddress()) ||
                       clientIP.equals("127.0.0.1") ||
                       clientIP.equals("::1") ||
                       clientIP.equalsIgnoreCase("localhost")
                   ) {
                       System.err.println("Connection rejected: client from localhost (" + clientIP + ")");

                       try(BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()))) {
                           // Quick sends a fail message back to the client
                           out.write("Connection rejected: connection from same host");
                           out.newLine();
                           out.flush();
                       } catch (IOException ignored) {
                           System.err.println("Failed to open outputStream");
                       }
                       socket.close();
                       break;
                   }

                   String clientInfo = "Client " + clientIP + " is connected";
                   System.out.println(clientInfo);

                   // Start logging
                   operationsLogger.log("*****************************************", false);
                   operationsLogger.log(clientInfo, true);

                   archiveLogger.log("*****************************************", false);
                   archiveLogger.log(clientInfo, true);

                   // Read the input stream
                   try(BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()))){
                       // Write back to the client
                       try(BufferedWriter bufferedWriter = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()))){
                           String s;
                           // Boolean to ensure write the header once in the log file
                           boolean written = false;
                           boolean written1 = false;
                           // Student for the current connection
                           String student = "";

                           // Read the command from the client
                           while((s = bufferedReader.readLine()) != null) {
                               // Split by any number of space
                               String[] inputs = s.trim().split(" +");
                               // Regular expression for the 2nd parameter
                               String regex2nd = "(?i)^type[0-4]$";
                               // Regular expression for the 3rd parameter
                               String regex3rd = "\\d+";

                               // Safety check
                               if(
                                   inputs.length < 3 ||
                                   !inputs[0].toUpperCase().equals("CSI4118") ||
                                   !inputs[1].matches(regex2nd) ||
                                   !inputs[2].matches(regex3rd)
                               ) {
                                   bufferedWriter.write("Server: Invalid input");
                                   bufferedWriter.newLine();
                                   bufferedWriter.flush();
                                   continue;
                               }

                               // Get the command type
                               String type = String.valueOf(inputs[1].charAt(4));

                               // Show error if type3 missing the 4th parameter
                               if (inputs.length < 4 && type.equals("3")) {
                                   bufferedWriter.write("Server: Parameter missing");
                                   bufferedWriter.newLine();
                                   bufferedWriter.flush();
                                   continue;
                               }

                               // If using different student number
                               if (student.isEmpty()) {
                                   student = inputs[2];
                               }
                               if (!inputs[2].equalsIgnoreCase(student)) {
                                   bufferedWriter.write("Only the student: " + student + " is allowed for this operation");
                                   bufferedWriter.newLine();
                                   bufferedWriter.flush();
                                   continue;
                               }

                               // Log the header once
                               if (!written) {
                                   operationsLogger.log("Student: " + inputs[2], false);
                                   operationsLogger.log("Commands: ", false);
                                   written = true;
                               }
                               if (!written1) {
                                   archiveLogger.log("Student: " + inputs[2], false);
                                   archiveLogger.log("Messages: ", false);
                                   written1 = true;
                               }

                               // Log commands to the operations file
                               operationsLogger.log(Arrays.toString(inputs), true);

                               // Check commands
                               switch (type) {
                                   // Record the password and reply OK
                                   case "0":
                                       // If the password is set
                                       if (inputs.length == 4 && !inputs[3].trim().isEmpty()) {
                                           // If pwd < 1
                                           if ((int) Double.parseDouble(inputs[3]) < 1) {
                                               bufferedWriter.write("Server: Invalid password range");
                                               bufferedWriter.newLine();
                                               bufferedWriter.flush();
                                               continue;
                                           }
                                           // Set password
                                           pwd = (int) Double.parseDouble(inputs[3]);
                                       }
                                       // Otherwise the default wpd is 3
                                       bufferedWriter.write("Server: OK");
                                       bufferedWriter.newLine();
                                       bufferedWriter.flush();
                                       break;
                                   case "1":
                                       // Client's IP Address
                                       bufferedWriter.write("Server: " + clientIP);
                                       bufferedWriter.newLine();
                                       bufferedWriter.flush();
                                       break;
                                   case "2":
                                       // 1-10 count
                                       bufferedWriter.write("Server: 1 2 3 4 5 6 7 8 9 10");
                                       bufferedWriter.newLine();
                                       bufferedWriter.flush();
                                       break;
                                   case "3":
                                       StringBuilder builder = new StringBuilder();
                                       // Extract the cipher from the inputs
                                       for (int i = 3; i < inputs.length; i++) {
                                           builder.append(inputs[i].toUpperCase()).append(" ");
                                       }
                                       // Decrypt
                                       String msg = decrypt(alphabet, builder.toString(), pwd);
                                       // Add to the memory
                                       // Encryption as the key, decryption as the value
                                       messages.put(builder.toString(), msg);
                                       // Log into the archive
                                       archiveLogger.log("Cipher: " + builder.toString(), false);
                                       archiveLogger.log("Text: " + msg, false);

                                       bufferedWriter.write("Server: GOT IT");
                                       bufferedWriter.newLine();
                                       bufferedWriter.flush();
                                       break;
                                   case "4":
                                       bufferedWriter.write("Server: BYE");
                                       bufferedWriter.newLine();
                                       bufferedWriter.flush();
                                       break;
                               }
                           }
                       } catch (IOException e) {
                           System.err.println("Failed to open the writer");
                       }
                   } catch (IOException e) {
                       System.err.println("Failed to open the Reader");
                   }
               }
            } catch (IOException e) {
               System.err.println("Failed to start the server");
            }
        } catch (UnknownHostException e) {
           System.err.println("Unknown host");
        } finally {
            // Close the loggers, other resources will be closed automatically
            try {
                operationsLogger.close();
                archiveLogger.close();
            }  catch (IOException e) {
                System.err.println("Failed to close the Loggers");
            }
        }
    }

    // Method for decryption
    public static String decrypt(String alphabet, String msg, int pwd) {
        // If the pwd is > 26, circle back to the beginning of the alphabet.
        int decryption_step = pwd % alphabet.length();
        char[] charMsg = msg.toUpperCase().toCharArray();
        StringBuilder builder = new StringBuilder();
        // Decrypt each character
        for (int i = 0; i < msg.length(); i++) {
            // Keep the space
            if (charMsg[i] == ' ') {
                builder.append(" ");
                continue;
            }
            // Calculate the new index
            int index = alphabet.indexOf(charMsg[i]);
            // If the result is less than 0, circle back to the start by adding 26
            int cipherIndex = (index - decryption_step + alphabet.length()) % alphabet.length();
            // Encrypt
            builder.append(alphabet.charAt(cipherIndex));
        }
        return builder.toString();
    }
}
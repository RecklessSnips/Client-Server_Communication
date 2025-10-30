import java.io.*;
import java.net.Socket;

public class ImageClient {

    public static void main(String[] args) {
        // Instantiate Socket connection
        try (Socket client = new Socket("192.168.2.28", 8080)) {
            // Send image
            BufferedInputStream imgReader =
                    new BufferedInputStream(new FileInputStream(new File("src/main/preview.jpg")));
            BufferedOutputStream imgWriter =
                    new BufferedOutputStream(new BufferedOutputStream(client.getOutputStream()));

            // Read
            byte[] buffer = new byte[2048];
            int len;
            while((len = imgReader.read(buffer)) != -1) {
                imgWriter.write(buffer, 0, len);
            }
            imgReader.close();
            imgWriter.close();
        } catch (IOException e) {
            System.err.println("Failed to ...");
        }
    }
}

import java.io.*;
import java.net.*;
import java.util.Scanner;

public class ClientStreaming {
    public static void main(String[] args) {
        String hostname = "localhost";
        int port = 9876;

        try (DatagramSocket socket = new DatagramSocket();
             Scanner scanner = new Scanner(System.in)) {

            socket.setSoTimeout(60000); // 1 minuto di timeout
            InetAddress address = InetAddress.getByName(hostname);

            //login
            System.out.println("=== LOGIN ===");
            System.out.print("Username: ");
            String username = scanner.nextLine();
            System.out.print("Password: ");
            String password = scanner.nextLine();

            byte[] sendBuffer = (username + ":" + password).getBytes();
            DatagramPacket packetToSend = new DatagramPacket(
                    sendBuffer, sendBuffer.length, address, port);
            socket.send(packetToSend);

            System.out.println("Richiesta login inviata.");

            byte[] receiveBuffer = new byte[1024];
            DatagramPacket receivePacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);
            socket.receive(receivePacket);

            String response = new String(receivePacket.getData(), 0, receivePacket.getLength());
            System.out.println("SERVER: " + response);

            if (response.contains("LOGIN_FAILED")) {
                System.out.println("\nAccesso negato.");
                return;
            }

            // richiesta del brano da scaricare
            System.out.println("\n=== DOWNLOAD BRANO ===");
            System.out.print("Nome del brano (senza .mp3): ");
            String songName = scanner.nextLine().trim();

            sendBuffer = songName.getBytes();
            packetToSend = new DatagramPacket(sendBuffer, sendBuffer.length, address, port);
            socket.send(packetToSend);

            System.out.println("Richiesta brano inviata.");

            // ricezione del file compkleto e salvataghio
            FileOutputStream fos = new FileOutputStream(songName + "_scaricato.mp3");
            byte[] buffer = new byte[1024];
            int pacchettiRicevuti = 0;

            System.out.println("In attesa del file...");

            while (true) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);

                String check = new String(packet.getData(), 0, packet.getLength());

                // controlla se è il segnale di fine
                if (check.equals("END")) {
                    System.out.println("Segnale END ricevuto.");
                    break;
                }

                // controlla se è un messaggio di errore
                if (check.startsWith("ERRORE:")) {
                    System.out.println("SERVER: " + check);
                    fos.close();
                    new File(songName + "_scaricato.mp3").delete(); // cancella file vuoto
                    return;
                }

                // scrivi i dati nel file
                fos.write(packet.getData(), 0, packet.getLength());
                pacchettiRicevuti++;
            }

            fos.close();
            System.out.println("\n=== RISULTATO ===");
            System.out.println("Download completato!");
            System.out.println("File salvato come: " + songName + "_scaricato.mp3");
            System.out.println("Pacchetti ricevuti: " + pacchettiRicevuti);

        } catch (IOException e) {
            System.err.println("Errore o Timeout: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

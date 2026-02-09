import java.io.*;
import java.net.*;
import java.util.*;

public class ServerStreaming {

    // utenti autorozzati
    public static Map<String, String> utentiAutorizzati = new HashMap<>();
    static {
        utentiAutorizzati.put("Alessio", "Billorosso");
        utentiAutorizzati.put("Daniele", "D'Avino");
        utentiAutorizzati.put("Giulio", "Prelati");
        utentiAutorizzati.put("Jordan", "Squarta");
    }

    //verifichiu le credenziali
    private static boolean verificaCredenziali(String username, String password) {
        return utentiAutorizzati.containsKey(username) &&
                utentiAutorizzati.get(username).equals(password);
    }

    // invio del file
    private static void inviaFileCompleto(DatagramSocket socket, File file,
                                          InetAddress clientAddress, int clientPort) {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buffer = new byte[1024];
            int bytesRead;
            int pacchettiInviati = 0;

            System.out.println(">>> Inizio invio file completo...");

            while ((bytesRead = fis.read(buffer)) != -1) {
                DatagramPacket sendPacket = new DatagramPacket(buffer, bytesRead, clientAddress, clientPort);
                socket.send(sendPacket);
                pacchettiInviati++;


                Thread.sleep(2);
            }

            //invio seganle fine
            byte[] endMsg = "END".getBytes();
            socket.send(new DatagramPacket(endMsg, endMsg.length, clientAddress, clientPort));

            System.out.println("Invio completato! Pacchetti inviati: " + pacchettiInviati);

        } catch (Exception e) {
            System.err.println("Errore durante invio: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        int port = 9876;

        try (DatagramSocket socket = new DatagramSocket(port)) {
            System.out.println("Server UDP (Streaming Musicale) avviato sulla porta " + port);
            System.out.println("Utenti autorizzati: " + utentiAutorizzati.keySet());
            System.out.println("In attesa di richieste...");

            byte[] receiveBuffer = new byte[1024];

            while (true) {
                DatagramPacket receivePacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);
                socket.receive(receivePacket);

                String request = new String(receivePacket.getData(), 0, receivePacket.getLength()).trim();
                InetAddress clientAddress = receivePacket.getAddress();
                int clientPort = receivePacket.getPort();

                System.out.println("\n>>> Richiesta da: " + clientAddress + ":" + clientPort);
                System.out.println(">>> Contenuto: " + request);

                byte[] sendBuffer;

                if (request.contains(":")) {
                    String[] credentials = request.split(":");
                    String username = credentials[0].trim();
                    String password = credentials.length > 1 ? credentials[1].trim() : "";

                    System.out.println(">>> Tentativo di login per: " + username);

                    if (verificaCredenziali(username, password)) {
                        System.out.println("LOGIN RIUSCITO per: " + username);
                        String message = "LOGIN_OK: Accesso consentito. Benvenuto " + username + "!";
                        sendBuffer = message.getBytes();

                        DatagramPacket sendPacket = new DatagramPacket(
                                sendBuffer, sendBuffer.length, clientAddress, clientPort);
                        socket.send(sendPacket);
                    } else {
                        System.out.println("LOGIN FALLITO per: " + username);
                        String message = "LOGIN_FAILED: Credenziali errate. Accesso negato.";
                        sendBuffer = message.getBytes();

                        DatagramPacket sendPacket = new DatagramPacket(
                                sendBuffer, sendBuffer.length, clientAddress, clientPort);
                        socket.send(sendPacket);
                    }
                }
                else {
                    System.out.println(">>> Richiesta download brano: " + request);

                    File musicFile = new File(request + ".mp3");

                    if (musicFile.exists()) {
                        inviaFileCompleto(socket, musicFile, clientAddress, clientPort);
                    } else {
                        String errorMsg = "ERRORE: File " + request + ".mp3 non trovato sul server.";
                        sendBuffer = errorMsg.getBytes();
                        System.out.println("File non trovato: " + request + ".mp3");

                        DatagramPacket sendPacket = new DatagramPacket(
                                sendBuffer, sendBuffer.length, clientAddress, clientPort);
                        socket.send(sendPacket);
                    }
                }

                System.out.println("================================================");
            }

        } catch (IOException e) {
            System.err.println("Errore nel Server: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
package chat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Server {
    private static final Logger logger = LoggerFactory.getLogger(Server.class);
    private static final int PORT = 8080;

    private static final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            logger.info("Сервер запущен на порту {}", PORT);

            while (true) {
                Socket socket = serverSocket.accept();
                logger.info("Подключился новый клиент: {}", socket.getInetAddress());

                ClientHandler handler = new ClientHandler(socket, clients);
                new Thread(handler).start();
            }
        } catch (IOException e) {
            logger.error("Ошибка сервера", e);
        }
    }
}
package chat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.Socket;
import java.util.Map;

public class ClientHandler implements Runnable {
    private static final Logger logger = LoggerFactory.getLogger(ClientHandler.class);

    private final Socket socket;
    private final Map<String, ClientHandler> clients;
    private String nickname;
    private BufferedReader reader;
    private PrintWriter writer;

    public ClientHandler(Socket socket, Map<String, ClientHandler> clients) {
        this.socket = socket;
        this.clients = clients;
    }

    @Override
    public void run() {
        try {
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            writer = new PrintWriter(socket.getOutputStream(), true);

            writer.println("Введите ваш никнейм:");
            nickname = reader.readLine();

            if (nickname == null || nickname.isEmpty()) {
                socket.close();
                return;
            }

            clients.put(nickname, this);
            logger.info("Пользователь {} подключился", nickname);
            writer.println("Добро пожаловать, " + nickname + "! Команды: /list, /msg <ник> <текст>, /all <текст>");

            String message;
            while ((message = reader.readLine()) != null) {
                handleMessage(message);
            }
        } catch (IOException e) {
            logger.error("Ошибка в обработчике клиента", e);

        } finally {
            try {
                if (nickname != null) {
                    clients.remove(nickname);
                    logger.info("Пользователь {} отключился", nickname);
                }
                socket.close();

            } catch (IOException e) {
                logger.error("Ошибка при закрытии сокета", e);
            }
        }
    }

    private void handleMessage(String message) {
        if (message.startsWith("/list")) {
            String list = String.join(", ", clients.keySet());
            writer.println("Пользователи онлайн: " + list);

        } else if (message.startsWith("/msg ")) {
            String[] parts = message.split(" ", 3);

            if (parts.length == 3) {
                String targetNick = parts[1];
                String text = parts[2];
                ClientHandler target = clients.get(targetNick);

                if (target != null) {
                    target.writer.println("[" + nickname + " -> " + targetNick + "]: " + text);
                    writer.println("[" + nickname + " -> " + targetNick + "]: " + text);
                    logger.info("Личное сообщение от {} к {}: {}", nickname, targetNick, text);

                } else {
                    writer.println("Пользователь " + targetNick + " не найден.");
                    logger.warn("Попытка отправить сообщение несуществующему пользователю {}", targetNick);
                }
            }
        } else if (message.startsWith("/all ")) {
            String text = message.substring(5);
            String formatted = "[" + nickname + " -> ALL]: " + text;

            for (ClientHandler client : clients.values()) {
                client.writer.println(formatted);
            }
            logger.info("Широковещательное сообщение от {}: {}", nickname, text);

        } else {
            writer.println("Неизвестная команда. Используйте /list, /msg, /all");
            logger.warn("Пользователь {} ввел неизвестную команду: {}", nickname, message);
        }
    }
}
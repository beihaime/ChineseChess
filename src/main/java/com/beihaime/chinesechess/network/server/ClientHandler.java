package com.beihaime.chinesechess.network.server;

import com.beihaime.chinesechess.game.MoveResult;
import com.beihaime.chinesechess.model.Position;
import com.beihaime.chinesechess.model.RoomStatus;
import com.beihaime.chinesechess.network.protocol.Message;
import com.beihaime.chinesechess.network.protocol.MessageCodec;
import com.beihaime.chinesechess.network.protocol.MessageType;
import com.beihaime.chinesechess.ui.ChessApplication;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private final ObjectMapper mapper = MessageCodec.getMapper();
    private String playerName;
    private BufferedWriter output;
    private BufferedReader input;
    private boolean joinedRoom = false;
    private final GameRoom gameRoom;

    public ClientHandler(Socket socket,GameRoom gameRoom) {
        this.socket = socket;
        this.gameRoom = gameRoom;

    }

    public void handleClient() throws IOException {
        output = new BufferedWriter(
            new OutputStreamWriter(
                    socket.getOutputStream(),
                    StandardCharsets.UTF_8
            )
        );

        input = new BufferedReader(
                new InputStreamReader(
                        socket.getInputStream(),
                        StandardCharsets.UTF_8
                )
        );
    }

    public Message receive() throws IOException {
        String json = input.readLine();
        if (json == null) {
            return null;
        }
        Message message = MessageCodec.decode(json);
        return message;
    }

    public void send(Message message) throws IOException {
        String json = mapper.writeValueAsString(message);
        output.write(json);
        output.newLine();
        output.flush();
    }

    private Message handleMessage(Message message) {
        switch (message.type()) {
            case "JOIN_ROOM" -> {
                if (!gameRoom.getRoom().tryAddPlayer()) {
                    ObjectNode data = mapper.createObjectNode();
                    data.put("reason","Room is fulled");
                    return new Message(MessageType.JOIN_FAILED.name(), data );
                }
                if (gameRoom.getRoom().getPlayerCount() == 2) {
                    gameRoom.getRoom().changeRoomStatus(RoomStatus.READY);
                }
                ChessApplication.getRoomManager().notifyOnRoomChanged();
                playerName = message.data().get("playerName").asText();

                gameRoom.addClientHandler(this);

                ObjectNode data = mapper.createObjectNode();
                data.put("roomId", gameRoom.getRoom().getRoomId());
                data.put("roomName", gameRoom.getRoom().getRoomName());
                data.put("playerCount", gameRoom.getRoom().getPlayerCount());
                data.put("maxPlayers", gameRoom.getRoom().getMaxPlayers());
                data.put("status",String.valueOf(gameRoom.getRoom().getStatus()));
                return new Message(MessageType.JOIN_SUCCESS.name(), data);
            }

            case "MOVE" -> {
                JsonNode fromNode = message.data().get("from");
                JsonNode toNode = message.data().get("to");

                Position from = new Position(fromNode.get("x").asInt(),
                        fromNode.get("y").asInt());
                Position to = new Position(toNode.get("x").asInt(),
                        toNode.get("y").asInt());

                MoveResult result = gameRoom.getGame().move(from,to);
                if (result == MoveResult.SUCCESS) {
                    return new Message(MessageType.MOVE_SUCCESS.name(), message.data());
                }
                return new Message(MessageType.MOVE_FAILED.name(),
                        mapper.createObjectNode().
                                put("reason",
                                        result.toString())
                );


            }


        }
        return null;

    }

    @Override
    public void run() {
        try {
            handleClient();

            Message message;
            while ((message = receive()) != null) {
                Message response = handleMessage(message);

                if (response == null) {
                    continue;
                }

                if (response.type().equals(MessageType.JOIN_SUCCESS.name())) {
                    joinedRoom = true;
                }

                send(response);
            }

        } catch (IOException e) {
            e.printStackTrace();

        } finally {
            try {
                socket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }

            if (joinedRoom) {
                gameRoom.getRoom().tryRemovePlayer();

                switch (gameRoom.getRoom().getPlayerCount()) {
                    case 1 -> gameRoom.getRoom().changeRoomStatus(RoomStatus.WAITING);
                    case 2 -> gameRoom.getRoom().changeRoomStatus(RoomStatus.READY);
                }

                gameRoom.removeClientHandler(this);
                ChessApplication.getRoomManager().notifyOnRoomChanged();

                System.out.println(playerName + " left the room");

                joinedRoom = false;
                playerName = null;
            }
        }
    }
}
package com.beihaime.chinesechess.network.server;

import com.beihaime.chinesechess.game.Game;
import com.beihaime.chinesechess.model.Room;
import com.beihaime.chinesechess.network.protocol.Message;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class GameRoom {
    private final Game game;
    private final Room room;
    private final ArrayList<ClientHandler> clients = new ArrayList<>();

    public GameRoom(Room room) {
        this.game = new Game();
        this.room = room;
    }

    public Game getGame() {
        return game;
    }

    public List<ClientHandler> getClients() {
        return List.copyOf(clients);
    }

    public void addClientHandler(ClientHandler clientHandler){
        this.clients.add(clientHandler);
    }

    public void removeClientHandler(ClientHandler clientHandler){
        this.clients.remove(clientHandler);
    }

    public Room getRoom() {
        return room;
    }


    public void broadcastMessage(Message message) throws IOException {
        for(ClientHandler clientHandler : clients){
            clientHandler.send(message);
        }
    }





}
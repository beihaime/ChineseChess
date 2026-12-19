package com.beihaime.chinesechess.network.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GameServer {
    private final int port;
    private ServerSocket serverSocket;
    private final ExecutorService executor= Executors.newFixedThreadPool(5);
    private final GameRoom gameRoom;

    public GameServer(int port, GameRoom gameRoom) throws IOException {
        this.port = port;
        this.gameRoom = gameRoom;
    }

    public void bind() throws IOException {
        serverSocket = new ServerSocket(port);
    }

    public void start() {
        while(!serverSocket.isClosed()){
            try {
                Socket socket = serverSocket.accept();
                executor.submit(new ClientHandler(socket,gameRoom));
            } catch (SocketException e) {
                if (serverSocket.isClosed()) {
                    break;
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }



    public void stop(){
        try {
            if (serverSocket != null && !serverSocket.isClosed() ) {
                serverSocket.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }finally {
            executor.shutdown();
        }
    }

    public String getIp(){
        return serverSocket.getInetAddress().getHostAddress();
    }


}
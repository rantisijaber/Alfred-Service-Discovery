package com.jaberrantisi.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Getter;

import java.io.*;
import java.net.Socket;

@Getter
public class AlfredConnectionConfig {
    private final String host;
    private final int port;
    private final ObjectMapper mapper;

    public AlfredConnectionConfig(String host, int port) throws IOException {
        this.host = host;
        this.port = port;
        this.mapper = new ObjectMapper().findAndRegisterModules();
    }

    public String connect(String msgJson) throws IOException {
        try (Socket socket = new Socket(this.host, this.port);
             BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
             BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            socket.setSoTimeout(5000);
            writer.write(msgJson);
            writer.newLine();
            writer.flush();

            return reader.readLine();
        }
    }

}

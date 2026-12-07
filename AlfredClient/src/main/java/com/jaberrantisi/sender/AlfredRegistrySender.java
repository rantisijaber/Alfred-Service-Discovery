package com.jaberrantisi.sender;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.jaberrantisi.config.AlfredConnectionConfig;
import com.jaberrantisi.model.AlfredMessageType;
import com.jaberrantisi.model.AlfredObj;
import com.jaberrantisi.model.AlfredService;

import java.io.IOException;

public class AlfredRegistrySender {
    private final AlfredConnectionConfig config;

    public AlfredRegistrySender(String host, int port) throws IOException {
        this.config = new AlfredConnectionConfig(host, port);
    }

    public AlfredRegistrySender(AlfredConnectionConfig config) {
        this.config = config;
    }


    public String registerService(String serviceName, int ttl) throws IOException {
        AlfredObj alfredObj = AlfredObj.builder()
                .messageType(AlfredMessageType.REGISTRATION)
                .payload(new AlfredService(serviceName, ttl))
                .build();
        String msgJson = this.config.getMapper().writeValueAsString(alfredObj);
        String result = config.connect(msgJson);
        AlfredObj response = config.getMapper()
                .readValue(result, AlfredObj.class);
        return (String) response.getPayload();
    }
}

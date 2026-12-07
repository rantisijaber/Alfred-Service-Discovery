package com.jaberrantisi.sender;

import com.jaberrantisi.config.AlfredConnectionConfig;
import com.jaberrantisi.exception.AlfredQueryException;
import com.jaberrantisi.exception.AlfredSendException;
import com.jaberrantisi.model.AlfredMessageType;
import com.jaberrantisi.model.AlfredObj;
import com.jaberrantisi.model.AlfredQuery;
import com.jaberrantisi.model.AlfredService;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.AllArgsConstructor;

import java.io.*;
import java.net.http.HttpConnectTimeoutException;
import java.security.Key;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;



public class AlfredQuerySender  {
    private final AlfredConnectionConfig config;
    private final Map<String, AtomicInteger> robinMap;

    public AlfredQuerySender(String host, int port, Map<String, AtomicInteger> robinMap) throws IOException {
        this.robinMap = new ConcurrentHashMap<>();
        this.config = new AlfredConnectionConfig(host, port);
    }

    public List<AlfredService> getActiveServices(String name) throws IOException {
        AlfredObj msg = AlfredObj.builder()
                .messageType(AlfredMessageType.QUERY)
                .payload(new AlfredQuery(name, Instant.now()))
                .build();
        String msgJson = config.getMapper().writeValueAsString(msg);
        String strResult = config.connect(msgJson);
        AlfredObj response = config.getMapper()
                    .readValue(strResult, AlfredObj.class);
        List<AlfredService> services = config.getMapper()
                    .convertValue(response.getPayload(), new TypeReference<>() {});
        String serviceName = services.stream()
                .findFirst()
                .map(AlfredService::getServiceName)
                .orElseThrow(() -> new AlfredQueryException("Error: Could not get name of service pool"));
        this.robinMap.computeIfAbsent(serviceName, atomicInt -> new AtomicInteger(0));
        this.robinMap.get(serviceName).getAndIncrement();

        return services;
    }
    //LB
    public AlfredService getService(String name) {
        try {
            List<AlfredService> services = getActiveServices(name);
            if (services.isEmpty()) {
                return null;
            }
            AtomicInteger counter = robinMap.computeIfAbsent(name, k -> new AtomicInteger(0));
            int currPosition = Math.floorMod(counter.getAndIncrement(), services.size());
            return services.get(currPosition);
        } catch (IOException e) {
            throw new AlfredSendException("Error: Could not connect");
        }

        }
}



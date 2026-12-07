package com.jaberrantisi.registry;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jaberrantisi.model.*;
import com.jaberrantisi.protocol.AlfredProtocol;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@ChannelHandler.Sharable
public class AlfredChannelHandler extends ChannelInboundHandlerAdapter {
    private final AlfredServiceManager serviceManager;
    private final AlfredProtocol alfredProtocol;

    @Override
    public void channelRead(ChannelHandlerContext context, Object msg) throws JsonProcessingException {
        String strMsg = (String)msg;
        ObjectMapper protocolMapper = alfredProtocol.getMapper();
        AlfredObj msgObject = protocolMapper.readValue(strMsg, AlfredObj.class);
        AlfredMessageType msgType = msgObject.getMessageType();

        switch (msgType) {
            case AlfredMessageType.REGISTRATION:
                AlfredService service = protocolMapper
                        .convertValue(msgObject.getPayload(), AlfredService.class);
                serviceManager.addService(service);
                context.writeAndFlush(protocolMapper.writeValueAsString(
                        new AlfredObj(AlfredMessageType.REGISTRATION_RESPONSE,
                        "Successfully registered service")));
                context.close();
                break;
            case AlfredMessageType.HEARTBEAT:
                AlfredHeartbeat heartbeat = protocolMapper
                        .convertValue(msgObject.getPayload(), AlfredHeartbeat.class);
                serviceManager.acceptHeartbeat(heartbeat);
                context.writeAndFlush(protocolMapper.writeValueAsString(
                        new AlfredObj(AlfredMessageType.HEARTBEAT_RESPONSE,
                        "Successfully received heartbeat\n")));
                context.close();
                break;
            case AlfredMessageType.QUERY:
                AlfredQuery query = protocolMapper
                        .convertValue(msgObject.getPayload(), AlfredQuery.class);
                String listServices = protocolMapper.writeValueAsString(
                        new AlfredObj(AlfredMessageType.QUERY_RESPONSE,
                        serviceManager.getServiceList(query))) + '\n';
                context.writeAndFlush(listServices);
                context.close();
                break;
            default:
                context.writeAndFlush("Error: Unknown message type -> " + msgType + '\n');
                context.close();
                break;
        }
    }

    @Override
    public void channelActive(ChannelHandlerContext context) {
        System.out.println("Client connected " + context.channel().remoteAddress());
    }

    @Override
    public void channelInactive(ChannelHandlerContext context) {
        System.out.println("Client disconnected " +  context.channel().remoteAddress());
    }
}

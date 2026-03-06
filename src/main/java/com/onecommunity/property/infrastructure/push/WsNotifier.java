package com.onecommunity.property.infrastructure.push;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
public class WsNotifier {

    private final SimpMessagingTemplate messagingTemplate;

    public WsNotifier(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void push(String topic, Object payload) {
        messagingTemplate.convertAndSend(topic, payload);
    }
}

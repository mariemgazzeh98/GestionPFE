package com.pfe.web;

import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component // Important : C'est un composant Spring
public class JmsNotificationListener {

    @Autowired
    private SimpMessagingTemplate webSocket;

    @JmsListener(destination = "PfeNotifications")
    public void receiveJmsMessage(Message message) {
        try {
            if (message instanceof TextMessage) {
                String text = ((TextMessage) message).getText();
                long destId = message.getLongProperty("destinataireId");

                System.out.println(">>> PONT WEB : Notification reçue pour ID=" + destId);

                // Envoi via WebSocket
                webSocket.convertAndSend("/topic/user/" + destId, text);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
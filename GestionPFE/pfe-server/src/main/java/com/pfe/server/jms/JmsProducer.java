package com.pfe.server.jms;

import org.apache.activemq.ActiveMQConnectionFactory;
import javax.jms.*;

public class JmsProducer {
    private Session session;
    private MessageProducer producer;

    public JmsProducer() {
        try {
            ActiveMQConnectionFactory factory = new ActiveMQConnectionFactory("tcp://localhost:61616");
            Connection connection = factory.createConnection();
            connection.start();
            session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
            producer = session.createProducer(session.createTopic("PfeNotifications"));
        } catch (Exception e) { e.printStackTrace(); }
    }

    // Ancienne méthode (pour compatibilité)
    public void send(Long destinataireId, String texte) {
        sendInteractive(destinataireId, texte, 0L, "INFO");
    }

    // Nouvelle méthode complète
    public void sendInteractive(Long destId, String txt, Long projId, String type) {
        try {
            if (session == null) return;
            TextMessage msg = session.createTextMessage(txt);
            msg.setLongProperty("destinataireId", destId);
            msg.setLongProperty("projetId", projId);      // <--- NOUVEAU
            msg.setStringProperty("typeAction", type);    // <--- NOUVEAU
            producer.send(msg);
            System.out.println(">>> JMS Envoyé : " + txt);
        } catch (JMSException e) { e.printStackTrace(); }
    }
}
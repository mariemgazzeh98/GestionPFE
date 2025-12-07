package com.pfe.client.jms;

import com.pfe.client.util.ServiceLocator;
import javax.jms.*;
import org.apache.activemq.ActiveMQConnectionFactory;
import javax.swing.JOptionPane;

public class JmsListener {

    public void start(Long userId) {
        new Thread(() -> {
            try {
                ActiveMQConnectionFactory factory = new ActiveMQConnectionFactory("tcp://localhost:61616");
                Connection connection = factory.createConnection();
                connection.start();
                Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
                Topic topic = session.createTopic("PfeNotifications");

                MessageConsumer consumer = session.createConsumer(topic, "destinataireId = " + userId);

                consumer.setMessageListener(message -> {
                    try {
                        if (message instanceof TextMessage) {
                            TextMessage txtMsg = (TextMessage) message;
                            String texte = txtMsg.getText();

                            // 1. Lire les propriétés avec sécurité
                            long projetId = 0L;
                            String type = "INFO"; // Type par défaut

                            if (message.propertyExists("projetId")) {
                                projetId = message.getLongProperty("projetId");
                            }
                            if (message.propertyExists("typeAction")) {
                                type = message.getStringProperty("typeAction");
                            }

                            // 2. Affichage Adaptatif
                            // Si on a un ID et un Type connu -> Popup Interactive
                            if (projetId > 0 && ("VALIDATION_SOC".equals(type) || "VALIDATION_PROF".equals(type))) {

                                final long pid = projetId; // Pour la lambda
                                final String t = type;

                                javax.swing.SwingUtilities.invokeLater(() -> {
                                    int reponse = JOptionPane.showConfirmDialog(null,
                                            texte + "\n\nVoulez-vous ACCEPTER ce projet ?",
                                            "Action Requise",
                                            JOptionPane.YES_NO_OPTION);

                                    if (reponse == JOptionPane.YES_OPTION) {
                                        traiterAction(t, pid, true);
                                    } else if (reponse == JOptionPane.NO_OPTION) {
                                        traiterAction(t, pid, false);
                                    }
                                });

                            } else {
                                // Sinon -> Simple notification d'information
                                javax.swing.SwingUtilities.invokeLater(() -> {
                                    JOptionPane.showMessageDialog(null, texte, "Information", JOptionPane.INFORMATION_MESSAGE);
                                });
                            }
                        }
                    } catch (Exception e) {
                        System.err.println("Erreur lecture message : " + e.getMessage());
                    }
                });
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    // Cette fonction appelle le serveur RMI quand on clique
    private void traiterAction(String type, Long pid, boolean ok) {
        new Thread(() -> {
            try {
                if ("VALIDATION_SOC".equals(type)) {
                    ServiceLocator.getService().validerPropositionSociete(pid, ok);
                } else if ("VALIDATION_PROF".equals(type)) {
                    ServiceLocator.getService().traiterDemande(pid, ok);
                }

                javax.swing.SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(null, "Réponse envoyée au serveur !")
                );
            } catch (Exception e) {
                e.printStackTrace();
                javax.swing.SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(null, "Erreur lors de l'envoi RMI")
                );
            }
        }).start();
    }
}
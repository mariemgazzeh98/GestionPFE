package com.pfe.client.ui;

import com.pfe.client.util.ServiceLocator;
import com.pfe.client.jms.JmsListener;
import com.pfe.common.model.*;
import javax.swing.*;
import java.awt.*;

public class ClientApp extends JFrame {
    private User currentUser;

    public ClientApp() {
        // 1. Login
        // Note: Pour la société, le mot de passe est vide dans notre BDD de test,
        // mais on peut laisser "1234" ou vide, le serveur gère.
        String nom = JOptionPane.showInputDialog(this, "Connexion Client Lourd (JMS)\nEntrez votre nom (ex: Pr. Martin ou Tech Solutions) :");

        // Petite astuce pour gérer le cas société sans mot de passe dans l'input dialog simple
        String pass = "1234";
        if(nom != null && (nom.contains("Tech") || nom.contains("Innov"))) pass = "";

        try {
            currentUser = ServiceLocator.getService().login(nom, pass);

            if (currentUser == null) {
                JOptionPane.showMessageDialog(this, "Erreur de connexion (Nom ou mot de passe incorrect)");
                System.exit(0);
            }

            // 2. Aiguillage selon le rôle
            if ("PROF".equals(currentUser.getRole())) {
                initUI("Espace PROFESSEUR", Color.GREEN);
            }
            else if ("SOCIETE".equals(currentUser.getRole())) {
                initUI("Espace SOCIÉTÉ", Color.ORANGE);
            }
            else {
                JOptionPane.showMessageDialog(this, "Les étudiants doivent utiliser le Web !");
                System.exit(0);
            }

            setSize(500, 300);
            setLocationRelativeTo(null); // Centrer
            setVisible(true);
            setDefaultCloseOperation(EXIT_ON_CLOSE);

        } catch (Exception e) { e.printStackTrace(); }
    }

    // Une interface générique pour Prof et Société
    void initUI(String titre, Color bgColor) {
        setTitle(titre + " : " + currentUser.getNom());
        setLayout(new BorderLayout());

        JPanel panel = new JPanel();
        panel.setBackground(bgColor);
        panel.setLayout(new GridBagLayout());

        JLabel lblTitre = new JLabel("Mode Écoute JMS Activé");
        lblTitre.setFont(new Font("Arial", Font.BOLD, 20));

        JLabel lblSous = new JLabel("En attente de notifications...");

        panel.add(lblTitre);
        add(panel, BorderLayout.CENTER);
        add(lblSous, BorderLayout.SOUTH);

        // Démarrage de l'écoute JMS sur l'ID de l'utilisateur connecté
        new JmsListener().start(currentUser.getId());
    }

    public static void main(String[] args) {
        // Look and Feel système pour faire plus joli
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception e){}
        new ClientApp();
    }
}
package com.pfe.server.service;

import java.rmi.registry.*;

public class ServerApp {
    public static void main(String[] args) {
        try {
            // Plus de initData() ! Le serveur fait confiance à la base de données.

            Registry reg = LocateRegistry.createRegistry(1099);
            reg.rebind("ServicePFE", new PfeServiceImpl());
            System.out.println(">>> SERVEUR PRET (Port 1099) !");
            System.out.println(">>> En attente de connexions...");

        } catch (Exception e) { e.printStackTrace(); }
    }
}
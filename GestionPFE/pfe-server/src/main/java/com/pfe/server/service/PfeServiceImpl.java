package com.pfe.server.service;

import com.pfe.common.model.*;
import com.pfe.common.service.IPfeService;
import com.pfe.server.jms.JmsProducer;
import jakarta.persistence.*;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.List;

public class PfeServiceImpl extends UnicastRemoteObject implements IPfeService {
    private EntityManagerFactory emf = Persistence.createEntityManagerFactory("PfeUnit");
    private JmsProducer jms = new JmsProducer();

    public PfeServiceImpl() throws RemoteException { super(); }
    private EntityManager getEm() { return emf.createEntityManager(); }

    // --- AUTHENTIFICATION ---
    @Override
    public User login(String nom, String password) {
        try (EntityManager em = getEm()) {
            User u = em.createQuery("SELECT u FROM User u WHERE u.nom = :n", User.class)
                    .setParameter("n", nom).getSingleResult();
            if ("SOCIETE".equals(u.getRole())) return u;
            if (u.getPassword() != null && u.getPassword().equals(password)) return u;
            return null;
        } catch(Exception e) { return null; }
    }
    @Override
    public void acquitterRefus(Long projectId) {
        EntityManager em = getEm();
        try {
            em.getTransaction().begin();
            Project p = em.find(Project.class, projectId);
            if (p != null) {
                em.remove(p); // On supprime le projet pour libérer l'étudiant
            }
            em.getTransaction().commit();
        } finally { em.close(); }
    }
    @Override
    public boolean register(String nom, String password, String role) {
        EntityManager em = getEm();
        try {
            Long count = em.createQuery("SELECT count(u) FROM User u WHERE u.nom = :n", Long.class)
                    .setParameter("n", nom).getSingleResult();
            if (count > 0) return false;
            em.getTransaction().begin();
            em.persist(new User(nom, role, password));
            em.getTransaction().commit();
            return true;
        } catch (Exception e) {
            if(em.getTransaction().isActive()) em.getTransaction().rollback();
            return false;
        } finally { em.close(); }
    }

    // --- LISTES ---
    @Override
    public List<User> getProfs() {
        try (EntityManager em = getEm()) {
            return em.createQuery("SELECT u FROM User u WHERE u.role = 'PROF'", User.class).getResultList();
        }
    }
    @Override
    public List<User> getSocietes() {
        try (EntityManager em = getEm()) {
            return em.createQuery("SELECT u FROM User u WHERE u.role = 'SOCIETE'", User.class).getResultList();
        }
    }
    @Override
    public List<Project> getProjetsDisponibles() {
        try (EntityManager em = getEm()) {
            return em.createQuery("SELECT p FROM Project p WHERE p.etat = 'DISPO'", Project.class).getResultList();
        }
    }
    @Override
    public List<Project> getProjetsParProf(Long profId) {
        try (EntityManager em = getEm()) {
            return em.createQuery("SELECT p FROM Project p WHERE p.enseignant.id = :pid AND p.etat = 'AFFECTE'", Project.class)
                    .setParameter("pid", profId).getResultList();
        }
    }
    @Override
    public List<Project> getProjetsParSociete(Long societeId) {
        try (EntityManager em = getEm()) {
            return em.createQuery("SELECT p FROM Project p WHERE p.societe.id = :sid", Project.class)
                    .setParameter("sid", societeId).getResultList();
        }
    }

    // --- METHODES CRITIQUES DU WORKFLOW ---

    @Override
    public Project getProjetValideParEtudiant(Long etudiantId) {
        System.out.println(">>> RECHERCHE PROJET POUR ETUDIANT ID: " + etudiantId);
        EntityManager em = getEm();
        try {
            // 1. On sélectionne TOUS les projets de l'étudiant
            List<Project> projets = em.createQuery(
                            "SELECT p FROM Project p WHERE p.etudiant.id = :eid", Project.class)
                    .setParameter("eid", etudiantId)
                    .getResultList();

            if (projets.isEmpty()) {
                System.out.println(">>> RESULTAT : Aucun projet trouvé.");
                return null;
            }

            // 2. On prend le dernier ajouté
            Project p = projets.get(projets.size() - 1);
            System.out.println(">>> RESULTAT : Projet trouvé ! Titre=" + p.getTitre() + " | Etat=" + p.getEtat());
            return p;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        } finally {
            em.close();
        }
    }
    @Override
    public List<Project> getProjetsEnAttenteProf(Long profId) {
        try (EntityManager em = getEm()) {
            // Le prof voit les demandes classiques OU les demandes déjà validées par la société
            return em.createQuery("SELECT p FROM Project p WHERE p.enseignant.id = :pid AND (p.etat = 'ATTENTE' OR p.etat = 'ATTENTE_PROF')", Project.class)
                    .setParameter("pid", profId).getResultList();
        }
    }

    // ...

    @Override
    public void proposerProjetEtudiant(String titre, String duree, Long etudiantId, Long societeId, Long profId) throws RemoteException {
        System.out.println(">>> DEBUG : Demande reçue !");
        System.out.println("    - Titre: " + titre);
        System.out.println("    - Etudiant ID: " + etudiantId);
        System.out.println("    - Societe ID: " + societeId);

        // --- SECURITE : Vérifier si l'étudiant a déjà un projet ---
        if (getProjetValideParEtudiant(etudiantId) != null) {
            throw new RemoteException("Vous avez déjà un projet en cours !");
        }

        EntityManager em = getEm();
        try {
            em.getTransaction().begin();

            // 1. Création
            Project p = new Project(titre);
            p.setDuree(duree);

            // 2. Liens
            User etu = em.find(User.class, etudiantId);
            if (etu == null) {
                System.err.println(">>> ERREUR : Étudiant introuvable en base ! ID=" + etudiantId);
                return;
            }
            p.setEtudiant(etu);
            p.setEnseignant(em.find(User.class, profId));

            // 3. Etat & Notification JMS
            if(societeId != null) {
                p.setSociete(em.find(User.class, societeId));
                p.setEtat("ATTENTE_SOC");
                System.out.println(">>> ETAT défini sur : ATTENTE_SOC");

                // --- AJOUT IMPORTANT : Notification à la Société ---
                jms.send(societeId, "🔔 Nouvelle proposition de projet reçue de : " + etu.getNom());
                System.out.println(">>> JMS envoyé à la Société ID: " + societeId);

            } else {
                p.setEtat("ATTENTE");
                System.out.println(">>> ETAT défini sur : ATTENTE");

                // --- AJOUT IMPORTANT : Notification au Prof (Projet Perso) ---
                jms.send(profId, "🔔 Nouvelle proposition perso de : " + etu.getNom());
                System.out.println(">>> JMS envoyé au Prof ID: " + profId);
            }

            // 4. Persistence
            em.persist(p);
            em.getTransaction().commit();
            System.out.println(">>> SUCCES : Projet inséré avec ID=" + p.getId());

        } catch (Exception e) {
            System.err.println(">>> CRASH pendant l'insertion !");
            e.printStackTrace();
            if(em.getTransaction().isActive()) em.getTransaction().rollback();
            throw new RemoteException("Erreur insertion");
        } finally {
            em.close();
        }
    }

    @Override
    public void validerPropositionSociete(Long projectId, boolean accepte) {
        EntityManager em = getEm();
        try {
            em.getTransaction().begin();
            Project p = em.find(Project.class, projectId);
            if (accepte) {
                p.setEtat("ATTENTE_PROF");
                // Envoi JMS INTERACTIF au Prof
                jms.sendInteractive(p.getEnseignant().getId(),
                        "La société a validé le projet de " + p.getEtudiant().getNom(),
                        p.getId(),
                        "VALIDATION_PROF"
                );
            } else {
                p.setEtat("REFUSE_SOC");
                // Message simple pour l'étudiant (pas interactif)
                // jms.send(p.getEtudiant().getId(), "Refusé par société"); // Si on avait un client lourd étudiant
            }
            em.getTransaction().commit();
        } finally { em.close(); }
    }
    // 3. Prof valide -> AFFECTE ou REFUSE_PROF
    @Override
    public void traiterDemande(Long projectId, boolean accepte) {
        EntityManager em = getEm();
        try {
            em.getTransaction().begin();
            Project p = em.find(Project.class, projectId);

            if (accepte) {
                // CAS 1 : ACCEPTÉ
                p.setEtat("AFFECTE");

                // Notifications JMS
                jms.send(p.getEtudiant().getId(), "Félicitations ! Votre projet est validé par le professeur.");
                if(p.getSociete() != null) {
                    jms.send(p.getSociete().getId(), "Le professeur a validé le stage de " + p.getEtudiant().getNom());
                }
            } else {
                // CAS 2 : REFUSÉ
                // C'est la ligne la plus importante pour ton problème :
                p.setEtat("REFUSE_PROF");

                // Notification JMS
                jms.send(p.getEtudiant().getId(), "Le professeur a refusé le sujet. Veuillez choisir un autre encadrant.");
            }
            em.getTransaction().commit();
        } finally { em.close(); }
    }

    // 4. Changement de prof en gardant la société
    @Override
    public void changerProfesseur(Long projectId, Long nouveauProfId) {
        EntityManager em = getEm();
        try {
            em.getTransaction().begin();
            Project p = em.find(Project.class, projectId);
            p.setEnseignant(em.find(User.class, nouveauProfId));
            p.setEtat("ATTENTE_PROF"); // Retour à la case validation prof
            em.getTransaction().commit();

            jms.send(nouveauProfId, "Demande de " + p.getEtudiant().getNom() + " (Accord société conservé)");
        } finally { em.close(); }
    }

    // Actions classiques
    @Override
    public void choisirSujetExistant(Long pid, Long eid, Long profId) throws RemoteException {
        if (getProjetValideParEtudiant(eid) != null) throw new RemoteException("Déjà un projet !");
        EntityManager em = getEm();
        try {
            em.getTransaction().begin();
            Project p = em.find(Project.class, pid);
            p.setEtudiant(em.find(User.class, eid));
            p.setEnseignant(em.find(User.class, profId));
            p.setEtat("ATTENTE"); // Offre déjà validée par société, donc direct prof
            em.getTransaction().commit();
            jms.send(profId, "Nouvelle candidature : " + p.getEtudiant().getNom());
        } finally { em.close(); }
    }

    @Override
    public void ajouterProjetSociete(String titre, String duree, Long societeId) {
        EntityManager em = getEm();
        try {
            em.getTransaction().begin();
            Project p = new Project(titre);
            p.setDuree(duree);
            p.setEtat("DISPO");
            p.setSociete(em.find(User.class, societeId));
            em.persist(p);
            em.getTransaction().commit();
        } finally { em.close(); }
    }
}
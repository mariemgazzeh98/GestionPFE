package com.pfe.common.service;
import com.pfe.common.model.*;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface IPfeService extends Remote {
    // Remplace la ligne login par celle-ci :
    User login(String nom, String password) throws RemoteException;
    // Ajoute cette ligne dans l'interface :
    boolean register(String nom, String password, String role) throws RemoteException;
    // Listes pour les menus déroulants
    List<User> getProfs() throws RemoteException;
    List<User> getSocietes() throws RemoteException; // Pour que l'étudiant choisisse une société

    // Gestion Projets
    List<Project> getProjetsDisponibles() throws RemoteException;
    List<Project> getProjetsParProf(Long profId) throws RemoteException; // Projets validés/encadrés
    List<Project> getProjetsEnAttenteProf(Long profId) throws RemoteException; // Demandes à valider
    List<Project> getProjetsParSociete(Long societeId) throws RemoteException;
    // Récupère le projet validé d'un étudiant (s'il en a un)
    Project getProjetValideParEtudiant(Long etudiantId) throws RemoteException;
    // Actions
    void choisirSujetExistant(Long projetId, Long etudiantId, Long profId) throws RemoteException;
    void proposerProjetEtudiant(String titre, String duree, Long etudiantId, Long societeId, Long profId) throws RemoteException;
    void ajouterProjetSociete(String titre, String duree, Long societeId) throws RemoteException;
    // Nouvelle méthode : La société valide la proposition de l'étudiant
    void validerPropositionSociete(Long projectId, boolean accepte) throws RemoteException;
    void acquitterRefus(Long projectId) throws RemoteException;
    // Nouvelle méthode : L'étudiant change de prof si le premier a refusé (mais société OK)
    void changerProfesseur(Long projectId, Long nouveauProfId) throws RemoteException;
    // Validation Prof
    void traiterDemande(Long projetId, boolean accepte) throws RemoteException;
}
package com.pfe.common.model;

import jakarta.persistence.*;
import java.io.Serializable;

@Entity
@Table(name="projects")
public class Project implements Serializable {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String titre;
    private String etat;  // Déclaré une seule fois !
    private String duree; // Nouveau champ durée

    @ManyToOne
    private User etudiant;

    @ManyToOne
    private User enseignant;

    @ManyToOne
    private User societe;

    // --- CONSTRUCTEURS ---
    public Project() {}

    public Project(String titre) {
        this.titre = titre;
        this.etat = "DISPO";
    }

    // --- GETTERS ET SETTERS ---
    public Long getId() { return id; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getEtat() { return etat; }
    public void setEtat(String etat) { this.etat = etat; }

    public String getDuree() { return duree; }
    public void setDuree(String duree) { this.duree = duree; }

    public User getEtudiant() { return etudiant; }
    public void setEtudiant(User u) { this.etudiant = u; }

    public User getEnseignant() { return enseignant; }
    public void setEnseignant(User u) { this.enseignant = u; }

    public User getSociete() { return societe; }
    public void setSociete(User u) { this.societe = u; }

    @Override
    public String toString() { return titre; }
}
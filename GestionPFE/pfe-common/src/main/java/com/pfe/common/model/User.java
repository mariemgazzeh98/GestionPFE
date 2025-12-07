package com.pfe.common.model;
import jakarta.persistence.*;
import java.io.Serializable;

@Entity
@Table(name="users")
public class User implements Serializable {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nom;
    private String role;
    private String password; // NOUVEAU CHAMP

    public User() {}

    // Nouveau constructeur avec mot de passe
    public User(String nom, String role, String password) {
        this.nom = nom;
        this.role = role;
        this.password = password;
    }

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public String getRole() { return role; }
    public String getPassword() { return password; } // Getter
    public void setPassword(String password) { this.password = password; } // Setter

    @Override public String toString() { return nom; }
}
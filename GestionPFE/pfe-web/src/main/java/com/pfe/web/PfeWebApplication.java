package com.pfe.web;

import com.pfe.common.model.*;
import com.pfe.common.service.IPfeService;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;

import javax.naming.Context;
import javax.naming.InitialContext;
import java.util.List;
import java.util.Properties;

@SpringBootApplication
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class PfeWebApplication {

    private IPfeService rmiService;

    public static void main(String[] args) {
        SpringApplication.run(PfeWebApplication.class, args);
    }

    private IPfeService getService() {
        if (rmiService == null) {
            try {
                Properties props = new Properties();
                props.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.rmi.registry.RegistryContextFactory");
                props.put(Context.PROVIDER_URL, "rmi://localhost:1099");
                Context ctx = new InitialContext(props);
                rmiService = (IPfeService) ctx.lookup("ServicePFE");
            } catch (Exception e) { e.printStackTrace(); }
        }
        return rmiService;
    }

    // ==================================================================
    // --- AUTHENTIFICATION (LOGIN & REGISTER) ---
    // ==================================================================

    @PostMapping("/login")
    public User login(@RequestParam("nom") String nom,
                      @RequestParam(value = "password", required = false) String password) {
        try {
            return getService().login(nom, password);
        } catch (Exception e) { return null; }
    }

    @PostMapping("/register")
    public String register(@RequestParam("nom") String nom,
                           @RequestParam("password") String password,
                           @RequestParam("role") String role) {
        try {
            boolean success = getService().register(nom, password, role);
            return success ? "OK" : "EXISTS";
        } catch (Exception e) {
            return "ERROR";
        }
    }

    // ==================================================================
    // --- LISTES COMMUNES ---
    // ==================================================================

    @GetMapping("/projets")
    public List<Project> getProjets() {
        try { return getService().getProjetsDisponibles(); } catch (Exception e) { return null; }
    }

    @GetMapping("/profs")
    public List<User> getProfs() {
        try { return getService().getProfs(); } catch (Exception e) { return null; }
    }

    @GetMapping("/societes")
    public List<User> getSocietes() {
        try { return getService().getSocietes(); } catch (Exception e) { return null; }
    }

    // ==================================================================
    // --- ACTIONS ÉTUDIANT ---
    // ==================================================================

    @GetMapping("/etudiant/mon-projet")
    public Project getMonProjet(@RequestParam("id") Long id) {
        try {
            return getService().getProjetValideParEtudiant(id);
        } catch (Exception e) { return null; }
    }

    @PostMapping("/choisir")
    public String choisir(@RequestParam("projetId") Long pid,
                          @RequestParam("etudiantId") Long eid,
                          @RequestParam("profId") Long profId) {
        try {
            getService().choisirSujetExistant(pid, eid, profId);
            return "Succès";
        } catch (Exception e) { return "Erreur: " + e.getMessage(); }
    }

    @PostMapping("/proposer")
    public String proposer(@RequestParam("titre") String titre,
                           @RequestParam("duree") String duree,
                           @RequestParam("etudiantId") Long eid,
                           @RequestParam("societeId") Long sid,
                           @RequestParam("profId") Long pid) {
        try {
            getService().proposerProjetEtudiant(titre, duree, eid, sid, pid);
            return "Proposition envoyée";
        } catch (Exception e) { return "Erreur: " + e.getMessage(); }
    }

    @PostMapping("/etudiant/changer-prof")
    public String changerProf(@RequestParam("id") Long id,
                              @RequestParam("profId") Long pid) {
        try {
            getService().changerProfesseur(id, pid);
            return "OK";
        } catch (Exception e) { return "Erreur"; }
    }

    // ==================================================================
    // --- ACTIONS PROFESSEUR ---
    // ==================================================================

    @GetMapping("/prof/demandes")
    public List<Project> getDemandesProf(@RequestParam("id") Long id) {
        try { return getService().getProjetsEnAttenteProf(id); } catch (Exception e) { return null; }
    }

    @GetMapping("/prof/mes-projets")
    public List<Project> getMesProjetsProf(@RequestParam("id") Long id) {
        try { return getService().getProjetsParProf(id); } catch (Exception e) { return null; }
    }

    @PostMapping("/valider")
    public String valider(@RequestParam("projetId") Long pid,
                          @RequestParam("accepte") boolean ok) {
        try {
            getService().traiterDemande(pid, ok);
            return "Traité";
        } catch (Exception e) { return "Erreur"; }
    }

    // ==================================================================
    // --- ACTIONS SOCIÉTÉ ---
    // ==================================================================

    @GetMapping("/societe/mes-projets")
    public List<Project> getMesProjetsSociete(@RequestParam("id") Long id) {
        try { return getService().getProjetsParSociete(id); } catch (Exception e) { return null; }
    }

    @PostMapping("/ajouter-offre")
    public String ajouterOffre(@RequestParam("titre") String titre,
                               @RequestParam("duree") String duree,
                               @RequestParam("societeId") Long sid) {
        try {
            getService().ajouterProjetSociete(titre, duree, sid);
            return "Offre publiée";
        } catch (Exception e) { return "Erreur"; }
    }
    @PostMapping("/etudiant/acquitter")
    public String acquitter(@RequestParam("id") Long id) {
        try {
            getService().acquitterRefus(id);
            return "OK";
        } catch (Exception e) { return "ERR"; }
    }
    @PostMapping("/societe/valider")
    public String validerSociete(@RequestParam("id") Long id,
                                 @RequestParam("ok") boolean ok) {
        try {
            getService().validerPropositionSociete(id, ok);
            return "OK";
        } catch (Exception e) { return "Erreur"; }
    }
}
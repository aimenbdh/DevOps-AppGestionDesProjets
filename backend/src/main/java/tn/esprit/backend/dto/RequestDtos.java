package tn.esprit.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;

import java.time.LocalDate;

/**
 * Objets de transfert (DTO) recus par les controleurs REST.
 * Correction SonarQube java:S4684 : les entites JPA ne sont plus exposees directement en @RequestBody,
 * seuls les champs autorises sont copies vers l'entite.
 */
public final class RequestDtos {

    private RequestDtos() {
    }

    /** Reference vers une autre ressource : seul l'identifiant est accepte. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IdRef(Long id) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EntrepriseRequest(Long id, String nom, String adresse) {

        public Entreprise toEntity() {
            Entreprise entreprise = new Entreprise();
            entreprise.setId(id);
            applyTo(entreprise);
            return entreprise;
        }

        public void applyTo(Entreprise entreprise) {
            entreprise.setNom(nom);
            entreprise.setAdresse(adresse);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EquipeRequest(Long id, String nom, String specialite, IdRef entreprise) {

        public Equipe toEntity() {
            Equipe equipe = new Equipe();
            equipe.setId(id);
            applyTo(equipe);
            return equipe;
        }

        public void applyTo(Equipe equipe) {
            equipe.setNom(nom);
            equipe.setSpecialite(specialite);
            if (entreprise != null && entreprise.id() != null) {
                Entreprise ref = new Entreprise();
                ref.setId(entreprise.id());
                equipe.setEntreprise(ref);
            }
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ProjetRequest(Long id, String sujet) {

        public Projet toEntity() {
            Projet projet = new Projet();
            projet.setId(id);
            applyTo(projet);
            return projet;
        }

        public void applyTo(Projet projet) {
            projet.setSujet(sujet);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ProjetDetailleRequest(Long id, String description, String technologie,
                                        Double coutProvisoire, LocalDate dateDebut) {

        public ProjetDetaille toEntity() {
            ProjetDetaille projetDetaille = new ProjetDetaille();
            projetDetaille.setId(id);
            applyTo(projetDetaille);
            return projetDetaille;
        }

        public void applyTo(ProjetDetaille projetDetaille) {
            projetDetaille.setDescription(description);
            projetDetaille.setTechnologie(technologie);
            projetDetaille.setCoutProvisoire(coutProvisoire);
            projetDetaille.setDateDebut(dateDebut);
        }
    }
}

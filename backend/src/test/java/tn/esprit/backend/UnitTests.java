package tn.esprit.backend;

import org.junit.jupiter.api.Test;
import tn.esprit.backend.controller.EntrepriseController;
import tn.esprit.backend.controller.EquipeController;
import tn.esprit.backend.controller.HelloController;
import tn.esprit.backend.controller.ProjetController;
import tn.esprit.backend.controller.ProjetDetailleController;
import tn.esprit.backend.dto.RequestDtos.EntrepriseRequest;
import tn.esprit.backend.dto.RequestDtos.EquipeRequest;
import tn.esprit.backend.dto.RequestDtos.IdRef;
import tn.esprit.backend.dto.RequestDtos.ProjetDetailleRequest;
import tn.esprit.backend.dto.RequestDtos.ProjetRequest;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;
import tn.esprit.backend.repository.EntrepriseRepository;
import tn.esprit.backend.repository.EquipeRepository;
import tn.esprit.backend.repository.ProjetDetailleRepository;
import tn.esprit.backend.repository.ProjetRepository;
import tn.esprit.backend.service.impl.EntrepriseServiceImpl;
import tn.esprit.backend.service.impl.EquipeServiceImpl;
import tn.esprit.backend.service.impl.ProjetDetailleServiceImpl;
import tn.esprit.backend.service.impl.ProjetServiceImpl;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires (sans base de donnees) des DTO, services et controleurs.
 */
class UnitTests {

    // ---------- DTO ----------

    @Test
    void entrepriseRequestMapsFields() {
        Entreprise e = new EntrepriseRequest(1L, "Esprit", "Tunis").toEntity();
        assertEquals(1L, e.getId());
        assertEquals("Esprit", e.getNom());
        assertEquals("Tunis", e.getAdresse());
    }

    @Test
    void equipeRequestMapsFieldsAndEntrepriseReference() {
        Equipe e = new EquipeRequest(2L, "Alpha", "Java", new IdRef(5L)).toEntity();
        assertEquals("Alpha", e.getNom());
        assertEquals("Java", e.getSpecialite());
        assertEquals(5L, e.getEntreprise().getId());
        assertNull(new EquipeRequest(null, "B", "C", null).toEntity().getEntreprise());
    }

    @Test
    void projetAndProjetDetailleRequestsMapFields() {
        assertEquals("DevOps", new ProjetRequest(3L, "DevOps").toEntity().getSujet());
        LocalDate d = LocalDate.of(2026, 12, 1);
        ProjetDetaille pd = new ProjetDetailleRequest(4L, "desc", "Spring", 1500.0, d).toEntity();
        assertEquals("desc", pd.getDescription());
        assertEquals("Spring", pd.getTechnologie());
        assertEquals(1500.0, pd.getCoutProvisoire());
        assertEquals(d, pd.getDateDebut());
    }

    // ---------- Services ----------

    @Test
    void entrepriseServiceCrud() {
        EntrepriseRepository repo = mock(EntrepriseRepository.class);
        EntrepriseServiceImpl service = new EntrepriseServiceImpl(repo);
        Entreprise e = new Entreprise();
        when(repo.save(any(Entreprise.class))).thenAnswer(i -> i.getArgument(0));
        when(repo.findById(1L)).thenReturn(Optional.of(e));
        when(repo.findAll()).thenReturn(List.of(e));

        assertSame(e, service.addEntreprise(e));
        assertSame(e, service.updateEntreprise(e));
        assertSame(e, service.getEntrepriseById(1L));
        assertNull(service.getEntrepriseById(9L));
        assertEquals(1, service.getAllEntreprises().size());
        service.deleteEntreprise(1L);
        verify(repo).deleteById(1L);
    }

    @Test
    void projetServiceCrud() {
        ProjetRepository repo = mock(ProjetRepository.class);
        ProjetServiceImpl service = new ProjetServiceImpl(repo);
        Projet p = new Projet();
        when(repo.save(any(Projet.class))).thenAnswer(i -> i.getArgument(0));
        when(repo.findById(1L)).thenReturn(Optional.of(p));
        when(repo.findAll()).thenReturn(List.of(p));

        assertSame(p, service.addProjet(p));
        assertSame(p, service.updateProjet(p));
        assertSame(p, service.getProjetById(1L));
        assertEquals(1, service.getAllProjets().size());
        service.deleteProjet(1L);
        verify(repo).deleteById(1L);
    }

    @Test
    void equipeServiceCrudAndAssignments() {
        EquipeRepository equipeRepo = mock(EquipeRepository.class);
        EntrepriseRepository entrepriseRepo = mock(EntrepriseRepository.class);
        ProjetRepository projetRepo = mock(ProjetRepository.class);
        EquipeServiceImpl service = new EquipeServiceImpl(equipeRepo, entrepriseRepo, projetRepo);
        Equipe equipe = new Equipe();
        Entreprise entreprise = new Entreprise();
        Projet projet = new Projet();
        when(equipeRepo.save(any(Equipe.class))).thenAnswer(i -> i.getArgument(0));
        when(equipeRepo.findById(1L)).thenReturn(Optional.of(equipe));
        when(equipeRepo.findAll()).thenReturn(List.of(equipe));
        when(equipeRepo.findByEntrepriseId(2L)).thenReturn(List.of(equipe));
        when(entrepriseRepo.findById(2L)).thenReturn(Optional.of(entreprise));
        when(projetRepo.findById(3L)).thenReturn(Optional.of(projet));

        assertSame(equipe, service.addEquipe(equipe));
        assertSame(equipe, service.updateEquipe(equipe));
        assertSame(equipe, service.getEquipeById(1L));
        assertEquals(1, service.getAllEquipes().size());
        assertEquals(1, service.getEquipesByEntreprise(2L).size());
        assertSame(entreprise, service.assignEquipeToEntreprise(1L, 2L).getEntreprise());
        assertTrue(service.assignEquipeToProjet(1L, 3L).getProjets().contains(projet));
        assertThrows(IllegalArgumentException.class, () -> service.assignEquipeToEntreprise(99L, 2L));
        service.deleteEquipe(1L);
        verify(equipeRepo).deleteById(1L);
    }

    @Test
    void projetDetailleServiceCrudAndAssignment() {
        ProjetDetailleRepository pdRepo = mock(ProjetDetailleRepository.class);
        ProjetRepository projetRepo = mock(ProjetRepository.class);
        ProjetDetailleServiceImpl service = new ProjetDetailleServiceImpl(pdRepo, projetRepo);
        ProjetDetaille pd = new ProjetDetaille();
        Projet projet = new Projet();
        when(pdRepo.save(any(ProjetDetaille.class))).thenAnswer(i -> i.getArgument(0));
        when(pdRepo.findById(1L)).thenReturn(Optional.of(pd));
        when(pdRepo.findAll()).thenReturn(List.of(pd));
        when(pdRepo.findByProjetId(3L)).thenReturn(List.of(pd));
        when(projetRepo.findById(3L)).thenReturn(Optional.of(projet));

        assertSame(pd, service.addProjetDetaille(pd));
        assertSame(pd, service.updateProjetDetaille(pd));
        assertSame(pd, service.getProjetDetailleById(1L));
        assertEquals(1, service.getAllProjetsDetailles().size());
        assertEquals(1, service.getProjetDetaillesByProjet(3L).size());
        assertSame(projet, service.assignProjetDetailleToProjet(1L, 3L).getProjet());
        assertThrows(IllegalArgumentException.class, () -> service.assignProjetDetailleToProjet(1L, 99L));
        service.deleteProjetDetaille(1L);
        verify(pdRepo).deleteById(1L);
    }

    // ---------- Controleurs ----------

    @Test
    void entrepriseControllerUsesDtos() {
        EntrepriseRepository repo = mock(EntrepriseRepository.class);
        EntrepriseController controller = new EntrepriseController(new EntrepriseServiceImpl(repo));
        Entreprise existing = new Entreprise();
        existing.setId(1L);
        when(repo.save(any(Entreprise.class))).thenAnswer(i -> i.getArgument(0));
        when(repo.findById(1L)).thenReturn(Optional.of(existing));
        when(repo.findAll()).thenReturn(List.of(existing));

        assertEquals("A", controller.addEntreprise(new EntrepriseRequest(null, "A", "Tunis")).getNom());
        assertSame(existing, controller.updateEntreprise(new EntrepriseRequest(1L, "B", "Sfax")));
        assertEquals("B", existing.getNom());
        assertEquals("C", controller.updateEntreprise(new EntrepriseRequest(7L, "C", "Sousse")).getNom());
        assertSame(existing, controller.getEntrepriseById(1L));
        assertEquals(1, controller.getAllEntreprises().size());
        controller.deleteEntreprise(1L);
        verify(repo).deleteById(1L);
    }

    @Test
    void equipeControllerUsesDtos() {
        EquipeRepository repo = mock(EquipeRepository.class);
        EquipeController controller = new EquipeController(
                new EquipeServiceImpl(repo, mock(EntrepriseRepository.class), mock(ProjetRepository.class)));
        Equipe existing = new Equipe();
        existing.setId(1L);
        when(repo.save(any(Equipe.class))).thenAnswer(i -> i.getArgument(0));
        when(repo.findById(1L)).thenReturn(Optional.of(existing));
        when(repo.findAll()).thenReturn(List.of(existing));
        when(repo.findByEntrepriseId(2L)).thenReturn(List.of(existing));

        assertEquals("A", controller.addEquipe(new EquipeRequest(null, "A", "Java", null)).getNom());
        assertSame(existing, controller.updateEquipe(new EquipeRequest(1L, "B", "Angular", null)));
        assertEquals("Angular", existing.getSpecialite());
        assertNotNull(controller.updateEquipe(new EquipeRequest(null, "C", "DevOps", null)));
        assertSame(existing, controller.getEquipeById(1L));
        assertEquals(1, controller.getAllEquipes().size());
        assertEquals(1, controller.getEquipesByEntreprise(2L).size());
        controller.deleteEquipe(1L);
        verify(repo).deleteById(1L);
    }

    @Test
    void projetControllersUseDtos() {
        ProjetRepository projetRepo = mock(ProjetRepository.class);
        ProjetController projetController = new ProjetController(new ProjetServiceImpl(projetRepo));
        Projet projet = new Projet();
        projet.setId(1L);
        when(projetRepo.save(any(Projet.class))).thenAnswer(i -> i.getArgument(0));
        when(projetRepo.findById(1L)).thenReturn(Optional.of(projet));
        when(projetRepo.findAll()).thenReturn(List.of(projet));

        assertEquals("S1", projetController.addProjet(new ProjetRequest(null, "S1")).getSujet());
        assertSame(projet, projetController.updateProjet(new ProjetRequest(1L, "S2")));
        assertEquals("S2", projet.getSujet());
        assertSame(projet, projetController.getProjetById(1L));
        assertEquals(1, projetController.getAllProjets().size());
        projetController.deleteProjet(1L);
        verify(projetRepo).deleteById(1L);

        ProjetDetailleRepository pdRepo = mock(ProjetDetailleRepository.class);
        ProjetDetailleController pdController = new ProjetDetailleController(new ProjetDetailleServiceImpl(pdRepo, projetRepo));
        ProjetDetaille pd = new ProjetDetaille();
        pd.setId(1L);
        when(pdRepo.save(any(ProjetDetaille.class))).thenAnswer(i -> i.getArgument(0));
        when(pdRepo.findById(1L)).thenReturn(Optional.of(pd));
        when(pdRepo.findAll()).thenReturn(List.of(pd));
        when(pdRepo.findByProjetId(1L)).thenReturn(List.of(pd));

        assertEquals("d1", pdController.addProjetDetaille(new ProjetDetailleRequest(null, "d1", "Java", 10.0, null)).getDescription());
        assertSame(pd, pdController.updateProjetDetaille(new ProjetDetailleRequest(1L, "d2", "Spring", 20.0, null)));
        assertEquals("d2", pd.getDescription());
        assertSame(pd, pdController.getProjetDetailleById(1L));
        assertEquals(1, pdController.getAllProjetsDetailles().size());
        assertEquals(1, pdController.getProjetDetaillesByProjet(1L).size());
        assertSame(projet, pdController.assignProjetDetailleToProjet(1L, 1L).getProjet());
        pdController.deleteProjetDetaille(1L);
        verify(pdRepo).deleteById(1L);
    }

    @Test
    void helloControllerAnswers() {
        assertTrue(new HelloController().hello().startsWith("Bonjour"));
    }
}

package edu.ju.stock3d.dao;

import edu.ju.stock3d.model.Reference;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReferenceDao extends JpaRepository<Reference, Integer>, JpaSpecificationExecutor<Reference> {

    Optional<Reference> findByNomComplet(String nomComplet);

    Optional<Reference> findByCodeQr(String codeQr);

    /**
     * Verrouille la ligne pendant un mouvement de stock : deux opérateurs
     * qui retirent la dernière pièce en même temps ne peuvent pas passer le stock en négatif.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Reference r WHERE r.id = :id")
    Optional<Reference> findByIdPourMiseAJour(int id);

    @Query("SELECT DISTINCT r.materiau FROM Reference r ORDER BY r.materiau")
    List<String> findMateriaux();
}

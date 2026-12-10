package edu.ju.stock3d.dao;

import edu.ju.stock3d.model.Mouvement;
import edu.ju.stock3d.model.Reference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MouvementDao extends JpaRepository<Mouvement, Integer> {

    List<Mouvement> findByReferenceOrderByDateDesc(Reference reference);

    void deleteByReference(Reference reference);
}

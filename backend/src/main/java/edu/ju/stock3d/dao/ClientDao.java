package edu.ju.stock3d.dao;

import edu.ju.stock3d.model.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClientDao extends JpaRepository<Client, Integer> {

    Optional<Client> findByNom(String nom);

    List<Client> findAllByOrderByNomAsc();
}

package edu.ju.stock3d.controller;

import edu.ju.stock3d.dao.ClientDao;
import edu.ju.stock3d.model.Client;
import edu.ju.stock3d.security.IsUser;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("client")
@IsUser
public class ClientController {

    protected final ClientDao clientDao;

    @GetMapping
    public List<Client> all() {
        return clientDao.findAllByOrderByNomAsc();
    }
}

package org.example.gaminglounge.Repository;

import org.example.gaminglounge.Model.Admin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AdminRepository extends JpaRepository<Admin, Integer> {

    Admin findAdminById(Integer id);

    Admin findByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);
}

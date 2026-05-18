package org.example.gaminglounge.Repository;

import org.example.gaminglounge.Model.Snack;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SnackRepository extends JpaRepository<Snack, Integer> {

    Snack findSnackById(Integer id);
}

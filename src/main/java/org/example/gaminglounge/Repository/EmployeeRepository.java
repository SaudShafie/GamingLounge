package org.example.gaminglounge.Repository;

import org.example.gaminglounge.Model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Integer> {

    Employee readEmployeeById(Integer id);

    Employee findByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);
}

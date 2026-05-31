package org.example.gaminglounge.Service;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Employee;
import org.example.gaminglounge.Repository.AdminRepository;
import org.example.gaminglounge.Repository.EmployeeRepository;
import org.example.gaminglounge.Repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final AdminRepository adminRepository;
    private final UserService userService;
    private final StaffAuthService staffAuthService;

    public List<Employee> getEmployees(Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        return employeeRepository.findAll();
    }

    public Employee findEmployeeById(Integer id) {
        Employee employee = employeeRepository.readEmployeeById(id);
        if (employee == null) {
            throw new ApiException("Employee not found");
        }
        return employee;
    }

    public Map<String, Object> hireEmployee(
            Integer staffUserId, Employee employee, String username, String password) {
        userService.requireEmployeeOrAdmin(staffUserId);
        validateEmployeeRecord(employee);
        if (!StringUtils.hasText(username)) {
            throw new ApiException("username is required for the new staff login.");
        }
        if (!StringUtils.hasText(password) || password.length() < 6) {
            throw new ApiException("password is required (min 6 characters).");
        }
        assertLoginUnique(username, employee.getEmail());

        employee.setUsername(username);
        employee.setPassword(password);
        employee.setStatus("ACTIVE");
        employee = employeeRepository.save(employee);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("employee", employee);
        result.put("employeeId", employee.getId());
        result.put("message", "Employee hired. Use employee.id as staffUserId on desk APIs.");
        return result;
    }

    public void updateEmployee(Integer id, Integer staffUserId, Employee employee) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Employee existing = findEmployeeById(id);
        validateEmployeeRecord(employee);
        if (employeeRepository.existsByEmail(employee.getEmail())
                && !employee.getEmail().equalsIgnoreCase(existing.getEmail())) {
            throw new ApiException("Another employee already uses this email.");
        }
        if (!employee.getEmail().equalsIgnoreCase(existing.getEmail())
                && userRepository.findUserByEmail(employee.getEmail()) != null) {
            throw new ApiException("Email already registered.");
        }
        if (!employee.getEmail().equalsIgnoreCase(existing.getEmail())
                && adminRepository.existsByEmail(employee.getEmail())) {
            throw new ApiException("Email already registered.");
        }

        existing.setFullName(employee.getFullName());
        existing.setEmail(employee.getEmail());
        existing.setPhoneNumber(employee.getPhoneNumber());
        existing.setSalary(employee.getSalary());
        existing.setShiftStart(employee.getShiftStart());
        existing.setShiftEnd(employee.getShiftEnd());
        existing.setHireDate(employee.getHireDate());
        employeeRepository.save(existing);
    }

    public void terminateEmployee(Integer id, Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Employee employee = findEmployeeById(id);
        employee.setStatus("TERMINATED");
        employeeRepository.save(employee);
    }

    public void deleteEmployee(Integer id, Integer staffUserId) {
        terminateEmployee(id, staffUserId);
    }

    public Optional<Integer> resolveEmployeeIdForStaff(Integer staffId) {
        if (staffId == null) {
            return Optional.empty();
        }
        Employee employee = employeeRepository.readEmployeeById(staffId);
        return employee != null ? Optional.of(employee.getId()) : Optional.empty();
    }

    public String formatEmployeeName(Integer employeeId) {
        if (employeeId == null) {
            return null;
        }
        try {
            return findEmployeeById(employeeId).getFullName();
        } catch (ApiException ex) {
            return null;
        }
    }

    public boolean isOnShift(Employee employee) {
        if (employee == null || !"ACTIVE".equals(employee.getStatus())) {
            return false;
        }
        LocalTime now = LocalTime.now();
        LocalTime start = employee.getShiftStart();
        LocalTime end = employee.getShiftEnd();
        if (start == null || end == null) {
            return true;
        }
        if (start.equals(end)) {
            return true;
        }
        if (start.isBefore(end)) {
            return !now.isBefore(start) && !now.isAfter(end);
        }
        return !now.isBefore(start) || !now.isAfter(end);
    }

    public List<Employee> getEmployeesOnShift(Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        return employeeRepository.findAll().stream().filter(this::isOnShift).toList();
    }

    public Map<String, Object> verifyStaffSession(Integer employeeId) {
        staffAuthService.requireActiveEmployee(employeeId);
        Employee employee = findEmployeeById(employeeId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("authorized", true);
        out.put("accountType", "EMPLOYEE");
        out.put("employeeId", employee.getId());
        out.put("username", employee.getUsername());
        out.put("fullName", employee.getFullName());
        out.put("employeeStatus", employee.getStatus());
        out.put("onShift", isOnShift(employee));
        return out;
    }

    private void assertLoginUnique(String username, String email) {
        if (employeeRepository.existsByUsername(username)
                || adminRepository.existsByUsername(username)
                || userRepository.findUserByUsername(username) != null) {
            throw new ApiException("Username already taken.");
        }
        if (employeeRepository.existsByEmail(email)
                || adminRepository.existsByEmail(email)
                || userRepository.findUserByEmail(email) != null) {
            throw new ApiException("Email already registered.");
        }
    }

    private static void validateEmployeeRecord(Employee employee) {
        if (employee.getFullName() == null || employee.getFullName().isBlank()) {
            throw new ApiException("fullName is required.");
        }
        if (employee.getEmail() == null || employee.getEmail().isBlank()) {
            throw new ApiException("email is required.");
        }
        if (employee.getPhoneNumber() == null || employee.getPhoneNumber().isBlank()) {
            throw new ApiException("phoneNumber is required.");
        }
        if (employee.getShiftEnd() != null
                && employee.getShiftStart() != null
                && employee.getShiftEnd().equals(employee.getShiftStart())) {
            throw new ApiException("shiftStart and shiftEnd cannot be identical.");
        }
    }
}

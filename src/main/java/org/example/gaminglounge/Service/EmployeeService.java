package org.example.gaminglounge.Service;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Employee;
import org.example.gaminglounge.Model.User;
import org.example.gaminglounge.Repository.EmployeeRepository;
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
    private final UserService userService;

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

    public Employee findByUserId(Integer userId) {
        userService.findUserById(userId);
        Employee employee = employeeRepository.findByUserId(userId);
        if (employee == null) {
            throw new ApiException("No employee profile for user id " + userId);
        }
        return employee;
    }

    // Hire someone: HR record plus login user.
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
        if (employeeRepository.existsByEmail(employee.getEmail())) {
            throw new ApiException("An employee with this email already exists.");
        }

        User login = userService.createStaffUser(username, password, employee);
        employee.setUserId(login.getId());
        if (!StringUtils.hasText(employee.getStatus())) {
            employee.setStatus("ACTIVE");
        }
        employee = employeeRepository.save(employee);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("employee", employee);
        result.put("userId", login.getId());
        result.put("message", "Employee hired and login account created.");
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

        existing.setFullName(employee.getFullName());
        existing.setEmail(employee.getEmail());
        existing.setPhoneNumber(employee.getPhoneNumber());
        existing.setSalary(employee.getSalary());
        existing.setRole(employee.getRole());
        existing.setShiftStart(employee.getShiftStart());
        existing.setShiftEnd(employee.getShiftEnd());
        existing.setHireDate(employee.getHireDate());
        if (StringUtils.hasText(employee.getStatus())) {
            existing.setStatus(employee.getStatus());
        }
        employeeRepository.save(existing);

        if (existing.getUserId() != null) {
            userService.syncStaffContactFromEmployee(existing);
        }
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

    // Desk staff need an active employee profile; admins do not.
    public void requireActiveEmployeeProfile(Integer userId, String role) {
        if ("ADMIN".equals(role)) {
            return;
        }
        Employee employee = employeeRepository.findByUserId(userId);
        if (employee == null) {
            throw new ApiException(
                    "This account has no employee profile. Ask an admin to hire you via POST /employee/add-employee.");
        }
        if (!"ACTIVE".equals(employee.getStatus())) {
            throw new ApiException("Employee profile is not active.");
        }
    }

    public Optional<Integer> resolveEmployeeIdForUser(Integer staffUserId) {
        if (staffUserId == null) {
            return Optional.empty();
        }
        Employee employee = employeeRepository.findByUserId(staffUserId);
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

    private static void validateEmployeeRecord(Employee employee) {
        if (!"EMPLOYEE".equals(employee.getRole()) && !"ADMIN".equals(employee.getRole())) {
            throw new ApiException("Employee role must be EMPLOYEE or ADMIN.");
        }
        if (employee.getShiftEnd() != null
                && employee.getShiftStart() != null
                && employee.getShiftEnd().equals(employee.getShiftStart())) {
            throw new ApiException("shiftStart and shiftEnd cannot be identical.");
        }
    }

    // Staff login check: valid employee/admin id before other desk actions.
    public Map<String, Object> verifyStaffSession(Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        User user = userService.findUserById(staffUserId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("authorized", true);
        out.put("userId", staffUserId);
        out.put("username", user.getUsername());
        out.put("role", user.getRole());
        Employee employee = employeeRepository.findByUserId(staffUserId);
        if (employee != null) {
            out.put("employeeId", employee.getId());
            out.put("fullName", employee.getFullName());
            out.put("employeeStatus", employee.getStatus());
            out.put("onShift", isOnShift(employee));
        } else if ("ADMIN".equals(user.getRole())) {
            out.put("employeeId", null);
            out.put("fullName", user.getUsername());
            out.put("onShift", true);
        }
        return out;
    }
}

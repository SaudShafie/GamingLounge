package org.example.gaminglounge.Service;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Admin;
import org.example.gaminglounge.Model.Employee;
import org.example.gaminglounge.Repository.AdminRepository;
import org.example.gaminglounge.Repository.EmployeeRepository;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StaffAuthService {

    public enum StaffKind {
        EMPLOYEE,
        ADMIN
    }

    public record StaffSession(StaffKind kind, Integer staffId) {}

    private final EmployeeRepository employeeRepository;
    private final AdminRepository adminRepository;

    /**
     * Desk auth: staffUserId may be {@code employee.id} or {@code admins.id}. Those tables use
     * separate auto-increment sequences, so the same number (e.g. 1) can exist in both — both are
     * accepted when active.
     */
    public void requireStaff(Integer staffId) {
        if (staffId == null) {
            throw new ApiException("staffUserId is required (employee.id or admins.id).");
        }
        if (!isActiveEmployee(staffId) && !isActiveAdmin(staffId)) {
            throw new ApiException("Only active employees or admins can perform this action.");
        }
    }

    /** Admin-only routes: checks the admins table only (id may equal an employee.id). */
    public void requireAdmin(Integer adminId) {
        if (adminId == null) {
            throw new ApiException("staffUserId is required (admins.id for admin accounts).");
        }
        if (!isActiveAdmin(adminId)) {
            Admin admin = adminRepository.findAdminById(adminId);
            if (admin == null) {
                throw new ApiException("Admin not found.");
            }
            throw new ApiException("Admin profile is not active.");
        }
    }

    /** Employee verify-session: checks the employee table only. */
    public void requireActiveEmployee(Integer employeeId) {
        Employee employee = employeeRepository.readEmployeeById(employeeId);
        if (employee == null) {
            throw new ApiException("Employee not found.");
        }
        if (!"ACTIVE".equals(employee.getStatus())) {
            throw new ApiException("Employee profile is not active.");
        }
    }

    public boolean isActiveEmployee(Integer staffId) {
        if (staffId == null) {
            return false;
        }
        Employee employee = employeeRepository.readEmployeeById(staffId);
        return employee != null && "ACTIVE".equals(employee.getStatus());
    }

    public boolean isActiveAdmin(Integer staffId) {
        if (staffId == null) {
            return false;
        }
        Admin admin = adminRepository.findAdminById(staffId);
        return admin != null && "ACTIVE".equals(admin.getStatus());
    }

    public boolean isEmployeeStaffId(Integer staffId) {
        return staffId != null && employeeRepository.readEmployeeById(staffId) != null;
    }

    /** Prefer employee row when both tables share the same numeric id. */
    public StaffSession resolveStaff(Integer staffId) {
        if (staffId == null) {
            throw new ApiException("staffUserId is required (employee.id or admins.id).");
        }
        if (isActiveEmployee(staffId)) {
            return new StaffSession(StaffKind.EMPLOYEE, staffId);
        }
        if (isActiveAdmin(staffId)) {
            return new StaffSession(StaffKind.ADMIN, staffId);
        }
        throw new ApiException("Only active employees or admins can perform this action.");
    }
}

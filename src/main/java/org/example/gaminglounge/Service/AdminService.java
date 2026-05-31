package org.example.gaminglounge.Service;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Admin;
import org.example.gaminglounge.Repository.AdminRepository;
import org.example.gaminglounge.Repository.EmployeeRepository;
import org.example.gaminglounge.Repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final AdminRepository adminRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final UserService userService;

    public List<Admin> getAdmins(Integer staffUserId) {
        userService.requireAdmin(staffUserId);
        return adminRepository.findAll();
    }

    public Admin findAdminById(Integer id) {
        Admin admin = adminRepository.findAdminById(id);
        if (admin == null) {
            throw new ApiException("Admin not found");
        }
        return admin;
    }

    // First admin when database is empty; after that only an active admin may add admins.
    public Map<String, Object> createAdmin(
            Integer staffUserId, Admin admin, String username, String password) {
        if (adminRepository.count() > 0) {
            userService.requireAdmin(staffUserId);
        }
        validateAdminRecord(admin);
        if (!StringUtils.hasText(username)) {
            throw new ApiException("username is required for the admin login.");
        }
        if (!StringUtils.hasText(password) || password.length() < 6) {
            throw new ApiException("password is required (min 6 characters).");
        }
        assertLoginUnique(username, admin.getEmail());

        admin.setUsername(username);
        admin.setPassword(password);
        admin.setStatus("ACTIVE");
        if (admin.getCreatedAt() == null) {
            admin.setCreatedAt(LocalDateTime.now());
        }
        admin = adminRepository.save(admin);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("admin", admin);
        result.put("adminId", admin.getId());
        result.put("message", "Admin created. Use adminId on admin routes and desk staffUserId.");
        return result;
    }

    public void updateAdmin(Integer id, Integer staffUserId, Admin admin) {
        userService.requireAdmin(staffUserId);
        Admin existing = findAdminById(id);
        validateAdminRecord(admin);
        if (adminRepository.existsByEmail(admin.getEmail())
                && !admin.getEmail().equalsIgnoreCase(existing.getEmail())) {
            throw new ApiException("Another admin already uses this email.");
        }
        if (!admin.getEmail().equalsIgnoreCase(existing.getEmail())
                && userRepository.findUserByEmail(admin.getEmail()) != null) {
            throw new ApiException("Email already registered.");
        }

        existing.setFullName(admin.getFullName());
        existing.setEmail(admin.getEmail());
        existing.setPhoneNumber(admin.getPhoneNumber());
        adminRepository.save(existing);
    }

    public void terminateAdmin(Integer id, Integer staffUserId) {
        userService.requireAdmin(staffUserId);
        Admin admin = findAdminById(id);
        admin.setStatus("TERMINATED");
        adminRepository.save(admin);
    }

    public void deleteAdmin(Integer id, Integer staffUserId) {
        terminateAdmin(id, staffUserId);
    }

    public Map<String, Object> verifyAdminSession(Integer staffUserId) {
        userService.requireAdmin(staffUserId);
        Admin admin = findAdminById(staffUserId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("authorized", true);
        out.put("accountType", "ADMIN");
        out.put("adminId", admin.getId());
        out.put("username", admin.getUsername());
        out.put("fullName", admin.getFullName());
        out.put("adminStatus", admin.getStatus());
        return out;
    }

    private void assertLoginUnique(String username, String email) {
        if (adminRepository.existsByUsername(username)
                || employeeRepository.existsByUsername(username)
                || userRepository.findUserByUsername(username) != null) {
            throw new ApiException("Username already taken.");
        }
        if (adminRepository.existsByEmail(email)
                || employeeRepository.existsByEmail(email)
                || userRepository.findUserByEmail(email) != null) {
            throw new ApiException("Email already registered.");
        }
    }

    private static void validateAdminRecord(Admin admin) {
        if (admin.getFullName() == null || admin.getFullName().isBlank()) {
            throw new ApiException("fullName is required.");
        }
        if (admin.getEmail() == null || admin.getEmail().isBlank()) {
            throw new ApiException("email is required.");
        }
        if (admin.getPhoneNumber() == null || admin.getPhoneNumber().isBlank()) {
            throw new ApiException("phoneNumber is required.");
        }
    }
}

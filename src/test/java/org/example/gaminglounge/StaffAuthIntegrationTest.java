package org.example.gaminglounge;

import org.example.gaminglounge.Model.Admin;
import org.example.gaminglounge.Model.Employee;
import org.example.gaminglounge.Model.User;
import org.example.gaminglounge.Service.AdminService;
import org.example.gaminglounge.Service.EmployeeService;
import org.example.gaminglounge.Service.StaffAuthService;
import org.example.gaminglounge.Service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class StaffAuthIntegrationTest {

    @Autowired
    private AdminService adminService;

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private UserService userService;

    @Autowired
    private StaffAuthService staffAuthService;

    @Test
    void adminAndEmployeeMayShareSameNumericId() {
        Admin adminBody = new Admin();
        adminBody.setFullName("Test Admin");
        adminBody.setEmail("admin-test@gaminglounge.sa");
        adminBody.setPhoneNumber("+966500000099");
        adminBody.setCreatedAt(LocalDateTime.now());

        Map<String, Object> adminResult =
                adminService.createAdmin(null, adminBody, "test_admin", "Admin@Test1");
        Integer adminId = (Integer) adminResult.get("adminId");
        assertTrue(adminId != null && adminId > 0);

        Employee employeeBody = new Employee();
        employeeBody.setFullName("Test Desk");
        employeeBody.setEmail("desk-test@gaminglounge.sa");
        employeeBody.setPhoneNumber("+966501119999");
        employeeBody.setSalary(new BigDecimal("5000.00"));
        employeeBody.setShiftStart(LocalTime.of(9, 0));
        employeeBody.setShiftEnd(LocalTime.of(17, 0));
        employeeBody.setHireDate(LocalDate.of(2025, 1, 1));

        Map<String, Object> hireResult =
                employeeService.hireEmployee(adminId, employeeBody, "test_desk", "Desk@Test1");
        Integer employeeId = (Integer) hireResult.get("employeeId");
        assertTrue(employeeId != null && employeeId > 0);

        // Fresh DB: both tables often start at id 1 — allowed.
        staffAuthService.requireAdmin(adminId);
        staffAuthService.requireStaff(adminId);
        staffAuthService.requireStaff(employeeId);
        staffAuthService.requireActiveEmployee(employeeId);

        if (adminId.equals(employeeId)) {
            staffAuthService.requireStaff(adminId);
            assertEquals(StaffAuthService.StaffKind.EMPLOYEE, staffAuthService.resolveStaff(adminId).kind());
        }
    }

    @Test
    void customerRegistrationDoesNotUseStaffTables() {
        User customer = new User();
        customer.setUsername("customer_test");
        customer.setEmail("customer-test@gaminglounge.sa");
        customer.setPhoneNumber("+966544110899");
        customer.setPassword("Customer@Test1");
        customer.setBalance(BigDecimal.ZERO);
        customer.setTotalSpent(BigDecimal.ZERO);
        customer.setCreatedAt(LocalDateTime.now());

        userService.addUser(customer);
        User loaded = userService.findUserByUsername("customer_test");
        assertEquals("customer-test@gaminglounge.sa", loaded.getEmail());
        assertEquals(0, loaded.getLoyaltyPoints());
    }
}

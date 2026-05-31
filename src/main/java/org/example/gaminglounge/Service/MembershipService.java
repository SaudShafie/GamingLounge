package org.example.gaminglounge.Service;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Membership;
import org.example.gaminglounge.Repository.MembershipRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MembershipService {

    private static final int DEFAULT_MEMBERSHIP_DURATION_DAYS = 365;

    private final MembershipRepository membershipRepository;
    private final UserService userService;

    public List<Membership> getMemberships(Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        List<Membership> memberships = membershipRepository.findAll();
        if (memberships.isEmpty()) {
            throw new ApiException("Memberships not found");
        }
        return memberships;
    }

    public void addMembership(Integer staffUserId, Integer userId, Membership membership) {
        userService.requireEmployeeOrAdmin(staffUserId);
        userService.findUserById(userId);
        membership.setUserId(userId);
        applyMembershipDates(membership);
        ensureCoversToday(membership);
        membershipRepository.save(membership);
    }

    public void deleteMembership(Integer id, Integer staffUserId) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Membership membership = membershipRepository.findMembershipById(id);
        if (membership == null) {
            throw new ApiException("Membership not found");
        }
        membershipRepository.delete(membership);
    }

    public void updateMembership(Integer id, Integer staffUserId, Integer userId, Membership membership) {
        userService.requireEmployeeOrAdmin(staffUserId);
        Membership existing = membershipRepository.findMembershipById(id);
        if (existing == null) {
            throw new ApiException("Membership not found");
        }
        userService.findUserById(userId);
        existing.setMembershipName(membership.getMembershipName());
        existing.setPrice(membership.getPrice());
        existing.setDurationInDays(membership.getDurationInDays());
        existing.setDiscountPercentage(membership.getDiscountPercentage());
        existing.setRewardPoints(membership.getRewardPoints());
        existing.setUserId(userId);
        if (membership.getStartDate() != null) {
            existing.setStartDate(membership.getStartDate());
        }
        if (membership.getEndDate() != null) {
            existing.setEndDate(membership.getEndDate());
        } else if (membership.getDurationInDays() != null) {
            existing.setEndDate(existing.getStartDate().plusDays(membership.getDurationInDays()));
        }
        applyMembershipDates(existing);
        membershipRepository.save(existing);
    }

    private void applyMembershipDates(Membership membership) {
        if (membership.getStartDate() == null) {
            membership.setStartDate(LocalDate.now());
        }
        if (membership.getEndDate() == null) {
            if (membership.getDurationInDays() != null) {
                membership.setEndDate(membership.getStartDate().plusDays(membership.getDurationInDays()));
            } else {
                membership.setEndDate(membership.getStartDate().plusYears(1));
            }
        }
        if (membership.getDurationInDays() == null) {
            long days = ChronoUnit.DAYS.between(membership.getStartDate(), membership.getEndDate());
            membership.setDurationInDays(days > 0 ? (int) days : DEFAULT_MEMBERSHIP_DURATION_DAYS);
        }
        if (membership.getEndDate().isBefore(membership.getStartDate())) {
            throw new ApiException("Membership end date must be on or after start date.");
        }
    }

    // New memberships must include today or they never appear as active.
    private void ensureCoversToday(Membership membership) {
        LocalDate today = LocalDate.now();
        if (!membership.getStartDate().isAfter(today) && !membership.getEndDate().isBefore(today)) {
            return;
        }
        int days =
                membership.getDurationInDays() != null && membership.getDurationInDays() > 0
                        ? membership.getDurationInDays()
                        : DEFAULT_MEMBERSHIP_DURATION_DAYS;
        membership.setStartDate(today);
        membership.setEndDate(today.plusDays(days));
    }

    public Membership findMembershipById(Integer id) {
        Membership membership = membershipRepository.findMembershipById(id);
        if (membership == null) {
            throw new ApiException("Membership not found");
        }
        return membership;
    }

    public Membership getActiveMembershipForUser(Integer userId) {
        userService.findUserById(userId);
        List<Membership> active = membershipRepository.findActiveByUserId(userId, LocalDate.now());
        if (active.isEmpty()) {
            throw new ApiException("No active membership found for this user.");
        }
        return active.get(0);
    }

    public List<Membership> listActiveMembershipsForUser(Integer userId) {
        userService.findUserById(userId);
        return membershipRepository.findActiveByUserId(userId, LocalDate.now());
    }

    public Membership findActiveMembershipOptional(Integer userId) {
        userService.findUserById(userId);
        List<Membership> active = membershipRepository.findActiveByUserId(userId, LocalDate.now());
        return active.isEmpty() ? null : active.get(0);
    }

    public static BigDecimal applyDiscount(BigDecimal subtotal, BigDecimal discountPercent) {
        if (discountPercent == null || discountPercent.compareTo(BigDecimal.ZERO) <= 0) {
            return subtotal.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal multiplier = BigDecimal.ONE.subtract(
                discountPercent.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        return subtotal.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal discountAmount(BigDecimal subtotal, BigDecimal discountPercent) {
        return subtotal.subtract(applyDiscount(subtotal, discountPercent)).setScale(2, RoundingMode.HALF_UP);
    }
}

package org.example.gaminglounge.Service;

import lombok.RequiredArgsConstructor;
import org.example.gaminglounge.Api.ApiException;
import org.example.gaminglounge.Model.Payment;
import org.example.gaminglounge.Repository.PaymentRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final Set<String> PAYMENT_METHODS = Set.of("CASH", "BALANCE_CREDIT");
    private static final Set<String> PAYMENT_STATUSES = Set.of("PAID", "PENDING", "FAILED");

    private final PaymentRepository paymentRepository;
    private final ReservationService reservationService;
    private final UserService userService;

    public List<Payment> getPayments() {
        List<Payment> payments = paymentRepository.findAll();
        if (payments.isEmpty()) {
            throw new ApiException("Payments not found");
        }
        return payments;
    }

    public List<Payment> getPaymentsByUser(Integer userId) {
        userService.findUserById(userId);
        return paymentRepository.findByUserId(userId);
    }

    public void addPayment(Payment payment) {
        validatePayment(payment);
        reservationService.findReservationById(payment.getReservationId());
        userService.findUserById(payment.getUserId());
        paymentRepository.save(payment);
    }

    public void deletePayment(Integer id) {
        Payment payment = paymentRepository.findPaymentById(id);
        if (payment == null) {
            throw new ApiException("Payment not found");
        }
        paymentRepository.delete(payment);
    }

    public void updatePayment(Integer id, Payment payment) {
        Payment existing = paymentRepository.findPaymentById(id);
        if (existing == null) {
            throw new ApiException("Payment not found");
        }
        validatePayment(payment);
        reservationService.findReservationById(payment.getReservationId());
        userService.findUserById(payment.getUserId());
        existing.setAmount(payment.getAmount());
        existing.setPaymentMethod(payment.getPaymentMethod());
        existing.setPaymentStatus(payment.getPaymentStatus());
        existing.setTransactionDate(payment.getTransactionDate());
        existing.setReservationId(payment.getReservationId());
        existing.setUserId(payment.getUserId());
        paymentRepository.save(existing);
    }

    public Payment findPaymentById(Integer id) {
        Payment payment = paymentRepository.findPaymentById(id);
        if (payment == null) {
            throw new ApiException("Payment not found");
        }
        return payment;
    }

    public Payment findPaymentByReservationId(Integer reservationId) {
        reservationService.findReservationById(reservationId);
        Payment payment = paymentRepository.findByReservationId(reservationId);
        if (payment == null) {
            throw new ApiException("Payment not found for reservation");
        }
        return payment;
    }

    private static void validatePayment(Payment payment) {
        if (payment.getPaymentMethod() == null
                || !PAYMENT_METHODS.contains(payment.getPaymentMethod().toUpperCase())) {
            throw new ApiException("Invalid payment method. Use CASH or BALANCE_CREDIT.");
        }
        payment.setPaymentMethod(payment.getPaymentMethod().toUpperCase());
        if (payment.getPaymentStatus() == null
                || !PAYMENT_STATUSES.contains(payment.getPaymentStatus().toUpperCase())) {
            throw new ApiException("Invalid payment status. Use PAID, PENDING, or FAILED.");
        }
        payment.setPaymentStatus(payment.getPaymentStatus().toUpperCase());
    }
}

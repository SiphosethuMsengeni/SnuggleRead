package za.ac.cput.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import za.ac.cput.domain.Payment;
import za.ac.cput.repository.IPaymentRepository;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    @Autowired
    private IPaymentRepository paymentRepository;

    @PostMapping("/create")
    @PreAuthorize("isAuthenticated()")
    public Payment createPayment(@RequestBody Payment payment) {
        if (payment.getPaymentDate() == null) {
            payment.setPaymentDate(LocalDateTime.now());
        }
        return paymentRepository.save(payment);
    }

    @GetMapping("/{paymentID}")
    @PreAuthorize("isAuthenticated()")
    public Payment getPayment(@PathVariable Long paymentID) {
        return paymentRepository.findById(paymentID).orElse(null);
    }

    @GetMapping("/status/{status}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Payment> getPaymentsByStatus(@PathVariable String status) {
        return paymentRepository.findByStatus(status);
    }

    @GetMapping("/above/{amount}")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Payment> getPaymentsAboveAmount(@PathVariable double amount) {
        return paymentRepository.findByAmountGreaterThan(amount);
    }

    @PutMapping("/process/{paymentID}")
    @PreAuthorize("hasRole('ADMIN')")
    public boolean processPayment(@PathVariable Long paymentID) {
        return paymentRepository.processPayment(paymentID);
    }

    @PutMapping("/refund/{paymentID}")
    @PreAuthorize("hasRole('ADMIN')")
    public boolean refundPayment(@PathVariable Long paymentID) {
        return paymentRepository.refundPayment(paymentID);
    }

    @GetMapping("/verify/{paymentID}")
    @PreAuthorize("isAuthenticated()")
    public boolean verifyTransaction(@PathVariable Long paymentID) {
        return paymentRepository.verifyTransaction(paymentID);
    }
}

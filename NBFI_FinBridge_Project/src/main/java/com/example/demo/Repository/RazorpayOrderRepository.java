package com.example.demo.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.demo.Entity.RazorpayOrder;

@Repository
public interface RazorpayOrderRepository
        extends JpaRepository<RazorpayOrder, Long> {

    Optional<RazorpayOrder> findByRazorpayOrderId(String orderId);

    Optional<RazorpayOrder> findByRazorpayPaymentId(String paymentId);

    boolean existsByRazorpayPaymentId(String paymentId);

    List<RazorpayOrder> findByVerifiedTrueAndRazorpayPaymentIdIsNotNull();

    Optional<RazorpayOrder>
        findTopByRepaymentSchedule_IdAndVerifiedFalseOrderByCreatedAtDesc(
            Long repaymentScheduleId
        );
}
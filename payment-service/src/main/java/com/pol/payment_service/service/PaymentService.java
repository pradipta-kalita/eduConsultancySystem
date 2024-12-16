package com.pol.payment_service.service;

import com.pol.payment_service.client.ProductFeignClient;
import com.pol.payment_service.dto.CoursePriceDTO;
import com.pol.payment_service.dto.PaymentRequestDTO;
import com.pol.payment_service.entity.Payment;
import com.pol.payment_service.exceptions.PaymentNotFoundException;
import com.pol.payment_service.exceptions.PaymentProcessingException;
import com.pol.payment_service.exceptions.ProductNotFoundException;
import com.pol.payment_service.mapper.PaymentMapper;
import com.pol.payment_service.repository.PaymentRepository;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentService {

    private final RazorpayClient razorpay;
    private final PaymentRepository paymentRepository;
    private final ProductFeignClient productFeignClient;

    public PaymentService(RazorpayClient razorpay, PaymentRepository paymentRepository, ProductFeignClient productFeignClient) {
        this.razorpay = razorpay;
        this.paymentRepository = paymentRepository;
        this.productFeignClient = productFeignClient;
    }

    @Value("${razorpay.key_secret}")
    private String keySecret;


    public Payment createOrder(PaymentRequestDTO paymentRequestDTO) throws RazorpayException {
        if (paymentRequestDTO.getProductId() == null) {
            throw new IllegalArgumentException("Product ID must be provided.");
        }

        UUID productId = paymentRequestDTO.getProductId();
        CoursePriceDTO coursePriceDTO;
        try {
            coursePriceDTO = productFeignClient.getCoursePriceById(productId);
        } catch (Exception e) {
            throw new ProductNotFoundException("Failed to fetch product details for ID: " + productId, e);
        }

        if (coursePriceDTO == null || coursePriceDTO.getPrice() == null) {
            throw new ProductNotFoundException("Product not found with ID: " + productId);
        }

        JSONObject options = new JSONObject();
        options.put("amount", coursePriceDTO.getPrice().multiply(new BigDecimal(100)));
        options.put("currency", "INR");
        options.put("receipt", UUID.randomUUID().toString());

        Order order;
        try {
            order = razorpay.orders.create(options);
        } catch (RazorpayException e) {
            throw new PaymentProcessingException("Failed to create Razorpay order", e);
        }

        Payment payment = PaymentMapper.toEntity(order);
        payment.setProductId(productId);
        payment.setUserId(UUID.randomUUID());
        payment.setCreatedAt(LocalDateTime.now());
        paymentRepository.save(payment);

        return payment;
    }

    public String verifyPayment(Map<String, String> paymentDetails) throws RazorpayException {
        String razorpayPaymentId = paymentDetails.get("razorpay_payment_id");
        String razorpayOrderId = paymentDetails.get("razorpay_order_id");
        String razorpaySignature = paymentDetails.get("razorpay_signature");

        if (!paymentRepository.existsById(UUID.fromString(razorpayOrderId))) {
            throw new PaymentNotFoundException("Order ID not found: " + razorpayOrderId);
        }

        JSONObject options = new JSONObject();
        options.put("razorpay_payment_id", razorpayPaymentId);
        options.put("razorpay_order_id", razorpayOrderId);
        options.put("razorpay_signature", razorpaySignature);

        boolean isValid;
        try {
            isValid = Utils.verifyPaymentSignature(options, keySecret);
        } catch (RazorpayException e) {
            throw new PaymentProcessingException("Signature verification failed", e);
        }

        return isValid ? "Successful" : "Failed";
    }
}

package com.pol.payment_service.controller;

import com.pol.payment_service.dto.PaymentResponse;
import com.pol.payment_service.service.PaymentService;
import com.razorpay.*;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/payments")
@CrossOrigin(origins = "http://localhost:5173", methods = {RequestMethod.GET, RequestMethod.POST})
public class PaymentController {

    private final PaymentService paymentService;
    private final RazorpayClient razorpay;
    public PaymentController(PaymentService paymentService, RazorpayClient razorpay) {
        this.paymentService = paymentService;
        this.razorpay = razorpay;
    }

    @Value("${razorpay.key_secret}")
    private String keySecret;

    @GetMapping
    public String working(){
        return  "WORKING";
    }

    @PostMapping("/create-order")
    public Order createOrder() {
        try {
            return paymentService.createOrder();
        } catch (RazorpayException e) {
            throw new RuntimeException("ORDER WENT WRONG");
        }
    }

    @PostMapping("/verify")
    public String verifyPayment(@RequestBody Map<String, String> paymentDetails) {
        try {
            String razorpayPaymentId = paymentDetails.get("razorpay_payment_id");
            String orderId = paymentDetails.get("orderId");  // Order ID from the frontend
            System.out.println(paymentDetails);

            Payment payment = razorpay.payments.fetch(razorpayPaymentId);
            System.out.println(payment);
            // Check if the payment was successful
            if ("captured".equals(payment.get("status"))) {
                // If payment is successful, you can fetch order details from the Razorpay API if needed
                // e.g., razorpayClient.Order.fetch(orderId);
                // And perform any further logic (like saving to the database, etc.)

                return "Payment Verified Successfully";
            } else {
                return "Payment Verification Failed";
            }
        } catch (Exception e) {
            return "Error during verification: " + e.getMessage();
        }
    }


}

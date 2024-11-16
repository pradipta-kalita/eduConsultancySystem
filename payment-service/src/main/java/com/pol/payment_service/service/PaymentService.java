package com.pol.payment_service.service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.json.JSONObject;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class PaymentService {

    private final RazorpayClient razorpay;

    public PaymentService(RazorpayClient razorpay) {
        this.razorpay = razorpay;
    }

    public Order createOrder() throws RazorpayException {
        JSONObject options = new JSONObject();
        options.put("amount", (int) (101 * 100));
        options.put("currency", "INR");
        options.put("receipt", UUID.randomUUID().toString());
        options.put("payment_capture", 1);

        Order order = razorpay.orders.create(options);
        System.out.println(order);
        return order;
    }
}

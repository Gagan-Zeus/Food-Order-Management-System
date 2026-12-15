package in.masalabox.foodiesapi.io;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PaymentOrderResponse {
    private String keyId;
    private String razorpayOrderId;
    private long amount;
    private String currency;
    private String orderId;
    private String checkoutGroupId;
    private List<String> orderIds;

    public PaymentOrderResponse(String keyId, String razorpayOrderId, long amount, String currency, String orderId) {
        this(keyId, razorpayOrderId, amount, currency, orderId, orderId, List.of(orderId));
    }
}

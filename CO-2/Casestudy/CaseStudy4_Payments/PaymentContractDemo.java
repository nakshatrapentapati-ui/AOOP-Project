import java.math.BigDecimal;
import java.util.*;

interface PaymentProcessor {
    /**
     * Preconditions: orderId nonblank; amount positive.
     * Postconditions: valid accepted payment returns SUCCESS and a transaction ID;
     * invalid payment returns DECLINED; no false SUCCESS is returned.
     * Invariants: transaction IDs are unique; status is never null; amount is positive.
     */
    PaymentResult pay(String orderId, BigDecimal amount);
}
enum PaymentStatus { SUCCESS, DECLINED }
record PaymentResult(String transactionId, PaymentStatus status, String message) {}

abstract class AbstractPaymentProcessor implements PaymentProcessor {
    private int sequence = 1;
    protected PaymentResult success(String method) {
        return new PaymentResult(method + "-TX-" + sequence++, PaymentStatus.SUCCESS, "Payment accepted");
    }
    protected PaymentResult decline(String message) {
        return new PaymentResult(null, PaymentStatus.DECLINED, message);
    }
    protected void validate(String orderId, BigDecimal amount) {
        if (orderId == null || orderId.isBlank()) throw new IllegalArgumentException("Order ID required");
        if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Amount must be positive");
    }
}
class CreditCardProcessor extends AbstractPaymentProcessor {
    public PaymentResult pay(String orderId, BigDecimal amount) {
        validate(orderId, amount);
        return amount.compareTo(new BigDecimal("100000")) <= 0 ? success("CARD") : decline("Limit exceeded");
    }
}
class UpiProcessor extends AbstractPaymentProcessor {
    public PaymentResult pay(String orderId, BigDecimal amount) {
        validate(orderId, amount);
        return amount.compareTo(new BigDecimal("100000")) <= 0 ? success("UPI") : decline("UPI limit exceeded");
    }
}
class NetBankingProcessor extends AbstractPaymentProcessor {
    public PaymentResult pay(String orderId, BigDecimal amount) {
        validate(orderId, amount);
        return success("NET");
    }
}
/** Defective processor: always claims success, even for zero/negative amounts. */
class DefectiveProcessor implements PaymentProcessor {
    public PaymentResult pay(String orderId, BigDecimal amount) {
        return new PaymentResult("FAKE", PaymentStatus.SUCCESS, "Accepted");
    }
}

class PaymentContractTests {
    static void test(PaymentProcessor processor) {
        PaymentResult result = processor.pay("ORDER-1", new BigDecimal("250.00"));
        check(result != null && result.status() == PaymentStatus.SUCCESS, "valid payment succeeds");
        check(result.transactionId() != null && !result.transactionId().isBlank(), "success has transaction ID");

        boolean rejected = false;
        try { processor.pay("ORDER-2", BigDecimal.ZERO); }
        catch (IllegalArgumentException ex) { rejected = true; }
        check(rejected, "zero amount rejected");
    }
    static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}

public class PaymentContractDemo {
    public static void main(String[] args) {
        List<PaymentProcessor> processors = List.of(
            new CreditCardProcessor(), new UpiProcessor(), new NetBankingProcessor());
        for (PaymentProcessor p : processors) {
            PaymentContractTests.test(p);
            System.out.println(p.getClass().getSimpleName() + ": contract passed");
        }
        try {
            PaymentContractTests.test(new DefectiveProcessor());
            System.out.println("ERROR: defective processor passed");
        } catch (AssertionError ex) {
            System.out.println("Defective processor detected: " + ex.getMessage());
        }
    }
}

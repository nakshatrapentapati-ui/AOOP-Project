import java.util.*;
import java.math.BigDecimal;

// SRP: patient data is kept separate from registration workflow and billing.
record Patient(String id, String name, String department) {}
interface PatientRepository { void save(Patient patient); }
class InMemoryPatientRepository implements PatientRepository {
    private final Map<String, Patient> data = new HashMap<>();
    public void save(Patient p) { data.put(p.id(), p); }
}
class PatientRegistrationService {
    private final PatientRepository repository;
    PatientRegistrationService(PatientRepository repository) { this.repository = repository; }
    public void register(Patient p) { repository.save(p); }
}

// OCP + Strategy: new payment methods can be added without changing BillingService.
interface PaymentStrategy { boolean pay(BigDecimal amount); }
class CashPayment implements PaymentStrategy {
    public boolean pay(BigDecimal amount) { System.out.println("Paid by cash: " + amount); return true; }
}
class CardPayment implements PaymentStrategy {
    public boolean pay(BigDecimal amount) { System.out.println("Paid by card: " + amount); return true; }
}
class UpiPayment implements PaymentStrategy {
    public boolean pay(BigDecimal amount) { System.out.println("Paid by UPI: " + amount); return true; }
}
class BillingService {
    private final PaymentStrategy payment;
    BillingService(PaymentStrategy payment) { this.payment = payment; }
    public boolean generateBill(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Invalid bill amount");
        return payment.pay(amount);
    }
}

// ISP + LSP: separate capabilities so a service implements only what it supports.
interface Diagnosable { String diagnose(String patientId); }
interface Reportable { String generateReport(String patientId); }
interface Schedulable { void schedule(String patientId); }

class XRayService implements Diagnosable, Reportable, Schedulable {
    public String diagnose(String id) { return "X-Ray diagnosis for " + id; }
    public String generateReport(String id) { return "X-Ray report for " + id; }
    public void schedule(String id) { System.out.println("X-Ray scheduled for " + id); }
}
class BloodTestService implements Diagnosable, Reportable {
    public String diagnose(String id) { return "Blood test diagnosis for " + id; }
    public String generateReport(String id) { return "Blood report for " + id; }
}

// DIP: high-level notification service depends on an abstraction.
interface HospitalObserver { void update(String event); }
class EmailNotification implements HospitalObserver {
    public void update(String event) { System.out.println("EMAIL: " + event); }
}
class SmsNotification implements HospitalObserver {
    public void update(String event) { System.out.println("SMS: " + event); }
}
class AppointmentService {
    private final List<HospitalObserver> observers = new ArrayList<>();
    public void addObserver(HospitalObserver observer) { observers.add(observer); }
    public void book(String patientId, String department) {
        String event = "Appointment booked for " + patientId + " in " + department;
        observers.forEach(o -> o.update(event));
    }
}

// Factory pattern centralizes service creation.
class DiagnosticFactory {
    static Object create(String type) {
        return switch (type.toLowerCase()) {
            case "xray" -> new XRayService();
            case "blood" -> new BloodTestService();
            default -> throw new IllegalArgumentException("Unknown diagnostic type: " + type);
        };
    }
}

public class HospitalManagementDemo {
    public static void main(String[] args) {
        PatientRepository repository = new InMemoryPatientRepository();
        PatientRegistrationService registration = new PatientRegistrationService(repository);
        registration.register(new Patient("P101", "Ananya", "Cardiology"));

        BillingService billing = new BillingService(new UpiPayment());
        billing.generateBill(new BigDecimal("1500.00"));

        AppointmentService appointments = new AppointmentService();
        appointments.addObserver(new EmailNotification());
        appointments.addObserver(new SmsNotification());
        appointments.book("P101", "Cardiology");

        XRayService xray = (XRayService) DiagnosticFactory.create("xray");
        xray.schedule("P101");
        System.out.println(xray.diagnose("P101"));
        System.out.println(xray.generateReport("P101"));

        BloodTestService blood = (BloodTestService) DiagnosticFactory.create("blood");
        System.out.println(blood.generateReport("P101"));
    }
}


import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Account Status
enum AccountStatus {
    ACTIVE, FROZEN, CLOSED
}

// Money Value Object
class Money {
    private final long amountInPaise;
    private final String currency;

    public Money(long amount, String currency) {
        if (currency == null || currency.isBlank())
            throw new IllegalArgumentException("Invalid currency");

        this.amountInPaise = amount;
        this.currency = currency;
    }

    public Money add(Money other) {
        checkCurrency(other);
        return new Money(
            Math.addExact(amountInPaise, other.amountInPaise),
            currency
        );
    }

    public Money subtract(Money other) {
        checkCurrency(other);
        return new Money(
            Math.subtractExact(amountInPaise, other.amountInPaise),
            currency
        );
    }

    private void checkCurrency(Money other) {
        if (other == null || !currency.equals(other.currency))
            throw new IllegalArgumentException("Currency mismatch");
    }

    public boolean isPositive() {
        return amountInPaise > 0;
    }

    public long getAmountInPaise() {
        return amountInPaise;
    }

    public String getCurrency() {
        return currency;
    }

    public String toString() {
        return currency + " " +
            String.format("%.2f", amountInPaise / 100.0);
    }
}

// Ledger Entry Entity
class LedgerEntry {
    private static int counter = 1;

    private final String transactionId;
    private final String type;
    private final Money amount;
    private final String timestamp;

    public LedgerEntry(String type, Money amount) {
        if (amount == null || !amount.isPositive())
            throw new IllegalArgumentException("Invalid amount");

        this.transactionId = "TXN" + counter++;
        this.type = type;
        this.amount = amount;
        this.timestamp = LocalDateTime.now().toString();
    }

    public void display() {
        System.out.println("Transaction ID: " + transactionId);
        System.out.println("Type: " + type);
        System.out.println("Amount: " + amount);
        System.out.println("Time: " + timestamp);
    }
}

// Bank Account Entity
class BankAccount {
    private final String accountNumber;
    private Money balance;
    private final Money overdraftLimit;
    private AccountStatus status;

    private final List<LedgerEntry> history = new ArrayList<>();

    private static final Object LOCK = new Object();

    public BankAccount(String number, Money balance,
                       Money overdraftLimit) {

        if (number == null || number.isBlank() ||
            balance == null || overdraftLimit == null)
            throw new IllegalArgumentException("Invalid account details");

        if (!balance.getCurrency().equals(overdraftLimit.getCurrency()))
            throw new IllegalArgumentException("Currency mismatch");

        if (overdraftLimit.getAmountInPaise() < 0)
            throw new IllegalArgumentException("Invalid overdraft limit");

        if (balance.getAmountInPaise() <
            -overdraftLimit.getAmountInPaise())
            throw new IllegalArgumentException("Overdraft limit exceeded");

        this.accountNumber = number;
        this.balance = balance;
        this.overdraftLimit = overdraftLimit;
        this.status = AccountStatus.ACTIVE;
    }

    public void deposit(Money amount) {
        synchronized (LOCK) {
            validateAmount(amount);

            if (status == AccountStatus.CLOSED)
                throw new IllegalStateException("Account is closed");

            balance = balance.add(amount);
            history.add(new LedgerEntry("DEPOSIT", amount));

            System.out.println("Deposit successful!");
        }
    }

    public void withdraw(Money amount) {
        synchronized (LOCK) {
            validateActive();
            validateAmount(amount);

            Money newBalance = balance.subtract(amount);

            if (newBalance.getAmountInPaise() <
                -overdraftLimit.getAmountInPaise())
                throw new IllegalStateException("Overdraft limit exceeded");

            balance = newBalance;
            history.add(new LedgerEntry("WITHDRAWAL", amount));

            System.out.println("Withdrawal successful!");
        }
    }

    private void validateAmount(Money amount) {
        if (amount == null || !amount.isPositive())
            throw new IllegalArgumentException("Invalid transaction amount");

        if (!balance.getCurrency().equals(amount.getCurrency()))
            throw new IllegalArgumentException("Currency mismatch");
    }

    private void validateActive() {
        if (status != AccountStatus.ACTIVE)
            throw new IllegalStateException("Account is not active");
    }

    public void freeze() {
        synchronized (LOCK) {
            if (status != AccountStatus.ACTIVE)
                throw new IllegalStateException("Cannot freeze account");

            status = AccountStatus.FROZEN;
            System.out.println("Account frozen successfully!");
        }
    }

    public void unfreeze() {
        synchronized (LOCK) {
            if (status != AccountStatus.FROZEN)
                throw new IllegalStateException("Account is not frozen");

            status = AccountStatus.ACTIVE;
            System.out.println("Account unfrozen successfully!");
        }
    }

    public void close() {
        synchronized (LOCK) {
            if (status == AccountStatus.CLOSED)
                throw new IllegalStateException("Already closed");

            status = AccountStatus.CLOSED;
            System.out.println("Account closed successfully!");
        }
    }

    public Money getBalance() {
        synchronized (LOCK) {
            return balance;
        }
    }

    public AccountStatus getStatus() {
        synchronized (LOCK) {
            return status;
        }
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    private void addTransferEntry(String type, Money amount) {
        history.add(new LedgerEntry(type, amount));
    }

    public void showHistory() {
        synchronized (LOCK) {
            for (LedgerEntry entry : history) {
                entry.display();
                System.out.println("---------------------");
            }
        }
    }

    // Transfer validation and execution
    public static void transfer(BankAccount source,
                                BankAccount destination,
                                Money amount) {

        synchronized (LOCK) {
            if (source == null || destination == null ||
                source == destination || amount == null ||
                !amount.isPositive())
                throw new IllegalArgumentException("Invalid transfer details");

            source.validateActive();
            destination.validateActive();

            source.validateAmount(amount);
            destination.validateAmount(amount);

            Money newBalance = source.balance.subtract(amount);

            if (newBalance.getAmountInPaise() <
                -source.overdraftLimit.getAmountInPaise())
                throw new IllegalStateException("Overdraft limit exceeded");

            // Both accounts are updated together under the same lock.
            source.balance = newBalance;
            destination.balance = destination.balance.add(amount);

            source.addTransferEntry("TRANSFER OUT", amount);
            destination.addTransferEntry("TRANSFER IN", amount);

            System.out.println("Transfer successful!");
        }
    }
}

// Fund Transfer Entity
class FundTransfer {
    private final String transferId;
    private final BankAccount source;
    private final BankAccount destination;
    private final Money amount;

    public FundTransfer(String id, BankAccount source,
                        BankAccount destination, Money amount) {

        if (id == null || id.isBlank())
            throw new IllegalArgumentException("Invalid transfer ID");

        if (source == null || destination == null || amount == null)
            throw new IllegalArgumentException("Invalid transfer details");

        if (source == destination)
            throw new IllegalArgumentException("Same account not allowed");

        if (!amount.isPositive())
            throw new IllegalArgumentException("Invalid amount");

        this.transferId = id;
        this.source = source;
        this.destination = destination;
        this.amount = amount;
    }

    public void execute() {
        BankAccount.transfer(source, destination, amount);
        System.out.println("Transfer ID: " + transferId);
    }
}

// Main Class
public class BankingCaseStudy {

    public static void main(String[] args) {

        System.out.println("===== BANK ACCOUNT MANAGEMENT SYSTEM =====");

        BankAccount accountA = new BankAccount(
            "1001",
            new Money(1000000, "INR"),
            new Money(500000, "INR")
        );

        BankAccount accountB = new BankAccount(
            "1002",
            new Money(200000, "INR"),
            new Money(0, "INR")
        );

        System.out.println("\n--- Initial Balances ---");
        System.out.println("Account A: " + accountA.getBalance());
        System.out.println("Account B: " + accountB.getBalance());

        System.out.println("\n--- Deposit ---");
        accountA.deposit(new Money(100000, "INR"));

        System.out.println("\n--- Withdrawal ---");
        accountA.withdraw(new Money(50000, "INR"));

        System.out.println("\n--- Freeze Account ---");
        accountA.freeze();

        try {
            accountA.withdraw(new Money(10000, "INR"));
        } catch (IllegalStateException e) {
            System.out.println("Blocked: " + e.getMessage());
        }

        accountA.unfreeze();

        System.out.println("\n--- Overdraft Test ---");
        try {
            accountA.withdraw(new Money(2000000, "INR"));
        } catch (IllegalStateException e) {
            System.out.println("Blocked: " + e.getMessage());
        }

        System.out.println("\n--- Money Transfer ---");

        FundTransfer transfer = new FundTransfer(
            "TRF001",
            accountA,
            accountB,
            new Money(500000, "INR")
        );

        transfer.execute();

        System.out.println("\n--- Close Account ---");
        accountB.close();

        try {
            accountB.withdraw(new Money(10000, "INR"));
        } catch (IllegalStateException e) {
            System.out.println("Blocked: " + e.getMessage());
        }

        System.out.println("\n--- Final Balances ---");
        System.out.println("Account A: " + accountA.getBalance());
        System.out.println("Account B: " + accountB.getBalance());

        System.out.println("\n--- Account A History ---");
        accountA.showHistory();

        System.out.println("\n--- Account B History ---");
        accountB.showHistory();

        System.out.println("===== PROGRAM COMPLETED =====");
    }
}

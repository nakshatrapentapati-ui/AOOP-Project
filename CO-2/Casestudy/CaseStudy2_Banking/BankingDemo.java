import java.math.BigDecimal;
import java.util.*;

interface BankAccount {
    String accountNumber();
    BigDecimal balance();
    void deposit(BigDecimal amount);
    boolean withdraw(BigDecimal amount);
}

/** Optional capability: not every account supports early withdrawal. */
interface EarlyWithdrawable {
    BigDecimal withdrawEarly(BigDecimal amount);
}

abstract class AbstractBankAccount implements BankAccount {
    private final String accountNumber;
    protected BigDecimal balance;

    AbstractBankAccount(String accountNumber, BigDecimal openingBalance) {
        if (accountNumber == null || accountNumber.isBlank())
            throw new IllegalArgumentException("Account number required");
        if (openingBalance == null || openingBalance.signum() < 0)
            throw new IllegalArgumentException("Opening balance cannot be negative");
        this.accountNumber = accountNumber;
        this.balance = openingBalance;
    }

    public String accountNumber() { return accountNumber; }
    public BigDecimal balance() { return balance; }

    public void deposit(BigDecimal amount) {
        requirePositive(amount);
        balance = balance.add(amount);
    }

    public boolean withdraw(BigDecimal amount) {
        requirePositive(amount);
        if (balance.compareTo(amount) < 0) return false;
        balance = balance.subtract(amount);
        return true;
    }

    protected void requirePositive(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0)
            throw new IllegalArgumentException("Amount must be positive");
    }
}

class SavingsAccount extends AbstractBankAccount {
    private final BigDecimal minimumBalance;
    SavingsAccount(String no, BigDecimal opening, BigDecimal minimumBalance) {
        super(no, opening);
        this.minimumBalance = minimumBalance;
    }
    @Override public boolean withdraw(BigDecimal amount) {
        requirePositive(amount);
        if (balance.subtract(amount).compareTo(minimumBalance) < 0) return false;
        balance = balance.subtract(amount);
        return true;
    }
}

class CurrentAccount extends AbstractBankAccount {
    private final BigDecimal overdraftLimit;
    CurrentAccount(String no, BigDecimal opening, BigDecimal overdraftLimit) {
        super(no, opening);
        this.overdraftLimit = overdraftLimit;
    }
    @Override public boolean withdraw(BigDecimal amount) {
        requirePositive(amount);
        if (balance.subtract(amount).compareTo(overdraftLimit.negate()) < 0) return false;
        balance = balance.subtract(amount);
        return true;
    }
}

/** Fixed deposit is not a BankAccount because it does not support ordinary withdrawals. */
class FixedDepositAccount implements BankAccount {
    private final String accountNumber;
    private BigDecimal balance;
    FixedDepositAccount(String no, BigDecimal principal) {
        if (no == null || no.isBlank() || principal == null || principal.signum() < 0)
            throw new IllegalArgumentException("Invalid fixed deposit details");
        accountNumber = no; balance = principal;
    }
    public String accountNumber() { return accountNumber; }
    public BigDecimal balance() { return balance; }
    public void deposit(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Positive amount required");
        balance = balance.add(amount);
    }
    public boolean withdraw(BigDecimal amount) {
        throw new UnsupportedOperationException("Use maturity or early-withdrawal service");
    }
}

public class BankingDemo {
    static void printAndDeposit(BankAccount account) {
        account.deposit(new BigDecimal("100"));
        System.out.println(account.accountNumber() + " balance=" + account.balance());
    }

    static void transfer(BankAccount from, BankAccount to, BigDecimal amount) {
        if (from.withdraw(amount)) to.deposit(amount);
        else System.out.println("Transfer declined: insufficient funds or account rule");
    }

    public static void main(String[] args) {
        BankAccount savings = new SavingsAccount("S100", new BigDecimal("1000"), new BigDecimal("100"));
        BankAccount current = new CurrentAccount("C200", new BigDecimal("500"), new BigDecimal("300"));
        printAndDeposit(savings);
        printAndDeposit(current);
        transfer(savings, current, new BigDecimal("250"));

        // Fixed deposit deliberately does not claim ordinary BankAccount substitutability.
        FixedDepositAccount fd = new FixedDepositAccount("F300", new BigDecimal("5000"));
        System.out.println("Fixed deposit balance=" + fd.balance());
    }
}

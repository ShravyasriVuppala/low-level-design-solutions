package splitwise;

import java.math.*;
import java.util.*;

record User(String id, String name) {}
record Split(String userId, BigDecimal amount) {}
record Expense(String id, String groupId, String payerId,
               BigDecimal total, List<Split> splits) {}

interface SplitStrategy {
    List<Split> createSplits(BigDecimal total, List<String> userIds);
}

class EqualSplitStrategy implements SplitStrategy {
    public List<Split> createSplits(BigDecimal total, List<String> userIds) {
        if (userIds.isEmpty()) throw new IllegalArgumentException("No participants");

        BigDecimal share = total.divide(
                BigDecimal.valueOf(userIds.size()), 2, RoundingMode.UNNECESSARY
        );

        return userIds.stream()
                .map(id -> new Split(id, share))
                .toList();
    }
}

class ExactSplitStrategy implements SplitStrategy {
    private final Map<String, BigDecimal> amounts;

    ExactSplitStrategy(Map<String, BigDecimal> amounts) {
        this.amounts = Map.copyOf(amounts);
    }

    public List<Split> createSplits(BigDecimal total, List<String> userIds) {
        return userIds.stream()
                .map(id -> new Split(id, amounts.get(id)))
                .toList();
    }
}

class PercentageSplitStrategy implements SplitStrategy {
    private final Map<String, BigDecimal> percentages;

    PercentageSplitStrategy(Map<String, BigDecimal> percentages) {
        this.percentages = Map.copyOf(percentages);
    }

    public List<Split> createSplits(BigDecimal total, List<String> userIds) {
        return userIds.stream()
                .map(id -> {
                    BigDecimal amount = total
                            .multiply(percentages.get(id))
                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                    return new Split(id, amount);
                })
                .toList();
    }
}

class Group {
    private final String id;
    private final Set<String> members;

    Group(String id, Collection<String> members) {
        this.id = id;
        this.members = new HashSet<>(members);
    }

    boolean hasMember(String userId) { return members.contains(userId); }
}

class BalanceSheet {
    // debts[a][b] means user a owes user b this amount.
    private final Map<String, Map<String, BigDecimal>> debts = new HashMap<>();

    void addDebt(String debtor, String creditor, BigDecimal amount) {
        if (debtor.equals(creditor) || amount.signum() == 0) return;

        BigDecimal reverse = getDebt(creditor, debtor);
        BigDecimal offset = amount.min(reverse);
        setDebt(creditor, debtor, reverse.subtract(offset));
        setDebt(debtor, creditor, getDebt(debtor, creditor).add(amount.subtract(offset)));
    }

    void settle(String debtor, String creditor, BigDecimal amount) {
        BigDecimal current = getDebt(debtor, creditor);
        if (amount.signum() <= 0 || amount.compareTo(current) > 0) {
            throw new IllegalArgumentException("Invalid settlement amount");
        }
        setDebt(debtor, creditor, current.subtract(amount));
    }

    BigDecimal getDebt(String debtor, String creditor) {
        return debts.getOrDefault(debtor, Map.of()).getOrDefault(creditor, BigDecimal.ZERO);
    }

    private void setDebt(String debtor, String creditor, BigDecimal amount) {
        debts.computeIfAbsent(debtor, ignored -> new HashMap<>()).put(creditor, amount);
    }
}

class ExpenseService {
    private final Map<String, User> users = new HashMap<>();
    private final Map<String, Group> groups = new HashMap<>();
    private final BalanceSheet balances = new BalanceSheet();

    void addUser(User user) { users.put(user.id(), user); }

    void addGroup(String groupId, Collection<String> memberIds) {
        memberIds.forEach(this::requireUser);
        groups.put(groupId, new Group(groupId, memberIds));
    }

    Expense addExpense(String groupId, String payerId, BigDecimal total,
                       List<String> participantIds, SplitStrategy strategy) {
        Group group = requireGroup(groupId);
        requireMember(group, payerId);
        if (total.signum() <= 0) throw new IllegalArgumentException("Total must be positive");

        participantIds.forEach(id -> requireMember(group, id));
        List<Split> splits = strategy.createSplits(total, participantIds);
        validateSplits(total, splits, participantIds);

        for (Split split : splits) {
            balances.addDebt(split.userId(), payerId, split.amount());
        }

        return new Expense(UUID.randomUUID().toString(), groupId, payerId, total, splits);
    }

    void settle(String debtorId, String creditorId, BigDecimal amount) {
        balances.settle(debtorId, creditorId, amount);
    }

    BigDecimal getDebt(String debtorId, String creditorId) {
        return balances.getDebt(debtorId, creditorId);
    }

    private void validateSplits(BigDecimal total, List<Split> splits, List<String> participantIds) {
        if (splits.size() != participantIds.size()) {
            throw new IllegalArgumentException("One split is required per participant");
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (Split split : splits) {
            if (split.amount().signum() < 0) throw new IllegalArgumentException("Split cannot be negative");
            sum = sum.add(split.amount());
        }
        if (sum.compareTo(total) != 0) throw new IllegalArgumentException("Splits must equal total");
    }

    private void requireUser(String userId) {
        if (!users.containsKey(userId)) throw new IllegalArgumentException("Unknown user");
    }

    private Group requireGroup(String groupId) {
        Group group = groups.get(groupId);
        if (group == null) throw new IllegalArgumentException("Unknown group");
        return group;
    }

    private void requireMember(Group group, String userId) {
        requireUser(userId);
        if (!group.hasMember(userId)) throw new IllegalArgumentException("User is not in group");
    }
}
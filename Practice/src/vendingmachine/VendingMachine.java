package vendingmachine;

/*
        Requirements
        Browse products and select one.
        Accept supported coins or notes.
        Dispense an in-stock product after sufficient payment.
        Return exact change or cancel and refund.
        Handle out-of-stock items, invalid payment, and machine maintenance.
        Support multiple machines safely through per-machine transaction locking.
 */

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

enum MachineState { IDLE, COLLECTING_PAYMENT, DISPENSING, OUT_OF_SERVICE }

enum SlotStatus { AVAILABLE, OUT_OF_STOCK, OUT_OF_SERVICE }

class Product {
    String id;
    String name;
    int priceCents;
}

class Slot {
    String id;
    Product product;
    int quantity;
    SlotStatus status;

    boolean canDispense() {
        return status == SlotStatus.AVAILABLE && quantity > 0;
    }

    void dispenseOne() {
        if (!canDispense()) throw new IllegalStateException("Item unavailable");
        quantity--;
        if (quantity == 0) status = SlotStatus.OUT_OF_STOCK;
    }
}

class Transaction {
    String id;
    Slot selectedSlot;
    int insertedCents;

    Transaction(String id, Slot selectedSlot) {
        this.id = id;
        this.selectedSlot = selectedSlot;
    }
}

class VendingMachine {
    private final Map<String, Slot> slots = new HashMap<>();
    private MachineState state = MachineState.IDLE;
    private Transaction transaction;

    synchronized void selectProduct(String slotId) {
        ensureState(MachineState.IDLE);
        Slot slot = slots.get(slotId);
        if (slot == null || !slot.canDispense()) {
            throw new IllegalStateException("Product unavailable");
        }
        transaction = new Transaction(UUID.randomUUID().toString(), slot);
        state = MachineState.COLLECTING_PAYMENT;
    }

    synchronized void insertMoney(int cents) {
        ensureState(MachineState.COLLECTING_PAYMENT);
        if (cents <= 0) throw new IllegalArgumentException("Invalid payment");
        transaction.insertedCents += cents;
    }

    synchronized PurchaseResult purchase() {
        ensureState(MachineState.COLLECTING_PAYMENT);
        int price = transaction.selectedSlot.product.priceCents;
        if (transaction.insertedCents < price) {
            throw new IllegalStateException("Insufficient payment");
        }

        state = MachineState.DISPENSING;
        int change = transaction.insertedCents - price;
        Slot slot = transaction.selectedSlot;
        slot.dispenseOne();
        Product product = slot.product;
        transaction = null;
        state = MachineState.IDLE;
        return new PurchaseResult(product, change);
    }

    synchronized int cancel() {
        ensureState(MachineState.COLLECTING_PAYMENT);
        int refund = transaction.insertedCents;
        transaction = null;
        state = MachineState.IDLE;
        return refund;
    }

    private void ensureState(MachineState expected) {
        if (state != expected) throw new IllegalStateException("Invalid machine state");
    }
}

record PurchaseResult(Product product, int changeCents) {}
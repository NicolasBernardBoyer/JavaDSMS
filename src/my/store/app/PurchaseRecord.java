package my.store.app;

import java.time.LocalDate;

public class PurchaseRecord {
    private String itemID;
    private LocalDate dateOfPurchase;

    public PurchaseRecord(String itemID, LocalDate dateOfPurchase) {
        this.itemID = itemID;
        this.dateOfPurchase = dateOfPurchase;
    }

    public String getItemID() { return itemID; }
    public LocalDate getDateOfPurchase() { return dateOfPurchase; }

}


import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import java.util.Scanner;

import StoreModule.*;

import com.sun.security.auth.module.KeyStoreLoginModule;
import my.store.app.PurchaseRecord;
import org.omg.PortableServer.POA;

public class StoreImpl extends StoreModule.StorePOA {
    private POA poa;

    private static final Map<String, Integer> PORT_MAP = new HashMap<>();
    static {
        PORT_MAP.put("QC", 6000);
        PORT_MAP.put("ON", 6001);
        PORT_MAP.put("BC", 6002);
    }

    private DatagramSocket udpSocket = null;
    private volatile boolean udpRunning = true;

    private HashMap<String, Item> storage = new HashMap<>();
    private HashMap<String, Double> budgets = new HashMap<>();
    private HashMap<String, List<PurchaseRecord>> purchases = new HashMap<>();
    private HashMap<String, Queue<String>> waitList = new HashMap<>();
    private List<String> restrictedCustomersQC = new ArrayList<>();
    private List<String> restrictedCustomersON = new ArrayList<>();
    private List<String> restrictedCustomersBC = new ArrayList<>();

    FileHandler fh = null;

    String storePrefix = "QC";

    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("ddMMyyyy");

    private static final Logger logger = Logger.getLogger(StoreImpl.class.getName());

    public StoreImpl() {
        // create some sample items and add them to the store
        super();
        storage = new HashMap<String, Item>();

        System.out.println("Constructed with sample items");
    }

    public void setPOA(POA poa) {
        this.poa = poa;
    }

    @Override
    public void log(String contentToLog) {

        try {
            fh = new FileHandler(storePrefix + "ServerLogs.txt", true);
            logger.addHandler(fh);

            SimpleFormatter formatter = new SimpleFormatter();
            fh.setFormatter(formatter);

            logger.info(contentToLog);
        } catch (IOException e) {
            logger.severe("Error setting up FileHandler: " + e.getMessage());
        } finally {
            if (fh != null) {
                fh.close();
            }
        }
    }

    public void setPrefix(String prefix) {
        storePrefix = prefix;
    }

    public boolean checkIfInStock(String itemID) {
        if (storage.containsKey(itemID)) {
            if (storage.get(itemID).GetQuantity() > 0){
                return true;
            } else {
                return false;
            }
        } else {
            List<String> otherStoreStock = queryOtherStoresForItem(itemID, 500);
            return !otherStoreStock.isEmpty();
        }
    }

    @Override
    public synchronized String addToWaitList(String customerID, String itemID) {
        if (waitList.containsKey(itemID)) {
            log("Customer " + customerID + " has been added to the waitlist for item " + itemID);
            waitList.get(itemID).add(customerID);
        } else {
            log("A waitlist was created for item " + itemID);
            log("Customer " + customerID + " has been added to the waitlist for item " + itemID);
            Queue<String> newQueue = new LinkedList<>();
            waitList.put(itemID, newQueue);
            waitList.get(itemID).add(customerID);
        }
        return "Customer " + customerID + " has been added to the waitlist for item " + itemID;
    }

    @Override
    public void setCustomerBudget(String customerID, double amount) {
        budgets.put(customerID, amount);
        log("Customer " + customerID + "'s budget has been set to " + amount);
    }

    @Override
    public void subtractFromBalance(String customerID, double amount) {
        Double current = budgets.get(customerID);
        if (current == null) {
            System.out.println("No budget set for customer " + customerID);
            log("No budget set for customer " + customerID);
            return;
        }
        double newTotal = current - amount;
        budgets.put(customerID, newTotal);
        log("Customer " + customerID + " new budget is " + newTotal);
    }

    public void addPurchase(String customerID, String itemID, LocalDate date) {
        purchases.computeIfAbsent(customerID, k -> new ArrayList<>()).add(new PurchaseRecord(itemID, date));
    }

    public void addToStorage(String itemID, int quantity) {
        if (storage.containsKey(itemID)) {
            storage.get(itemID).Add(1);
        } else {
            System.out.println("This item isn't sold at this store.");
            log(itemID + " was attempted to be placed in storage but this item isn't sold at this store.");
        }
    }

    @Override
    public synchronized void addItem(String managerID, String itemID, String itemName, int quantity, double price) {
        System.out.println("Attempting to add item to store...");
        log(managerID + " attempted to add item " + itemName + " " + itemID + " in quantity "
                + quantity + " at price " + price);
        // always check if the id corresponds to this store's prefix
        if (storage.get(itemID) != null) {
            //Add item when there is already some of it in storage.
            int result = storage.get(itemID).GetQuantity() + quantity;
            storage.get(itemID).SetQuantity(result);
            log("Added " + quantity + " " + itemName + " to the store.");
        } else {
            //Add item if said item is not already in storage.
            storage.put(itemID, new Item(itemName, quantity, price, null));
            if (waitList.get(itemID) != null) {
                log("Added " + quantity + " " + itemName + " to the store. Waitlist will be notified of" +
                        " restock.");
                for (int i = 0; i < quantity; i++) {
                    //get the customer first in line for the item
                    if (!waitList.get(itemID).isEmpty()) {
                        String customerID = waitList.get(itemID).poll();
                        log("Customer " + customerID + " will get to purchase the item " + itemID
                                + " from the waitlist");
                        LocalDateTime currentDateTime = LocalDateTime.now();
                        purchaseItem(customerID, itemID, currentDateTime.format(formatter));
                    }
                }
            } else {
                log("Added " + quantity + " " + itemName + " to the store. There is no current waitlist for" +
                        " this item.");
            }
        }

        System.out.println("Added " + quantity + " " + itemName + " to the store.");
    }

    @Override
    public synchronized void removeItem(String managerID, String itemID, int quantity) {
    System.out.println("Attempting to remove item " + itemID + " to store...");
    log(managerID + " is attempting to remove item " + itemID + " to store in quantity " + quantity);
        // change quantity and notify user how many are left
        if (quantity <= storage.get(itemID).GetQuantity()) {
            int result = storage.get(itemID).GetQuantity() - quantity;
            storage.get(itemID).SetQuantity(result);
            System.out.println("Removed Item from the store. There are " + result + " left.");
        // display an error if there aren't enough to remove
        } else {
            System.out.println("Invalid amount removed. There aren't enough to remove.");
        }
    }

    @Override
    public synchronized void listItemAvailability(String managerID) {
        System.out.println("Listing item availability for this store...");
        log(managerID + " requested to see item availability.");
        // go through each key in storage and list out the items there
        for (String i : storage.keySet()){
            System.out.println("Item " + i + "\nname: " + storage.get(i).GetName() +
                    "\nquantity: " + storage.get(i).GetQuantity() + "\nprice: " + storage.get(i).GetPrice());
            log("Item " + i + "\nname: " + storage.get(i).GetName() +
                    "\nquantity: " + storage.get(i).GetQuantity() + "\nprice: " + storage.get(i).GetPrice());
        }
    }

    @Override
    public synchronized String purchaseItem(String customerID, String itemID, String dateOfPurchase) {
        System.out.println("Attempting to purchase item " + itemID + "...");
        log(customerID + " is trying to purchase " + itemID + " at date " + dateOfPurchase);
        // notify user if incorrect itemID
        if (storage.get(itemID) == null) {
            System.out.println("This itemID doesn't exist in our database. Please try again.");
            log("This itemID doesn't exist in our database. Please try again.");
        }
        // if item quantity is more than 0 then there are some available for purchase
        else if (storage.get(itemID).GetQuantity() > 0){
            if (budgets.get(customerID) >= storage.get(itemID).price) {
                storage.get(itemID).SetQuantity(storage.get(itemID).GetQuantity() - 1);

                LocalDate dateFormatted = LocalDate.parse(dateOfPurchase, formatter);

                addPurchase(customerID, itemID, dateFormatted);

                subtractFromBalance(customerID, storage.get(itemID).price);

                System.out.println("Item purchased. There are now " + storage.get(itemID).GetQuantity() + " left.");
                log("Item purchased. There are now " + storage.get(itemID).GetQuantity() + " left.");
                return "Item purchase locally for $" + storage.get(itemID).price;
            } else {
                System.out.println("You do not possess enough budget to make this purchase.");
                log("The customer " + customerID + " does not possess the funds to make this purchase.");
                return "Insufficient funds.";
            }
        // notify user if there is no more of this item left
        }

        System.out.println("Item was not found in our inventory. Checking other stores...");
        List<String> remoteResults = queryOtherStoresForItem(itemID, 500);

        if (!remoteResults.isEmpty()) {
            if (budgets.get(customerID) >= storage.get(itemID).price) {
                String firstResult = remoteResults.get(0);
                String otherStore = firstResult.substring(1, 3);

                boolean success = purchaseFromOtherStore(otherStore, customerID, itemID, dateOfPurchase, 500);

                if (success) {
                    System.out.println("Successfully purchased from " + otherStore + " store.");
                    log("Successfully purchased " + itemID + " for " + customerID + " from " + otherStore +
                            " store.");

                    subtractFromBalance(customerID, storage.get(itemID).price);
                    return "Item purchased from " + otherStore + " store.";
                }
            } else {
                System.out.println("You do not possess enough budget to make this purchase.");
                log("The customer " + customerID + " does not possess the funds to make this purchase.");
                return "Insufficient funds.";
            }
        }

        System.out.println("Unable to purchase this item from other stores.");
        log("There are no more items " + itemID + " purchasable for this customer.");

        return "Item not available in any store.";
    }

    @Override
    public synchronized void findItem(String customerID, String itemName) {
        System.out.println("Attempting to find item " + itemName + "...");
        log("Customer" + customerID + " is attempting to find item " + itemName);
        // check the store to see if they have this item
        for (Map.Entry<String, Item> entry : storage.entrySet()) {
            if (entry.getValue().GetName().equals(itemName)) {
                System.out.println("Item " + entry.getKey() +
                        "\nquantity: " + entry.getValue().GetQuantity() + "\nprice: " + entry.getValue().GetPrice());
                log("Item " + entry.getKey() +
                        "\nquantity: " + entry.getValue().GetQuantity() + "\nprice: " + entry.getValue().GetPrice());
                return;
            }
        }
        System.out.println("Item was not found in our inventory. Checking other stores...");
        List<String> remoteResults = queryOtherStoresForItem(itemName, 500);
        if (!remoteResults.isEmpty()) {
            for (String r : remoteResults) {
                System.out.println("Remote: " + r);
                log("Remote result: " + r);
            }
        } else {
            System.out.println("Item was not found in other stores either.");
            log("The specified item was not found in the store's inventory or in other stores.");
        }

        log("The specified item was not found in the store's inventory. Please try again.");
    }

    @Override
    public synchronized void returnItem(String customerID, String itemID, String dateOfReturn) {
        System.out.println("Attempting to return item " + itemID + "...");
        log("Customer " + customerID + " is trying to return item " + itemID + " at date " + dateOfReturn);
        // parse the date and get the list of purchases
        LocalDate parsedDate = LocalDate.parse(dateOfReturn, formatter);
        List<PurchaseRecord> customerPurchases = purchases.get(customerID);

        // if this customer hasnt made any purchases let them know
        if (customerPurchases == null || customerPurchases.isEmpty()) {
            System.out.println("Return failed: No purchases found for this customer.");
            log("Return failed: No purchases were found for customer " + customerID);
            return;
        }

        for (PurchaseRecord record : customerPurchases) {
            // if item IDs match, check difference between days, add to storage and remove from record if <= 30
            if (record.getItemID().equals(itemID)){
                long daysBetween = ChronoUnit.DAYS.between(record.getDateOfPurchase(), parsedDate);

                if (daysBetween <= 30) {
                    addToStorage(itemID, 1);
                    customerPurchases.remove(record);
                    System.out.println("Your item " + record.getItemID() + " has been returned from customer "
                    + customerID + ".");
                } else {
                    System.out.println("Return failed: The 30 day return period has expired.");
                    log("Return failed: The 30 day return period for this item has expired.");
                }
            }
        }

        System.out.println("This item doesn't exist in your purchase history. Please try again.");
        log("This item doesn't exist in the specified customer's purchase history. Please try again.");
    }

    @Override
    public synchronized String exchangeItem(String customerID, String newItemID, String oldItemID) {
        log("Customer " + customerID + " is attempting to exchange item " + oldItemID + " for item " + newItemID);
        List<PurchaseRecord> customerPurchases = purchases.get(customerID);

        String otherStore = newItemID.substring(0, 2);

        for (PurchaseRecord record : customerPurchases) {
            if (record.getItemID().equalsIgnoreCase(oldItemID) ) {
                LocalDate currentDate = LocalDate.now();
                long daysBetween = ChronoUnit.DAYS.between(record.getDateOfPurchase(), currentDate);

                if (daysBetween <= 30) {
                    boolean success = purchaseFromOtherStore(otherStore, customerID, newItemID, currentDate.format(formatter), 500);

                    if (success) {
                        System.out.println("Successfully exchanged from " + otherStore + " store.");
                        log("Successfully exchanged " + oldItemID + " for " + newItemID+ " for customer " + customerID + " from " + otherStore +
                                " store.");

                        subtractFromBalance(customerID, storage.get(newItemID).price);
                        returnItem(customerID, oldItemID, currentDate.format(formatter));

                        return "Item exchanged from " + otherStore + " store.";
                    }
                } else {
                    log("Exchange failed: The 30 day return period for this item has expired.");
                    return "The return date has passed for this item.";
                }
            }
        }
        log("The item was not present in the purchase records.");
        return "This item is not in our purchase records, please try again.";
    }

    // Gets purchases in CORBA form (need to recreate the list using StoreModule.PurchaseRecord[]
    @Override
    public synchronized StoreModule.PurchaseRecord[] getPurchases(String customerID) {
        List<PurchaseRecord> list = purchases.get(customerID);
        if (list == null || list.isEmpty()) {
            return new StoreModule.PurchaseRecord[0];
        }

        StoreModule.PurchaseRecord[] out = new StoreModule.PurchaseRecord[list.size()];
        for (int i = 0; i < list.size(); i++) {
            PurchaseRecord pr = list.get(i);
            StoreModule.PurchaseRecord idlPr = new StoreModule.PurchaseRecord();

            idlPr.itemID = pr.getItemID();
            idlPr.dateOfPurchase = pr.getDateOfPurchase().format(formatter);
            out[i] = idlPr;
        }
        return out;
    }

    public void startUdpListener() {
        new Thread(() -> {
            try {
                int myPort = PORT_MAP.getOrDefault(storePrefix, 6000);
                udpSocket = new DatagramSocket(myPort, InetAddress.getByName("0.0.0.0"));
                byte[] buf = new byte[1024];
                System.out.println("[UDP] Listening on port " + myPort + " for inter-store messages.");
                while (udpRunning) {
                    DatagramPacket packet = new DatagramPacket(buf, buf.length);
                    try {
                        udpSocket.receive(packet);
                        String msg = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
                        handleUdpMessage(msg, packet.getAddress(), packet.getPort());
                    } catch (SocketException se) {
                        if (!udpRunning) break;
                        se.printStackTrace();
                    } catch (IOException ioe) {
                        ioe.printStackTrace();
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                if (udpSocket != null && !udpSocket.isClosed()) udpSocket.close();
            }
        }, "UDP-Listener-" + storePrefix).start();
    }

    private void handleUdpMessage(String msg, InetAddress address, int port) {
        String[] parts = msg.split("\\|");
        if (parts.length == 0) return;

        String cmd = parts[0];

        switch (cmd.toUpperCase()) {
            case "FIND": {
                if (parts.length < 4) return;
                String requestId = parts[1];
                String itemName = parts[2];
                int replyPort;
                try {
                    replyPort = Integer.parseInt(parts[3]);
                } catch (NumberFormatException nfe) {
                    return;
                }

                synchronized (this) {
                    for (Map.Entry<String, Item> entry : storage.entrySet()) {
                        Item it = entry.getValue();
                        if (it.GetName().equalsIgnoreCase(itemName)) {
                            String itemId = entry.getKey();
                            int qty = it.GetQuantity();
                            double price = it.GetPrice();
                            String reply = String.join("|", "FOUND", requestId, storePrefix, itemId,
                                    String.valueOf(qty), String.valueOf(price));
                            sendUdpMessage(reply, address, replyPort);
                            log("[UDP] Reply FOUND for " + itemName + " to " + address + " " +replyPort);
                            return;
                        }
                    }
                }
                break;
            }
            case "CHECK": {
                // Format being CHECK|<requestID>|<itemID>|<replyPort>
                if (parts.length < 4) return;
                String requestId = parts[1];
                String itemId = parts[2];
                int replyPort;
                try {
                    replyPort = Integer.parseInt(parts[3]);
                } catch (NumberFormatException e) {
                    return;
                }

                synchronized (this) {
                    Item it = storage.get(itemId);
                    if (it != null) {
                        int qty = it.GetQuantity();
                        double price = it.GetPrice();
                        String reply = String.join("|", "FOUND_ID",requestId,storePrefix,
                                itemId,String.valueOf(qty),
                                String.valueOf(price));
                        sendUdpMessage(reply,address,replyPort);
                        log("[UDP] Replied FOUND_ID for " + itemId + " to " + address + " " + replyPort);
                    }
                }
                break;
            }
            case "PURCHASE": {
                String customerID = parts[1];
                String itemID = parts[2];
                String dateOfPurchase = parts[3];
                int replyPort = Integer.parseInt(parts[4]);

                boolean success = handlePurchaseRequest(customerID, itemID, dateOfPurchase);

                String response = success ? "PURCHASE_RESULT|SUCCESS|" + itemID : "PURCHASE_RESULT|FAIL|" + itemID;

                sendUdpMessage(response, address, replyPort);
            }
        }
    }

    private void sendUdpMessage(String message, InetAddress addr, int port) {
        try (DatagramSocket s = new DatagramSocket()) {
            byte[] out = message.getBytes(StandardCharsets.UTF_8);
            DatagramPacket p = new DatagramPacket(out, out.length, addr, port);
            s.send(p);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private boolean handlePurchaseRequest(String customerID, String itemID, String dateOfPurchase) {
        synchronized (this) {
            Item item = storage.get(itemID);
            if (item != null && item.GetQuantity() > 0) {
                item.SetQuantity(storage.get(itemID).GetQuantity() - 1);
                addPurchase(customerID, itemID, LocalDate.parse(dateOfPurchase, formatter));
                return true;
            }
        }
        return false;
    }

    private List<String> queryOtherStoresForItem(String itemID, int timeoutMillis) {
        List<String> results = new ArrayList<>();
        try {
            String requestID = UUID.randomUUID().toString();
            // create a socket
            try (DatagramSocket recvSocket = new DatagramSocket(0)){
                recvSocket.setSoTimeout(timeoutMillis);
                int replyPort = recvSocket.getLocalPort();

                String req = String.join("|", "CHECK", requestID, itemID, String.valueOf(replyPort));

                for (Map.Entry<String, Integer> e : PORT_MAP.entrySet()){
                    String otherPrefix = e.getKey();
                    int otherPort = e.getValue();
                    if (otherPrefix.equals(this.storePrefix)) continue;
                    InetAddress addr = InetAddress.getByName("127.0.0.1");
                    sendUdpMessage(req, addr, otherPort);
                }

                long end = System.currentTimeMillis() + timeoutMillis;
                byte[] buffer = new byte[1024];
                while(System.currentTimeMillis() < end) {
                    DatagramPacket p = new DatagramPacket(buffer, buffer.length);
                    try {
                        recvSocket.receive(p);
                        String reply = new String(p.getData(), 0, p.getLength(), StandardCharsets.UTF_8);

                        String[] parts = reply.split("\\|");
                        if (parts.length >= 6 && "FOUND_ID".equalsIgnoreCase(parts[0]) && parts[1].equals(requestID)){
                            String fromStore = parts[2];
                            String item = parts[3];
                            String qty = parts[4];
                            String price = parts[5];
                            results.add(String.format("[%s] %s (qty=%s, price=%s)", fromStore, item, qty, price));
                        }
                    } catch (SocketTimeoutException ste) {
                        break;
                    } catch (IOException ioe){
                        ioe.printStackTrace();
                        break;
                    }
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return results;
    }

    private boolean purchaseFromOtherStore(String targetStore, String customerID, String itemID, String dateOfPurchase, int timeoutMillis) {
        List<String> restrictedStore = new ArrayList<>();
        switch (targetStore) {
            case "QC":
                restrictedStore = restrictedCustomersQC;
                break;
            case "ON":
                restrictedStore = restrictedCustomersON;
                break;
            case "BC":
                restrictedStore = restrictedCustomersBC;
                break;
        }
        for (String customer : restrictedStore) {
            if (customer.equalsIgnoreCase(customerID)){
                System.out.println("Customer " + customerID + " cannot purchase any more items from this store.");
                return false;
            }
        }
        try (DatagramSocket socket = new DatagramSocket()) {
            String req = String.join("|", "PURCHASE", customerID, itemID, dateOfPurchase, String.valueOf(socket.getLocalPort()));
            InetAddress addr = InetAddress.getByName("127.0.0.1");
            int targetPort = PORT_MAP.get(targetStore);

            sendUdpMessage(req, addr, targetPort);

            socket.setSoTimeout(timeoutMillis);
            byte[] buf = new byte[1024];
            DatagramPacket reply = new DatagramPacket(buf, buf.length);
            socket.receive(reply);

            String response = new String(reply.getData(), 0, reply.getLength(), StandardCharsets.UTF_8);
            String[] parts = response.split("\\|");

            if (parts.length >= 3 && "PURCHASE_RESULT".equalsIgnoreCase(parts[0]) && "SUCCESS".equalsIgnoreCase(parts[1])) {
                restrictedStore.add(customerID);
                return true;
            } else {
                System.out.println("Remote purchase failed: " + response);
            }
        } catch (SocketTimeoutException ste) {
            System.out.println("Timed out waiting for remote purchase reply.");
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

}

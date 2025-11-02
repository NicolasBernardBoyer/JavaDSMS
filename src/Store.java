import java.rmi.*;

public interface Store extends Remote {
    public void setPrefix(String prefix) throws RemoteException;
    public void addToWaitList(String customerID, String itemID) throws RemoteException;
    public boolean checkIfInStock(String itemID) throws java.rmi.RemoteException;
    public void setCustomerBudget(String customerID, double amount) throws java.rmi.RemoteException;
    public void subtractFromBalance(String customerID, double amount) throws java.rmi.RemoteException;
    public void log(String contentToLog) throws java.rmi.RemoteException;

    public void addItem(String managerID, String itemID, String itemName, int quantity, double price) throws java.rmi.RemoteException;
    public void removeItem(String managerID, String itemID, int quantity) throws java.rmi.RemoteException;
    public void listItemAvailability(String managerID) throws java.rmi.RemoteException;

    public void purchaseItem(String customerID, String itemID, String dateOfPurchase) throws java.rmi.RemoteException;
    public void findItem(String customerID, String itemName) throws java.rmi.RemoteException;
    public void returnItem(String customerID, String itemID, String dateOfReturn) throws java.rmi.RemoteException;
}

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Scanner;

import static java.lang.System.exit;

public class Client {
    public static void main(String[] args) {
        try {
            Scanner sc = new Scanner(System.in);

            String storePrefix = "";
            String userPrefix = "";
            String idNum = "";
            String id = "";
            double accountBudget = 0;

            // NEW CODE to initialize the CORBA orb
            org.omg.CORBA.ORB orb = org.omg.CORBA.ORB.init(args, null);

            org.omg.CORBA.Object nameServiceObj = orb.resolve_initial_references("NameService");
            org.omg.CosNaming.NamingContextExt nameService = org.omg.CosNaming.NamingContextExtHelper.narrow(nameServiceObj);

            StoreModule.Store store = null;

            System.out.println("Please enter your 7 digit number associated with your ID: ");

            boolean idValid = false;

            while (!idValid) {
                id = sc.nextLine().trim();

                if (!(id.startsWith("QC") || id.startsWith("ON") ||
                        id.startsWith("BC"))) {
                    System.out.println("Your store prefix is invalid. Please try again.");
                    continue;
                } else {
                    storePrefix = id.substring(0,2);

                    store = StoreModule.StoreHelper.narrow(nameService.resolve_str(storePrefix + "Store"));
                }

                if (!(id.charAt(2) == 'U' || id.charAt(2) == 'M')) {
                    System.out.println("Your role prefix is invalid. Please try again.");
                    continue;
                } else {
                    userPrefix = String.valueOf(id.charAt(2));
                }

                idNum = id.substring(3);
                try {
                    Integer.parseInt(idNum);
                } catch (NumberFormatException e) {
                    System.out.println("Your customerID number is invalid. Please try again.");
                    continue;
                }

                if (idNum.length() != 4){
                    System.out.println("Your customerID number is invalid. Please try again.");
                    continue;
                }

                idValid = true;
            }

            System.out.println("Connected to the " + storePrefix + " Store Server\n");
            System.out.println("ID " + id);

            if (store == null) {
                System.out.println("Store is null");
                exit(0);
            }

            if (userPrefix.equals("U")) {
                store.setCustomerBudget(id, 1000.0);
            }

            boolean exit = false;

            // menu-driven interaction loop
            while (!exit) {
                if (userPrefix.equals("U")) {
                    System.out.println("Choose action to perform:");
                    System.out.println("1) Purchase Item");
                    System.out.println("2) Find Item");
                    System.out.println("3) Return Item");
                    System.out.println("4) Exit");
                    System.out.print("Enter choice: ");
                    String choice = sc.nextLine().trim();

                    switch (choice) {
                        case "1": // Purchase an item
                            System.out.print("Enter the id of the item you would like to purchase:");
                            String itemID = sc.nextLine().trim();

                            System.out.println("Enter the date of purchase (ddMMyyyy)");
                            String purchaseDate = sc.nextLine().trim();

                            String result = store.purchaseItem(id, itemID, purchaseDate);
                            System.out.println(result);

                            if (result.contains("not available")) {
                                System.out.print("Would you like to be added to the waitlist? (y/n): ");
                                if (sc.nextLine().trim().equalsIgnoreCase("y")) {
                                    String waitlistResult = store.addToWaitList(id, itemID);
                                    System.out.println(waitlistResult);
                                } else {
                                    System.out.println("You were not added to the waitlist.");
                                }
                            }
                            break;

                        case "2": // Find an item
                            System.out.print("Enter the name of the item you would like to look for:");
                            String findItem = sc.nextLine().trim();

                            store.findItem(id, findItem);
                            break;

                        case "3": // Return an item
                            System.out.print("Enter the id of the item you would like to return:");
                            String returnItemID = sc.nextLine().trim();

                            System.out.println("Enter the date of return (ddMMyyyy)");
                            String returnDate = sc.nextLine().trim();

                            store.returnItem(id, returnItemID, returnDate);
                            break;

                        case "4": // exit client
                            exit = true;
                            break;

                        default:
                            System.out.println("Invalid. Try again.");
                    }
                } else if (userPrefix.equals("M")) {
                    System.out.println("Choose action to perform:");
                    System.out.println("1) Add Item");
                    System.out.println("2) Remove Item");
                    System.out.println("3) List Item Availability");
                    System.out.println("4) Exit");
                    System.out.print("Enter choice: ");
                    String choice = sc.nextLine().trim();

                    //TODO finish implementation here
                    switch (choice) {
                        case "1": // Add an item
                            System.out.print("Enter the id of the item you would like to add:");
                            String itemID = "";

                            boolean itemIDCorrect = false;
                            while (!itemIDCorrect) {
                                itemID = sc.nextLine().trim();

                                if (!itemID.startsWith(storePrefix)) {
                                    System.out.println("Your item's store prefix is invalid. Please try again.");
                                    continue;
                                }

                                String itemIDNum = itemID.substring(2);
                                System.out.println(itemIDNum);
                                try {
                                    Integer.parseInt(itemIDNum);
                                } catch (NumberFormatException e) {
                                    System.out.println("Your itemID number is invalid. The end of the id is not " +
                                            "an integer number. Please try again.");
                                    continue;
                                }

                                if (itemIDNum.length() != 4){
                                    System.out.println("Your itemID number is invalid. Wrong length. Please try again.");
                                    continue;
                                }

                                itemIDCorrect = true;
                            }

                            System.out.print("Enter the name of the item you would like to add:");
                            String itemName = sc.nextLine().trim();
                            System.out.print("Enter the quantity of the item you would like to add (Integer):");

                            int itemQuantity = sc.nextInt();

                            System.out.print("Enter the price of the item you would like to add:");

                            double itemPrice = sc.nextDouble();
                            sc.nextLine();

                            store.addItem(id, itemID, itemName, itemQuantity, itemPrice);

                            break;

                        case "2": // Remove an item
                            System.out.print("Enter the id of the item you would like to remove:");
                            String itemIDCase2 = sc.nextLine().trim();
                            System.out.print("Enter quantity of the item you would like remove:");
                            int itemQuantityCase2 = sc.nextInt();
                            sc.nextLine();

                            store.removeItem(id, itemIDCase2, itemQuantityCase2);

                            break;

                        case "3": // List item availability
                            store.listItemAvailability(id);
                            break;

                        case "4": // exit client
                            exit = true;
                            break;

                        default:
                            System.out.println("Invalid. Try again.");
                }
            }
            System.out.println();
        }
            sc.close();
            System.out.println("Client exiting.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
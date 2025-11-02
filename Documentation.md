**DSMS SYSTEM DOCUMENTATION - NICOLAS BOYER 40263939 - SOEN 423 DISTRIBUTED SYSTEMS**

**SYSTEM FUNCTIONALITY UML EXAMPLE**

![img.png](img.png)

**DATA STRUCTURES USED**

**THIS IS THE SAME AS BEFORE**

Hashmaps were used in the store (server) implementation to store various amounts of information. The keys of these
hashmaps are either customer or item IDs.

For storage, which keeps track of the items in stock at the store, a hashmap of a string and an object of type Item is
used. Item contains the item's name, quantity and price. This hashmap was useful as it allows the server to access
information on any item based on its ID in a really simple and efficient manner.
The budgets hashmap holds the id of each customer as the key and a double being that customer's balance. This allows
the server to quickly check and save the current customer's balance.
The purchases hashmap was used to keep a list of each purchase for each customer that could be accessed by their id.
This would be used to find the purchase that a customer made when they attempt to return an item. The server would go
through the purchase record until they found the particular item purchased and process the return if the expiry date
had not been reached.
The waitlist hashmap used the itemID's as keys and each value was a queue associated being that item's waitlist for
when it wasn't available. 

Hashmaps in general were the best data structure for this type of system given the use of ID's in every aspect of the
system. Everything being identifiable by an ID means that a hashmap can be used to find any particular value at any
time.

**ADDITIONAL HELPER FUNCTIONS**

**OLD HELPER FUNCTIONS**

In addition to the required functions I included some helper functions in the server architecture to perform certain
tasks and keep the codebase organized.

The log(String contentToLog) function was used to log operations performed on the server to a text file. It made the
process cleaner and faster rather than writing the code to format and log everything anytime anything at all needed
to be logged. I used FileHandler and SimpleFormatter for writing to the text file.

The function checkIfInStock(String itemID) was written to check on the customer's side if an item was in stock. Returns
a bool that way the customer can be asked if they want to be put on the waitlist or not.

The function addToWaitList adds the particular customer to the waitlist for a certain item based on their IDs. If the
queue doesn't already exist, it is created first.

The function setCustomerBudget(String customerID, double amount) sets the specified user's budget (it is 1000 by default,
but this could be used for testing lower budgets).

The function subtractFromBalance performs reductions in the user's balance which is called when they make a purchase.

The function addPurchase adds a new Purchase Record to its list when the customer makes a purchase.

The function addToStorage adds a certain item to the storage. This function is only to be used for items that are
already being sold at the store (it can have quantity 0 but if it is not in storage then the system will simply say
it isn't sold at this store.)

**NEW HELPER FUNCTIONS**

getPurchases was added in order to make the conversion from Java language to a format readable by CORBA.

**ADDITIONAL CLASSES**

**OLD**

The two additional classes besides Store, Client and ManagerClient that I used were PurchaseRecord and Item.
Both were used to hold additional information separate from the Store class since these objects needed to be held in
hashMaps and thus needed their own objects.

PurchaseRecord holds the itemID and date of the purchase. The user's ID is not here because it is the key in the
hashMap of purchase records.

Item holds the name, id, quantity, and price of a particular item in the store. It made adding new items to storage
very simple and straightforward.

**NEW**

Moved the Server main method to its own script and class in order to get CORBA running correctly. StoreImpl no longer
contains a main method.

**TEST SCENARIOS**
- Attempt to connect to a server that isn't running with a user
- Attempt to add an item using a Manager
- Attempt to remove an item using a Manager
- Have a user try to purchase an item while it is in stock
- Same, but do it as the item is out of stock
- List an item's availability

**CHALLENGES IN IMPLEMENTING CORBA**

The most difficult part of this part of the assignment was converting the RMI functionality into CORBA. The biggest challenge
that came with this is the modification of how PurchaseRecord worked since it needed to be implemented into the idl
file, which required adding an extra function getPurchases to convert the my.store.app PurchaseRecord into a format that
CORBA could understand.






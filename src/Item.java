import java.time.LocalDate;

public class Item {
    String name;
    int quantity;
    double price;


    public Item(String name, int quantity, double price, LocalDate date) {
        this.name = name;
        this.quantity = quantity;
        this.price = price;
    }

    public String GetName(){
        return name;
    }

    public int GetQuantity(){
        return quantity;
    }

    public double GetPrice(){
        return price;
    }

    public void SetName(String name){
        this.name = name;
    }

    public void SetQuantity(int quantity){
        this.quantity = quantity;
    }

    public void Add(int amount){
        this.quantity += amount;
    }

    public void SetPrice(int price){
        this.price = price;
    }
}

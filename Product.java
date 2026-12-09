/**
 * Represents a single product in the inventory.
 */
public class Product {
    private final int id;
    private String name;
    private double price;
    private int quantity;

    /**
     * Creates a new Product with validated fields.
     *
     * @param id       unique product identifier
     * @param name     product name (must not be blank)
     * @param price    unit price (must be non-negative)
     * @param quantity stock quantity (must be non-negative)
     */
    public Product(int id, String name, double price, int quantity) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Product name cannot be empty.");
        }
        if (Double.isNaN(price) || Double.isInfinite(price) || price < 0) {
            throw new IllegalArgumentException("Price must be a finite non-negative number.");
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative.");
        }
        this.id = id;
        this.name = name.trim();
        this.price = price;
        this.quantity = quantity;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }

    /**
     * Updates the product name.
     *
     * @param name new product name (must not be blank)
     */
    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Product name cannot be empty.");
        }
        this.name = name.trim();
    }

    /**
     * Updates the unit price of this product.
     *
     * @param price new unit price (must be finite and non-negative)
     */
    public void setPrice(double price) {
        if (Double.isNaN(price) || Double.isInfinite(price) || price < 0) {
            throw new IllegalArgumentException("Price must be a finite non-negative number.");
        }
        this.price = price;
    }

    public int getQuantity() {
        return quantity;
    }

    /**
     * Updates the stock quantity for this product.
     *
     * @param quantity new stock quantity (must be non-negative)
     */
    public void setQuantity(int quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative.");
        }
        this.quantity = quantity;
    }

    /**
     * Calculates the total monetary value of this product in stock.
     *
     * @return price multiplied by quantity
     */
    public double getTotalValue() {
        return price * quantity;
    }

    @Override
    public String toString() {
        return String.format(
                "ID: %d | Name: %s | Price: %.2f | Quantity: %d | Total Value: %.2f",
                id, name, price, quantity, getTotalValue()
        );
    }
}

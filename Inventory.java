import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages a collection of products, inventory operations, alerts, and file
 * persistence.
 */
public class Inventory {
    public static final String DEFAULT_COMPANY_NAME = "Khandeshwar Inventory Solutions";
    public static final int DEFAULT_LOW_STOCK_THRESHOLD = 5;

    private final String companyName;
    private final ArrayList<Product> products;

    public Inventory() {
        this(DEFAULT_COMPANY_NAME);
    }

    public Inventory(String companyName) {
        if (companyName == null || companyName.trim().isEmpty()) {
            throw new IllegalArgumentException("Company name cannot be empty.");
        }
        this.companyName = companyName.trim();
        this.products = new ArrayList<>();
    }

    public String getCompanyName() {
        return companyName;
    }

    /**
     * Adds a product if it is non-null and its ID does not already exist.
     *
     * @param p product to add
     * @return true if added; false if null or duplicate ID
     */
    public boolean addProduct(Product p) {
        if (p == null) {
            return false;
        }
        if (findProductById(p.getId()) != null) {
            return false;
        }
        products.add(p);
        return true;
    }

    /**
     * Searches the inventory for a product with the matching ID.
     *
     * @param id product ID to look up
     * @return matching Product, or null if not found
     */
    public Product findProductById(int id) {
        for (Product product : products) {
            if (product.getId() == id) {
                return product;
            }
        }
        return null;
    }

    /**
     * Searches for products whose names contain the query (case-insensitive).
     *
     * @param query text to match against product names
     * @return list of matching products (empty if none or blank query)
     */
    public List<Product> searchByName(String query) {
        List<Product> matches = new ArrayList<>();
        if (query == null || query.trim().isEmpty()) {
            return matches;
        }
        String needle = query.trim().toLowerCase();
        for (Product product : products) {
            if (product.getName().toLowerCase().contains(needle)) {
                matches.add(product);
            }
        }
        return matches;
    }

    /**
     * Adds stock quantity to an existing product without overriding existing stock.
     *
     * @param id            ID of the product to update
     * @param addedQuantity non-negative quantity to add to current stock
     * @return true if the product was found and updated; false otherwise
     */
    public boolean updateStock(int id, int addedQuantity) {
        if (addedQuantity < 0) {
            return false;
        }
        Product product = findProductById(id);
        if (product == null) {
            return false;
        }
        try {
            int updated = Math.addExact(product.getQuantity(), addedQuantity);
            product.setQuantity(updated);
            return true;
        } catch (ArithmeticException e) {
            return false;
        }
    }

    /**
     * Updates the name and price of an existing product atomically.
     *
     * @param id       ID of the product to edit
     * @param newName  new non-blank product name
     * @param newPrice new finite non-negative unit price
     * @return true if found and updated; false if not found or invalid input
     */
    public boolean editProduct(int id, String newName, double newPrice) {
        Product product = findProductById(id);
        if (product == null || newName == null || newName.trim().isEmpty()) {
            return false;
        }
        if (Double.isNaN(newPrice) || Double.isInfinite(newPrice) || newPrice < 0) {
            return false;
        }
        product.setName(newName);
        product.setPrice(newPrice);
        return true;
    }

    /**
     * Adds incoming stock units to an existing product.
     *
     * @param id     ID of the product to restock
     * @param amount positive quantity to add
     * @return true if found and restocked; false otherwise
     */
    public boolean restockProduct(int id, int amount) {
        if (amount <= 0) {
            return false;
        }
        Product product = findProductById(id);
        if (product == null) {
            return false;
        }
        try {
            int updated = Math.addExact(product.getQuantity(), amount);
            product.setQuantity(updated);
            return true;
        } catch (ArithmeticException e) {
            return false;
        }
    }

    /**
     * Deducts sold units from an existing product's stock.
     *
     * @param id     ID of the product sold
     * @param amount positive quantity to deduct (must not exceed current stock)
     * @return true if found and deducted; false otherwise
     */
    public boolean sellProduct(int id, int amount) {
        if (amount <= 0) {
            return false;
        }
        Product product = findProductById(id);
        if (product == null || amount > product.getQuantity()) {
            return false;
        }
        product.setQuantity(product.getQuantity() - amount);
        return true;
    }

    /**
     * Removes a product from the inventory by ID using ArrayList.remove().
     *
     * @param id ID of the product to delete
     * @return true if found and removed; false otherwise
     */
    public boolean deleteProduct(int id) {
        Product product = findProductById(id);
        if (product == null) {
            return false;
        }
        return products.remove(product);
    }

    /**
     * Returns all products with quantity strictly below the given threshold.
     *
     * @param threshold minimum healthy stock level
     * @return list of low-stock products
     */
    public List<Product> getLowStockProducts(int threshold) {
        List<Product> lowStock = new ArrayList<>();
        for (Product product : products) {
            if (product.getQuantity() < threshold) {
                lowStock.add(product);
            }
        }
        return lowStock;
    }

    /**
     * Returns all products with quantity below
     * {@link #DEFAULT_LOW_STOCK_THRESHOLD}.
     *
     * @return list of low-stock products
     */
    public List<Product> getLowStockProducts() {
        return getLowStockProducts(DEFAULT_LOW_STOCK_THRESHOLD);
    }

    /**
     * Calculates the combined value of all products in the inventory.
     *
     * @return sum of each product's total value
     */
    public double calculateTotalValue() {
        double total = 0.0;
        for (Product product : products) {
            total += product.getTotalValue();
        }
        return total;
    }

    /**
     * Prints all products in the inventory, highlighting any low-stock items.
     */
    public void displayAll() {
        if (products.isEmpty()) {
            System.out.println("Inventory is empty. No products to display.");
            return;
        }
        System.out.println("\n--- " + companyName + " Inventory ---");
        for (Product product : products) {
            String lowStockTag = product.getQuantity() < DEFAULT_LOW_STOCK_THRESHOLD ? " [LOW STOCK]" : "";
            System.out.println(product + lowStockTag);
        }
    }

    /**
     * Saves all products to a CSV file.
     *
     * @param filePath destination file path
     * @throws IOException if writing fails
     */
    public void saveToFile(String filePath) throws IOException {
        Path path = Paths.get(filePath);
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            writer.write("id,name,price,quantity");
            writer.newLine();
            for (Product product : products) {
                writer.write(
                        product.getId()
                                + "," + escapeCsv(product.getName())
                                + "," + product.getPrice()
                                + "," + product.getQuantity());
                writer.newLine();
            }
        }
    }

    /**
     * Loads products from a CSV file, replacing current in-memory items.
     * Returns false if the file does not exist yet.
     *
     * @param filePath source CSV file path
     * @return true if the file existed and was loaded; false if file did not exist
     * @throws IOException if reading or parsing fails
     */
    public boolean loadFromFile(String filePath) throws IOException {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            return false;
        }

        ArrayList<Product> loaded = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            boolean firstLine = true;
            while ((line = reader.readLine()) != null) {
                if (firstLine) {
                    firstLine = false;
                    if (line.trim().equalsIgnoreCase("id,name,price,quantity")) {
                        continue;
                    }
                }
                if (line.trim().isEmpty()) {
                    continue;
                }
                List<String> fields = parseCsvLine(line);
                if (fields.size() != 4) {
                    throw new IOException("Malformed inventory record: " + line);
                }
                try {
                    int id = Integer.parseInt(fields.get(0).trim());
                    String name = fields.get(1);
                    double price = Double.parseDouble(fields.get(2).trim());
                    int quantity = Integer.parseInt(fields.get(3).trim());
                    Product product = new Product(id, name, price, quantity);
                    for (Product existing : loaded) {
                        if (existing.getId() == id) {
                            throw new IOException("Duplicate product ID in file: " + id);
                        }
                    }
                    loaded.add(product);
                } catch (IllegalArgumentException e) {
                    throw new IOException("Invalid product data in file: " + line, e);
                }
            }
        }

        products.clear();
        products.addAll(loaded);
        return true;
    }

    public boolean isEmpty() {
        return products.isEmpty();
    }

    public int size() {
        return products.size();
    }

    private static String escapeCsv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static List<String> parseCsvLine(String line) throws IOException {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(ch);
                }
            } else {
                if (ch == '"') {
                    inQuotes = true;
                } else if (ch == ',') {
                    fields.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(ch);
                }
            }
        }
        if (inQuotes) {
            throw new IOException("Unterminated quoted field in CSV line: " + line);
        }
        fields.add(current.toString());
        return fields;
    }
}

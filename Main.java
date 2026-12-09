import java.io.IOException;
import java.util.List;
import java.util.Scanner;

/**
 * Console entry point for the Inventory Management System.
 */
public class Main {
    private static final String DEFAULT_DATA_FILE = "inventory.csv";

    public static void main(String[] args) {
        String dataFile = args.length > 0 ? args[0] : DEFAULT_DATA_FILE;
        Scanner scanner = new Scanner(System.in);
        Inventory inventory = new Inventory();

        loadInitialInventory(inventory, dataFile);

        while (true) {
            printMenu();
            Integer choice = readInt(scanner, "Enter choice: ");
            if (choice == null) {
                saveQuietly(inventory, dataFile);
                System.out.println("\nInput closed. Exiting.");
                break;
            }

            switch (choice) {
                case 1:
                    handleAddProduct(scanner, inventory, dataFile);
                    break;
                case 2:
                    handleUpdateStock(scanner, inventory, dataFile);
                    break;
                case 3:
                    inventory.displayAll();
                    break;
                case 4:
                    handleCalculateTotalValue(inventory);
                    break;
                case 5:
                    handleDeleteProduct(scanner, inventory, dataFile);
                    break;
                case 6:
                    handleSearchByName(scanner, inventory);
                    break;
                case 7:
                    handleLowStockAlerts(inventory);
                    break;
                case 8:
                    handleManualSave(inventory, dataFile);
                    break;
                case 9:
                    handleEditProduct(scanner, inventory, dataFile);
                    break;
                case 10:
                    handleManualSave(inventory, dataFile);
                    System.out.println("Exiting Inventory Management System. Goodbye!");
                    scanner.close();
                    return;
                default:
                    System.out.println("Invalid choice. Please enter a number between 1 and 10.");
            }
        }

        scanner.close();
    }

    private static void printMenu() {
        System.out.println("\n===== Inventory Menu =====");
        System.out.println("1. Add Product");
        System.out.println("2. Update Stock (Set / Restock / Sell)");
        System.out.println("3. View All Products");
        System.out.println("4. Calculate Total Inventory Value");
        System.out.println("5. Delete Product");
        System.out.println("6. Search Product by Name");
        System.out.println("7. View Low-Stock Alerts (< " + Inventory.DEFAULT_LOW_STOCK_THRESHOLD + ")");
        System.out.println("8. Save Inventory to File");
        System.out.println("9. Edit Product (Name / Price)");
        System.out.println("10. Exit");
    }

    private static void loadInitialInventory(Inventory inventory, String dataFile) {
        try {
            if (inventory.loadFromFile(dataFile)) {
                System.out.println("Loaded " + inventory.size() + " product(s) from " + dataFile + ".");
                List<Product> lowStock = inventory.getLowStockProducts();
                if (!lowStock.isEmpty()) {
                    System.out.println("Alert: " + lowStock.size()
                            + " product(s) are below stock threshold ("
                            + Inventory.DEFAULT_LOW_STOCK_THRESHOLD + ").");
                }
            } else {
                System.out.println("No existing inventory file found (" + dataFile + "). Starting fresh.");
            }
        } catch (IOException e) {
            System.out.println("Warning: Could not load inventory from " + dataFile + ": " + e.getMessage());
        }
    }

    private static void handleAddProduct(Scanner scanner, Inventory inventory, String dataFile) {
        Integer id = readInt(scanner, "Enter product ID: ");
        if (id == null) {
            return;
        }
        if (inventory.findProductById(id) != null) {
            System.out.println("Error: A product with ID " + id + " already exists.");
            return;
        }

        String name = readNonEmptyString(scanner, "Enter product name: ");
        if (name == null) {
            return;
        }

        Double price = readDouble(scanner, "Enter product price: ");
        if (price == null) {
            return;
        }
        if (price < 0) {
            System.out.println("Error: Price cannot be negative. Product not added.");
            return;
        }

        Integer quantity = readInt(scanner, "Enter product quantity: ");
        if (quantity == null) {
            return;
        }
        if (quantity < 0) {
            System.out.println("Error: Quantity cannot be negative. Product not added.");
            return;
        }

        Product product = new Product(id, name, price, quantity);
        if (inventory.addProduct(product)) {
            System.out.println("Product added successfully: " + product);
            warnIfLowStock(product);
            saveQuietly(inventory, dataFile);
        } else {
            System.out.println("Error: Could not add product (duplicate ID).");
        }
    }

    private static void handleUpdateStock(Scanner scanner, Inventory inventory, String dataFile) {
        Integer id = readInt(scanner, "Enter product ID to update: ");
        if (id == null) {
            return;
        }

        Product existing = inventory.findProductById(id);
        if (existing == null) {
            System.out.println("Error: Product with ID " + id + " not found.");
            return;
        }

        System.out.println("Selected: " + existing);
        Integer mode = readInt(scanner, "Choose mode (1 = Set exact, 2 = Restock +, 3 = Sell -): ");
        if (mode == null) {
            return;
        }

        boolean updated = false;
        switch (mode) {
            case 1: {
                Integer newQuantity = readInt(scanner, "Enter new quantity: ");
                if (newQuantity == null) {
                    return;
                }
                if (newQuantity < 0) {
                    System.out.println("Error: Quantity cannot be negative. Stock not updated.");
                    return;
                }
                updated = inventory.updateStock(id, newQuantity);
                break;
            }
            case 2: {
                Integer addAmount = readInt(scanner, "Enter quantity to add: ");
                if (addAmount == null) {
                    return;
                }
                if (addAmount <= 0) {
                    System.out.println("Error: Restock amount must be greater than 0.");
                    return;
                }
                updated = inventory.restockProduct(id, addAmount);
                if (!updated) {
                    System.out.println("Error: Restock amount exceeds maximum supported stock.");
                    return;
                }
                break;
            }
            case 3: {
                Integer sellAmount = readInt(scanner,
                        "Enter quantity to sell (available: " + existing.getQuantity() + "): ");
                if (sellAmount == null) {
                    return;
                }
                if (sellAmount <= 0) {
                    System.out.println("Error: Sale amount must be greater than 0.");
                    return;
                }
                if (sellAmount > existing.getQuantity()) {
                    System.out.println("Error: Insufficient stock. Available: " + existing.getQuantity()
                            + ", requested: " + sellAmount + ". Stock not updated.");
                    return;
                }
                updated = inventory.sellProduct(id, sellAmount);
                break;
            }
            default:
                System.out.println("Invalid mode. Please choose 1, 2, or 3.");
                return;
        }

        if (updated) {
            System.out.println("Stock updated successfully: " + existing);
            warnIfLowStock(existing);
            saveQuietly(inventory, dataFile);
        } else {
            System.out.println("Error: Failed to update stock.");
        }
    }

    private static void handleEditProduct(Scanner scanner, Inventory inventory, String dataFile) {
        if (inventory.isEmpty()) {
            System.out.println("Inventory is empty. Nothing to edit.");
            return;
        }

        Integer id = readInt(scanner, "Enter product ID to edit: ");
        if (id == null) {
            return;
        }

        Product existing = inventory.findProductById(id);
        if (existing == null) {
            System.out.println("Error: Product with ID " + id + " not found.");
            return;
        }

        System.out.println("Editing: " + existing);
        String newName = readOptionalString(scanner,
                "Enter new name (leave blank to keep \"" + existing.getName() + "\"): ",
                existing.getName());
        if (newName == null) {
            return;
        }

        Double newPrice = readOptionalNonNegativeDouble(scanner,
                String.format("Enter new price (leave blank to keep %.2f): ", existing.getPrice()),
                existing.getPrice());
        if (newPrice == null) {
            return;
        }

        if (inventory.editProduct(id, newName, newPrice)) {
            System.out.println("Product updated successfully: " + existing);
            saveQuietly(inventory, dataFile);
        } else {
            System.out.println("Error: Failed to update product.");
        }
    }

    private static void handleCalculateTotalValue(Inventory inventory) {
        if (inventory.isEmpty()) {
            System.out.println("Inventory is empty. Total inventory value is 0.00 (no products in stock).");
            return;
        }
        System.out.printf("Total Inventory Value: %.2f%n", inventory.calculateTotalValue());
    }

    private static void handleDeleteProduct(Scanner scanner, Inventory inventory, String dataFile) {
        if (inventory.isEmpty()) {
            System.out.println("Inventory is empty. Nothing to delete.");
            return;
        }

        Integer id = readInt(scanner, "Enter product ID to delete: ");
        if (id == null) {
            return;
        }

        Product existing = inventory.findProductById(id);
        if (existing == null) {
            System.out.println("Error: Product with ID " + id + " not found.");
            return;
        }

        if (inventory.deleteProduct(id)) {
            System.out.println("Deleted product: " + existing.getName() + " (ID: " + id + ")");
            saveQuietly(inventory, dataFile);
        } else {
            System.out.println("Error: Failed to delete product.");
        }
    }

    private static void handleSearchByName(Scanner scanner, Inventory inventory) {
        if (inventory.isEmpty()) {
            System.out.println("Inventory is empty. No products to search.");
            return;
        }

        String query = readNonEmptyString(scanner, "Enter product name to search: ");
        if (query == null) {
            return;
        }

        List<Product> matches = inventory.searchByName(query);
        if (matches.isEmpty()) {
            System.out.println("No products found matching \"" + query + "\".");
            return;
        }

        System.out.println("\n--- Search Results (" + matches.size() + ") ---");
        for (Product product : matches) {
            String lowStockTag = product.getQuantity() < Inventory.DEFAULT_LOW_STOCK_THRESHOLD ? " [LOW STOCK]" : "";
            System.out.println(product + lowStockTag);
        }
    }

    private static void handleLowStockAlerts(Inventory inventory) {
        if (inventory.isEmpty()) {
            System.out.println("Inventory is empty. No low-stock alerts.");
            return;
        }

        List<Product> lowStock = inventory.getLowStockProducts();
        if (lowStock.isEmpty()) {
            System.out.println("All products are well stocked (quantity >= "
                    + Inventory.DEFAULT_LOW_STOCK_THRESHOLD + ").");
            return;
        }

        System.out.println("\n--- Low-Stock Alerts (quantity < "
                + Inventory.DEFAULT_LOW_STOCK_THRESHOLD + ") ---");
        for (Product product : lowStock) {
            System.out.println("ALERT: " + product);
        }
    }

    private static void handleManualSave(Inventory inventory, String dataFile) {
        try {
            inventory.saveToFile(dataFile);
            System.out.println("Inventory saved to " + dataFile + ".");
        } catch (IOException e) {
            System.out.println("Error: Failed to save inventory to " + dataFile + ": " + e.getMessage());
        }
    }

    private static void saveQuietly(Inventory inventory, String dataFile) {
        try {
            inventory.saveToFile(dataFile);
        } catch (IOException e) {
            System.out.println("Warning: Auto-save failed: " + e.getMessage());
        }
    }

    private static void warnIfLowStock(Product product) {
        if (product.getQuantity() < Inventory.DEFAULT_LOW_STOCK_THRESHOLD) {
            System.out.println("Warning: Low stock alert - \"" + product.getName()
                    + "\" has only " + product.getQuantity() + " unit(s) left.");
        }
    }

    private static Integer readInt(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                return null;
            }
            String input = scanner.nextLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a valid integer.");
            }
        }
    }

    private static Double readDouble(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                return null;
            }
            String input = scanner.nextLine().trim();
            try {
                double value = Double.parseDouble(input);
                if (Double.isNaN(value) || Double.isInfinite(value)) {
                    System.out.println("Invalid input. Please enter a finite number.");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a valid number.");
            }
        }
    }

    private static String readNonEmptyString(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                return null;
            }
            String input = scanner.nextLine().trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("Input cannot be empty. Please try again.");
        }
    }

    private static String readOptionalString(Scanner scanner, String prompt, String defaultValue) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            return null;
        }
        String input = scanner.nextLine().trim();
        return input.isEmpty() ? defaultValue : input;
    }

    private static Double readOptionalNonNegativeDouble(Scanner scanner, String prompt, double defaultValue) {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                return null;
            }
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) {
                return defaultValue;
            }
            try {
                double value = Double.parseDouble(input);
                if (Double.isNaN(value) || Double.isInfinite(value) || value < 0) {
                    System.out.println("Error: Price must be a finite non-negative number.");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a valid number.");
            }
        }
    }
}

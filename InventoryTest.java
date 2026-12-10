import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Automated verification tests for Product and Inventory.
 */
public class InventoryTest {
    public static void main(String[] args) throws IOException {
        testAddAndCalculateTotalValue();
        testUpdateStock();
        testUpdateMissingProduct();
        testRejectNegativeValues();
        testRejectDuplicateId();
        testEmptyInventory();
        testDeleteProduct();
        testSearchByName();
        testLowStockAlerts();
        testSaveAndLoadFile();
        testProductSettersValidation();
        testEditProduct();
        testRestockAndSellProduct();
        testCompanyName();
        System.out.println("All InventoryTest checks passed!");
    }

    private static void testAddAndCalculateTotalValue() {
        Inventory inventory = new Inventory();
        assertTrue(inventory.addProduct(new Product(1, "Pen", 10.0, 5)), "Should add Pen");
        assertTrue(inventory.addProduct(new Product(2, "Notebook", 50.0, 2)), "Should add Notebook");
        assertEquals(150.0, inventory.calculateTotalValue(), "Total value should be 150.0");
    }

    private static void testUpdateStock() {
        Inventory inventory = new Inventory();
        inventory.addProduct(new Product(1, "Pen", 10.0, 5));
        inventory.addProduct(new Product(2, "Notebook", 50.0, 2));

        assertTrue(inventory.updateStock(1, 10), "Should add 10 to Pen stock (5 + 10 = 15)");
        assertEquals(15, inventory.findProductById(1).getQuantity(), "Pen quantity should be 15");
        assertEquals(250.0, inventory.calculateTotalValue(), "Total value should be 250.0");

        inventory.addProduct(new Product(3, "MaxItem", 1.0, Integer.MAX_VALUE));
        assertFalse(inventory.updateStock(3, 1), "updateStock past Integer.MAX_VALUE should fail safely");
        assertEquals(Integer.MAX_VALUE, inventory.findProductById(3).getQuantity(), "MaxItem quantity unchanged");
    }

    private static void testUpdateMissingProduct() {
        Inventory inventory = new Inventory();
        inventory.addProduct(new Product(1, "Pen", 10.0, 5));

        assertFalse(inventory.updateStock(999, 10), "Should fail for missing product ID 999");
        assertEquals(50.0, inventory.calculateTotalValue(), "Total value should remain unchanged");
    }

    private static void testRejectNegativeValues() {
        boolean negativePriceRejected = false;
        try {
            new Product(3, "Broken", -5.0, 1);
        } catch (IllegalArgumentException e) {
            negativePriceRejected = true;
        }
        assertTrue(negativePriceRejected, "Negative price should be rejected");

        boolean negativeQtyRejected = false;
        try {
            new Product(4, "BrokenQty", 5.0, -1);
        } catch (IllegalArgumentException e) {
            negativeQtyRejected = true;
        }
        assertTrue(negativeQtyRejected, "Negative quantity should be rejected");

        Inventory inventory = new Inventory();
        inventory.addProduct(new Product(1, "Pen", 10.0, 5));
        assertFalse(inventory.updateStock(1, -3), "Negative update quantity should be rejected");
        assertEquals(5, inventory.findProductById(1).getQuantity(), "Quantity should remain unchanged");
    }

    private static void testRejectDuplicateId() {
        Inventory inventory = new Inventory();
        assertTrue(inventory.addProduct(new Product(1, "Pen", 10.0, 5)), "First product ID 1 should succeed");
        assertFalse(inventory.addProduct(new Product(1, "Pencil", 5.0, 3)), "Duplicate ID 1 should be rejected");
        assertEquals(1, inventory.size(), "Inventory size should remain 1");
    }

    private static void testEmptyInventory() {
        Inventory inventory = new Inventory();
        assertTrue(inventory.isEmpty(), "New inventory should be empty");
        assertEquals(0.0, inventory.calculateTotalValue(), "Empty inventory value should be 0.0");
    }

    private static void testDeleteProduct() {
        Inventory inventory = new Inventory();
        inventory.addProduct(new Product(1, "Pen", 10.0, 5));
        inventory.addProduct(new Product(2, "Notebook", 50.0, 2));

        assertTrue(inventory.deleteProduct(1), "Should delete existing product ID 1");
        assertEquals(1, inventory.size(), "Inventory size should be 1 after deletion");
        assertTrue(inventory.findProductById(1) == null, "Deleted product should no longer be found");
        assertFalse(inventory.deleteProduct(999), "Deleting missing ID 999 should return false");
    }

    private static void testSearchByName() {
        Inventory inventory = new Inventory();
        inventory.addProduct(new Product(1, "Blue Pen", 10.0, 5));
        inventory.addProduct(new Product(2, "Notebook", 50.0, 2));
        inventory.addProduct(new Product(3, "Red Pencil", 8.0, 12));

        List<Product> penMatches = inventory.searchByName("pen");
        assertEquals(2, penMatches.size(), "Should match 'Blue Pen' and 'Red Pencil'");
        assertEquals(0, inventory.searchByName("marker").size(), "Should find 0 matches for 'marker'");
        assertEquals(0, inventory.searchByName("   ").size(), "Blank query should return empty list");
    }

    private static void testLowStockAlerts() {
        Inventory inventory = new Inventory();
        inventory.addProduct(new Product(1, "Pen", 10.0, 5));
        inventory.addProduct(new Product(2, "Notebook", 50.0, 2));
        inventory.addProduct(new Product(3, "Eraser", 4.0, 0));

        List<Product> lowStock = inventory.getLowStockProducts();
        assertEquals(2, lowStock.size(), "Should detect 2 low-stock items (< 5)");
        assertEquals(2, lowStock.get(0).getId(), "First low-stock item should be Notebook");
        assertEquals(3, lowStock.get(1).getId(), "Second low-stock item should be Eraser");
    }

    private static void testSaveAndLoadFile() throws IOException {
        Path tempFile = Files.createTempFile("inventory_test_", ".csv");
        try {
            Inventory original = new Inventory();
            original.addProduct(new Product(1, "Pen, Blue \"Fine\"", 12.5, 4));
            original.addProduct(new Product(2, "Notebook", 50.0, 10));
            original.saveToFile(tempFile.toString());

            Inventory reloaded = new Inventory();
            assertTrue(reloaded.loadFromFile(tempFile.toString()), "Should load saved file");
            assertEquals(2, reloaded.size(), "Reloaded inventory should have 2 products");
            Product p1 = reloaded.findProductById(1);
            assertTrue(p1 != null, "Reloaded product 1 should exist");
            assertTrue("Pen, Blue \"Fine\"".equals(p1.getName()), "CSV-escaped name should round-trip cleanly");
            assertEquals(4, p1.getQuantity(), "Quantity should round-trip");
            assertEquals(550.0, reloaded.calculateTotalValue(), "Total value should round-trip");

            assertFalse(reloaded.loadFromFile(tempFile.toString() + ".missing"), "Missing file should return false");
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private static void testProductSettersValidation() {
        Product p = new Product(1, "Pen", 10.0, 5);
        p.setName("  Gel Pen  ");
        p.setPrice(15.5);
        assertTrue("Gel Pen".equals(p.getName()), "setName should trim valid name");
        assertEquals(15.5, p.getPrice(), "setPrice should update price");

        boolean blankNameRejected = false;
        try {
            p.setName("   ");
        } catch (IllegalArgumentException e) {
            blankNameRejected = true;
        }
        assertTrue(blankNameRejected, "Blank name should be rejected by setName");

        boolean negativePriceRejected = false;
        try {
            p.setPrice(-1.0);
        } catch (IllegalArgumentException e) {
            negativePriceRejected = true;
        }
        assertTrue(negativePriceRejected, "Negative price should be rejected by setPrice");

        boolean nanPriceRejected = false;
        try {
            p.setPrice(Double.NaN);
        } catch (IllegalArgumentException e) {
            nanPriceRejected = true;
        }
        assertTrue(nanPriceRejected, "NaN price should be rejected by setPrice");
    }

    private static void testEditProduct() {
        Inventory inventory = new Inventory();
        inventory.addProduct(new Product(1, "Pen", 10.0, 3));

        assertTrue(inventory.editProduct(1, "Gel Pen", 15.0), "Should edit existing product");
        Product p = inventory.findProductById(1);
        assertTrue("Gel Pen".equals(p.getName()), "Name should be updated to Gel Pen");
        assertEquals(15.0, p.getPrice(), "Price should be updated to 15.0");
        assertEquals(45.0, inventory.calculateTotalValue(), "Total value should reflect updated price");

        assertFalse(inventory.editProduct(999, "Missing", 5.0), "Editing missing ID should return false");
        assertFalse(inventory.editProduct(1, "Bad Price Pen", -5.0), "Invalid price edit should return false");
        assertTrue("Gel Pen".equals(p.getName()), "Invalid price edit must not partially mutate name");
        assertEquals(15.0, p.getPrice(), "Invalid price edit must not mutate price");
    }

    private static void testRestockAndSellProduct() {
        Inventory inventory = new Inventory();
        inventory.addProduct(new Product(1, "Pen", 10.0, 5));

        assertTrue(inventory.restockProduct(1, 5), "Restocking 5 should succeed");
        assertEquals(10, inventory.findProductById(1).getQuantity(), "Quantity should be 10 after restock");

        assertTrue(inventory.sellProduct(1, 7), "Selling 7 should succeed");
        assertEquals(3, inventory.findProductById(1).getQuantity(), "Quantity should be 3 after sale");

        assertFalse(inventory.sellProduct(1, 10), "Overselling should be rejected");
        assertEquals(3, inventory.findProductById(1).getQuantity(), "Quantity should remain 3 after failed sale");

        assertTrue(inventory.sellProduct(1, 3), "Selling exact remaining stock to 0 should succeed");
        assertEquals(0, inventory.findProductById(1).getQuantity(), "Quantity should be 0");

        assertFalse(inventory.restockProduct(1, 0), "Restocking 0 should be rejected");
        assertFalse(inventory.restockProduct(1, -2), "Restocking negative should be rejected");
        assertFalse(inventory.sellProduct(1, 0), "Selling 0 should be rejected");
        assertFalse(inventory.restockProduct(999, 5), "Restocking missing ID should return false");
        assertFalse(inventory.sellProduct(999, 1), "Selling missing ID should return false");

        inventory.addProduct(new Product(2, "MaxItem", 1.0, Integer.MAX_VALUE));
        assertFalse(inventory.restockProduct(2, 1), "Restocking past Integer.MAX_VALUE should fail safely");
        assertEquals(Integer.MAX_VALUE, inventory.findProductById(2).getQuantity(), "MaxItem quantity unchanged");
    }

    private static void testCompanyName() {
        Inventory defaultInv = new Inventory();
        assertTrue(Inventory.DEFAULT_COMPANY_NAME.equals(defaultInv.getCompanyName()),
                "Default company name should match constant");

        Inventory customInv = new Inventory("  Acme Corp  ");
        assertTrue("Acme Corp".equals(customInv.getCompanyName()), "Custom company name should be trimmed");

        boolean blankRejected = false;
        try {
            new Inventory("   ");
        } catch (IllegalArgumentException e) {
            blankRejected = true;
        }
        assertTrue(blankRejected, "Blank company name should be rejected");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + message);
        }
    }

    private static void assertFalse(boolean condition, String message) {
        if (condition) {
            throw new AssertionError("Assertion failed: " + message);
        }
    }

    private static void assertEquals(int expected, int actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + " (expected " + expected + ", got " + actual + ")");
        }
    }

    private static void assertEquals(double expected, double actual, String message) {
        if (Math.abs(expected - actual) > 1e-9) {
            throw new AssertionError(message + " (expected " + expected + ", got " + actual + ")");
        }
    }
}

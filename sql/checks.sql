-- The same product split into several lines of one order. Expected: no rows.
SELECT order_id, sku, COUNT(*) AS occurrences
FROM order_line
GROUP BY order_id, sku
HAVING COUNT(*) > 1;

-- Ordered and remaining quantity per product.
SELECT p.sku, p.stock, COALESCE(SUM(l.quantity), 0) AS ordered
FROM product p
LEFT JOIN order_line l ON l.sku = p.sku
GROUP BY p.sku, p.stock
ORDER BY p.sku;

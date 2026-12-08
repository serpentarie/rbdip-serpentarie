-- ЛР2/ЛР3, backfill: перенос существующих данных в новую структуру.

CREATE PROCEDURE backfill_normalized_refs()
    LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE orders o
    SET customer_id = find_or_create_customer(o.customer_full_name, o.customer_address, o.customer_phone)
    WHERE o.customer_id IS NULL;

    INSERT INTO products (name, price)
    SELECT DISTINCT ON (oi.product_name) oi.product_name, oi.product_price
    FROM order_items oi
    WHERE oi.product_id IS NULL
      AND NOT EXISTS (SELECT 1 FROM products p WHERE p.name = oi.product_name)
    ORDER BY oi.product_name, oi.id;

    UPDATE order_items oi
    SET product_id = (
        SELECT p.id
        FROM products p
        WHERE p.name = oi.product_name
        ORDER BY (p.price = oi.product_price) DESC, p.id
        LIMIT 1)
    WHERE oi.product_id IS NULL;
END;
$$;

CALL backfill_normalized_refs();

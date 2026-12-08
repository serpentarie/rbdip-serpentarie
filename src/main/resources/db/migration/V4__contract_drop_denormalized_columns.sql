-- ЛР2/ЛР3, contract: удаление старых колонок. Должна быть последней миграцией.
LOCK TABLE orders, order_items IN ACCESS EXCLUSIVE MODE;

CALL backfill_normalized_refs();

DROP TRIGGER trg_orders_dual_write ON orders;
DROP TRIGGER trg_order_items_dual_write ON order_items;

ALTER TABLE orders ALTER COLUMN customer_id SET NOT NULL;
ALTER TABLE order_items ALTER COLUMN product_id SET NOT NULL;

ALTER TABLE orders
    DROP COLUMN customer_full_name,
    DROP COLUMN customer_address,
    DROP COLUMN customer_phone;

ALTER TABLE order_items
    DROP COLUMN product_name,
    DROP COLUMN product_price;

DROP PROCEDURE backfill_normalized_refs();
DROP FUNCTION orders_dual_write();
DROP FUNCTION order_items_dual_write();
DROP FUNCTION find_or_create_customer(TEXT, TEXT, TEXT);
DROP FUNCTION person_first_name(TEXT);
DROP FUNCTION person_last_name(TEXT);

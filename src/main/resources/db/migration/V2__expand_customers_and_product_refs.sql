-- ЛР2/ЛР3, expand: customers и новые колонки рядом со старыми + dual-write триггеры.

CREATE TABLE customers (
    id BIGSERIAL PRIMARY KEY,
    first_name VARCHAR(255) NOT NULL,
    last_name VARCHAR(255) NOT NULL DEFAULT '',
    address VARCHAR(500),
    phone VARCHAR(50)
);

CREATE INDEX idx_customers_name ON customers (first_name, last_name);

ALTER TABLE orders ADD COLUMN customer_id BIGINT REFERENCES customers (id);
ALTER TABLE order_items ADD COLUMN product_id BIGINT REFERENCES products (id);

CREATE INDEX idx_orders_customer_id ON orders (customer_id);
CREATE INDEX idx_order_items_order_id ON order_items (order_id);
CREATE INDEX idx_order_items_product_id ON order_items (product_id);

CREATE FUNCTION person_first_name(full_name TEXT) RETURNS TEXT
    LANGUAGE sql IMMUTABLE
AS $$
    SELECT split_part(btrim(full_name), ' ', 1)
$$;

CREATE FUNCTION person_last_name(full_name TEXT) RETURNS TEXT
    LANGUAGE sql IMMUTABLE
AS $$
    SELECT btrim(substr(btrim(full_name), length(split_part(btrim(full_name), ' ', 1)) + 1))
$$;

CREATE FUNCTION find_or_create_customer(full_name TEXT, p_address TEXT, p_phone TEXT) RETURNS BIGINT
    LANGUAGE plpgsql
AS $$
DECLARE
    v_first TEXT := person_first_name(full_name);
    v_last TEXT := person_last_name(full_name);
    v_id BIGINT;
BEGIN
    SELECT c.id INTO v_id
    FROM customers c
    WHERE c.first_name = v_first
      AND c.last_name = v_last
      AND c.address IS NOT DISTINCT FROM p_address
      AND c.phone IS NOT DISTINCT FROM p_phone
    ORDER BY c.id
    LIMIT 1;

    IF v_id IS NULL THEN
        INSERT INTO customers (first_name, last_name, address, phone)
        VALUES (v_first, v_last, p_address, p_phone)
        RETURNING id INTO v_id;
    END IF;
    RETURN v_id;
END;
$$;

CREATE FUNCTION orders_dual_write() RETURNS TRIGGER
    LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.customer_id IS NULL AND NEW.customer_full_name IS NOT NULL THEN
        NEW.customer_id := find_or_create_customer(
                NEW.customer_full_name, NEW.customer_address, NEW.customer_phone);
    ELSIF NEW.customer_full_name IS NULL AND NEW.customer_id IS NOT NULL THEN
        SELECT btrim(c.first_name || ' ' || c.last_name), c.address, c.phone
        INTO NEW.customer_full_name, NEW.customer_address, NEW.customer_phone
        FROM customers c
        WHERE c.id = NEW.customer_id;
    END IF;
    RETURN NEW;
END;
$$;

CREATE FUNCTION order_items_dual_write() RETURNS TRIGGER
    LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.product_id IS NULL AND NEW.product_name IS NOT NULL THEN
        SELECT p.id INTO NEW.product_id
        FROM products p
        WHERE p.name = NEW.product_name
        ORDER BY (p.price = NEW.product_price) DESC, p.id
        LIMIT 1;
    ELSIF NEW.product_name IS NULL AND NEW.product_id IS NOT NULL THEN
        SELECT p.name, p.price
        INTO NEW.product_name, NEW.product_price
        FROM products p
        WHERE p.id = NEW.product_id;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_orders_dual_write
    BEFORE INSERT ON orders
    FOR EACH ROW EXECUTE FUNCTION orders_dual_write();

CREATE TRIGGER trg_order_items_dual_write
    BEFORE INSERT ON order_items
    FOR EACH ROW EXECUTE FUNCTION order_items_dual_write();

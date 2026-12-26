CREATE TABLE product (
    sku    TEXT PRIMARY KEY,
    stock  INTEGER NOT NULL CHECK (stock >= 0)
);

CREATE TABLE order_line (
    id        SERIAL PRIMARY KEY,
    order_id  TEXT NOT NULL,
    sku       TEXT NOT NULL REFERENCES product (sku),
    quantity  INTEGER NOT NULL CHECK (quantity > 0)
);

INSERT INTO product VALUES ('sku-101', 20), ('sku-202', 3);
INSERT INTO order_line (order_id, sku, quantity) VALUES ('ord-seed-1', 'sku-101', 2);

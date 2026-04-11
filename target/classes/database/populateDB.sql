-- ===== STATUS =====
INSERT INTO status (name)
VALUES ('ACTIVE'),
       ('BLOCKED'),
       ('DELETED');

-- ===== TYPE CATEGORY =====
INSERT INTO type_category (category)
VALUES ('NUMERIC'),
       ('STRING'),
       ('DATE'),
       ('BOOLEAN');

-- ===== CARDINALITY =====
INSERT INTO cardinality (value)
VALUES ('ONE_TO_ONE'),
       ('ONE_TO_MANY'),
       ('MANY_TO_MANY');

-- ===== TYPE OPTION =====
INSERT INTO type_option (value)
VALUES ('NO_ACTION'),
       ('CASCADE'),
       ('SET_NULL'),
       ('RESTRICT');

-- ===== USERS =====
INSERT INTO users (login, password, status_id)
VALUES ('admin', 'admin123', 1),
       ('user1', 'password1', 1),
       ('user2', 'password2', 2);

-- ===== SCHEMES =====
INSERT INTO schemes (name, author_id)
VALUES ('Blog DB', 1),
       ('Shop DB', 2);

-- ===== TABLES =====
INSERT INTO tables (name, scheme_id)
VALUES ('users', 1),
       ('posts', 1),
       ('products', 2),
       ('orders', 2);

-- ===== DATA TYPES =====
INSERT INTO data_type (name, category_id)
VALUES ('SMALLINT', 1),
       ('INTEGER', 1),
       ('BIGINT', 1),
       ('NUMERIC', 1),
       ('REAL', 1),
       ('DOUBLE PRECISION', 1),
       ('CHAR', 2),
       ('VARCHAR', 2),
       ('TEXT', 2),
       ('DATE', 3),
       ('TIME', 3),
       ('TIMESTAMP', 3),
       ('INTERVAL', 3),
       ('BOOLEAN', 4);

-- ===== ATTRIBUTES =====
-- users table (id = 1)
INSERT INTO attribute (table_id, name, type_id, size, is_pk, nullable, is_unique)
VALUES (1, 'id', 2, NULL, true, false, true),
       (1, 'login', 8, 255, false, false, true),
       (1, 'password', 8, 255, false, false, false);

-- posts table (id = 2)
INSERT INTO attribute (table_id, name, type_id, size, is_pk, nullable, is_unique)
VALUES (2, 'id', 2, NULL, true, false, true),
       (2, 'title', 8, 255, false, false, false),
       (2, 'content', 9, NULL, false, true, false);

-- products table (id = 3)
INSERT INTO attribute (table_id, name, type_id, size, is_pk, nullable, is_unique)
VALUES (3, 'id', 2, NULL, true, false, true),
       (3, 'name', 8, 255, false, false, false),
       (3, 'price', 4, NULL, false, false, false);

-- orders table (id = 4)
INSERT INTO attribute (table_id, name, type_id, size, is_pk, nullable, is_unique)
VALUES (4, 'id', 2, NULL, true, false, true),
       (4, 'date', 10, NULL, false, false, false);

-- ===== RELATIONSHIPS =====
INSERT INTO relationship (name, cardinality_id, on_delete_option_id, on_update_option_id)
VALUES ('User-Posts', 2, 2, 1), -- ONE_TO_MANY, CASCADE
       ('Order-Products', 3, 2, 1);
-- MANY_TO_MANY

-- ===== RELATIONSHIP_ATTRIBUTES =====
-- User-Posts
INSERT INTO relationship_attributes (relation_id, attribute_id)
VALUES (1, 1), -- users.id
       (1, 4);
-- posts.id

-- Order-Products
INSERT INTO relationship_attributes (relation_id, attribute_id)
VALUES (2, 10), -- orders.id
       (2, 7); -- products.id

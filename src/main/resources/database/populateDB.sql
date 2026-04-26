-- STATUS
INSERT INTO status (name)
VALUES ('ACTIVE'),
       ('BLOCKED'),
       ('DELETED');

-- TYPE CATEGORY
INSERT INTO type_category (category)
VALUES ('NUMERIC'),
       ('STRING'),
       ('DATE'),
       ('BOOLEAN');

-- CARDINALITY
INSERT INTO cardinality (value)
VALUES ('ONE_TO_ONE'),
       ('ONE_TO_MANY');

-- TYPE OPTION
INSERT INTO type_option (value)
VALUES ('NO_ACTION'),
       ('CASCADE'),
       ('SET_NULL'),
       ('RESTRICT');

-- USERS
INSERT INTO users (login, password, status_id)
VALUES ('user1', '$2a$10$WwQRvYWSj7T9c18MYWxP6.1fzlq1LkLZfMeWXAKh1B9r27S9WqWOe', 1),
       ('user2', '$2a$10$WwQRvYWSj7T9c18MYWxP6.1fzlq1LkLZfMeWXAKh1B9r27S9WqWOe', 1);

-- SCHEMES
INSERT INTO schemes (name, author_id)
VALUES ('University', 1),
       ('Shop', 2);

-- TABLES
INSERT INTO tables (name, scheme_id)
VALUES ('students', 1),
       ('groups', 1),
       ('products', 2),
       ('orders', 2);

-- DATA TYPES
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

-- ATTRIBUTES
-- students
INSERT INTO attribute (table_id, name, type_id, size, is_pk, nullable, is_unique)
VALUES (1, 'id', 2, NULL, true, false, true),
       (1, 'name', 8, 255, false, false, true),
       (1, 'group_id', 1, 255, false, false, false);

-- groups
INSERT INTO attribute (table_id, name, type_id, size, is_pk, nullable, is_unique)
VALUES (2, 'id', 1, NULL, true, false, true),
       (2, 'name', 8, 255, false, false, true);

-- RELATIONSHIPS
INSERT INTO relationship (name, cardinality_id)
VALUES ('Students_Groups', 2);

-- RELATIONSHIP_ATTRIBUTES
INSERT INTO relationship_attributes (relation_id, attribute_id, is_first)
VALUES (1, 4, true),
       (1, 3, false);

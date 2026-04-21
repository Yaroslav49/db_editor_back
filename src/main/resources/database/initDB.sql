-- Перечисления

CREATE TABLE IF NOT EXISTS status
(
    id   smallserial PRIMARY KEY,
    name varchar(20) NOT NULL UNIQUE,

    CONSTRAINT chk_status_name_not_blank
        CHECK (btrim(name) <> '')
);

CREATE TABLE IF NOT EXISTS type_category
(
    id       smallserial PRIMARY KEY,
    category varchar(60) NOT NULL UNIQUE,

    CONSTRAINT chk_type_category_not_blank
        CHECK (btrim(category) <> '')
);

CREATE TABLE IF NOT EXISTS cardinality
(
    id    smallserial PRIMARY KEY,
    value varchar(20) NOT NULL UNIQUE,

    CONSTRAINT chk_cardinality_not_blank
        CHECK (btrim(value) <> '')
);

CREATE TABLE IF NOT EXISTS type_option
(
    id    smallserial PRIMARY KEY,
    value varchar(20) NOT NULL UNIQUE,

    CONSTRAINT chk_type_option_not_blank
        CHECK (btrim(value) <> '')
);

-- Основные сущности

CREATE TABLE IF NOT EXISTS users
(
    id        serial PRIMARY KEY,
    login     varchar(100) NOT NULL UNIQUE,
    password  varchar(100) NOT NULL,
    status_id smallint     NOT NULL,

    CONSTRAINT chk_users_login_not_blank
        CHECK (btrim(login) <> ''),

    CONSTRAINT chk_users_password_not_blank
        CHECK (btrim(password) <> ''),

    CONSTRAINT fk_users_status
        FOREIGN KEY (status_id) REFERENCES status (id)
);

CREATE TABLE IF NOT EXISTS schemes
(
    id        serial PRIMARY KEY,
    name      varchar(255) NOT NULL,
    author_id int          NOT NULL,

    CONSTRAINT chk_schemes_name_not_blank
        CHECK (btrim(name) <> ''),

    CONSTRAINT uq_schemes_author_name
        UNIQUE (author_id, name),

    CONSTRAINT fk_schemes_user
        FOREIGN KEY (author_id) REFERENCES users (id)
);

CREATE TABLE IF NOT EXISTS tables
(
    id        serial PRIMARY KEY,
    name      varchar(63) NOT NULL,
    scheme_id int         NOT NULL,

    CONSTRAINT chk_tables_name_not_blank
        CHECK (btrim(name) <> ''),

    CONSTRAINT uq_tables_scheme_name
        UNIQUE (scheme_id, name),

    CONSTRAINT fk_tables_scheme
        FOREIGN KEY (scheme_id) REFERENCES schemes (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS data_type
(
    id          smallserial PRIMARY KEY,
    name        varchar(20) NOT NULL UNIQUE,
    category_id smallint    NOT NULL,

    CONSTRAINT chk_data_type_name_not_blank
        CHECK (btrim(name) <> ''),

    CONSTRAINT fk_data_type_category
        FOREIGN KEY (category_id) REFERENCES type_category (id)
);

CREATE TABLE IF NOT EXISTS attribute
(
    id        serial PRIMARY KEY,
    table_id  int         NOT NULL,
    name      varchar(63) NOT NULL,
    type_id   smallint    NOT NULL,
    size      int,
    is_pk     boolean     NOT NULL,
    nullable  boolean     NOT NULL,
    is_unique boolean     NOT NULL,

    CONSTRAINT chk_attribute_name_not_blank
        CHECK (btrim(name) <> ''),

    CONSTRAINT chk_attribute_size_positive
        CHECK (size IS NULL OR size > 0),

    CONSTRAINT chk_attribute_pk_not_nullable
        CHECK (NOT (is_pk = true AND nullable = true)),

    CONSTRAINT chk_attribute_pk_unique
        CHECK (NOT (is_pk = true AND is_unique = false)),

    CONSTRAINT uq_attribute_table_name
        UNIQUE (table_id, name),

    CONSTRAINT fk_attribute_table
        FOREIGN KEY (table_id) REFERENCES tables (id) ON DELETE CASCADE,

    CONSTRAINT fk_attribute_type
        FOREIGN KEY (type_id) REFERENCES data_type (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS relationship
(
    id                  serial PRIMARY KEY,
    name                varchar(63) NOT NULL,
    cardinality_id      smallint    NOT NULL,
    on_delete_option_id smallint,
    on_update_option_id smallint,

    CONSTRAINT chk_relationship_name_not_blank
        CHECK (btrim(name) <> ''),

    CONSTRAINT fk_relationship_cardinality
        FOREIGN KEY (cardinality_id) REFERENCES cardinality (id),

    CONSTRAINT fk_relationship_delete_option
        FOREIGN KEY (on_delete_option_id) REFERENCES type_option (id),

    CONSTRAINT fk_relationship_update_option
        FOREIGN KEY (on_update_option_id) REFERENCES type_option (id)
);

-- Слабые сущности

CREATE TABLE IF NOT EXISTS relationship_attributes
(
    relation_id  int     NOT NULL,
    attribute_id int     NOT NULL,
    is_first     boolean NOT NULL,

    PRIMARY KEY (relation_id, attribute_id),

    CONSTRAINT fk_rel_attr_relation
        FOREIGN KEY (relation_id) REFERENCES relationship (id) ON DELETE CASCADE,

    CONSTRAINT fk_rel_attr_attribute
        FOREIGN KEY (attribute_id) REFERENCES attribute (id) ON DELETE CASCADE
);
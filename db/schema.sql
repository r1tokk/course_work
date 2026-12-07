CREATE EXTENSION IF NOT EXISTS ltree;

CREATE TABLE IF NOT EXISTS users (
    user_id UUID PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    user_group VARCHAR(20) NOT NULL DEFAULT 'USER',
    failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    locked_until TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS categories (
    category_id SERIAL PRIMARY KEY,
    parent_category_id INTEGER REFERENCES categories(category_id),
    name VARCHAR(100) NOT NULL,
    path ltree
);

CREATE TABLE IF NOT EXISTS documents (
    document_id SERIAL PRIMARY KEY,
    category_id INTEGER REFERENCES categories(category_id),
    author_id UUID REFERENCES users(user_id),
    title VARCHAR(255) NOT NULL,
    properties JSONB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS blocks (
    block_id SERIAL PRIMARY KEY,
    document_id INTEGER REFERENCES documents(document_id),
    block_type VARCHAR(20) NOT NULL,
    content TEXT,
    sort_order INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS tags (
    tag_id SERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS document_tags (
    document_id INTEGER NOT NULL REFERENCES documents(document_id),
    tag_id INTEGER NOT NULL REFERENCES tags(tag_id),
    PRIMARY KEY (document_id, tag_id)
);

CREATE TABLE IF NOT EXISTS document_links (
    source_doc_id INTEGER NOT NULL REFERENCES documents(document_id),
    target_doc_id INTEGER NOT NULL REFERENCES documents(document_id),
    link_type VARCHAR(20) NOT NULL,
    PRIMARY KEY (source_doc_id, target_doc_id)
);

CREATE TABLE IF NOT EXISTS attachments (
    attachment_id SERIAL PRIMARY KEY,
    document_id INTEGER REFERENCES documents(document
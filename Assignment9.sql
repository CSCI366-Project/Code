-- CSCI 366 Assignment 9 - Library Management System 
-- Step 3

-- Optional: Clean start for testing
DROP VIEW IF EXISTS active_overdue_checkouts_view CASCADE;
DROP VIEW IF EXISTS book_catalog_summary_view CASCADE;
DROP TABLE IF EXISTS checkouts CASCADE;
DROP TABLE IF EXISTS book_genres CASCADE;
DROP TABLE IF EXISTS book_authors CASCADE;
DROP TABLE IF EXISTS genres CASCADE;
DROP TABLE IF EXISTS authors CASCADE;
DROP TABLE IF EXISTS books CASCADE;
DROP TABLE IF EXISTS users CASCADE;
DROP TABLE IF EXISTS reservations CASCADE;

-- 1. Tables

CREATE TABLE users (
    user_id SERIAL PRIMARY KEY,
    first_name VARCHAR(50) NOT NULL,
    last_name VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone_number VARCHAR(20),
    created_at DATE NOT NULL DEFAULT CURRENT_DATE
);

CREATE TABLE books (
    book_id SERIAL PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    publisher VARCHAR(100) NOT NULL,
    release_date DATE,
    description TEXT,
    total_copies INT NOT NULL CHECK (total_copies >= 0)
);

CREATE TABLE authors (
    author_id SERIAL PRIMARY KEY,
    first_name VARCHAR(50) NOT NULL,
    last_name VARCHAR(50) NOT NULL
);

CREATE TABLE genres (
    genre_id SERIAL PRIMARY KEY,
    genre_name VARCHAR(50) NOT NULL UNIQUE
);

-- 2. Associative

CREATE TABLE book_authors (
    book_id INT NOT NULL,
    author_id INT NOT NULL,
    PRIMARY KEY (book_id, author_id),
    CONSTRAINT fk_book_authors_book
        FOREIGN KEY (book_id) REFERENCES books (book_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_book_authors_author
        FOREIGN KEY (author_id) REFERENCES authors (author_id)
        ON DELETE CASCADE ON UPDATE CASCADE
);

CREATE TABLE book_genres (
    book_id INT NOT NULL,
    genre_id INT NOT NULL,
    PRIMARY KEY (book_id, genre_id),
    CONSTRAINT fk_book_genres_book
        FOREIGN KEY (book_id) REFERENCES books (book_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_book_genres_genre
        FOREIGN KEY (genre_id) REFERENCES genres (genre_id)
        ON DELETE CASCADE ON UPDATE CASCADE
);

CREATE TABLE checkouts (
    checkout_id SERIAL PRIMARY KEY,
    user_id INT NOT NULL,
    book_id INT NOT NULL,
    checkout_date DATE NOT NULL DEFAULT CURRENT_DATE,
    due_date DATE NOT NULL,
    return_date DATE,
    CONSTRAINT fk_checkouts_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_checkouts_book
        FOREIGN KEY (book_id) REFERENCES books (book_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_due_after_checkout
        CHECK (due_date >= checkout_date),
    CONSTRAINT chk_return_after_checkout
        CHECK (return_date IS NULL OR return_date >= checkout_date)
);

CREATE TABLE reservations (
    reservation_id SERIAL PRIMARY KEY,
    user_id INT NOT NULL,
    book_id INT NOT NULL,
    reservation_date DATE NOT NULL DEFAULT CURRENT_DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    CONSTRAINT fk_reservations_user
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,

    CONSTRAINT fk_reservations_book
        FOREIGN KEY (book_id) REFERENCES books (book_id)
        ON DELETE RESTRICT ON UPDATE CASCADE,

    CONSTRAINT chk_reservation_status
        CHECK (status IN ('PENDING', 'FULFILLED', 'CANCELLED'))
);

-- 3. Indexes for Query 

CREATE INDEX idx_books_title ON books (title);
CREATE INDEX idx_genres_genre_name ON genres (genre_name);
CREATE INDEX idx_checkouts_user_id ON checkouts (user_id);
CREATE INDEX idx_checkouts_book_id ON checkouts (book_id);
CREATE INDEX idx_checkouts_due_date ON checkouts (due_date);
CREATE INDEX idx_checkouts_active_loans ON checkouts (user_id, due_date) WHERE return_date IS NULL;
CREATE INDEX idx_reservations_user_id ON reservations (user_id);

-- 4. Views

-- View 1: Book availability, aggregated authors, and aggregated genres
CREATE OR REPLACE VIEW book_catalog_summary_view AS
SELECT
    b.book_id,
    b.title,
    b.publisher,
    b.release_date,
    b.description,
    b.total_copies,
    COALESCE(active_loans.checked_out_count, 0) AS checked_out_copies,
    (b.total_copies - COALESCE(active_loans.checked_out_count, 0)) AS available_copies,
    COALESCE(
        STRING_AGG(DISTINCT CONCAT(a.first_name, ' ', a.last_name), ', ' ORDER BY CONCAT(a.first_name, ' ', a.last_name)),
        'Unknown Author'
    ) AS authors,
    COALESCE(
        STRING_AGG(DISTINCT g.genre_name, ', ' ORDER BY g.genre_name),
        'Uncategorized'
    ) AS genres
FROM books b
LEFT JOIN book_authors ba ON b.book_id = ba.book_id
LEFT JOIN authors a ON ba.author_id = a.author_id
LEFT JOIN book_genres bg ON b.book_id = bg.book_id
LEFT JOIN genres g ON bg.genre_id = g.genre_id
LEFT JOIN (
    SELECT book_id, COUNT(*) AS checked_out_count
    FROM checkouts
    WHERE return_date IS NULL
    GROUP BY book_id
) active_loans ON b.book_id = active_loans.book_id
GROUP BY
    b.book_id,
    b.title,
    b.publisher,
    b.release_date,
    b.description,
    b.total_copies,
    active_loans.checked_out_count;

-- View 2: Overdue checkouts and hold eligibility
CREATE OR REPLACE VIEW active_overdue_checkouts_view AS
SELECT
    c.checkout_id,
    u.user_id,
    CONCAT(u.first_name, ' ', u.last_name) AS user_name,
    u.email,
    b.book_id,
    b.title,
    c.checkout_date,
    c.due_date,
    (CURRENT_DATE - c.due_date) AS days_overdue,
    (CURRENT_DATE - c.checkout_date) AS days_checked_out,
    CASE
        WHEN (CURRENT_DATE - c.checkout_date) > 30 THEN TRUE
        ELSE FALSE
    END AS requires_account_hold
FROM checkouts c
JOIN users u ON c.user_id = u.user_id
JOIN books b ON c.book_id = b.book_id
WHERE c.return_date IS NULL
  AND c.due_date < CURRENT_DATE;

-- 5. Insert Initial Test Records

-- Users
INSERT INTO users (first_name, last_name, email, phone_number, created_at) VALUES
('Alice', 'Johnson', 'alice.johnson@example.com', '701-555-0101', '2026-01-15'),
('Bob', 'Smith', 'bob.smith@example.com', '701-555-0102', '2026-02-10'),
('Carol', 'Williams', 'carol.williams@example.com', '701-555-0103', '2026-03-05'),
('David', 'Brown', 'david.brown@example.com', '701-555-0104', '2026-04-20');

-- Books
INSERT INTO books (title, publisher, release_date, description, total_copies) VALUES
('Clean Code', 'Prentice Hall', '2008-08-01', 'A handbook of agile software craftsmanship.', 3),
('Design Patterns', 'Addison-Wesley', '1994-10-21', 'Elements of reusable object oriented software.', 2),
('Database System Concepts', 'McGraw-Hill', '2019-02-12', 'Comprehensive introduction to database systems.', 4),
('Effective Java', 'Addison-Wesley', '2018-01-06', 'Best practices for the Java programming language.', 2);

-- Authors
INSERT INTO authors (first_name, last_name) VALUES
('Robert', 'Martin'),
('Erich', 'Gamma'),
('Richard', 'Helm'),
('Ralph', 'Johnson'),
('John', 'Vlissides'),
('Abraham', 'Silberschatz'),
('Henry', 'Korth'),
('Joshua', 'Bloch');

-- Genres
INSERT INTO genres (genre_name) VALUES
('Software Engineering'),
('Design Patterns'),
('Databases'),
('Programming');

-- BookAuthors
INSERT INTO book_authors (book_id, author_id) VALUES
(1, 1), -- Clean Code - Robert Martin
(2, 2), -- Design Patterns - Erich Gamma
(2, 3), -- Design Patterns - Richard Helm
(2, 4), -- Design Patterns - Ralph Johnson
(2, 5), -- Design Patterns - John Vlissides
(3, 6), -- Database System Concepts - Abraham Silberschatz
(3, 7), -- Database System Concepts - Henry Korth
(4, 8); -- Effective Java - Joshua Bloch

-- BookGenres
INSERT INTO book_genres (book_id, genre_id) VALUES
(1, 1), -- Clean Code - Software Engineering
(1, 4), -- Clean Code - Programming
(2, 1), -- Design Patterns - Software Engineering
(2, 2), -- Design Patterns - Design Patterns
(3, 3), -- Database System Concepts - Databases
(4, 4); -- Effective Java - Programming

-- Checkouts
INSERT INTO checkouts (user_id, book_id, checkout_date, due_date, return_date) VALUES
-- Returned historical checkouts
(1, 1, '2026-09-01', '2026-10-01', '2026-09-25'),
(2, 3, '2026-09-10', '2026-10-10', '2026-10-05'),
(1, 4, '2026-10-02', '2026-11-02', '2026-10-28'),
-- Active on-time checkout (due after Dec 8, 2026)
(2, 1, '2026-11-25', '2026-12-25', NULL),
-- Active overdue checkouts (past due date; Carol > 30 days checked out for hold testing)
(3, 2, '2026-10-15', '2026-11-15', NULL),
(4, 3, '2026-11-01', '2026-12-01', NULL);


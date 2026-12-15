-- Run once as the owner in a fresh test database after Assignment9.sql.
-- These group roles cannot log in. Grant one to each dedicated login.
BEGIN;
CREATE ROLE catalog_reader NOLOGIN;
CREATE ROLE catalog_librarian NOLOGIN;
GRANT catalog_reader TO catalog_librarian;
GRANT USAGE ON SCHEMA public TO catalog_reader;
GRANT SELECT ON public.book_catalog_summary_view, public.authors, public.genres TO catalog_reader;
GRANT SELECT, INSERT, UPDATE, DELETE ON public.books TO catalog_librarian;
GRANT INSERT ON public.authors, public.genres TO catalog_librarian;
GRANT SELECT, INSERT, DELETE ON public.book_authors, public.book_genres TO catalog_librarian;
GRANT SELECT (book_id, return_date) ON public.checkouts TO catalog_librarian;
GRANT USAGE ON SEQUENCE public.books_book_id_seq, public.authors_author_id_seq,
    public.genres_genre_id_seq TO catalog_librarian;
COMMIT;

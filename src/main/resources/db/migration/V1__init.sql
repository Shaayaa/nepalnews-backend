-- Enable UUID generation extension
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ═══════════════════════════════════════════════
-- TABLE: users
-- Stores registered users (readers + admins)
-- ═══════════════════════════════════════════════
CREATE TABLE users (
                       id                 UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
                       username           VARCHAR(50)  UNIQUE NOT NULL,
                       email              VARCHAR(100) UNIQUE NOT NULL,
                       password_hash      VARCHAR(255) NOT NULL,
                       full_name          VARCHAR(100),
                       role               VARCHAR(20)  NOT NULL DEFAULT 'ROLE_USER',
                       is_active          BOOLEAN      DEFAULT TRUE,
                       profile_image_url  VARCHAR(500),
                       preferred_language VARCHAR(10)  DEFAULT 'en',
                       created_at         TIMESTAMPTZ  DEFAULT NOW(),
                       updated_at         TIMESTAMPTZ  DEFAULT NOW()
);

-- ═══════════════════════════════════════════════
-- TABLE: publishers
-- News sources (Kathmandu Post, BBC, etc.)
-- ═══════════════════════════════════════════════
CREATE TABLE publishers (
                            id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
                            name         VARCHAR(100) UNIQUE NOT NULL,
                            slug         VARCHAR(100) UNIQUE NOT NULL,
                            website_url  VARCHAR(500) NOT NULL,
                            rss_url      VARCHAR(500),
                            logo_url     VARCHAR(500),
                            country      VARCHAR(50)  DEFAULT 'Nepal',
                            language     VARCHAR(10)  DEFAULT 'ne',
                            is_active    BOOLEAN      DEFAULT TRUE,
                            created_at   TIMESTAMPTZ  DEFAULT NOW()
);

-- ═══════════════════════════════════════════════
-- TABLE: categories
-- Nepal, US Immigration, Politics, etc.
-- ═══════════════════════════════════════════════
CREATE TABLE categories (
                            id            UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
                            name          VARCHAR(50) UNIQUE NOT NULL,
                            slug          VARCHAR(50) UNIQUE NOT NULL,
                            name_ne       VARCHAR(50),          -- Nepali language name
                            description   TEXT,
                            display_order INT         DEFAULT 0,
                            is_active     BOOLEAN     DEFAULT TRUE
);

-- ═══════════════════════════════════════════════
-- TABLE: articles  (THE CORE TABLE)
-- Every news article fetched from RSS feeds
-- ═══════════════════════════════════════════════
CREATE TABLE articles (
                          id               UUID          PRIMARY KEY DEFAULT gen_random_uuid(),

    -- Content fields
                          title            VARCHAR(500)  NOT NULL,
                          title_ne         VARCHAR(500),              -- Nepali translated title
                          ai_summary       TEXT,                      -- AI-generated summary (2-4 sentences)
                          ai_summary_ne    TEXT,                      -- AI summary in Nepali
                          original_excerpt TEXT,                      -- Short excerpt from original (MAX 500 chars)

    -- Source attribution (ALWAYS required)
                          source_name      VARCHAR(100)  NOT NULL,    -- "The Kathmandu Post"
                          source_url       VARCHAR(1000) NOT NULL,    -- Original article URL
                          canonical_url    VARCHAR(1000),             -- Canonical URL if different
                          thumbnail_url    VARCHAR(1000),             -- Image from RSS feed

    -- Author info
                          author           VARCHAR(200),

    -- Foreign keys
                          publisher_id     UUID REFERENCES publishers(id) ON DELETE SET NULL,
                          category_id      UUID REFERENCES categories(id)  ON DELETE SET NULL,

    -- Metadata
                          language         VARCHAR(10)   NOT NULL DEFAULT 'en',
                          article_hash     VARCHAR(64)   UNIQUE NOT NULL,  -- SHA-256 for dedup
                          is_processed     BOOLEAN       DEFAULT FALSE,    -- Has AI summary been generated?
                          is_published     BOOLEAN       DEFAULT TRUE,     -- Show on frontend?
                          view_count       BIGINT        DEFAULT 0,
                          share_count      BIGINT        DEFAULT 0,

    -- Timestamps
                          published_at     TIMESTAMPTZ,                    -- When publisher published it
                          fetched_at       TIMESTAMPTZ   DEFAULT NOW(),    -- When we fetched it
                          processed_at     TIMESTAMPTZ,                    -- When AI processed it
                          created_at       TIMESTAMPTZ   DEFAULT NOW(),
                          updated_at       TIMESTAMPTZ   DEFAULT NOW()
);

-- ═══════════════════════════════════════════════
-- TABLE: tags
-- Auto-generated topic tags (nepal, election, etc.)
-- ═══════════════════════════════════════════════
CREATE TABLE tags (
                      id   UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
                      name VARCHAR(100) UNIQUE NOT NULL,
                      slug VARCHAR(100) UNIQUE NOT NULL
);

-- ═══════════════════════════════════════════════
-- TABLE: article_tags  (many-to-many join)
-- Links articles to their tags
-- ═══════════════════════════════════════════════
CREATE TABLE article_tags (
                              article_id UUID REFERENCES articles(id) ON DELETE CASCADE,
                              tag_id     UUID REFERENCES tags(id)     ON DELETE CASCADE,
                              PRIMARY KEY (article_id, tag_id)
);

-- ═══════════════════════════════════════════════
-- TABLE: saved_articles
-- User bookmarks
-- ═══════════════════════════════════════════════
CREATE TABLE saved_articles (
                                id         UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
                                user_id    UUID        NOT NULL REFERENCES users(id)    ON DELETE CASCADE,
                                article_id UUID        NOT NULL REFERENCES articles(id) ON DELETE CASCADE,
                                saved_at   TIMESTAMPTZ DEFAULT NOW(),
                                UNIQUE(user_id, article_id)         -- Can't save same article twice
);

-- ═══════════════════════════════════════════════
-- TABLE: article_metrics
-- Tracks views, clicks, shares per article
-- ═══════════════════════════════════════════════
CREATE TABLE article_metrics (
                                 id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
                                 article_id  UUID        NOT NULL REFERENCES articles(id) ON DELETE CASCADE,
                                 event_type  VARCHAR(50) NOT NULL,   -- 'VIEW', 'CLICK', 'SHARE'
                                 user_id     UUID        REFERENCES users(id) ON DELETE SET NULL,
                                 ip_address  INET,
                                 user_agent  TEXT,
                                 created_at  TIMESTAMPTZ DEFAULT NOW()
);

-- ═══════════════════════════════════════════════
-- INDEXES — critical for query performance
-- ═══════════════════════════════════════════════
-- Main feed query (latest articles, paged)
CREATE INDEX idx_articles_published_at
    ON articles(published_at DESC);

-- Category filter
CREATE INDEX idx_articles_category
    ON articles(category_id);

-- Publisher filter
CREATE INDEX idx_articles_publisher
    ON articles(publisher_id);

-- Deduplication lookup (must be fast — called on every article)
CREATE INDEX idx_articles_hash
    ON articles(article_hash);

-- Language filter
CREATE INDEX idx_articles_language
    ON articles(language);

-- Unprocessed articles (AI summary queue)
CREATE INDEX idx_articles_processed
    ON articles(is_processed) WHERE is_processed = FALSE;

-- Published filter
CREATE INDEX idx_articles_published
    ON articles(is_published);

-- Metrics lookups
CREATE INDEX idx_metrics_article
    ON article_metrics(article_id);

CREATE INDEX idx_metrics_created
    ON article_metrics(created_at DESC);

-- Saved articles by user
CREATE INDEX idx_saved_user
    ON saved_articles(user_id);
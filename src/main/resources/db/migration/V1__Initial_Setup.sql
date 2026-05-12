-- ============================================================================
-- INITIAL MIGRATION - SOCIALGOOSE DATABASE
-- ============================================================================
-- This migration sets up the basic database structure for socialgoose-dev
-- Following PostgreSQL best practices from postgres-best-practices skill
-- ============================================================================

-- Enable UUID extension (required for UUID data type)
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Create a function to automatically update updated_at timestamp
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

-- ============================================================================
-- USERS TABLE (Following postgres-best-practices)
-- ============================================================================
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    uuid UUID NOT NULL DEFAULT uuid_generate_v4() UNIQUE,
    username VARCHAR(255) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(255),
    avatar_url TEXT,
    bio TEXT,
    is_active BOOLEAN NOT NULL DEFAULT true,
    is_verified BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Index for email lookups (CRITICAL: query-missing-indexes rule)
CREATE INDEX idx_users_email ON users(email);
-- Index for username lookups
CREATE INDEX idx_users_username ON users(username);
-- Index for active users
CREATE INDEX idx_users_is_active ON users(is_active);
-- Composite index for active+verified users
CREATE INDEX idx_users_active_verified ON users(is_active, is_verified);

-- Trigger for automatic updated_at
CREATE TRIGGER update_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- ============================================================================
-- POSTS TABLE
-- ============================================================================
CREATE TABLE IF NOT EXISTS posts (
    id BIGSERIAL PRIMARY KEY,
    uuid UUID NOT NULL DEFAULT uuid_generate_v4() UNIQUE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content TEXT NOT NULL,
    media_urls JSONB,
    likes_count INTEGER NOT NULL DEFAULT 0,
    comments_count INTEGER NOT NULL DEFAULT 0,
    shares_count INTEGER NOT NULL DEFAULT 0,
    is_published BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Index for user posts (CRITICAL: FK index rule)
CREATE INDEX idx_posts_user_id ON posts(user_id);
-- Index for timeline queries (created_at DESC)
CREATE INDEX idx_posts_created_at ON posts(created_at DESC);
-- Index for published posts (partial index - HIGH priority)
CREATE INDEX idx_posts_published ON posts(created_at DESC) WHERE is_published = true;
-- Composite index for user timeline
CREATE INDEX idx_posts_user_created ON posts(user_id, created_at DESC);

-- Trigger for automatic updated_at
CREATE TRIGGER update_posts_updated_at
    BEFORE UPDATE ON posts
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- ============================================================================
-- COMMENTS TABLE
-- ============================================================================
CREATE TABLE IF NOT EXISTS comments (
    id BIGSERIAL PRIMARY KEY,
    uuid UUID NOT NULL DEFAULT uuid_generate_v4() UNIQUE,
    post_id BIGINT NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    parent_id BIGINT REFERENCES comments(id) ON DELETE CASCADE,
    content TEXT NOT NULL,
    likes_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Index for post comments (FK index)
CREATE INDEX idx_comments_post_id ON comments(post_id);
-- Index for user comments (FK index)
CREATE INDEX idx_comments_user_id ON comments(user_id);
-- Index for parent comments (self-referencing FK)
CREATE INDEX idx_comments_parent_id ON comments(parent_id);
-- Index for comment thread ordering
CREATE INDEX idx_comments_created_at ON comments(created_at);

-- Trigger for automatic updated_at
CREATE TRIGGER update_comments_updated_at
    BEFORE UPDATE ON comments
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- ============================================================================
-- LIKES TABLE (Follows best practices for many-to-many relationships)
-- ============================================================================
CREATE TABLE IF NOT EXISTS likes (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    post_id BIGINT REFERENCES posts(id) ON DELETE CASCADE,
    comment_id BIGINT REFERENCES comments(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(user_id, post_id),
    UNIQUE(user_id, comment_id)
);

-- Index for user likes (FK index)
CREATE INDEX idx_likes_user_id ON likes(user_id);
-- Index for post likes (FK index)
CREATE INDEX idx_likes_post_id ON likes(post_id);
-- Index for comment likes (FK index)
CREATE INDEX idx_likes_comment_id ON likes(comment_id);

-- ============================================================================
-- FOLLOWS TABLE (Many-to-many self-referencing relationship)
-- ============================================================================
CREATE TABLE IF NOT EXISTS follows (
    id BIGSERIAL PRIMARY KEY,
    follower_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    following_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(follower_id, following_id),
    CHECK (follower_id != following_id)
);

-- Index for follower lookups (FK index)
CREATE INDEX idx_follows_follower_id ON follows(follower_id);
-- Index for following lookups (FK index)
CREATE INDEX idx_follows_following_id ON follows(following_id);

-- ============================================================================
-- PERFORMANCE OPTIMIZATION: ANALYZE TABLES
-- ============================================================================
-- Update statistics after migration for optimal query planning
ANALYZE users;
ANALYZE posts;
ANALYZE comments;
ANALYZE likes;
ANALYZE follows;

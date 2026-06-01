-- ═══════════════════════════════════════════════
-- CATEGORIES  (9 categories, ordered for display)
-- ═══════════════════════════════════════════════
INSERT INTO categories (name, slug, name_ne, display_order, description) VALUES
                                                                             ('Nepal',
                                                                              'nepal',
                                                                              'नेपाल',
                                                                              1,
                                                                              'News from Nepal — politics, economy, society'),

                                                                             ('US Immigration',
                                                                              'us-immigration',
                                                                              'अमेरिकी आप्रवासन',
                                                                              2,
                                                                              'USCIS updates, visa news, green card information'),

                                                                             ('Politics',
                                                                              'politics',
                                                                              'राजनीति',
                                                                              3,
                                                                              'Political news from Nepal and globally'),

                                                                             ('Technology',
                                                                              'technology',
                                                                              'प्रविधि',
                                                                              4,
                                                                              'Tech news relevant to the Nepali community'),

                                                                             ('Sports',
                                                                              'sports',
                                                                              'खेलकुद',
                                                                              5,
                                                                              'Cricket, football, and other sports'),

                                                                             ('Entertainment',
                                                                              'entertainment',
                                                                              'मनोरञ्जन',
                                                                              6,
                                                                              'Nepali movies, music, and culture'),

                                                                             ('Business',
                                                                              'business',
                                                                              'व्यापार',
                                                                              7,
                                                                              'Economy and business news'),

                                                                             ('World',
                                                                              'world',
                                                                              'विश्व',
                                                                              8,
                                                                              'International news'),

                                                                             ('Community',
                                                                              'community',
                                                                              'समुदाय',
                                                                              9,
                                                                              'Nepali community events in the US');

-- ═══════════════════════════════════════════════
-- PUBLISHERS  (news sources with RSS feed URLs)
-- ═══════════════════════════════════════════════
INSERT INTO publishers
(name, slug, website_url, rss_url, language, country, is_active)
VALUES
    ('The Kathmandu Post',
     'kathmandu-post',
     'https://kathmandupost.com',
     'https://kathmandupost.com/rss',
     'en', 'Nepal', TRUE),

    ('OnlineKhabar',
     'online-khabar',
     'https://www.onlinekhabar.com',
     'https://www.onlinekhabar.com/feed',
     'ne', 'Nepal', TRUE),

    ('Setopati',
     'setopati',
     'https://www.setopati.com',
     'https://www.setopati.com/feed',
     'ne', 'Nepal', TRUE),

    ('BBC Nepali',
     'bbc-nepali',
     'https://www.bbc.com/nepali',
     'https://feeds.bbci.co.uk/nepali/rss.xml',
     'ne', 'UK', TRUE),

    ('BBC World News',
     'bbc-world',
     'https://www.bbc.com/news',
     'https://feeds.bbci.co.uk/news/world/rss.xml',
     'en', 'UK', TRUE),

    ('USCIS Newsroom',
     'uscis',
     'https://www.uscis.gov',
     'https://www.uscis.gov/news/rss',
     'en', 'US', TRUE);

-- ═══════════════════════════════════════════════
-- DEFAULT ADMIN USER
-- Password is: password123
-- !! CHANGE THIS IMMEDIATELY IN PRODUCTION !!
-- Generate a new hash: https://bcrypt-generator.com
-- ═══════════════════════════════════════════════
INSERT INTO users
(username, email, password_hash, full_name, role, is_active)
VALUES
    ('admin',
     'admin@nepalnews.com',
     '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhy2',
     'Admin User',
     'ROLE_ADMIN',
     TRUE);
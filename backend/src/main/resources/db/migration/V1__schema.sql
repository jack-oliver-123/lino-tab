CREATE TABLE categories (
 id VARCHAR(50) PRIMARY KEY, name VARCHAR(80) NOT NULL UNIQUE, description VARCHAR(255) NOT NULL DEFAULT '', icon VARCHAR(12) NOT NULL DEFAULT '◇'
);
INSERT INTO categories VALUES ('tech','技术笔记','全栈开发与工程实践','⌘'),('ai','AI 实验','Agent、模型与自动化','✳'),('build','独立开发','产品设计与构建记录','◇'),('business','商业探索','小众生意与商业思考','↗');
CREATE TABLE articles (
 id VARCHAR(36) PRIMARY KEY, slug VARCHAR(100) NOT NULL UNIQUE, title VARCHAR(200) NOT NULL, excerpt VARCHAR(500) NOT NULL DEFAULT '',
 category_id VARCHAR(50) NOT NULL REFERENCES categories(id), tags VARCHAR(500) NOT NULL DEFAULT '', body TEXT NOT NULL,
 cover VARCHAR(500) NOT NULL DEFAULT '', status VARCHAR(16) NOT NULL CHECK (status IN ('draft','published','archived')),
 published_at TIMESTAMP WITH TIME ZONE, created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP, version INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX articles_visibility ON articles(status,published_at);
CREATE TABLE entries (
 id VARCHAR(36) PRIMARY KEY, kind VARCHAR(20) NOT NULL CHECK (kind IN ('knowledge','projects','resources','products')),
 name VARCHAR(200) NOT NULL, description VARCHAR(500) NOT NULL DEFAULT '', body TEXT NOT NULL DEFAULT '',
 tags VARCHAR(500) NOT NULL DEFAULT '', link VARCHAR(500) NOT NULL DEFAULT '', label VARCHAR(80) NOT NULL DEFAULT '',
 icon VARCHAR(12) NOT NULL DEFAULT '◇', visible BOOLEAN NOT NULL DEFAULT FALSE, sort_order INTEGER NOT NULL DEFAULT 0,
 updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE admin_sessions (
 token_hash VARCHAR(64) PRIMARY KEY, expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE TABLE media (
 id VARCHAR(36) PRIMARY KEY, object_key VARCHAR(200) NOT NULL UNIQUE, original_name VARCHAR(255) NOT NULL, mime VARCHAR(80) NOT NULL,
 size_bytes BIGINT NOT NULL, created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE site_settings (id INTEGER PRIMARY KEY, about TEXT NOT NULL);
INSERT INTO site_settings VALUES (1,'欢迎来到 Lino Lab。这里记录技术成长、AI 实践和独立开发。');

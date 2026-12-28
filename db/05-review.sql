CREATE TABLE cuts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    film_id BIGINT NOT NULL,
    version_no INT NOT NULL,
    uploaded_by BIGINT NOT NULL,
    file_name VARCHAR(128) NOT NULL,
    caption_name VARCHAR(128),
    duration_ms INT NOT NULL,
    approved BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (film_id, version_no),
    FOREIGN KEY (film_id) REFERENCES films(id) ON DELETE CASCADE,
    FOREIGN KEY (uploaded_by) REFERENCES users(id)
);

CREATE TABLE review_notes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    cut_id BIGINT NOT NULL,
    author_id BIGINT NOT NULL,
    time_ms INT NOT NULL CHECK (time_ms >= 0),
    content VARCHAR(600) NOT NULL,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX (cut_id, time_ms, id),
    FOREIGN KEY (cut_id) REFERENCES cuts(id) ON DELETE CASCADE,
    FOREIGN KEY (author_id) REFERENCES users(id)
);

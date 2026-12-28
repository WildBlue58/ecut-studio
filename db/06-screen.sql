CREATE TABLE credits (
    film_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    screen_name VARCHAR(32) NOT NULL,
    duties VARCHAR(120) NOT NULL,
    confirmed BOOLEAN NOT NULL,
    revision INT NOT NULL DEFAULT 1,
    PRIMARY KEY (film_id,user_id),
    FOREIGN KEY (film_id,user_id) REFERENCES members(film_id,user_id)
);

CREATE TABLE screenings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    film_id BIGINT NOT NULL UNIQUE,
    cut_id BIGINT NOT NULL,
    title VARCHAR(80) NOT NULL,
    cover VARCHAR(40) NOT NULL,
    introduction VARCHAR(600) NOT NULL,
    ai_note VARCHAR(200) NOT NULL,
    frame_text VARCHAR(600) NOT NULL,
    at_second INT NOT NULL DEFAULT 0,
    published_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (film_id) REFERENCES films(id),
    FOREIGN KEY (cut_id) REFERENCES cuts(id)
);

CREATE TABLE billing (
    screening_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    revision INT NOT NULL,
    PRIMARY KEY(screening_id,user_id),
    FOREIGN KEY (screening_id) REFERENCES screenings(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id)
);

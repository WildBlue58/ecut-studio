CREATE TABLE shoot_calls (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    film_id BIGINT NOT NULL,
    title VARCHAR(80) NOT NULL,
    start_at DATETIME NOT NULL,
    location VARCHAR(160) NOT NULL,
    scene_info VARCHAR(200) NOT NULL,
    note VARCHAR(500),
    revision INT NOT NULL DEFAULT 1,
    schedule_version INT NOT NULL DEFAULT 1,
    INDEX (film_id, start_at),
    FOREIGN KEY (film_id) REFERENCES films(id) ON DELETE CASCADE
);

CREATE TABLE shoot_attendees (
    call_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    confirmed_version INT,
    PRIMARY KEY (call_id, user_id),
    FOREIGN KEY (call_id) REFERENCES shoot_calls(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE shoot_takes (
    shot_id BIGINT NOT NULL,
    take_no INT NOT NULL,
    note VARCHAR(300),
    chosen TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (shot_id, take_no),
    FOREIGN KEY (shot_id) REFERENCES shots(id) ON DELETE RESTRICT
);

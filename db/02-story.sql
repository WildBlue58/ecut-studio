CREATE TABLE scenes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    film_id BIGINT NOT NULL,
    position INT NOT NULL,
    title VARCHAR(80) NOT NULL,
    script TEXT NOT NULL,
    revision INT NOT NULL DEFAULT 1,
    INDEX (film_id, position),
    FOREIGN KEY (film_id) REFERENCES films(id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE shots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    scene_id BIGINT NOT NULL,
    position INT NOT NULL,
    description VARCHAR(600) NOT NULL,
    still VARCHAR(40) NOT NULL DEFAULT '',
    framing VARCHAR(32) NOT NULL,
    sound VARCHAR(200) NOT NULL,
    seconds INT NOT NULL,
    revision INT NOT NULL DEFAULT 1,
    INDEX (scene_id, position),
    FOREIGN KEY (scene_id) REFERENCES scenes(id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

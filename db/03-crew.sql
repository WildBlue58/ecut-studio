CREATE TABLE crew_jobs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    film_id BIGINT NOT NULL,
    film_title VARCHAR(80) NOT NULL,
    role_name VARCHAR(32) NOT NULL,
    capacity INT NOT NULL CHECK (capacity BETWEEN 1 AND 99),
    hired_count INT NOT NULL DEFAULT 0,
    campus VARCHAR(40) NOT NULL,
    weekday VARCHAR(2) NOT NULL,
    start_time CHAR(5) NOT NULL,
    end_time CHAR(5) NOT NULL,
    equipment VARCHAR(160) NOT NULL,
    description VARCHAR(600) NOT NULL,
    cover VARCHAR(40),
    CHECK (hired_count BETWEEN 0 AND capacity),
    FOREIGN KEY (film_id) REFERENCES films(id) ON DELETE CASCADE
);

CREATE TABLE crew_applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    availability VARCHAR(120) NOT NULL,
    note VARCHAR(300),
    status ENUM('pending', 'accepted', 'rejected', 'filled') NOT NULL DEFAULT 'pending',
    UNIQUE (job_id, user_id),
    FOREIGN KEY (job_id) REFERENCES crew_jobs(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id)
);

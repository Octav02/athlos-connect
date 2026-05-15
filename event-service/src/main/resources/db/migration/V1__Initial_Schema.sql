CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE events (
                        id BIGSERIAL PRIMARY KEY,
                        title VARCHAR(255) NOT NULL,
                        description TEXT,
                        activity_type VARCHAR(50) NOT NULL,
                        start_time TIMESTAMP NOT NULL,
                        end_time TIMESTAMP NOT NULL,
                        capacity INTEGER NOT NULL,
                        creator_id BIGINT NOT NULL,
                        location_name VARCHAR(255) NOT NULL,
                        location_coordinates GEOMETRY(Point, 4326) NOT NULL,
                        address VARCHAR(255),
                        city VARCHAR(100),
                        state VARCHAR(100),
                        zip_code VARCHAR(20),
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE INDEX idx_events_location ON events USING GIST(location_coordinates);
CREATE INDEX idx_events_start_time ON events(start_time);
CREATE INDEX idx_events_activity_type ON events(activity_type);
CREATE INDEX idx_events_creator ON events(creator_id);

CREATE TABLE event_participants (
                                    id BIGSERIAL PRIMARY KEY,
                                    event_id BIGINT NOT NULL REFERENCES events(id) ON DELETE CASCADE,
                                    user_id BIGINT NOT NULL,
                                    status VARCHAR(20) NOT NULL DEFAULT 'REGISTERED',
                                    registered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                    UNIQUE(event_id, user_id)
);

CREATE INDEX idx_participants_event ON event_participants(event_id);
CREATE INDEX idx_participants_user ON event_participants(user_id);
CREATE INDEX idx_participants_status ON event_participants(status);
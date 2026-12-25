CREATE TABLE IF NOT EXISTS destinations (
    destination_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(150) NOT NULL CHECK (btrim(name) <> ''),
    country VARCHAR(100) NOT NULL CHECK (btrim(country) <> ''),
    climate_description TEXT NOT NULL CHECK (btrim(climate_description) <> '')
);

CREATE TABLE IF NOT EXISTS hotels (
    hotel_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    destination_id BIGINT NOT NULL REFERENCES destinations(destination_id) ON DELETE RESTRICT,
    name VARCHAR(200) NOT NULL CHECK (btrim(name) <> ''),
    address VARCHAR(250) NOT NULL CHECK (btrim(address) <> ''),
    stars SMALLINT NOT NULL CHECK (stars BETWEEN 1 AND 5)
);

CREATE TABLE IF NOT EXISTS sales (
    sale_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    client_id BIGINT NOT NULL REFERENCES clients(client_id) ON DELETE RESTRICT,
    hotel_id BIGINT NOT NULL REFERENCES hotels(hotel_id) ON DELETE RESTRICT,
    sale_date DATE NOT NULL,
    departure_date DATE NOT NULL CHECK (departure_date >= sale_date),
    duration_days INTEGER NOT NULL CHECK (duration_days > 0),
    price_before_discount NUMERIC(12, 2) NOT NULL CHECK (price_before_discount > 0),
    discount_percent NUMERIC(5, 2) NOT NULL DEFAULT 0 CHECK (discount_percent BETWEEN 0 AND 100)
);

CREATE INDEX IF NOT EXISTS hotels_destination_idx ON hotels (destination_id);
CREATE INDEX IF NOT EXISTS sales_client_idx ON sales (client_id);
CREATE INDEX IF NOT EXISTS sales_hotel_idx ON sales (hotel_id);

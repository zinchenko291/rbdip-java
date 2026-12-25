-- Новый ключ для ON CONFLICT должен быть готов до переключения приложения.
CREATE UNIQUE INDEX IF NOT EXISTS customers_name_address_phone_idx
    ON customers (first_name, last_name, address, phone) NULLS NOT DISTINCT;

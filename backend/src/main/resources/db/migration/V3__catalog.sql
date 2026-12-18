-- Catalog of cleaning services and their extra options.

CREATE TABLE service_types
(
    id                  BIGSERIAL PRIMARY KEY,
    name                VARCHAR(100)   NOT NULL,
    description         TEXT           NOT NULL,
    work_scope          TEXT           NOT NULL,
    base_price          NUMERIC(10, 2) NOT NULL CHECK (base_price >= 0),
    included_area       INTEGER        NOT NULL CHECK (included_area > 0),
    price_per_sqm       NUMERIC(10, 2) NOT NULL CHECK (price_per_sqm >= 0),
    duration_minutes    INTEGER        NOT NULL CHECK (duration_minutes > 0),
    sort_order          INTEGER        NOT NULL DEFAULT 0,
    active              BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ    NOT NULL
);

CREATE TABLE service_options
(
    id              BIGSERIAL PRIMARY KEY,
    service_type_id BIGINT         NOT NULL REFERENCES service_types (id),
    name            VARCHAR(100)   NOT NULL,
    price           NUMERIC(10, 2) NOT NULL CHECK (price >= 0),
    extra_minutes   INTEGER        NOT NULL DEFAULT 0 CHECK (extra_minutes >= 0),
    active          BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ    NOT NULL
);

CREATE INDEX idx_service_options_type ON service_options (service_type_id);

-- Initial catalog. Prices are in Kyrgyz som.
INSERT INTO service_types (name, description, work_scope, base_price, included_area, price_per_sqm,
                           duration_minutes, sort_order, created_at)
VALUES ('Поддерживающая уборка', 'Регулярная уборка, чтобы дома было чисто каждый день',
        E'Влажная уборка полов и плинтусов\nПыль с открытых поверхностей\nКухня: фасады, столешница, плита снаружи\nСанузел: сантехника, зеркала, пол\nВынос мусора',
        2500, 40, 45, 180, 10, now()),
       ('Генеральная уборка', 'Тщательная уборка всех поверхностей, включая труднодоступные места',
        E'Всё из поддерживающей уборки\nМытьё дверей, выключателей и батарей\nКухня: шкафы внутри, вытяжка, техника снаружи\nСанузел: удаление налёта и известкового камня\nПыль на высоте, люстры и карнизы',
        5500, 40, 95, 360, 20, now()),
       ('Уборка после ремонта', 'Удаление строительной пыли, следов краски, клея и затирки',
        E'Сбор и вынос строительного мусора\nУдаление строительной пыли со всех поверхностей\nОтмывание следов краски, клея и затирки\nМытьё окон и подоконников\nДвукратная влажная уборка полов',
        8000, 40, 140, 480, 30, now()),
       ('Мытьё окон', 'Окна, рамы и подоконники с двух сторон',
        E'Мытьё стёкол с двух сторон\nРамы, откосы и подоконники\nУдаление разводов\nСетки от насекомых',
        1500, 10, 120, 90, 40, now()),
       ('Химчистка мебели', 'Глубокая чистка мягкой мебели на месте',
        E'Сухая чистка от пыли и шерсти\nОбработка пятен\nЭкстракторная чистка обивки\nСушка и дезодорация',
        2000, 5, 300, 120, 50, now());

INSERT INTO service_options (service_type_id, name, price, extra_minutes, created_at)
SELECT id, option_name, option_price, option_minutes, now()
FROM service_types
         CROSS JOIN (VALUES ('Помыть холодильник внутри', 500, 30),
                            ('Помыть духовку внутри', 600, 40),
                            ('Погладить бельё (1 час)', 700, 60),
                            ('Помыть посуду', 400, 30)) AS options(option_name, option_price, option_minutes)
WHERE name IN ('Поддерживающая уборка', 'Генеральная уборка');

INSERT INTO service_options (service_type_id, name, price, extra_minutes, created_at)
SELECT id, option_name, option_price, option_minutes, now()
FROM service_types
         CROSS JOIN (VALUES ('Помыть балкон', 1200, 60),
                            ('Помыть окна (до 3 створок)', 1500, 60)) AS options(option_name, option_price, option_minutes)
WHERE name IN ('Генеральная уборка', 'Уборка после ремонта');

INSERT INTO service_options (service_type_id, name, price, extra_minutes, created_at)
SELECT id, option_name, option_price, option_minutes, now()
FROM service_types
         CROSS JOIN (VALUES ('Чистка кресла', 900, 30),
                            ('Чистка матраса', 1500, 45),
                            ('Чистка ковра (до 6 м²)', 1800, 45)) AS options(option_name, option_price, option_minutes)
WHERE name = 'Химчистка мебели';

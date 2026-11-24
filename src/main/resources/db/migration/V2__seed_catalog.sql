INSERT INTO categories (name, slug, description) VALUES
    ('Процесори', 'cpu', 'Настільні процесори для ігрових та робочих станцій'),
    ('Відеокарти', 'gpu', 'Дискретні графічні прискорювачі для ігор, рендерингу та AI'),
    ('Ноутбуки', 'laptops', 'Ультрабуки, робочі та ігрові ноутбуки'),
    ('Накопичувачі SSD', 'ssd', 'Швидкісні NVMe та SATA твердотільні накопичувачі'),
    ('Оперативна пам''ять', 'ram', 'Модулі та комплекти DDR4 і DDR5'),
    ('Периферія', 'peripherals', 'Механічні клавіатури, ігрові миші, гарнітури та аксесуари');

INSERT INTO manufacturers (name) VALUES
    ('AMD'),
    ('Intel'),
    ('ASUS'),
    ('Gigabyte'),
    ('Acer'),
    ('Samsung'),
    ('Kingston'),
    ('Patriot'),
    ('Logitech'),
    ('AULA'),
    ('GravaStar');

INSERT INTO products (name, model, category_id, manufacturer_id, description, image_url, price, old_price, stock_quantity, active, featured) VALUES
    (
        'AMD Ryzen 7 7800X3D 4.2(5.0)GHz 96MB sAM5 Tray',
        '100-000000910',
        (SELECT id FROM categories WHERE slug = 'cpu'),
        (SELECT id FROM manufacturers WHERE name = 'AMD'),
        'Восьмиядерний ігровий процесор з технологією 3D V-Cache 96 МБ L3 та інтегрованою графікою Radeon Graphics для платформи Socket AM5.',
        '/images/products/amd-ryzen-7-7800x3d.jpg',
        14499.00, 15999.00, 4, TRUE, TRUE
    ),
    (
        'AMD Ryzen 7 9800X3D 4.7(5.2)GHz 96MB sAM5 Tray',
        '100-000001084',
        (SELECT id FROM categories WHERE slug = 'cpu'),
        (SELECT id FROM manufacturers WHERE name = 'AMD'),
        'Новітній 8-ядерний процесор лінійки Ryzen 9000 з 96 МБ кешу 3D V-Cache та частотою до 5.2 ГГц для материнських плат Socket AM5.',
        '/images/products/amd-ryzen-7-9800x3d.jpg',
        20999.00, 22499.00, 3, TRUE, TRUE
    ),
    (
        'Intel Core Ultra 7 265K',
        'BX80768265K',
        (SELECT id FROM categories WHERE slug = 'cpu'),
        (SELECT id FROM manufacturers WHERE name = 'Intel'),
        'Розблокований десктопний процесор Intel Core Ultra Series 2 з інтегрованою графікою Intel Graphics для платформи LGA1851.',
        '/images/products/intel-core-ultra-7-265k.jpg',
        17199.00, 18899.00, 3, TRUE, FALSE
    ),
    (
        'Asus Dual GeForce RTX 5060 Advanced OC 8192MB',
        'DUAL-RTX5060-O8G-A',
        (SELECT id FROM categories WHERE slug = 'gpu'),
        (SELECT id FROM manufacturers WHERE name = 'ASUS'),
        'Відеокарта нового покоління з 8 ГБ швидкісної пам''яті GDDR7 (28000 МГц), двовентиляторним охолодженням та портами HDMI 2.1b / DisplayPort 2.1b.',
        '/images/products/asus-dual-rtx-5060.jpg',
        27999.00, 28999.00, 1, TRUE, FALSE
    ),
    (
        'Gigabyte GeForce RTX 5070 Ti WINDFORCE OC SFF 16G',
        'GV-N507TWF3OC-16GD',
        (SELECT id FROM categories WHERE slug = 'gpu'),
        (SELECT id FROM manufacturers WHERE name = 'Gigabyte'),
        'Потужна відеокарта SFF-формату з 16 ГБ GDDR7 на 256-бітній шині, системою охолодження WINDFORCE та частотою ядра 2497 МГц.',
        '/images/products/gigabyte-rtx-5070-ti.jpg',
        78999.00, NULL, 1, TRUE, TRUE
    ),
    (
        'Gigabyte Radeon RX 9070 GAMING OC 16384MB',
        'GV-R9070GAMING OC-16GD',
        (SELECT id FROM categories WHERE slug = 'gpu'),
        (SELECT id FROM manufacturers WHERE name = 'Gigabyte'),
        'Ігрова відеокарта з 16 ГБ пам''яті GDDR6 на 256-бітній шині, тривентиляторним охолодженням та виходами 2x HDMI 2.1b і 2x DisplayPort 2.1a.',
        '/images/products/gigabyte-rx-9070.jpg',
        51999.00, 54999.00, 1, TRUE, FALSE
    ),
    (
        'Asus TUF Radeon RX 9070 XT Gaming OC 16384MB',
        'TUF-RX9070XT-O16G-GAMING',
        (SELECT id FROM categories WHERE slug = 'gpu'),
        (SELECT id FROM manufacturers WHERE name = 'ASUS'),
        'Флагманська відеокарта серії TUF Gaming з 16 ГБ GDDR6, посиленим корпусом, трьома вентиляторами та підтримкою DisplayPort 2.1a.',
        '/images/products/asus-tuf-rx-9070-xt.jpg',
        64999.00, NULL, 1, TRUE, FALSE
    ),
    (
        'Acer Nitro V 16S ANV16S-71 Obsidian Black',
        'NH.U27EU.009',
        (SELECT id FROM categories WHERE slug = 'laptops'),
        (SELECT id FROM manufacturers WHERE name = 'Acer'),
        'Ігровий ноутбук з 16-дюймовим IPS-дисплеєм (1920x1200), процесором Intel Core 5 210H, 16 ГБ DDR5, SSD 512 ГБ та відеокартою NVIDIA GeForce RTX 5050.',
        '/images/products/acer-nitro-v-16s.jpg',
        72999.00, 79999.00, 2, TRUE, TRUE
    ),
    (
        'Asus TUF Gaming A15 FA506NCG-HN475 Graphite Black',
        '90NR0JF7-M010Z0',
        (SELECT id FROM categories WHERE slug = 'laptops'),
        (SELECT id FROM manufacturers WHERE name = 'ASUS'),
        'Надійний 15.6-дюймовий ігровий ноутбук з Full HD IPS-екраном, процесором AMD Ryzen 7 155, 8 ГБ DDR5, 512 ГБ SSD та NVIDIA GeForce RTX 3050.',
        '/images/products/asus-tuf-gaming-a15.jpg',
        45999.00, 69999.00, 3, TRUE, FALSE
    ),
    (
        'Samsung 990 PRO 2TB NVMe M.2',
        'MZ-V9P2T0BW',
        (SELECT id FROM categories WHERE slug = 'ssd'),
        (SELECT id FROM manufacturers WHERE name = 'Samsung'),
        'Флагманський SSD PCIe 4.0 зі швидкістю читання до 7450 МБ/с та ресурсом 1200 TBW.',
        '/images/ssd.svg',
        7299.00, 7999.00, 3, TRUE, FALSE
    ),
    (
        'Kingston KC3000 1TB NVMe M.2',
        'SKC3000S/1024G',
        (SELECT id FROM categories WHERE slug = 'ssd'),
        (SELECT id FROM manufacturers WHERE name = 'Kingston'),
        'Високопродуктивний накопичувач PCIe 4.0 з графеново-алюмінієвим теплорозподільником.',
        '/images/ssd.svg',
        3699.00, NULL, 4, TRUE, FALSE
    ),
    (
        'Samsung 870 EVO 1TB SATA',
        'MZ-77E1T0BW',
        (SELECT id FROM categories WHERE slug = 'ssd'),
        (SELECT id FROM manufacturers WHERE name = 'Samsung'),
        'Класичний 2.5-дюймовий SATA SSD для апгрейду наявних ПК та ноутбуків.',
        '/images/ssd.svg',
        3499.00, NULL, 2, TRUE, FALSE
    ),
    (
        'Kingston DDR5 32GB (2x16GB) 6000Mhz FURY Beast Black',
        'KF560C36BBE2K2-32',
        (SELECT id FROM categories WHERE slug = 'ram'),
        (SELECT id FROM manufacturers WHERE name = 'Kingston'),
        'Комплект оперативної пам''яті DDR5-6000 МГц обсягом 32 ГБ (2x16 ГБ) з таймінгами 36-44-44 для сучасних настільних ПК.',
        '/images/products/kingston-fury-beast-ddr5.jpg',
        32499.00, NULL, 4, TRUE, FALSE
    ),
    (
        'Patriot DDR5 32GB (2x16GB) 6000Mhz Viper Venom',
        'PVV532G600C36K',
        (SELECT id FROM categories WHERE slug = 'ram'),
        (SELECT id FROM manufacturers WHERE name = 'Patriot'),
        'Високочастотна оперативна пам''ять DDR5-6000 МГц (2x16 ГБ) з низькими таймінгами 36-36-36-76 та алюмінієвим радіатором.',
        '/images/products/patriot-viper-venom-ddr5.jpg',
        29199.00, NULL, 3, TRUE, FALSE
    ),
    (
        'Клавіатура AULA F75 Gasket Leobog Greywood V3 Wireless Black',
        '6948391208626',
        (SELECT id FROM categories WHERE slug = 'peripherals'),
        (SELECT id FROM manufacturers WHERE name = 'AULA'),
        'Компактна 75% механічна ігрова клавіатура з конструкцією Gasket, перемикачами Leobog Greywood V3, RGB-підсвічуванням, українською розкладкою та підключенням Bluetooth / 2.4 ГГц / USB.',
        '/images/products/aula-f75-black.jpg',
        2299.00, 2599.00, 4, TRUE, FALSE
    ),
    (
        'Клавіатура GravaStar Mercury K1 Pro RGB Interstellar Silver',
        'GSK1PRO_S_CGRY',
        (SELECT id FROM categories WHERE slug = 'peripherals'),
        (SELECT id FROM manufacturers WHERE name = 'GravaStar'),
        'Дизайнерська механічна TKL-клавіатура без цифрового блоку з перемикачами Kailh Speedy Mint, RGB-підсвічуванням та комбінованим підключенням Bluetooth / радіоканал / USB.',
        '/images/products/gravastar-mercury-k1-pro.jpg',
        6099.00, 7499.00, 2, TRUE, FALSE
    ),
    (
        'Миша Logitech G Pro X3 Superstrike Lightspeed Wireless Midnight Black',
        '910-007878',
        (SELECT id FROM categories WHERE slug = 'peripherals'),
        (SELECT id FROM manufacturers WHERE name = 'Logitech'),
        'Флагманська бездротова кіберспортивна миша з оптичним сенсором 44000 DPI, частотою опитування 8000 Гц, 5 кнопками та живленням від акумулятора.',
        '/images/products/logitech-g-pro-x3.jpg',
        9999.00, NULL, 3, TRUE, FALSE
    );

INSERT INTO product_specifications (product_id, spec_name, spec_value) VALUES
    ((SELECT id FROM products WHERE model = '100-000000910'), 'Лінійка', 'AMD Ryzen 7'),
    ((SELECT id FROM products WHERE model = '100-000000910'), 'Роз''єм процесора (Socket)', 'AM5'),
    ((SELECT id FROM products WHERE model = '100-000000910'), 'Кількість ядер', '8 ядер'),
    ((SELECT id FROM products WHERE model = '100-000000910'), 'Тактова частота', '4.2 – 5.0 ГГц'),
    ((SELECT id FROM products WHERE model = '100-000000910'), 'Кеш L3', '96 МБ (3D V-Cache)'),
    ((SELECT id FROM products WHERE model = '100-000000910'), 'Інтегрована графіка', 'Radeon Graphics'),
    ((SELECT id FROM products WHERE model = '100-000000910'), 'Сумісність', 'Материнські плати Socket AM5'),

    ((SELECT id FROM products WHERE model = '100-000001084'), 'Лінійка', 'AMD Ryzen 7'),
    ((SELECT id FROM products WHERE model = '100-000001084'), 'Роз''єм процесора (Socket)', 'AM5'),
    ((SELECT id FROM products WHERE model = '100-000001084'), 'Кількість ядер', '8 ядер'),
    ((SELECT id FROM products WHERE model = '100-000001084'), 'Тактова частота', '4.7 – 5.2 ГГц'),
    ((SELECT id FROM products WHERE model = '100-000001084'), 'Кеш L3', '96 МБ (3D V-Cache)'),
    ((SELECT id FROM products WHERE model = '100-000001084'), 'Інтегрована графіка', 'Radeon Graphics'),
    ((SELECT id FROM products WHERE model = '100-000001084'), 'Сумісність', 'Материнські плати Socket AM5'),

    ((SELECT id FROM products WHERE model = 'BX80768265K'), 'Лінійка', 'Intel Core Ultra 7'),
    ((SELECT id FROM products WHERE model = 'BX80768265K'), 'Роз''єм процесора (Socket)', 'LGA1851'),
    ((SELECT id FROM products WHERE model = 'BX80768265K'), 'Кількість ядер', '20 ядер (8P+12E)'),
    ((SELECT id FROM products WHERE model = 'BX80768265K'), 'Інтегрована графіка', 'Intel Graphics'),
    ((SELECT id FROM products WHERE model = 'BX80768265K'), 'Сумісність', 'Материнські плати LGA1851'),

    ((SELECT id FROM products WHERE model = 'DUAL-RTX5060-O8G-A'), 'Обсяг пам''яті', '8192 МБ (8 ГБ)'),
    ((SELECT id FROM products WHERE model = 'DUAL-RTX5060-O8G-A'), 'Тип пам''яті', 'GDDR7'),
    ((SELECT id FROM products WHERE model = 'DUAL-RTX5060-O8G-A'), 'Шина пам''яті', '128 біт'),
    ((SELECT id FROM products WHERE model = 'DUAL-RTX5060-O8G-A'), 'Частота відеопам''яті', '28000 МГц'),
    ((SELECT id FROM products WHERE model = 'DUAL-RTX5060-O8G-A'), 'Роз''єми для монітора', '1 x HDMI 2.1b, 3 x DisplayPort 2.1b'),
    ((SELECT id FROM products WHERE model = 'DUAL-RTX5060-O8G-A'), 'Продуктивність', '20900'),
    ((SELECT id FROM products WHERE model = 'DUAL-RTX5060-O8G-A'), 'Статус відеокарти', 'Нова'),

    ((SELECT id FROM products WHERE model = 'GV-N507TWF3OC-16GD'), 'Обсяг пам''яті', '16384 МБ (16 ГБ)'),
    ((SELECT id FROM products WHERE model = 'GV-N507TWF3OC-16GD'), 'Тип пам''яті', 'GDDR7'),
    ((SELECT id FROM products WHERE model = 'GV-N507TWF3OC-16GD'), 'Шина пам''яті', '256 біт'),
    ((SELECT id FROM products WHERE model = 'GV-N507TWF3OC-16GD'), 'Частота графічного ядра', '2497 МГц'),
    ((SELECT id FROM products WHERE model = 'GV-N507TWF3OC-16GD'), 'Частота відеопам''яті', '28000 МГц'),
    ((SELECT id FROM products WHERE model = 'GV-N507TWF3OC-16GD'), 'Роз''єми для монітора', '1 x HDMI 2.1b, 3 x DisplayPort 2.1b'),
    ((SELECT id FROM products WHERE model = 'GV-N507TWF3OC-16GD'), 'Продуктивність', '30859'),
    ((SELECT id FROM products WHERE model = 'GV-N507TWF3OC-16GD'), 'Статус відеокарти', 'Нова'),

    ((SELECT id FROM products WHERE model = 'GV-R9070GAMING OC-16GD'), 'Обсяг пам''яті', '16384 МБ (16 ГБ)'),
    ((SELECT id FROM products WHERE model = 'GV-R9070GAMING OC-16GD'), 'Тип пам''яті', 'GDDR6'),
    ((SELECT id FROM products WHERE model = 'GV-R9070GAMING OC-16GD'), 'Шина пам''яті', '256 біт'),
    ((SELECT id FROM products WHERE model = 'GV-R9070GAMING OC-16GD'), 'Частота відеопам''яті', '20000 МГц'),
    ((SELECT id FROM products WHERE model = 'GV-R9070GAMING OC-16GD'), 'Роз''єми для монітора', '2 x HDMI 2.1b, 2 x DisplayPort 2.1a'),
    ((SELECT id FROM products WHERE model = 'GV-R9070GAMING OC-16GD'), 'Продуктивність', '25401'),
    ((SELECT id FROM products WHERE model = 'GV-R9070GAMING OC-16GD'), 'Статус відеокарти', 'Нова'),

    ((SELECT id FROM products WHERE model = 'TUF-RX9070XT-O16G-GAMING'), 'Обсяг пам''яті', '16384 МБ (16 ГБ)'),
    ((SELECT id FROM products WHERE model = 'TUF-RX9070XT-O16G-GAMING'), 'Тип пам''яті', 'GDDR6'),
    ((SELECT id FROM products WHERE model = 'TUF-RX9070XT-O16G-GAMING'), 'Шина пам''яті', '256 біт'),
    ((SELECT id FROM products WHERE model = 'TUF-RX9070XT-O16G-GAMING'), 'Частота відеопам''яті', '20000 МГц'),
    ((SELECT id FROM products WHERE model = 'TUF-RX9070XT-O16G-GAMING'), 'Роз''єми для монітора', '1 x HDMI 2.1, 3 x DisplayPort 2.1a'),
    ((SELECT id FROM products WHERE model = 'TUF-RX9070XT-O16G-GAMING'), 'Продуктивність', '26932'),
    ((SELECT id FROM products WHERE model = 'TUF-RX9070XT-O16G-GAMING'), 'Статус відеокарти', 'Нова'),

    ((SELECT id FROM products WHERE model = 'NH.U27EU.009'), 'Дисплей', '16" (1920x1200, IPS)'),
    ((SELECT id FROM products WHERE model = 'NH.U27EU.009'), 'Процесор', 'Intel Core 5 210H (3.6-4.8 ГГц), 8 ядер'),
    ((SELECT id FROM products WHERE model = 'NH.U27EU.009'), 'Оперативна пам''ять', '16 ГБ (DDR5)'),
    ((SELECT id FROM products WHERE model = 'NH.U27EU.009'), 'Внутрішній накопичувач', '512 ГБ (SSD)'),
    ((SELECT id FROM products WHERE model = 'NH.U27EU.009'), 'Відеокарта', 'NVIDIA GeForce RTX 5050'),
    ((SELECT id FROM products WHERE model = 'NH.U27EU.009'), 'Передвстановлена ОС', 'Без ОС'),
    ((SELECT id FROM products WHERE model = 'NH.U27EU.009'), 'Габарити', '357.7 x 264 x 19.95 мм'),
    ((SELECT id FROM products WHERE model = 'NH.U27EU.009'), 'Вага', '2.1 кг'),

    ((SELECT id FROM products WHERE model = '90NR0JF7-M010Z0'), 'Дисплей', '15.6" (1920x1080, IPS)'),
    ((SELECT id FROM products WHERE model = '90NR0JF7-M010Z0'), 'Процесор', 'AMD Ryzen 7 155 (3.0–4.7 ГГц), 6 ядер'),
    ((SELECT id FROM products WHERE model = '90NR0JF7-M010Z0'), 'Оперативна пам''ять', '8 ГБ (DDR5)'),
    ((SELECT id FROM products WHERE model = '90NR0JF7-M010Z0'), 'Внутрішній накопичувач', '512 ГБ (SSD)'),
    ((SELECT id FROM products WHERE model = '90NR0JF7-M010Z0'), 'Відеокарта', 'NVIDIA GeForce RTX 3050'),
    ((SELECT id FROM products WHERE model = '90NR0JF7-M010Z0'), 'Передвстановлена ОС', 'Без ОС'),
    ((SELECT id FROM products WHERE model = '90NR0JF7-M010Z0'), 'Габарити', '359 x 256 x 24.5 мм'),
    ((SELECT id FROM products WHERE model = '90NR0JF7-M010Z0'), 'Вага', '2.3 кг'),

    ((SELECT id FROM products WHERE model = 'MZ-V9P2T0BW'), 'Форм-фактор', 'M.2 2280'),
    ((SELECT id FROM products WHERE model = 'MZ-V9P2T0BW'), 'Інтерфейс', 'PCIe Gen 4.0 x4 NVMe 2.0'),
    ((SELECT id FROM products WHERE model = 'MZ-V9P2T0BW'), 'Читання / Запис', '7450 / 6900 МБ/с'),

    ((SELECT id FROM products WHERE model = 'KF560C36BBE2K2-32'), 'Тип', 'DDR5'),
    ((SELECT id FROM products WHERE model = 'KF560C36BBE2K2-32'), 'Призначення', 'Для ПК'),
    ((SELECT id FROM products WHERE model = 'KF560C36BBE2K2-32'), 'Кількість модулів', '2 шт.'),
    ((SELECT id FROM products WHERE model = 'KF560C36BBE2K2-32'), 'Обсяг одного модуля', '16 ГБ'),
    ((SELECT id FROM products WHERE model = 'KF560C36BBE2K2-32'), 'Частота', '6000 МГц'),
    ((SELECT id FROM products WHERE model = 'KF560C36BBE2K2-32'), 'Схема таймінгів', '36-44-44'),

    ((SELECT id FROM products WHERE model = 'PVV532G600C36K'), 'Тип', 'DDR5'),
    ((SELECT id FROM products WHERE model = 'PVV532G600C36K'), 'Призначення', 'Для ПК'),
    ((SELECT id FROM products WHERE model = 'PVV532G600C36K'), 'Кількість модулів', '2 шт.'),
    ((SELECT id FROM products WHERE model = 'PVV532G600C36K'), 'Обсяг одного модуля', '16 ГБ'),
    ((SELECT id FROM products WHERE model = 'PVV532G600C36K'), 'Частота', '6000 МГц'),
    ((SELECT id FROM products WHERE model = 'PVV532G600C36K'), 'Схема таймінгів', '36-36-36-76'),

    ((SELECT id FROM products WHERE model = '6948391208626'), 'Тип', 'Механічна'),
    ((SELECT id FROM products WHERE model = '6948391208626'), 'Форм-фактор', '75%'),
    ((SELECT id FROM products WHERE model = '6948391208626'), 'Призначення', 'Для геймінгу'),
    ((SELECT id FROM products WHERE model = '6948391208626'), 'Підключення', 'Комбіноване'),
    ((SELECT id FROM products WHERE model = '6948391208626'), 'Інтерфейс підключення', 'Bluetooth + Радіоканал + USB'),
    ((SELECT id FROM products WHERE model = '6948391208626'), 'Розкладка клавіатури', 'Українська та англійська розкладки'),
    ((SELECT id FROM products WHERE model = '6948391208626'), 'Перемикач', 'Leobog Greywood V3'),
    ((SELECT id FROM products WHERE model = '6948391208626'), 'Підсвічування', 'RGB-підсвічування'),

    ((SELECT id FROM products WHERE model = 'GSK1PRO_S_CGRY'), 'Тип', 'Механічна'),
    ((SELECT id FROM products WHERE model = 'GSK1PRO_S_CGRY'), 'Форм-фактор', 'Без цифрового блоку'),
    ((SELECT id FROM products WHERE model = 'GSK1PRO_S_CGRY'), 'Призначення', 'Для геймінгу'),
    ((SELECT id FROM products WHERE model = 'GSK1PRO_S_CGRY'), 'Підключення', 'Комбіноване'),
    ((SELECT id FROM products WHERE model = 'GSK1PRO_S_CGRY'), 'Інтерфейс підключення', 'Bluetooth + Радіоканал + USB'),
    ((SELECT id FROM products WHERE model = 'GSK1PRO_S_CGRY'), 'Розкладка клавіатури', 'Англійська розкладка'),
    ((SELECT id FROM products WHERE model = 'GSK1PRO_S_CGRY'), 'Перемикач', 'Kailh Speedy Mint'),
    ((SELECT id FROM products WHERE model = 'GSK1PRO_S_CGRY'), 'Підсвічування', 'RGB-підсвічування'),

    ((SELECT id FROM products WHERE model = '910-007878'), 'Призначення', 'Для геймінгу'),
    ((SELECT id FROM products WHERE model = '910-007878'), 'Підключення', 'Бездротове'),
    ((SELECT id FROM products WHERE model = '910-007878'), 'Інтерфейс підключення', 'Радіоканал'),
    ((SELECT id FROM products WHERE model = '910-007878'), 'Чутливість', '44000 dpi'),
    ((SELECT id FROM products WHERE model = '910-007878'), 'Тип мишки', 'Оптична (світлодіодна)'),
    ((SELECT id FROM products WHERE model = '910-007878'), 'Кількість кнопок', '5 кнопок'),
    ((SELECT id FROM products WHERE model = '910-007878'), 'Живлення', 'Акумулятор');

INSERT INTO promo_codes (code, discount_type, discount_value, min_order_amount, max_uses, used_count, expires_at, active) VALUES
    ('TECH10', 'PERCENTAGE', 10.00, 2000.00, 100, 0, TIMESTAMP '2027-12-31 23:59:59', TRUE),
    ('SAVE500', 'FIXED', 500.00, 5000.00, 50, 0, TIMESTAMP '2027-12-31 23:59:59', TRUE),
    ('EXPIRED20', 'PERCENTAGE', 20.00, 1000.00, 50, 0, TIMESTAMP '2024-01-01 00:00:00', TRUE),
    ('LIMITED1', 'FIXED', 300.00, 1000.00, 1, 1, TIMESTAMP '2027-12-31 23:59:59', TRUE);

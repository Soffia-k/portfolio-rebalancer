insert into investors (full_name) values
    ('Jane Doe'),
    ('Kate Smith'),
    ('Caroline Green');

insert into portfolios (investor_id, name, tolerance_band) values
    (1, 'Consevative', 6.0),
    (2, 'Balanced', 4.0),
    (3, 'Agressive',   3.0);

insert into instruments (ticker, name, type) values
    ('AAPL', 'Apple Inc.', 'STOCK'),
    ('MSFT', 'Microsoft Corp.', 'STOCK'),
    ('BND',  'Vanguard Total Bond', 'BOND');
-- Repeatable: roda toda vez que o checksum muda. Em H2 in-memory
-- (banco novo a cada boot) ele e reaplicado naturalmente em todo start.
-- MERGE evita erro de duplicata caso o banco persista entre execucoes.
MERGE INTO members (id, name, attribution) KEY(id) VALUES
    (1, 'Ana Souza',     'funcionario'),
    (2, 'Bruno Lima',    'funcionario'),
    (3, 'Carla Dias',    'gerente'),
    (4, 'Diego Alves',   'terceirizado');
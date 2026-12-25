-- Accounts for the browser tests, which run on a database in memory. The password of all is "browser-tests".
INSERT INTO account (uuid, ctime, first_name, is_active, last_name, mail, mtime, password) VALUES
  ('00000000-0000-0000-0000-000000000001', CURRENT_TIMESTAMP, 'Ada', TRUE, 'Admin', 'admin@example.com', CURRENT_TIMESTAMP,
    '$2y$10$ZCewf8cbAClE1pgUrkIAF.DU0bKVxHiw0lw86nUlmq2fq37UeVLuq'),
  ('00000000-0000-0000-0000-000000000002', CURRENT_TIMESTAMP, 'Alan', TRUE, 'Author', 'author@example.com', CURRENT_TIMESTAMP,
    '$2y$10$JMmlQtROAg23XKFmcPB4Zet1/g0UYeZpiiyIHKc9l.Pu1g/WXHaY2'),
  ('00000000-0000-0000-0000-000000000003', CURRENT_TIMESTAMP, 'Cora', TRUE, 'Coauthor', 'coauthor@example.com', CURRENT_TIMESTAMP,
    '$2y$10$JMmlQtROAg23XKFmcPB4Zet1/g0UYeZpiiyIHKc9l.Pu1g/WXHaY2');

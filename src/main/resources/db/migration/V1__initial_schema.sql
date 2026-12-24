-- The tables as Hibernate created them before the migrations were introduced. Existing databases are taken to be at this
-- version, so this script runs only for new ones. The names of the constraints are those of the existing databases.
--
-- Migrations have to work for MariaDB, MySQL and H2. The first two add an index for each foreign key by themselves.

CREATE TABLE account (
  uuid varchar(255) NOT NULL,
  ctime datetime(6) NOT NULL,
  first_name varchar(255) NOT NULL,
  is_active bit NOT NULL,
  last_name varchar(255) NOT NULL,
  mail varchar(255) NOT NULL,
  mtime datetime(6) NOT NULL,
  password varchar(255) NOT NULL,
  PRIMARY KEY (uuid),
  CONSTRAINT UKm93yt13m0ygub63ig996dudgo UNIQUE (mail)
);

CREATE TABLE conference (
  uuid varchar(255) NOT NULL,
  abstract_max_figures int NOT NULL,
  abstract_max_length int NOT NULL,
  cite varchar(255),
  conference_group varchar(255),
  ctime datetime(6) NOT NULL,
  deadline datetime(6) NOT NULL,
  description text,
  end_date datetime(6) NOT NULL,
  geo text,
  has_presentation_prefs bit,
  info text,
  ios_app varchar(255),
  is_active bit NOT NULL,
  is_open bit NOT NULL,
  is_published bit NOT NULL,
  link varchar(255),
  logo varchar(255),
  mtime datetime(6) NOT NULL,
  name varchar(255) NOT NULL,
  notice text,
  schedule mediumtext,
  short varchar(255) NOT NULL,
  start_date datetime(6) NOT NULL,
  thumbnail varchar(255),
  PRIMARY KEY (uuid),
  CONSTRAINT UKfib9k6ua9bd1aeo6iaw0higfi UNIQUE (short)
);

CREATE TABLE conference_owners (
  owner_uuid varchar(255) NOT NULL,
  conference_uuid varchar(255) NOT NULL,
  PRIMARY KEY (conference_uuid, owner_uuid),
  CONSTRAINT FKpg2y0jqkch57hbd6ynamtxqd6 FOREIGN KEY (owner_uuid) REFERENCES account (uuid),
  CONSTRAINT FKsv8wwmj84ib28e0tbatblapgg FOREIGN KEY (conference_uuid) REFERENCES conference (uuid) ON DELETE CASCADE
);

CREATE TABLE topic (
  uuid varchar(255) NOT NULL,
  position int NOT NULL,
  topic varchar(255) NOT NULL,
  conference_uuid varchar(255) NOT NULL,
  PRIMARY KEY (uuid),
  CONSTRAINT FK48eacj0agqtnb1q5sijjwmw0o FOREIGN KEY (conference_uuid) REFERENCES conference (uuid) ON DELETE CASCADE
);

CREATE TABLE abstract_group (
  uuid varchar(255) NOT NULL,
  name varchar(255) NOT NULL,
  prefix int NOT NULL,
  short varchar(255) NOT NULL,
  conference_uuid varchar(255) NOT NULL,
  PRIMARY KEY (uuid),
  CONSTRAINT FKqip87n015odrb41qrqg5ki6g5 FOREIGN KEY (conference_uuid) REFERENCES conference (uuid) ON DELETE CASCADE
);

CREATE TABLE banner (
  uuid varchar(255) NOT NULL,
  type varchar(255),
  conference_uuid varchar(255) NOT NULL,
  PRIMARY KEY (uuid),
  CONSTRAINT FKb32lldaobl612c8uchovk1yps FOREIGN KEY (conference_uuid) REFERENCES conference (uuid) ON DELETE CASCADE
);

CREATE TABLE abstract (
  uuid varchar(255) NOT NULL,
  acknowledgements text,
  conflict_of_interest varchar(255),
  ctime datetime(6) NOT NULL,
  doi varchar(255),
  is_talk bit NOT NULL,
  mtime datetime(6) NOT NULL,
  reason_for_talk varchar(255),
  sort_id int,
  state varchar(255),
  text mediumtext,
  title varchar(255),
  topic varchar(255),
  conference_uuid varchar(255) NOT NULL,
  PRIMARY KEY (uuid),
  CONSTRAINT FK68rgek9jeq595aqljqvmisa79 FOREIGN KEY (conference_uuid) REFERENCES conference (uuid)
);

CREATE TABLE abstract_abstract_group (
  abstract_uuid varchar(255) NOT NULL,
  abstract_group_uuid varchar(255) NOT NULL,
  PRIMARY KEY (abstract_group_uuid, abstract_uuid),
  CONSTRAINT UK907o58mlxbyah1f8r0p9kdcoo UNIQUE (abstract_uuid),
  CONSTRAINT FK20vnc7kqgq6lpo97esn2udq52 FOREIGN KEY (abstract_group_uuid) REFERENCES abstract_group (uuid),
  CONSTRAINT FK5dqb1fb6gybtdpqdg7epyq1gr FOREIGN KEY (abstract_uuid) REFERENCES abstract (uuid)
);

CREATE TABLE abstract_owners (
  owner_uuid varchar(255) NOT NULL,
  abstract_uuid varchar(255) NOT NULL,
  PRIMARY KEY (abstract_uuid, owner_uuid),
  CONSTRAINT FKiijfd4wrl072cberfg044gs25 FOREIGN KEY (owner_uuid) REFERENCES account (uuid),
  CONSTRAINT FKp976375c0e6h5x9e0glgbjkgh FOREIGN KEY (abstract_uuid) REFERENCES abstract (uuid) ON DELETE CASCADE
);

CREATE TABLE account_favorites (
  account_uuid varchar(255) NOT NULL,
  abstract_uuid varchar(255) NOT NULL,
  PRIMARY KEY (abstract_uuid, account_uuid),
  CONSTRAINT FK1xkam9n5oc4g87whgvfj6lpao FOREIGN KEY (account_uuid) REFERENCES account (uuid) ON DELETE CASCADE,
  CONSTRAINT FKpwbukfc178ofoobnkp8t3wmj1 FOREIGN KEY (abstract_uuid) REFERENCES abstract (uuid)
);

CREATE TABLE affiliation (
  uuid varchar(255) NOT NULL,
  address varchar(255),
  country varchar(255),
  department varchar(255),
  position int,
  section varchar(255),
  abstract_uuid varchar(255) NOT NULL,
  PRIMARY KEY (uuid),
  CONSTRAINT FKn7t2lojva69maim2x5eexxmr1 FOREIGN KEY (abstract_uuid) REFERENCES abstract (uuid) ON DELETE CASCADE
);

CREATE TABLE author (
  uuid varchar(255) NOT NULL,
  first_name varchar(255),
  last_name varchar(255),
  mail varchar(255),
  middle_name varchar(255),
  position int,
  abstract_uuid varchar(255) NOT NULL,
  PRIMARY KEY (uuid),
  CONSTRAINT FKsuynkcmwrlo08je0a26ygdcp9 FOREIGN KEY (abstract_uuid) REFERENCES abstract (uuid) ON DELETE CASCADE
);

CREATE TABLE author_affiliations (
  author_uuid varchar(255) NOT NULL,
  affiliation_uuid varchar(255) NOT NULL,
  PRIMARY KEY (affiliation_uuid, author_uuid),
  CONSTRAINT FKhu7mt7yd72ug7khwt86s92qel FOREIGN KEY (affiliation_uuid) REFERENCES affiliation (uuid) ON DELETE CASCADE,
  CONSTRAINT FKq5fqvftaatswyr1xe3ppis4q0 FOREIGN KEY (author_uuid) REFERENCES author (uuid) ON DELETE CASCADE
);

CREATE TABLE figure (
  uuid varchar(255) NOT NULL,
  caption text,
  position int,
  abstract_uuid varchar(255) NOT NULL,
  PRIMARY KEY (uuid),
  CONSTRAINT FKb66xhqihabuxu22xgwldu3w6t FOREIGN KEY (abstract_uuid) REFERENCES abstract (uuid) ON DELETE CASCADE
);

CREATE TABLE reference (
  uuid varchar(255) NOT NULL,
  doi varchar(255),
  link varchar(255),
  position int,
  text text,
  abstract_uuid varchar(255) NOT NULL,
  PRIMARY KEY (uuid),
  CONSTRAINT FKikc10kuwdv7sfgjm11qrop9xa FOREIGN KEY (abstract_uuid) REFERENCES abstract (uuid) ON DELETE CASCADE
);

CREATE TABLE state_log (
  uuid varchar(255) NOT NULL,
  editor varchar(255),
  note varchar(255),
  state varchar(255),
  timestamp datetime(6) NOT NULL,
  abstract_uuid varchar(255) NOT NULL,
  PRIMARY KEY (uuid),
  CONSTRAINT FKh36ywhnvaxophys1258kipmyh FOREIGN KEY (abstract_uuid) REFERENCES abstract (uuid) ON DELETE CASCADE
);

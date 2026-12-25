-- Bring databases created by earlier versions in line with the entities: Hibernate only added missing tables and columns, and
-- left existing constraints as they were.

-- a conference is deleted together with its abstracts, and with the groups they are assigned to
ALTER TABLE abstract DROP CONSTRAINT FK68rgek9jeq595aqljqvmisa79;
ALTER TABLE abstract ADD CONSTRAINT FK68rgek9jeq595aqljqvmisa79 FOREIGN KEY (conference_uuid) REFERENCES conference (uuid) ON DELETE CASCADE;

ALTER TABLE abstract_abstract_group DROP CONSTRAINT FK20vnc7kqgq6lpo97esn2udq52;
ALTER TABLE abstract_abstract_group ADD CONSTRAINT FK20vnc7kqgq6lpo97esn2udq52 FOREIGN KEY (abstract_group_uuid) REFERENCES abstract_group (uuid) ON DELETE CASCADE;

-- An abstract is deleted together with its assignment to a group. Without this, deleting a conference with assigned
-- abstracts works only if the database happens to delete the groups before the abstracts, which depends on its version.
ALTER TABLE abstract_abstract_group DROP CONSTRAINT FK5dqb1fb6gybtdpqdg7epyq1gr;
ALTER TABLE abstract_abstract_group ADD CONSTRAINT FK5dqb1fb6gybtdpqdg7epyq1gr FOREIGN KEY (abstract_uuid) REFERENCES abstract (uuid) ON DELETE CASCADE;

UPDATE conference SET has_presentation_prefs = FALSE WHERE has_presentation_prefs IS NULL;
ALTER TABLE conference MODIFY COLUMN has_presentation_prefs bit NOT NULL;

-- count the changes of an abstract or a conference, to notice when two people edit it at the same time
ALTER TABLE abstract ADD COLUMN version int NOT NULL DEFAULT 0;
ALTER TABLE conference ADD COLUMN version int NOT NULL DEFAULT 0;
